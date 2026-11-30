"""An offline stand-in for the API, so the pipeline runs and is tested with no key and no cost.

It answers each agent with plain, rule-following placeholder text (it is not trying to sound
like the game; real runs do that). The default script misbehaves on purpose so a dry run goes
through every recovery path:
  - Voice Designer leaves out a voice sheet          -> code check rejects it, asked again
  - Line Writer breaks code rules for two items       -> rejected, asked again for those items
  - Blind Reader misreads Kade's push-deeper lines     -> item rewritten in round 2
  - Critic fails the swarm nest "failed" line          -> item rewritten in round 2
  - Critic cites a GDD section that doesn't exist     -> review rejected, Critic asked again
  - Critic fails every version of one event result    -> plain default after 3 rounds, flagged
Token counts are estimated from text length (about 4 characters per token).
"""
import json
import re
import threading
from types import SimpleNamespace

from .contracts import MEMORY_SITUATIONS, OUTCOME_OPTIONS, REFUSAL_SITUATION


def reply(data, input_tokens=100, output_tokens=50, cache_write=0, cache_read=0, stop_reason="end_turn"):
    text = json.dumps(data, ensure_ascii=False)
    usage = SimpleNamespace(input_tokens=input_tokens, output_tokens=output_tokens,
                            cache_creation_input_tokens=cache_write, cache_read_input_tokens=cache_read)
    return SimpleNamespace(stop_reason=stop_reason, content=[SimpleNamespace(type="text", text=text)],
                           stop_details=None, usage=usage)


def agent_of(params: dict) -> str:
    first = next(iter(params["output_config"]["format"]["schema"]["properties"]))
    return {"voiceSheets": "voice", "items": "writer", "reviews": "critic", "answers": "blind",
            "text": "baseline"}[first]


# --- Plain, rule-following answers ------------------------------------------------------------

TONE_BY_TRAIT = {"Reckless": "blunt", "Cautious": "anxious", "Greedy": "wry", "Loyal": "warm"}
TAGS = {"reyes": "For the crew", "okafor": "No waiting", "lin": "Carefully now", "vasquez": "Worth the trip",
        "kade": "Let's move", "mira": "Stay together"}
# At most three words each, so lines from different speakers never share four words in a row.
CREW_LINES = {
    "push_deeper": ["Deeper we go", "Push on further", "Go deeper"],
    "proceed": ["We carry on", "Steady as planned", "Proceed"],
    "abort": ["Turn back now", "Head back", "Back we go"],
    "CREWMATE_DIED_AFTER_MY_DECISION": ["Not after {crewmate}", "Never again, {crewmate}", "Remember {crewmate}"],
    "MY_DISOBEDIENCE_HURT_CREWMATE": ["Orders now, {crewmate}", "Following orders, {crewmate}",
                                      "The order, {crewmate}"],
    "refusal": ["Not flying, {crewmate}", "Not with {crewmate}", "Never with {crewmate}"],
}
HAZARD_LINES = {
    "setup": ["The crew reach the {n}.", "Ahead of the crew is the {n}.", "The {n} blocks the way."],
    "passed": ["The crew got past the {n}.", "The crew got past the {n} with the cargo.",
               "The crew got past the {n} and moved on."],
    "failed": ["{crewmate} was injured at the {n}.", "{crewmate} was injured at the {n}; the shuttle headed home.",
               "{crewmate} was injured at the {n} and the crew pulled out."],
    "aborted": ["The crew turned back at the {n}.", "The crew turned back before the {n}.",
                "The crew turned back from the {n}."],
}
INTRO_ENDINGS = ["The ship's sensors pick it up.", "The crew wait for the Captain's call.", "Wayfarer slows to look."]
RESULT_ENDINGS = ["The crew logged the {t}.", "Wayfarer moved on from the {t}.", "The Captain's call on the {t} stood."]


def good_voice(payload: dict) -> dict:
    sheets = [{"speakerId": m["speakerId"], "defaultTone": TONE_BY_TRAIT[m["trait"]],
               "speechStyle": f"Short {m['trait'].lower()} sentences; talks like a {m['class'].lower()} on duty.",
               "neverSays": ["maybe later", "not my problem"]} for m in payload["crew"]]
    return {"voiceSheets": sheets, "openQuestions": []}


def good_candidates(job: str, entry: dict) -> list[dict]:
    if job == "crew":
        key = entry.get("action") or entry.get("memoryType") or "refusal"
        tone = "haunted" if entry["kind"] == "memory" else "blunt"
        return [{"tone": tone, "text": f"{TAGS[entry['speakerId']]}. {base}."} for base in CREW_LINES[key]]
    if job == "hazards":
        name = entry["hazard"].lower()
        return [{"text": t.replace("{n}", name)} for t in HAZARD_LINES[entry["kind"]]]
    if entry["kind"] == "intro":
        lead = entry["title"]
        if entry.get("requiredPlaceholders"):
            lead += ": {crewmateA} and {crewmateB} are not speaking"
        return [{"text": f"{lead}. {end}"} for end in INTRO_ENDINGS]
    extra = ""
    if entry.get("mustName"):
        extra = f" {entry['mustName'][0]} joined the crew."
    if "{crewmate}" in entry.get("requiredPlaceholders", []):
        extra += " {crewmate} was hurt."
    title = entry["title"].lower()
    label = re.sub(r"\s*\d+\s*", " ", entry["label"]).strip()
    return [{"text": f"{label}.{extra} {end.replace('{t}', title)}"} for end in RESULT_ENDINGS]


