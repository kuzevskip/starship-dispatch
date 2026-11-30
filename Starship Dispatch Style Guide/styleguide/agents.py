"""Copied from the assignment 4 content pipeline (pipeline/agents.py), unchanged.

Loads agent definitions and makes the API calls.

Every call sends two system blocks: first the GDD sections retrieved for the job (cached, so
later calls in the same job read them at a tenth of the price), then the agent's own
instructions from .claude/agents/<name>.md. The request itself goes in the user message as JSON,
and the reply is structured output that must match the agent's schema.
"""
import json
import threading
from dataclasses import dataclass, field
from pathlib import Path

import anthropic

# USD per million tokens: (input, output). Cache writes cost 1.25x input; cache reads 0.1x.
PRICES_PER_MILLION = {
    "claude-sonnet-5-5": (2.00, 10.00),
    "claude-opus-5-5": (4.00, 20.00),
    "claude-haiku-5-5": (0.10, 0.50),
}
ESTIMATE_MODEL = "claude-sonnet-5-5"   # dry runs report what a real run would roughly cost on this model


class AgentCallFailed(Exception):
    """This attempt failed, but the run can recover: retry, or move on."""


class FatalAPIError(Exception):
    """Retrying can't help (bad key, no credit, unknown model), so the run stops cleanly."""


class RunStopped(Exception):
    """Another job hit a fatal error, so this one stops before spending more."""


@dataclass
class Agent:
    name: str
    description: str
    system: str
    effort: str | None = None


def load_agent(path: Path) -> Agent:
    """Read a Claude Code subagent file: YAML frontmatter, then the body used as the system prompt."""
    text = path.read_text(encoding="utf-8")
    _, frontmatter, body = text.split("---", 2)
    fields = {k.strip(): v.strip() for k, v in (line.split(":", 1) for line in frontmatter.strip().splitlines())}
    return Agent(fields["name"], fields["description"], body.strip(), fields.get("effort"))


@dataclass
class Usage:
    calls: int = 0
    failed_attempts: int = 0
    input_tokens: int = 0
    output_tokens: int = 0
    cache_write_tokens: int = 0
    cache_read_tokens: int = 0

    def cost(self, model: str) -> float:
        inp, out = PRICES_PER_MILLION.get(model, (0.0, 0.0))
        return (self.input_tokens * inp + self.cache_write_tokens * inp * 1.25
                + self.cache_read_tokens * inp * 0.1 + self.output_tokens * out) / 1_000_000


@dataclass
class Runner:
    client: object
    model: str
    effort: str = "medium"
    max_tokens: int = 32000
    usage: dict[str, Usage] = field(default_factory=dict)
    stop: threading.Event = field(default_factory=threading.Event)
    _lock: threading.Lock = field(default_factory=threading.Lock)

    def call(self, agent: Agent, context: str, payload: dict, schema: dict) -> dict:
        """One API call. Returns the parsed JSON reply, or raises AgentCallFailed / FatalAPIError."""
        if self.stop.is_set():
            raise RunStopped("Stopped because another job hit a fatal error.")
        with self._lock:
            usage = self.usage.setdefault(agent.name, Usage())
            usage.calls += 1
        params = dict(
            model=self.model,
            max_tokens=self.max_tokens,
            system=[{"type": "text", "text": context, "cache_control": {"type": "ephemeral"}},
                    {"type": "text", "text": agent.system}],
            messages=[{"role": "user", "content": json.dumps(payload, ensure_ascii=False)}],
            output_config={"effort": agent.effort or self.effort,
                           "format": {"type": "json_schema", "schema": schema}},
            betas=["server-side-fallback-2026-07-01"],
            fallbacks="default",
        )
        try:
            with self.client.beta.messages.stream(**params) as stream:
                response = stream.get_final_message()
        except anthropic.AuthenticationError as e:
            self.stop.set()
            raise FatalAPIError(f"The API key was rejected: {e.message}") from e
        except anthropic.PermissionDeniedError as e:
            self.stop.set()
            raise FatalAPIError(f"This key can't use the API or this model: {e.message}") from e
        except anthropic.NotFoundError as e:
            self.stop.set()
            raise FatalAPIError(f"Unknown model '{self.model}': {e.message}") from e
        except anthropic.BadRequestError as e:
            self.stop.set()
            raise FatalAPIError(f"The API rejected the request (this can also mean no credit): {e.message}") from e
        except anthropic.RateLimitError as e:
            self._failed(usage)
            raise AgentCallFailed(f"Rate limited: {e.message}") from e
        except anthropic.APIStatusError as e:
            self._failed(usage)
            raise AgentCallFailed(f"API error {e.status_code}: {e.message}") from e
        except anthropic.APIConnectionError as e:
            self._failed(usage)
            raise AgentCallFailed(f"Network error: {e}") from e

        u = response.usage
        with self._lock:
            usage.input_tokens += u.input_tokens or 0
            usage.output_tokens += u.output_tokens or 0
            usage.cache_write_tokens += getattr(u, "cache_creation_input_tokens", 0) or 0
            usage.cache_read_tokens += getattr(u, "cache_read_input_tokens", 0) or 0
        try:
            return self._parse(response)
        except AgentCallFailed:
            self._failed(usage)
            raise

    def _failed(self, usage: Usage) -> None:
        with self._lock:
            usage.failed_attempts += 1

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

    def total(self) -> Usage:
        t = Usage()
        for u in self.usage.values():
            for name in vars(t):
                setattr(t, name, getattr(t, name) + getattr(u, name))
        return t

    def cost_usd(self, model: str | None = None) -> float:
        return sum(u.cost(model or self.model) for u in self.usage.values())
