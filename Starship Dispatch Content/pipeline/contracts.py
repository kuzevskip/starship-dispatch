"""What each job must produce: one Item per line of game text, and the JSON schemas agents reply in.

Every item is built from GDD facts (gdd.py), so the list of lines follows the GDD:
- crew:    each crew member's line for every action their trait allows (A.5), for each strong
           memory their trait can form (A.2, A.7) and for refusing to fly with a distrusted crewmate (2.3)
- hazards: for each of the 12 hazards (2.7), a setup line and an outcome line for passed,
           failed and turned back (2.9, A.3)
- events:  for each of the 6 events (A.10), an introduction and a result line per choice (2.11)
"""
from dataclasses import dataclass, field

from .gdd import ACTION_LABELS, Facts

CREWMATE = "{crewmate}"
CREWMATE_A, CREWMATE_B = "{crewmateA}", "{crewmateB}"
PLACEHOLDERS = {
    CREWMATE: "The game fills in the name of the crewmate the line is about.",
    CREWMATE_A: "Sector events only: the first of the two crew members involved.",
    CREWMATE_B: "Sector events only: the second of the two crew members involved.",
}

# The Blind Reader's answer options. They paraphrase 3.2 and 2.3 in a player's words.
MEMORY_SITUATIONS = {
    "CREWMATE_DIED_AFTER_MY_DECISION": "Voting to turn back because a crewmate died after their own earlier decision",
    "MY_DISOBEDIENCE_HURT_CREWMATE": "Following the Captain's order because their earlier disobedience got a crewmate hurt",
}
REFUSAL_SITUATION = "Refusing to fly with a crewmate they distrust"
OUTCOME_OPTIONS = {
    "passed": "The crew got past it",
    "failed": "It went badly and someone was injured",
    "aborted": "The crew turned back",
}

HAZARD_KINDS = {
    "setup": ("present", "What the crew find as they reach this hazard, before anyone votes. "
                         "The same line is used on every planet (fuel or ore) at every danger rating."),
    "passed": ("past", "The crew got past this hazard and collected its share (2.9). "
                       "The line must fit both proceeding and pushing deeper."),
    "failed": ("past", "The hazard went badly: its share is lost, one crew member ({crewmate}) is injured, "
                       "and the shuttle comes home with what it already had (2.9, A.3). Don't say whether "
                       "{crewmate} survives: on 4–5★ planets the game may add a separate line saying they died (2.2)."),
    "aborted": ("past", "The crew turned back at this hazard: no risk, nothing more collected, "
                        "and the shuttle heads home (2.9)."),
}
OPPORTUNITY_NOTE = ("Opportunity hazard (2.7): proceeding passes without a safety check; pushing deeper "
                    "triggers a normal check and doubles the share if passed. So 'failed' only happens "
                    "after the crew pushed deeper.")
BEACON_NOTE = "Getting past the storm-tracking beacon also delays the storm (2.7)."

# The Critic's checks, in the order it applies them. The first one a line fails is reported.
CRITIC_CHECKS = {
    "contradicts_gdd": "It breaks a rule or fact in the retrieved sections: who acts and how, what an action "
                       "or event choice does, when crew are hurt or killed, which class counters which hazard.",
    "invented_fact": "It adds something the GDD doesn't establish: a place, name, group, history, cause, "
                     "outcome, technology or mechanic (2.14 W8).",
    "wrong_item": "It doesn't fit its own item: the wrong situation, action, hazard, outcome or choice.",
    "off_voice": "It breaks World and Tone (2.14 T1–T4, G1–G4): tone, person, tense or vocabulary. For a crew "
                 "line, it doesn't sound like the speaker's trait and voice sheet, or its tone label is wrong.",
    "not_distinct": "It could just as well belong to another item: another crew member, hazard or choice.",
}


@dataclass
class Item:
    id: str
    job: str
    kind: str
    limit: int
    spec: dict                                # what the writer and the Critic see
    blind: dict | None = None                 # {"question", "options", "answer"} for the Blind Reader
    required_placeholders: list[str] = field(default_factory=list)
    allowed_placeholders: list[str] = field(default_factory=list)
    required_names: list[str] = field(default_factory=list)
    allowed_names: list[str] = field(default_factory=list)
    allowed_numbers: set[int] = field(default_factory=set)
    allowed_words: list[str] = field(default_factory=list)   # e.g. "fuel" in "Fuel vent eruption"
    effects: dict = field(default_factory=dict)               # an event choice's effects (A.10)


