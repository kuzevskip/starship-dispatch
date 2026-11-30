"""An offline stand-in for the API, so the loop runs and is tested with no key and no cost.

It is scripted to go through every path of the loop, not to write good lines:
  - Generator drafts break code rules (a pronoun instead of {crewmate}, a capital in a Crew Log line,
    a number and "loot") -> code catches them, the Refiner fixes them in pass 1;
  - one draft adds an injury detail the memory doesn't record -> the Evaluator flags it, pass 1 fixes it;
  - one draft is sentimental and the fake Refiner never fixes it -> escalated after pass 3;
  - in the audit, the Evaluator flags the shipped hazard lines that end the mission after "passed" or lose
    the whole haul after "failed" (the weak lines the assignment 4 README admits to);
  - one Evaluator violation quotes words that aren't in the line -> code drops the claim.
Token counts are estimated from text length (about 4 characters per token), plus an allowance for
thinking calibrated on the assignment 4 Critic (about 140 output tokens per line reviewed).
"""
import json
import re
from types import SimpleNamespace

THINKING_PER_LINE = {"generator": 120, "evaluator": 140, "refiner": 120}

DRAFTS = {
    "CREWMATE_DIED_AFTER_MY_DECISION.crewScreen": "{crewmate} died at the {hazard}. I pushed us deeper.",
    "CREWMATE_DIED_AFTER_MY_DECISION.crewLog": "pushed deeper at the {hazard}, and {crewmate} died.",
    "MY_DISOBEDIENCE_HURT_CREWMATE.crewScreen": "I went against the Captain's order at the {hazard}, and she got hurt.",
    "MY_DISOBEDIENCE_HURT_CREWMATE.crewLog": "went against the Captain's order at the {hazard}; {crewmate} was hurt.",
    "HURT_BY_CREWMATE_PUSH.crewScreen": "I was hurt at the {hazard} because {leader} pushed deeper. My ribs still ache every night.",
    "HURT_BY_CREWMATE_PUSH.crewLog": "hurt at the {hazard} because {leader} pushed deeper.",
    "OVERRULED_BY.crewScreen": "{leader} overruled my call at the {hazard}.",
    "OVERRULED_BY.crewLog": "Overruled by {leader} at the {hazard}.",
    "INJURED_AT_HAZARD.crewScreen": "I was hurt at the {hazard}.",
    "INJURED_AT_HAZARD.crewLog": "hurt at the {hazard}.",
    "PROTECTED_BY.crewScreen": "{crewmate} took it for me at the {hazard}. I owe them everything, forever.",
    "PROTECTED_BY.crewLog": "protected by {crewmate} at the {hazard}.",
    "BIG_HAUL.crewScreen": "We hauled back 150 ore and the loot of a lifetime.",
    "BIG_HAUL.crewLog": "brought back a big haul.",
}
# What the fake Evaluator objects to: (pattern, rule, dimension, severity, problem, fix)
FLAGS = [
    (r"My ribs still ache every night\.", "2.14 T2", "voice", "major",
     "Lingering suffering, and an injury detail HURT_BY_CREWMATE_PUSH doesn't record.", "Cut the second sentence."),
    (r"I owe them everything, forever\.", "2.14 T1", "voice", "major",
     "Sentimental: T1 asks for humane, not sentimental.", "Replace it with a plain statement of what happened."),
]
AUDIT_FLAGS = {
    "passed": (r"(returned|carried them|walked) (back|to the shuttle)|(and|They) walked back|to the shuttle", "2.9", "fit",
               "Ends the mission after 'passed', but another hazard may follow (A.8).",
               "End the line at the hazard, without the crew heading back."),
    "failed": (r"(?<!share of )the (haul|cargo) was lost", "2.9", "world",
               "Only this hazard's share is lost; the shuttle comes home with what it already had (2.9).",
               "Say that this hazard's share was lost, or leave the cargo out."),
}
FIXES = {   # what the fake Refiner does to each flagged quote
    "she got hurt": "{crewmate} got hurt",
    " My ribs still ache every night.": "",
    "150 ore and the loot of a lifetime": "the biggest haul of the run",
}