def good_writer(job: str, payload: dict) -> dict:
    return {"items": [{"itemId": e["itemId"], "candidates": good_candidates(job, e)} for e in payload["items"]],
            "openQuestions": []}


DEFAULT_REFS = {"crew": ["2.6", "2.14 T3"], "hazards": ["2.7", "2.14 G2"], "events": ["A.10", "2.14 G2"]}


def good_reviews(job: str, payload: dict) -> dict:
    reviews = [{"candidateId": c["candidateId"], "verdict": "pass", "failedCheck": "none",
                "gddRefs": DEFAULT_REFS[job], "quality": 4 if c["candidateId"].endswith("c1") else 3,
                "reason": "Fits the item, the speaker and World and Tone."}
               for item in payload["items"] for c in item["candidates"]]
    return {"reviews": reviews, "openQuestions": []}


def blind_guess(q: dict) -> str:
    line, options = q["line"].lower(), q["options"]
    if "Push deeper" in options:
        if any(w in line for w in ("deeper", "further", "push")):
            return "Push deeper"
        return "Abort" if "back" in line else "Proceed"
    if REFUSAL_SITUATION in options:
        if any(w in line for w in ("not flying", "not with", "never with")):
            return REFUSAL_SITUATION
        died, disobeyed = MEMORY_SITUATIONS.values()
        return disobeyed if "order" in line else died
    if set(options) == set(OUTCOME_OPTIONS.values()):
        if "injured" in line:
            return OUTCOME_OPTIONS["failed"]
        return OUTCOME_OPTIONS["aborted"] if "turned back" in line else OUTCOME_OPTIONS["passed"]
    matches = [o for o in options if re.sub(r"\s*\d+\s*", " ", o).strip().lower() in line]
    return max(matches, key=len) if matches else options[0]


def good_answers(payload: dict) -> dict:
    return {"answers": [{"questionId": q["questionId"], "answer": blind_guess(q)} for q in payload["questions"]]}


# --- The fake client ------------------------------------------------------------------------

class _Stream:
    def __init__(self, response):
        self.response = response

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def get_final_message(self):
        return self.response


class _Messages:
    def __init__(self, owner):
        self.owner = owner

    def stream(self, **params):
        return _Stream(self.owner.respond(params))


class FakeClient:
    """`script(agent, job, payload, call_number)` returns reply data, a full reply, or raises an API error."""

    def __init__(self, script=None):
        self.script = script or demo_script
        self.calls = []
        self.counts = {}
        self.cached = set()
        self.lock = threading.Lock()
        self.beta = SimpleNamespace(messages=_Messages(self))

    def respond(self, params: dict):
        agent = agent_of(params)
        payload = json.loads(params["messages"][0]["content"])
        job = payload.get("job") or {"voice": "crew", "baseline": "baseline"}.get(agent) or _blind_job(payload)
        with self.lock:
            self.calls.append(params)
            key = (agent, job)
            self.counts[key] = self.counts.get(key, 0) + 1
            count = self.counts[key]
            context = params["system"][0]["text"]
            first_use = context not in self.cached
            self.cached.add(context)
        result = self.script(agent, job, payload, count)
        if hasattr(result, "stop_reason"):
            return result
        context_tokens = len(context) // 4
        other = (len(params["system"][1]["text"]) + len(params["messages"][0]["content"])) // 4
        return reply(result, input_tokens=other, output_tokens=len(json.dumps(result)) // 4,
                     cache_write=context_tokens if first_use else 0, cache_read=0 if first_use else context_tokens)


def _blind_job(payload: dict) -> str:
    """The Blind Reader isn't told the job; work it out from the answer options, to keep counts per job."""
    options = payload["questions"][0]["options"]
    if "Push deeper" in options or REFUSAL_SITUATION in options:
        return "crew"
    if set(options) == set(OUTCOME_OPTIONS.values()) or len(options) == 12:
        return "hazards"
    return "events"


def demo_script(agent: str, job: str, payload: dict, count: int):
    if agent == "voice":
        data = good_voice(payload)
        if count == 1:
            data["voiceSheets"] = data["voiceSheets"][:-1]
        return data
    if agent == "writer":
        data = good_writer(job, payload)
        if job == "crew" and count == 1:
            data["items"][0]["candidates"][1]["text"] = "For the crew. " + "Deeper, and deeper still. " * 6
            data["items"][1]["candidates"] = [{"tone": "blunt", "text": "Tell the Wayfarer crew we carry on."}] * 3
        return data
    if agent == "blind":
        data = good_answers(payload)
        if count == 1:
            for q, a in zip(payload["questions"], data["answers"]):
                if "let's move" in q["line"].lower() and "Push deeper" in q["options"]:
                    a["answer"] = "Proceed"
        return data
    data = good_reviews(job, payload)
    for r in data["reviews"]:
        if job == "hazards" and count == 1 and r["candidateId"].startswith("swarm_nest.failed"):
            r.update(verdict="fail", failedCheck="invented_fact", gddRefs=["2.14 W8"], quality=1,
                     reason="Says the swarm carried the crewmate off, an outcome the GDD doesn't establish.")
        if job == "events" and r["candidateId"].startswith("E5.C.result"):
            r.update(verdict="fail", failedCheck="off_voice", gddRefs=["2.14 G1"], quality=1,
                     reason="Reads like a button label, not a line from an operational report.")
    if job == "events" and count == 1 and data["reviews"]:
        data["reviews"][0]["gddRefs"] = ["9.9"]
    return data
