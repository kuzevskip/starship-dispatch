"""The lines the loop works on.

Two sources:
- **New lines:** `memory-lines.json`, planned in GDD 4.9 and not written yet. Each of the 7 memory types
  in A.7 gets a first-person Crew screen line and a third-person Crew Log line (2.13), so 14 lines.
- **Audit:** the 99 lines the assignment 4 pipeline shipped (crew quotes, hazard text, sector events),
  read from `audit-input/`. They were written against GDD v1.2 and are re-scored against this guide.
"""
import json
import re
from dataclasses import dataclass, field
from pathlib import Path

from .gdd import GDD, Facts

PLACEHOLDER = re.compile(r"\{[^{}]*\}")

# Which placeholders each memory type's line uses, and where that comes from. 3.3 names the lines
# "Overruled by [leader]", "Hurt by [leader]'s push" and "Protected by [name]"; A.7 says what each memory
# is recorded for. In the game, every name comes from the memory's `crewmate` field (F08, CrewMemory.kt).
MEMORY_PLACEHOLDERS: dict[str, dict] = {
    "CREWMATE_DIED_AFTER_MY_DECISION": {
        "placeholders": ["{crewmate}", "{hazard}"],
        "why": "A.7: a crewmate died after a push this crew member led or voted for. {crewmate} is the crewmate "
               "who died; {hazard} is where. Okafor's backstory is this type (Tomas, the cave-in).",
    },
    "MY_DISOBEDIENCE_HURT_CREWMATE": {
        "placeholders": ["{crewmate}", "{hazard}"],
        "why": "A.7: this crew member led the shuttle, was marked Disobeyed (they went against the Captain's "
               "order), and a crewmate was injured. {crewmate} is the injured crewmate; {hazard} is where.",
    },
    "HURT_BY_CREWMATE_PUSH": {
        "placeholders": ["{leader}", "{hazard}"],
        "why": "A.7, 3.3 \"Hurt by [leader]'s push\": this crew member voted against pushing deeper, was "
               "overruled, and was injured. {leader} is the leader who made the call; {hazard} is where.",
    },
    "OVERRULED_BY": {
        "placeholders": ["{leader}", "{hazard}"],
        "why": "A.7, 3.3 \"Overruled by [leader]\": this crew member's vote differed from the decision the "
               "leader made. {leader} is that leader; {hazard} is where.",
    },
    "INJURED_AT_HAZARD": {
        "placeholders": ["{hazard}"],
        "why": "A.7: this crew member was injured at a hazard, in any case other than another crew member's push.",
    },
    "PROTECTED_BY": {
        "placeholders": ["{crewmate}", "{hazard}"],
        "why": "A.7, 3.3 \"Protected by [name]\": a crewmate protected or shielded this crew member. "
               "{crewmate} is the protector; {hazard} is where.",
    },
    "BIG_HAUL": {
        "placeholders": [],
        "why": "A.7: everyone aboard, when the mission brought back at least 1.5× a 4–5★ planet's listed share. "
               "No placeholder: the line is the same whatever the resource (fuel or ore) and planet.",
    },
}

PLACEHOLDER_MEANINGS = {
    "{crewmate}": "The name of the other crew member the memory or line is about.",
    "{leader}": "The name of the shuttle's leader who made the call.",
    "{hazard}": "The hazard's name in lowercase, e.g. 'cave-in' (the game lowercases it, as in 2.13's example).",
    "{crewmateA}": "Sector events only: the first of the two crew members involved.",
    "{crewmateB}": "Sector events only: the second of the two crew members involved.",
}


@dataclass
class Line:
    id: str
    kind: str                        # a content kind in the style guide
    spec: dict                       # what the line is for, as the agents see it
    text: str | None = None          # None until the Generator writes it
    origin: str = "new"              # "new", or the audit file it came from
    required: list[str] = field(default_factory=list)   # placeholders that must appear exactly once
    allowed: list[str] = field(default_factory=list)    # placeholders allowed at all
    names_allowed: list[str] = field(default_factory=list)
    numbers_allowed: set[int] = field(default_factory=set)
    words_allowed: list[str] = field(default_factory=list)   # e.g. "two" in a two-crew event
    location: tuple = ()             # where the line sits in its audit file
    group: str = ""                  # lines that fill the same slot and must stay distinct from each other
    shipped: str | None = None       # the audit line as assignment 4 shipped it, when a run starts from later fixes


def memory_types(gdd: GDD) -> list[str]:
    rows = GDD.table_after(gdd.section("A.7").text)
    types = [r[0].strip("` ") for r in rows]
    if set(types) != set(MEMORY_PLACEHOLDERS):
        raise ValueError(f"A.7's memory types changed: {types}. Update MEMORY_PLACEHOLDERS in items.py.")
    return types