def _reply(data: dict, agent: str, payload: dict, params: dict):
    lines = len(payload.get("lines", [])) or 1
    out_text = json.dumps(data, ensure_ascii=False)
    in_text = json.dumps(payload, ensure_ascii=False)
    context = len(params["system"][0]["text"]) // 4
    usage = SimpleNamespace(input_tokens=len(in_text) // 4 + len(params["system"][1]["text"]) // 4,
                            output_tokens=len(out_text) // 4 + THINKING_PER_LINE[agent] * lines,
                            cache_creation_input_tokens=0, cache_read_input_tokens=context)
    return SimpleNamespace(stop_reason="end_turn", content=[SimpleNamespace(type="text", text=out_text)],
                           stop_details=None, usage=usage)


def agent_of(params: dict) -> str:
    props = params["output_config"]["format"]["schema"]["properties"]
    if "reviews" in props:
        return "evaluator"
    item = props["lines"]["items"]["properties"]
    return "refiner" if "changed" in item else "generator"


def generator(payload: dict) -> dict:
    return {"lines": [{"lineId": e["lineId"], "text": DRAFTS.get(e["lineId"], "")} for e in payload["lines"]],
            "openQuestions": []}


def _audit_flag(entry: dict):
    if entry["kind"] != "hazard_text":
        return None
    return AUDIT_FLAGS.get(entry["spec"].get("outcome"))


def evaluator(payload: dict) -> dict:
    reviews = []
    for e in payload["lines"]:
        text = e["text"]
        scores = {"world": 24, "voice": 23, "form": 24, "fit": 23}
        violations = []
        for pattern, rule, dim, sev, problem, fix in FLAGS:
            if m := re.search(pattern, text):
                violations.append({"rule": rule, "quote": m.group(0), "severity": sev, "problem": problem, "fix": fix})
                scores[dim] = 12
        flag = _audit_flag(e)
        if flag and (m := re.search(flag[0], text)):
            pattern, rule, dim, problem, fix = flag
            violations.append({"rule": rule, "quote": m.group(0), "severity": "major", "problem": problem, "fix": fix})
            scores[dim] = 11
        if e["lineId"] == "event:E3.intro":     # a claim code must reject: the quote isn't in the line
            violations.append({"rule": "2.14 G4", "quote": "dropship", "severity": "major",
                               "problem": "Says dropship.", "fix": "Say shuttle."})
        reason = ("; ".join(f"{v['rule']}: {v['problem']}" for v in violations)
                  or "On-brand: plain, operational and true to the GDD.")
        reviews.append({"lineId": e["lineId"], "scores": scores, "violations": violations, "reason": reason})
    return {"reviews": reviews, "openQuestions": []}


def refiner(payload: dict) -> dict:
    out = []
    for e in payload["lines"]:
        text, notes = e["text"], []
        if e["lineId"].startswith("PROTECTED_BY"):
            out.append({"lineId": e["lineId"], "text": text, "changed": "Kept the line; it seemed fine."})
            continue
        for v in e["violations"]:
            q = v.get("quote", "")
            if v["rule"] == "2.13":
                text = text[0].lower() + text[1:]
                notes.append("lowercased the first word (2.13)")
            elif fix := next((k for k in FIXES if k in text and (q and q in k)), None):
                text = text.replace(fix, FIXES[fix])
                notes.append(f"replaced “{fix.strip()}” ({v['rule']})")
            elif q and v["rule"] == "2.9":
                text = re.sub(r",? and (the crew )?(returned to the shuttle|carried them to the shuttle|walked back)\.?$",
                              ".", text)
                text = re.sub(r"\. They loaded the cargo and walked back\.$", ". They loaded the cargo.", text)
                text = re.sub(r"(?<!share of )the (haul|cargo) was lost", "that share of the cargo was lost", text)
                notes.append(f"removed “{q}” ({v['rule']})")
        out.append({"lineId": e["lineId"], "text": text, "changed": "; ".join(notes) or "No change needed."})
    return {"lines": out}


class _Stream:
    def __init__(self, response):
        self.response = response

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def get_final_message(self):
        return self.response


class FakeClient:
    def __init__(self):
        self.beta = SimpleNamespace(messages=SimpleNamespace(stream=self._stream))
        self.calls: list[str] = []

    def _stream(self, **params):
        agent = agent_of(params)
        self.calls.append(agent)
        payload = json.loads(params["messages"][0]["content"])
        data = {"generator": generator, "evaluator": evaluator, "refiner": refiner}[agent](payload)
        return _Stream(_reply(data, agent, payload, params))
