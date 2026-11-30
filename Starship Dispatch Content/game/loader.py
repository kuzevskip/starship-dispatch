"""A stand-in for the game's content loader, until the Kotlin app exists: reads the three content
files the way the app will, against the same JSON Schemas.

It rejects a file set unless:
- each file matches its JSON Schema (game/schemas/), the same contract the Kotlin app will use;
- every line the game can ask for exists: each crew member's line for every action their trait
  allows and every strong memory they can form, refusal lines, all 4 texts for all 12 hazards,
  every event and choice; and no line exists that the game could never show;
- event titles, choice labels and effects match the game's rules data exactly;
- placeholders are the ones the game knows how to fill, and required ones are present;
- every line fits its character limit with the longest crew name filled in.
"""
import json
import re
from dataclasses import dataclass
from pathlib import Path

import jsonschema

from . import rules_data as R

SCHEMA_DIR = Path(__file__).parent / "schemas"
FILES = {"crew": "crew-lines.json", "hazards": "hazard-text.json", "events": "sector-events.json"}
SCHEMAS = {"crew": "crew-lines.schema.json", "hazards": "hazard-text.schema.json",
           "events": "sector-events.schema.json"}
PLACEHOLDER = re.compile(r"\{[^{}]*\}")
LONGEST_NAME = max(len(m["name"]) for m in R.CREW)


class ContentError(Exception):
    def __init__(self, problems: list[str]):
        super().__init__(f"{len(problems)} content problem(s): " + "; ".join(problems[:5]))
        self.problems = problems


@dataclass
class Content:
    lines: dict[str, dict]
    hazards: dict[str, dict]
    events: dict[str, dict]
    docs: dict[str, dict]

    def crew_line(self, speaker_id: str, kind: str, action: str | None = None, memory_type: str | None = None) -> dict:
        if kind == "action":
            return self.lines[f"{speaker_id}.action.{action}"]
        if kind == "memory":
            return self.lines[f"{speaker_id}.memory.{memory_type}"]
        return self.lines[f"{speaker_id}.{kind}"]


def fill(text: str, **names: str) -> str:
    """Replace {crewmate}-style placeholders with names. Fails loudly if any are left."""
    out = text
    for key, value in names.items():
        out = out.replace("{" + key + "}", value)
    left = PLACEHOLDER.findall(out)
    if left:
        raise ContentError([f"Unfilled placeholder {', '.join(left)} in: {text}"])
    return out


def load_content(content_dir: Path) -> Content:
    docs = {}
    for job, name in FILES.items():
        path = Path(content_dir) / name
        if not path.exists():
            raise ContentError([f"Missing content file: {path}"])
        try:
            docs[job] = json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as e:
            raise ContentError([f"{name} isn't valid JSON: {e}"]) from e
    problems = validate_documents(docs["crew"], docs["hazards"], docs["events"])
    if problems:
        raise ContentError(problems)
    return Content(lines={l["id"]: l for l in docs["crew"]["lines"]},
                   hazards={h["id"]: h for h in docs["hazards"]["hazards"]},
                   events={e["id"]: e for e in docs["events"]["events"]}, docs=docs)


def validate_documents(crew_doc: dict, hazard_doc: dict, event_doc: dict) -> list[str]:
    problems = []
    for job, doc in (("crew", crew_doc), ("hazards", hazard_doc), ("events", event_doc)):
        schema = json.loads((SCHEMA_DIR / SCHEMAS[job]).read_text(encoding="utf-8"))
        errors = sorted(jsonschema.Draft202012Validator(schema).iter_errors(doc), key=lambda e: e.json_path)
        problems += [f"{FILES[job]} {e.json_path}: {e.message}" for e in errors[:20]]
    if problems:
        return problems
    return _check_crew(crew_doc) + _check_hazards(hazard_doc) + _check_events(event_doc)


def _check_text(where: str, text: str, limit: int, required=(), allowed=()) -> list[str]:
    problems = []
    found = PLACEHOLDER.findall(text)
    for p in found:
        if p not in allowed:
            problems.append(f"{where}: the game can't fill {p} here.")
    for p in required:
        if p not in found:
            problems.append(f"{where}: missing {p}.")
    length = len(PLACEHOLDER.sub("X" * LONGEST_NAME, text))
    if length > limit:
        problems.append(f"{where}: {length} characters with a name filled in; the limit is {limit}.")
    return problems


