"""Makes the Builder's API calls and counts their cost.

Adapted from the content pipeline (assignment 4). Each call sends two system blocks: first the
context for this feature (GDD sections and existing code, cached, so a retry reads it at a tenth
of the price), then the Builder's instructions. The request goes in the user message as JSON,
and the reply is structured output that must match the schema.
"""
import json
from dataclasses import dataclass, field

import anthropic

# USD per million tokens: (input, output). Cache writes cost 1.25x input; cache reads 0.1x.
PRICES_PER_MILLION = {
    "claude-opus-5-5": (4.00, 20.00),
    "claude-sonnet-5-5": (2.00, 10.00),
    "claude-haiku-5-5": (0.10, 0.50),
}


class AgentCallFailed(Exception):
    """This attempt failed, but the run can recover: retry, or move on."""


class FatalAPIError(Exception):
    """Retrying can't help (bad key, no credit, unknown model), so the run stops cleanly."""


@dataclass
class Usage:
    calls: int = 0
    failed_calls: int = 0
    input_tokens: int = 0
    output_tokens: int = 0
    cache_write_tokens: int = 0
    cache_read_tokens: int = 0

    def add(self, u) -> None:
        self.input_tokens += getattr(u, "input_tokens", 0) or 0
        self.output_tokens += getattr(u, "output_tokens", 0) or 0
        self.cache_write_tokens += getattr(u, "cache_creation_input_tokens", 0) or 0
        self.cache_read_tokens += getattr(u, "cache_read_input_tokens", 0) or 0

    def cost(self, model: str) -> float:
        inp, out = PRICES_PER_MILLION.get(model, (0.0, 0.0))
        return (self.input_tokens * inp + self.cache_write_tokens * inp * 1.25
                + self.cache_read_tokens * inp * 0.1 + self.output_tokens * out) / 1_000_000


def estimate_cost(model: str, input_chars: int, output_tokens: int) -> float:
    """Rough cost of one call before making it: about 4 characters per input token."""
    inp, out = PRICES_PER_MILLION.get(model, (0.0, 0.0))
    return (input_chars / 4 * inp * 1.25 + output_tokens * out) / 1_000_000


@dataclass
class Runner:
    client: object
    model: str
    effort: str = "high"
    max_tokens: int = 64000
    usage: Usage = field(default_factory=Usage)

    def call(self, instructions: str, context: str, payload: dict, schema: dict) -> dict:
        """One API call. Returns the parsed JSON reply, or raises AgentCallFailed / FatalAPIError."""
        self.usage.calls += 1
        params = dict(
            model=self.model,
            max_tokens=self.max_tokens,
            system=[{"type": "text", "text": context, "cache_control": {"type": "ephemeral"}},
                    {"type": "text", "text": instructions}],
            messages=[{"role": "user", "content": json.dumps(payload, ensure_ascii=False)}],
            output_config={"effort": self.effort, "format": {"type": "json_schema", "schema": schema}},
            betas=["server-side-fallback-2026-07-01"],
            fallbacks="default",
        )
        try:
            with self.client.beta.messages.stream(**params) as stream:
                response = stream.get_final_message()
        except anthropic.AuthenticationError as e:
            raise FatalAPIError(f"The API key was rejected: {e.message}") from e
        except anthropic.PermissionDeniedError as e:
            raise FatalAPIError(f"This key can't use the API or this model: {e.message}") from e
        except anthropic.NotFoundError as e:
            raise FatalAPIError(f"Unknown model '{self.model}': {e.message}") from e
        except anthropic.BadRequestError as e:
            raise FatalAPIError(f"The API rejected the request (this can also mean no credit): {e.message}") from e
        except anthropic.RateLimitError as e:
            self.usage.failed_calls += 1
            raise AgentCallFailed(f"Rate limited: {e.message}") from e
        except anthropic.APIStatusError as e:
            self.usage.failed_calls += 1
            raise AgentCallFailed(f"API error {e.status_code}: {e.message}") from e
        except anthropic.APIConnectionError as e:
            self.usage.failed_calls += 1
            raise AgentCallFailed(f"Network error: {e}") from e

        self.usage.add(response.usage)
        try:
            return self._parse(response)
        except AgentCallFailed:
            self.usage.failed_calls += 1
            raise

    @staticmethod
    def _parse(response) -> dict:
        # Structured output guarantees valid JSON only after a normal finish.
        if response.stop_reason == "refusal":
            details = getattr(response, "stop_details", None)
            raise AgentCallFailed(f"Refused (category: {getattr(details, 'category', None)}).")
        if response.stop_reason == "max_tokens":
            raise AgentCallFailed("The reply was cut off by max_tokens.")
        if response.stop_reason != "end_turn":
            raise AgentCallFailed(f"Unexpected stop reason: {response.stop_reason}.")
        text = next((b.text for b in response.content if b.type == "text"), None)
        if text is None:
            raise AgentCallFailed("The reply contained no text.")
        try:
            return json.loads(text)
        except json.JSONDecodeError as e:
            raise AgentCallFailed(f"The reply wasn't valid JSON: {e}") from e

    def cost_usd(self) -> float:
        return self.usage.cost(self.model)