def crew_items(facts: Facts) -> list[Item]:
    items = []
    limit = facts.limits["crew_quote"]
    for m in facts.crew:
        who = {"speakerId": m.id, "speaker": m.name, "class": m.cls, "trait": m.trait, "rank": m.rank,
               "pronouns": m.pronouns, "traitTendsTo": facts.traits[m.trait]["tends_to"]}
        for action in facts.traits[m.trait]["allowed_actions"]:
            label = ACTION_LABELS[action]
            items.append(Item(
                id=f"{m.id}.action.{action}", job="crew", kind="action", limit=limit,
                spec={**who, "kind": "action", "action": action,
                      "situation": f"At a hazard on a planet, {m.name} votes to {label.lower()}. "
                                   f"{label}: {facts.actions[action]}",
                      "requiresCrewmatePlaceholder": False, "maxChars": limit},
                blind={"question": "Which action is this crew member voting for?",
                       "options": [ACTION_LABELS[a] for a in ACTION_LABELS], "answer": label}))
        for mtype in facts.traits[m.trait]["memories"]:
            mem = facts.strong_memories[mtype]
            items.append(Item(
                id=f"{m.id}.memory.{mtype}", job="crew", kind="memory", limit=limit,
                spec={**who, "kind": "memory", "memoryType": mtype,
                      "situation": f"Strong memory {mtype}. Recorded for: {mem['recorded_for']}. "
                                   f"Applies when: {mem['applies_when']}. It adds the action: {mem['adds']}. "
                                   f"This is what {m.name} says when the memory changes their vote "
                                   "(a memory quote); {crewmate} is the crewmate the memory is about.",
                      "requiresCrewmatePlaceholder": True, "maxChars": limit},
                blind={"question": "What is happening when this crew member says this?",
                       "options": [*MEMORY_SITUATIONS.values(), REFUSAL_SITUATION],
                       "answer": MEMORY_SITUATIONS[mtype]},
                required_placeholders=[CREWMATE], allowed_placeholders=[CREWMATE]))
        items.append(Item(
            id=f"{m.id}.refusal", job="crew", kind="refusal", limit=limit,
            spec={**who, "kind": "refusal", "situation": facts.refusal_situation,
                  "requiresCrewmatePlaceholder": True, "maxChars": limit},
            blind={"question": "What is happening when this crew member says this?",
                   "options": [*MEMORY_SITUATIONS.values(), REFUSAL_SITUATION], "answer": REFUSAL_SITUATION},
            required_placeholders=[CREWMATE], allowed_placeholders=[CREWMATE]))
    return items


def hazard_items(facts: Facts) -> list[Item]:
    items = []
    limit = facts.limits["hazard_text"]
    names = [h.name for h in facts.hazards]
    for h in facts.hazards:
        notes = []
        if h.category == "Opportunity":
            notes.append(OPPORTUNITY_NOTE)
        if h.id == "storm_tracking_beacon":
            notes.append(BEACON_NOTE)
        for kind, (tense, meaning) in HAZARD_KINDS.items():
            needs = kind == "failed"
            blind = ({"question": "Which hazard is this?", "options": names, "answer": h.name} if kind == "setup"
                     else {"question": "What happened at the hazard?", "options": list(OUTCOME_OPTIONS.values()),
                           "answer": OUTCOME_OPTIONS[kind]})
            items.append(Item(
                id=f"{h.id}.{kind}", job="hazards", kind=kind, limit=limit,
                spec={"hazardId": h.id, "hazard": h.name, "category": h.category, "counteredBy": h.countered_by,
                      "kind": kind, "meaning": meaning, "tense": tense, "notes": notes,
                      "requiresCrewmatePlaceholder": needs, "maxChars": limit},
                blind=blind,
                required_placeholders=[CREWMATE] if needs else [],
                allowed_placeholders=[CREWMATE] if needs else [],
                allowed_words=h.name.lower().replace("-", " ").split()))
    return items