def _check_crew(doc: dict) -> list[str]:
    problems = []
    lines = {l["id"]: l for l in doc["lines"]}
    crew = {m["id"]: m for m in R.CREW}
    expected = []
    for m in R.CREW:
        expected += [f"{m['id']}.action.{a}" for a in R.TRAIT_ACTIONS[m["trait"]]]
        expected += [f"{m['id']}.memory.{t}" for t in R.TRAIT_MEMORIES[m["trait"]]]
        expected.append(f"{m['id']}.refusal")
    expected.append(f"{R.BACKSTORY['speakerId']}.backstory")
    problems += [f"crew-lines.json: no line {i}." for i in expected if i not in lines]
    for lid, line in lines.items():
        speaker = crew.get(line["speakerId"])
        if speaker is None:
            problems.append(f"crew-lines.json {lid}: unknown speaker {line['speakerId']}.")
            continue
        if line["kind"] == "action" and line["action"] not in R.TRAIT_ACTIONS[speaker["trait"]]:
            problems.append(f"crew-lines.json {lid}: a {speaker['trait']} crew member can't {line['action']} (A.5).")
        if line["kind"] == "memory" and line["memoryType"] not in R.TRAIT_MEMORIES[speaker["trait"]]:
            problems.append(f"crew-lines.json {lid}: a {speaker['trait']} crew member can never form "
                            f"{line['memoryType']}, so the game would never show it (A.2, A.7).")
        needs = ["{crewmate}"] if line["kind"] in ("memory", "refusal") else []
        problems += _check_text(f"crew-lines.json {lid}", line["text"], R.LIMITS["crew_quote"], needs, needs)
    return problems


def _check_hazards(doc: dict) -> list[str]:
    problems = []
    hazards = {h["id"]: h for h in doc["hazards"]}
    for rule in R.HAZARDS:
        h = hazards.get(rule["id"])
        if h is None:
            problems.append(f"hazard-text.json: no hazard {rule['id']}.")
            continue
        for key in ("name", "category", "counteredBy"):
            if h[key] != rule[key]:
                problems.append(f"hazard-text.json {rule['id']}: {key} is '{h[key]}', the rules say '{rule[key]}'.")
        for kind in ("setup", "passed", "failed", "aborted"):
            needs = ["{crewmate}"] if kind == "failed" else []
            problems += _check_text(f"hazard-text.json {rule['id']}.{kind}", h[kind]["text"],
                                    R.LIMITS["hazard_text"], needs, needs)
    problems += [f"hazard-text.json: unknown hazard {hid}." for hid in hazards if hid not in {r["id"] for r in R.HAZARDS}]
    return problems


def _check_events(doc: dict) -> list[str]:
    problems = []
    events = {e["id"]: e for e in doc["events"]}
    for rule in R.EVENTS:
        e = events.get(rule["id"])
        if e is None:
            problems.append(f"sector-events.json: no event {rule['id']}.")
            continue
        if e["title"] != rule["title"]:
            problems.append(f"sector-events.json {rule['id']}: title is '{e['title']}', the rules say '{rule['title']}'.")
        pair = ["{crewmateA}", "{crewmateB}"] if rule.get("pairEvent") else []
        problems += _check_text(f"sector-events.json {rule['id']}.intro", e["intro"]["text"],
                                R.LIMITS["event_intro"], pair, pair)
        choices = {c["key"]: c for c in e["choices"]}
        if set(choices) != {c["key"] for c in rule["choices"]}:
            problems.append(f"sector-events.json {rule['id']}: choices {sorted(choices)} don't match the rules.")
        for rc in rule["choices"]:
            c = choices.get(rc["key"])
            if c is None:
                continue
            where = f"sector-events.json {rule['id']}.{rc['key']}"
            if c["label"] != rc["label"] or c["effects"] != rc["effects"]:
                problems.append(f"{where}: label or effects differ from the rules (A.10).")
            if len(c["label"]) > R.LIMITS["choice_label"]:
                problems.append(f"{where}: label is over {R.LIMITS['choice_label']} characters.")
            needs = ["{crewmate}"] if rc["effects"].get("injureRandomCrewmate") else []
            problems += _check_text(f"{where}.result", c["result"]["text"], R.LIMITS["event_result"],
                                    needs, needs + pair)
    return problems