def memory_items(gdd: GDD) -> list[Line]:
    rows = {r[0].strip("` "): r for r in GDD.table_after(gdd.section("A.7").text)}
    items = []
    for mtype in memory_types(gdd):
        row = rows[mtype]
        ph = MEMORY_PLACEHOLDERS[mtype]["placeholders"]
        base = {"memoryType": mtype, "strength": row[1], "recordedFor": row[2],
                "appliesWhen": row[3], "placeholders": {p: PLACEHOLDER_MEANINGS[p] for p in ph},
                "placeholderSource": MEMORY_PLACEHOLDERS[mtype]["why"]}
        items.append(Line(
            id=f"{mtype}.crewScreen", kind="memory_line", required=ph, allowed=ph, group="memory:crewScreen",
            spec={**base, "view": "Crew screen", "person": "first",
                  "job": "The first-person line the Crew screen shows for this memory, for whichever crew member "
                         "holds it. GDD 3.3's example of this view: “Reyes died at the swarm nest. I pushed us deeper.”"}))
        items.append(Line(
            id=f"{mtype}.crewLog", kind="crew_log_line", required=ph, allowed=ph, group="memory:crewLog",
            spec={**base, "view": "Crew Log", "person": "third",
                  "job": "The end-of-run Crew Log line for this memory. The game shows it as '<Name>: <line>' "
                         "(2.13), so the line itself starts lowercase, after the colon. GDD 2.13's example: "
                         "“Lin: hurt at the acid storm because Okafor pushed deeper.”"}))
    return items


# --- Audit: the assignment 4 files ----------------------------------------------------------------

def _required_from(text: str, allowed: list[str]) -> list[str]:
    """The placeholders an existing line uses: a fix must keep them (the game fills them in)."""
    return [p for p in allowed if p in text]


def audit_items(folder: Path, facts: Facts) -> list[Line]:
    crew = {m.id: m for m in facts.crew}
    items: list[Line] = []

    data = json.loads((folder / "crew-lines.json").read_text(encoding="utf-8"))
    allowed = list(data["placeholders"])
    for n, line in enumerate(data["lines"]):
        m = crew[line["speakerId"]]
        what = {"action": f"votes to {(line['action'] or '').replace('_', ' ')}",
                "memory": f"recalls a strong memory ({line['memoryType']}) that changes their vote",
                "refusal": "refuses to fly with a crewmate they distrust ({crewmate})",
                "backstory": "recalls the backstory memory: Tomas died at a cave-in after Okafor pushed deeper"}[line["kind"]]
        items.append(Line(
            id=f"crew:{line['id']}", kind="crew_quote", text=line["text"], origin="crew-lines.json",
            spec={"speaker": m.name, "class": m.cls, "trait": m.trait, "pronouns": m.pronouns,
                  "lineKind": line["kind"], "action": line["action"], "memoryType": line["memoryType"],
                  "toneLabel": line["tone"], "job": f"{m.name} {what}. The tone label is the one the line ships with."},
            required=_required_from(line["text"], allowed), allowed=allowed,
            names_allowed=[m.name] + (["Tomas"] if line["kind"] == "backstory" else []),
            location=("lines", n, "text"),
            group=f"crew:{line['kind']}:{line['action'] or line['memoryType'] or ''}"))

    data = json.loads((folder / "hazard-text.json").read_text(encoding="utf-8"))
    allowed = list(data["placeholders"])
    outcomes = {"setup": "what the crew find (present tense)",
                "passed": "they got past it (past tense). Another hazard may follow on the same planet.",
                "failed": "they failed it and one crew member ({crewmate}) was hurt (past tense). Only this "
                          "hazard's share of the cargo is lost.",
                "aborted": "they turned back (past tense) and keep what they already collected."}
    for n, h in enumerate(data["hazards"]):
        for part, meaning in outcomes.items():
            text = h[part]["text"]
            items.append(Line(
                id=f"hazard:{h['id']}.{part}", kind="hazard_text", text=text, origin="hazard-text.json",
                spec={"hazard": h["name"], "category": h["category"], "counteredBy": h["counteredBy"],
                      "outcome": part, "job": f"Mission report line for the {h['name']}: {meaning}"},
                required=_required_from(text, allowed), allowed=allowed,
                location=("hazards", n, part, "text"), group=f"hazard:{part}"))

    data = json.loads((folder / "sector-events.json").read_text(encoding="utf-8"))
    allowed = list(data["placeholders"])
    for n, e in enumerate(data["events"]):
        recruit_names = [crew[c["effects"]["recruit"]].name for c in e["choices"] if c["effects"].get("recruit")]
        pair = "{crewmateA}" in e["intro"]["text"]
        base = {"eventId": e["id"], "title": e["title"], "drawnWhen": e["drawnWhen"],
                "choices": [{"key": c["key"], "label": c["label"], "effects": c["effectText"]} for c in e["choices"]]}
        items.append(Line(
            id=f"event:{e['id']}.intro", kind="event_intro", text=e["intro"]["text"], origin="sector-events.json",
            spec={**base, "job": "The event introduction, shown above the choices (present tense)."},
            required=_required_from(e["intro"]["text"], allowed), allowed=allowed, names_allowed=recruit_names,
            words_allowed=["two"] if pair else [], location=("events", n, "intro", "text")))
        for k, c in enumerate(e["choices"]):
            text = c["result"]["text"]
            items.append(Line(
                id=f"event:{e['id']}.{c['key']}.result", kind="event_result", text=text, origin="sector-events.json",
                spec={**base, "choice": c["key"], "label": c["label"], "effects": c["effectText"],
                      "job": f"The result line after the player chose '{c['label']}' (past tense, no numbers)."},
                required=_required_from(text, allowed), allowed=allowed, names_allowed=recruit_names,
                words_allowed=["two"] if pair else [], location=("events", n, "choices", k, "result", "text")))
    return items
