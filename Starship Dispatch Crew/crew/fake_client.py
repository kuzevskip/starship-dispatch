"""An offline stand-in for the API, so the crew can run and be tested without a key or any cost.

The default script deliberately misbehaves once at each stage to show self-correction working.
"""
import json
from types import SimpleNamespace


def reply(data=None, stop_reason="end_turn", text=None, input_tokens=100, output_tokens=50):
    if text is None:
        text = json.dumps(data) if data is not None else ""
    content = [SimpleNamespace(type="text", text=text)] if text else []
    return SimpleNamespace(stop_reason=stop_reason, content=content, stop_details=None,
                           usage=SimpleNamespace(input_tokens=input_tokens, output_tokens=output_tokens))


def agent_of(kwargs: dict) -> str:
    properties = kwargs["output_config"]["format"]["schema"]["properties"]
    return {"voice_sheets": "voice", "lines": "writer", "reviews": "reviewer"}[next(iter(properties))]


def good_voice(payload: dict) -> dict:
    sheets = [{"speaker_id": m["id"], "default_tone": "blunt",
               "speech_style": f"Speaks like a {m['trait'].lower()} {m['class'].lower()}.",
               "never_says": ["maybe", "perhaps"]} for m in payload["input"]["crew"]]
    return {"voice_sheets": sheets, "open_questions": []}


def good_line(slot: dict) -> str:
    suffix = f" {{crewmate}}" if slot["requires_crewmate_placeholder"] else ""
    short = slot["slot_id"].replace("CREWMATE_DIED_AFTER_MY_DECISION", "died").replace("MY_DISOBEDIENCE_HURT_CREWMATE", "orders")
    return f"[dry-run] {short}{suffix}"


def good_lines(payload: dict) -> dict:
    return {"lines": [{"slot_id": s["slot_id"], "tone": "blunt", "line": good_line(s)}
                      for s in payload["input"]["slots"]], "open_questions": []}


def good_reviews(payload: dict) -> dict:
    return {"reviews": [{"slot_id": e["slot_id"], "verdict": "pass", "failed_check": "none", "reason": "Fits."}
                        for e in payload["input"]["lines_to_review"]], "open_questions": []}


class _Messages:
    def __init__(self, owner):
        self.owner = owner

    def create(self, **kwargs):
        self.owner.calls.append(kwargs)
        agent = agent_of(kwargs)
        payload = json.loads(kwargs["messages"][0]["content"])
        count = sum(1 for c in self.owner.calls if agent_of(c) == agent)
        return self.owner.script(agent, payload, count)


class FakeClient:
    """`script(agent, payload, call_number)` returns a reply or raises an API error."""

    def __init__(self, script=None):
        self.script = script or demo_script
        self.calls = []
        self.beta = SimpleNamespace(messages=_Messages(self))


def demo_script(agent: str, payload: dict, count: int):
    if agent == "voice":
        data = good_voice(payload)
        if count == 1:
            data["voice_sheets"] = data["voice_sheets"][:-1]  # one sheet missing
        return reply(data)
    if agent == "writer":
        data = good_lines(payload)
        if count == 1:
            data["lines"][0]["line"] = "[dry-run] " + "far too long " * 10  # over the length limit
            data["lines"][1]["line"] = "Tell Okafor to hurry."  # names a crew member directly
        return reply(data)
    data = good_reviews(payload)
    if count == 1:
        data["reviews"][2].update(verdict="fail", failed_check="in_character", reason="Too timid for this speaker; make it bolder.")
    return reply(data)