def event_items(facts: Facts) -> list[Item]:
    items = []
    crew = facts.crew_by_id()
    titles = [e.title for e in facts.events]
    for e in facts.events:
        names = [crew[e.recruit].name] if e.recruit else []
        pair = [CREWMATE_A, CREWMATE_B] if e.pair_event else []
        base = {"eventId": e.id, "title": e.title, "drawnWhen": e.drawn_when,
                "choices": [{"key": c.key, "label": c.label, "effects": c.effect_text} for c in e.choices]}
        items.append(Item(
            id=f"{e.id}.intro", job="events", kind="intro", limit=facts.limits["event_intro"],
            spec={**base, "kind": "intro", "tense": "present",
                  "meaning": "Shown on arrival in a new sector, above the choices, before the player picks one.",
                  "requiredPlaceholders": pair, "maxChars": facts.limits["event_intro"]},
            blind={"question": "Which event is this?", "options": titles, "answer": e.title},
            required_placeholders=pair, allowed_placeholders=pair, allowed_names=names,
            allowed_words=["two"] if e.pair_event else []))
        for c in e.choices:
            required = [CREWMATE] if c.effects.get("injureRandomCrewmate") else []
            numbers = {abs(v) for k, v in c.effects.items() if isinstance(v, int) and not isinstance(v, bool)}
            if "event_results_without_numbers" in facts.rules:
                numbers = set()  # 2.14 G6: the game shows the effects beside the result
            items.append(Item(
                id=f"{e.id}.{c.key}.result", job="events", kind="result", limit=facts.limits["event_result"],
                spec={**base, "kind": "result", "choice": c.key, "label": c.label, "effects": c.effect_text,
                      "tense": "past",
                      "meaning": f"The one result line shown after the player chose '{c.label}' (2.11). "
                                 + ("Say what happened in words, without numbers: the game shows the effects "
                                    "beside it (2.14 G6)." if "event_results_without_numbers" in facts.rules else ""),
                      "requiredPlaceholders": required,
                      "mustName": [crew[c.effects["recruit"]].name] if "recruit" in c.effects else [],
                      "maxChars": facts.limits["event_result"]},
                blind={"question": "Which choice led to this result?",
                       "options": [x.label for x in e.choices], "answer": c.label},
                required_placeholders=required, allowed_placeholders=sorted(set(required + pair)),
                required_names=[crew[c.effects["recruit"]].name] if "recruit" in c.effects else [],
                allowed_names=names, allowed_numbers=numbers, effects=c.effects,
                allowed_words=["two"] if e.pair_event else []))
    return items


def build_items(facts: Facts) -> dict[str, list[Item]]:
    return {"crew": crew_items(facts), "hazards": hazard_items(facts), "events": event_items(facts)}


# --- Agent reply schemas (structured output) -------------------------------------------------

def _obj(properties: dict) -> dict:
    return {"type": "object", "properties": properties, "required": list(properties), "additionalProperties": False}


_STR = {"type": "string"}
OPEN_QUESTIONS = {"type": "array", "items": _obj({"question": _STR, "whyItMatters": _STR})}


def voice_schema(facts: Facts) -> dict:
    sheet = _obj({"speakerId": {"type": "string", "enum": [m.id for m in facts.crew]},
                  "defaultTone": {"type": "string", "enum": facts.tones},
                  "speechStyle": _STR,
                  "neverSays": {"type": "array", "items": _STR}})
    return _obj({"voiceSheets": {"type": "array", "items": sheet}, "openQuestions": OPEN_QUESTIONS})


def writer_schema(job: str, facts: Facts) -> dict:
    candidate = (_obj({"tone": {"type": "string", "enum": facts.tones}, "text": _STR}) if job == "crew"
                 else _obj({"text": _STR}))
    item = _obj({"itemId": _STR, "candidates": {"type": "array", "items": candidate}})
    return _obj({"items": {"type": "array", "items": item}, "openQuestions": OPEN_QUESTIONS})


def critic_schema() -> dict:
    review = _obj({"candidateId": _STR,
                   "verdict": {"type": "string", "enum": ["pass", "fail"]},
                   "failedCheck": {"type": "string", "enum": [*CRITIC_CHECKS, "none"]},
                   "gddRefs": {"type": "array", "items": _STR},
                   "quality": {"type": "integer"},
                   "reason": _STR})
    return _obj({"reviews": {"type": "array", "items": review}, "openQuestions": OPEN_QUESTIONS})


def blind_schema() -> dict:
    return _obj({"answers": {"type": "array", "items": _obj({"questionId": _STR, "answer": _STR})}})
