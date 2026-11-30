"""Loads agent definitions and makes the API calls."""
import json
from dataclasses import dataclass, field
from pathlib import Path

import anthropic

PRICES_PER_MILLION = {
    "claude-sonnet-5-5": (2.00, 10.00),
    "claude-haiku-5-5": (0.10, 0.50),
    "claude-opus-5-5": (4.00, 20.00),
    "dry-run": (0.0, 0.0),
}


class AgentCallFailed(Exception):
    """This attempt failed, but the run can recover: retry, or fall back."""


class FatalAPIError(Exception):
    """Retrying can't help (bad key, no credit, unknown model), so the run stops cleanly."""


@dataclass
class Agent:
    name: str
    description: str
    system: str


def load_agent(path: Path) -> Agent:
    """Read a Claude Code subagent file: YAML frontmatter plus a body used as the system prompt."""
    text = path.read_text(encoding="utf-8")
    _, frontmatter, body = text.split("---", 2)
    fields = dict(line.split(":", 1) for line in frontmatter.strip().splitlines())
    return Agent(fields["name"].strip(), fields["description"].strip(), body.strip())


@dataclass
class Usage:
    calls: int = 0
    failed_attempts: int = 0
    input_tokens: int = 0
    output_tokens: int = 0


@dataclass
class Runner:
    client: object
    model: str
    effort: str = "medium"
    max_tokens: int = 16000
    usage: dict[str, Usage] = field(default_factory=dict)

    def call(self, agent: Agent, payload: dict, schema: dict) -> dict:
        """One API call. Returns parsed JSON, or raises AgentCallFailed or FatalAPIError."""
        usage = self.usage.setdefault(agent.name, Usage())
        usage.calls += 1
        try:
            response = self.client.beta.messages.create(
                model=self.model,
                max_tokens=self.max_tokens,
                system=agent.system,
                messages=[{"role": "user", "content": json.dumps(payload, ensure_ascii=False)}],
                output_config={"effort": self.effort, "format": {"type": "json_schema", "schema": schema}},
                betas=["server-side-fallback-2026-07-01"],
                fallbacks="default",
            )
        except anthropic.AuthenticationError as e:
            raise FatalAPIError(f"The API key was rejected: {e.message}") from e
        except anthropic.PermissionDeniedError as e:
            raise FatalAPIError(f"This key can't use the API or this model: {e.message}") from e
        except anthropic.NotFoundError as e:
            raise FatalAPIError(f"Unknown model '{self.model}': {e.message}") from e
        except anthropic.BadRequestError as e:
            raise FatalAPIError(f"The API rejected the request (this can also mean no credit): {e.message}") from e
        except anthropic.RateLimitError as e:
            usage.failed_attempts += 1
            raise AgentCallFailed(f"Rate limited: {e.message}") from e
        except anthropic.APIStatusError as e:
            usage.failed_attempts += 1
            raise AgentCallFailed(f"API error {e.status_code}: {e.message}") from e
        except anthropic.APIConnectionError as e:
            usage.failed_attempts += 1
            raise AgentCallFailed(f"Network error: {e}") from e

        usage.input_tokens += response.usage.input_tokens
        usage.output_tokens += response.usage.output_tokens
        try:
            return self._parse(response)
        except AgentCallFailed:
            usage.failed_attempts += 1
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
        input_price, output_price = PRICES_PER_MILLION.get(self.model, (0.0, 0.0))
        return sum(u.input_tokens * input_price + u.output_tokens * output_price
                   for u in self.usage.values()) / 1_000_000
