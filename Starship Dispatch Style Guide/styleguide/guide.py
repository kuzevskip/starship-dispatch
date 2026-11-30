"""The style guide: GDD 2.14 World and Tone turned into rules the loop can enforce.

Every rule's text is copied from the GDD by code, never written by hand or by an agent, so the guide
can't drift from the design document. What this file adds is the enforcement plan:
- which rubric dimension each rule is scored under (world, voice, form, fit);
- which rules code checks deterministically (checks.py), and which only the Evaluator can judge;
- the content kinds the loop writes or audits, each with its limit, person and placeholders.
"""
import re
from dataclasses import dataclass, field

from .gdd import GDD, Facts, plain, read_facts

# Developer rulings on 2.14 (W8 sensory detail, Opportunity failures, the Crew Log limit) are in the GDD since
# v1.4, so the rules above come straight from its text.
# Questions the developer hasn't decided. The Evaluator is told not to score them either way.
UNDECIDED = [
    {"question": "May a crew quote name the Captain's order in force (\"You said bring it home\")? The order varies "
                 "per mission, so a quote that names one only fits some missions.",
     "status": "Open since assignment 4. Not scored either way until the developer decides."},
]

PASS_SCORE = 85                 # a line passes at 85/100 or more, with no major violation
CODE_VIOLATION_PENALTY = 20     # each code-check violation takes 20 points off the Evaluator's score
DIMENSION_MAX = 25

# The four rubric dimensions. Each 2.14 item belongs to exactly one.
DIMENSIONS = {
    "world": "World and lore: only GDD facts; no invented people, causes, places, aliens or tech (2.14 W1–W10, C3–C5).",
    "voice": "Voice and tone: tense not frantic, humane not sentimental, bleak not hopeless; plain injuries; "
             "dry humor about gear only; crew pronouns and the Captain (2.14 T1–T4, C1–C2).",
    "form": "Game-text form: narration point of view and tense, limits, GDD labels and vocabulary, no weapons "
            "in hazard text, no numbers in event results (2.14 G1–G6).",
    "fit": "Fit to its slot: the line does the job of its slot (memory type, hazard outcome, event choice), "
           "so a player reading it knows what happened (A.7, 2.13, 4.9, 2.7, 2.11).",
}


def dimension_of(rule_id: str) -> str:
    """'2.14 W8' -> 'world'. Kind rules ('4.9', '2.13', ...) are scored under fit."""
    m = re.fullmatch(r"2\.14 ([WCTG])(\d+)", rule_id)
    if not m:
        return "fit"
    letter, n = m.group(1), int(m.group(2))
    if letter == "W" or (letter == "C" and n >= 3):
        return "world"
    if letter in "TC":
        return "voice"
    return "form"


# Which rules code also checks, and how (the check names are in checks.py). The rest are judged
# only by the Evaluator. Code is the first layer: if code can verify it, code verifies it.
CODE_CHECKED = {
    "2.14 C1": "No he/she/him/her next to a placeholder: the name could be anyone's.",
    "2.14 G1": "One line, no line breaks.",
    "2.14 G2": "Memory lines in first person, Crew Log lines in third person; no quotation marks (the game adds its own).",
    "2.14 G3": "Character limit, counted with the longest name and hazard filled in.",
    "2.14 G4": "None of the words the GDD rules out (dropship, credits, mana, loot).",
    "2.14 G5": "No weapons in hazard text.",
    "2.14 G6": "Event results: no numbers; the storm's arrival moves sooner or later, the storm never arrives.",
    "2.14 T2": "No profanity.",
    "2.14 W6": "Never 'the Wayfarer'.",
    "2.14 W8": "No counts or numbers the GDD doesn't give for the line.",
    "2.14 W9": "Never 'the void' on its own: crew aren't lost to the void.",
    "2.14 W10": "No upgrade named as if it's aboard (Shuttle Bay, Fuel Refinery, Medbay).",
    "2.9": "Hazard 'passed' lines don't send the crew or cargo back to the shuttle (another hazard may follow, A.8).",
    "4.9": "Template placeholders: only the allowed ones, each required one exactly once; no literal crew names.",
    "1.4": "Crew quotes: no 4 words in a row shared with another crew member's quote for the same vote or memory.",
}


@dataclass
class Rule:
    id: str            # "2.14 W8", or a section such as "4.9" for a content kind's own rule
    dimension: str
    text: str          # copied from the GDD
    code_check: str | None = None

    def to_json(self) -> dict:
        return {"id": self.id, "dimension": self.dimension, "text": self.text,
                "checkedBy": ["code", "evaluator"] if self.code_check else ["evaluator"],
                **({"codeCheck": self.code_check} if self.code_check else {})}


@dataclass
class Kind:
    """A kind of fixed text: how long it may be, who speaks, which placeholders it may use."""
    id: str
    label: str
    limit: int
    limit_source: str
    person: str                  # "first", "third" or "any"
    sources: list[str]
    meaning: str
    note: str = ""

    def to_json(self) -> dict:
        d = {"id": self.id, "label": self.label, "maxChars": self.limit, "limitSource": self.limit_source,
             "person": self.person, "sources": self.sources, "meaning": self.meaning}
        if self.note:
            d["note"] = self.note
        return d


@dataclass
class StyleGuide:
    gdd: GDD
    facts: Facts
    rules: dict[str, Rule]
    kinds: dict[str, Kind]
    voice_references: list[dict]
    questions: list[dict] = field(default_factory=list)

    def rule_ids(self) -> set[str]:
        return set(self.rules)

    def to_json(self) -> dict:
        return {
            "game": "Starship Dispatch",
            "what": "The style guide the Evaluator scores every line against. Rule text is copied from the GDD by code.",
            "gddVersion": self.gdd.version,
            "source": "GDD Section 2.14 World and Tone, plus the sections that define each content kind",
            "passMark": {"score": PASS_SCORE, "outOf": 100, "noMajorViolations": True,
                         "codeViolationPenalty": CODE_VIOLATION_PENALTY},
            "dimensions": {k: {"max": DIMENSION_MAX, "covers": v} for k, v in DIMENSIONS.items()},
            "rules": [r.to_json() for r in self.rules.values()],
            "voiceReferences": self.voice_references,
            "contentKinds": {k.id: k.to_json() for k in self.kinds.values()},
            "gameFacts": {
                "crew": [{"name": m.name, "class": m.cls, "trait": m.trait, "pronouns": m.pronouns,
                          "joins": m.joins} for m in self.facts.crew],
                "hazards": [{"name": h.name, "category": h.category} for h in self.facts.hazards],
                "upgrades": self.facts.upgrades,
                "bannedPhrases": self.facts.banned_phrases,
            },
            "openQuestions": self.questions,
        }

    def prompt_text(self) -> str:
        """The guide as the agents read it: every rule with its id and dimension."""
        lines = [f"# Starship Dispatch style guide (from GDD v{self.gdd.version})", "",
                 f"A line passes at {PASS_SCORE}/100 or more with no major violation. "
                 f"Each dimension is scored 0–{DIMENSION_MAX}.", ""]
        for dim, covers in DIMENSIONS.items():
            lines += [f"## {dim}", covers, ""]
            for r in self.rules.values():
                if r.dimension == dim:
                    lines.append(f"- **{r.id}** {r.text}")
            lines.append("")
        lines += ["## Voice references (2.14 T4)", ""]
        for v in self.voice_references:
            lines.append(f"- {v['verdict']}: “{v['line']}” ({v['reason']})")
        lines += ["", "## Undecided (don't score these either way)", ""]
        lines += [f"- {q['question']}" for q in self.questions]
        lines += ["", "## Content kinds", ""]
        for k in self.kinds.values():
            lines.append(f"- **{k.id}** ({k.label}): up to {k.limit} characters ({k.limit_source}); person: {k.person}. "
                         f"{k.meaning} {k.note}".strip())
        return "\n".join(lines)


def _item_text(gdd: GDD, iid: str) -> str:
    """The 2.14 item as plain text, without its bold label."""
    text = re.sub(r"^\*\*[WCTG]\d+\.\*\*\s*", "", gdd.item(iid))
    text = text.split("\n|")[0]      # T4's table is kept separately as voice references
    return plain(re.sub(r"\s+", " ", text))


def _voice_references(gdd: GDD) -> list[dict]:
    rows = GDD.table_after(gdd.item("2.14 T4"))
    return [{"verdict": plain(r[0]), "line": plain(r[1]).strip("“”\""), "reason": plain(r[2])} for r in rows]


def _memory_lines_paragraph(gdd: GDD) -> str:
    text = gdd.section("4.9").text
    m = re.search(r"\*\*Memory lines\*\*.*?(?=\n\*\*How )", text, re.S)
    if not m:
        raise ValueError("GDD 4.9 has no 'Memory lines' paragraph.")
    return re.sub(r"\s+", " ", plain(m.group(0))).strip()


def _crew_log_example(gdd: GDD) -> str:
    m = re.search(r"\*\*Crew Log\*\*[^*]*\*\"?([^*\"]+)\"?\*", gdd.section("2.13").text)
    if not m:
        raise ValueError("GDD 2.13 has no Crew Log example.")
    return m.group(1).strip()


def build(gdd: GDD) -> StyleGuide:
    facts = read_facts(gdd)
    rules: dict[str, Rule] = {}
    for iid in sorted(gdd.items, key=lambda i: ("WCTG".index(i.split()[1][0]), int(i.split()[1][1:]))):
        text = _item_text(gdd, iid)
        rules[iid] = Rule(iid, dimension_of(iid), text, CODE_CHECKED.get(iid))

    crew_log_example = _crew_log_example(gdd)
    memory_para = _memory_lines_paragraph(gdd)
    rules["4.9"] = Rule("4.9", "fit", memory_para, CODE_CHECKED["4.9"])
    rules["2.13"] = Rule("2.13", "fit", plain(gdd.section("2.13").text.split("\n", 1)[1]).strip())
    bad = next(l for l in gdd.section("2.9").text.splitlines() if l.startswith("- If a hazard goes badly"))
    ends = next(l for l in gdd.section("A.8").text.splitlines() if l.startswith("The mission ends after"))
    rules["2.9"] = Rule("2.9", "fit", plain(bad.lstrip("- ")) + " " + plain(ends) + " (A.8)", CODE_CHECKED["2.9"])
    rules["A.7"] = Rule("A.7", "fit", "Each memory type is recorded for the situation in its row of the A.7 table "
                                      "(the table is in the Evaluator's context). A line must describe that situation.")
    own_voice = next(l for l in gdd.section("1.4").text.splitlines() if l.startswith("The rules set the limits"))
    rules["1.4"] = Rule("1.4", "fit", plain(own_voice).strip(), CODE_CHECKED["1.4"])

    limits = facts.limits
    kinds = {
        "memory_line": Kind("memory_line", "Crew screen memory line", limits["memory_line"], "2.14 G3", "first",
                            ["4.9", "A.7", "2.14 G2"],
                            "Shown on the Crew screen for one memory. One first-person template per memory type, "
                            "used for every crew member who holds that memory."),
        "crew_log_line": Kind("crew_log_line", "End-of-run Crew Log line", limits["crew_log_line"],
                              "2.14 G3 (not counting the name and colon the game adds)",
                              "third", ["2.13", "4.9", "A.7"],
                              f"Shown on the end-of-run screen for each crew member's strongest memory, as "
                              f"'<Name>: <line>'. The game adds the name and colon. GDD example: “{crew_log_example}”",
                              "The line starts lowercase, as in the example. The owner can be any crew member, "
                              "so the line uses no pronoun for them (2.14 C1)."),
        "crew_quote": Kind("crew_quote", "Crew quote", limits["crew_quote"], "2.14 G3", "first", ["2.6", "3.2", "A.5"],
                           "What one crew member says when they vote, when a strong memory changes their vote, "
                           "or when they refuse to fly with someone."),
        "hazard_text": Kind("hazard_text", "Hazard setup or outcome", limits["hazard_text"], "2.14 G3", "third",
                            ["2.7", "2.9", "2.14 G1", "2.14 G5"],
                            "Neutral operational report: present tense for the setup, past tense for an outcome."),
        "event_intro": Kind("event_intro", "Sector event introduction", limits["event_intro"], "2.14 G3", "third",
                            ["2.11", "A.10"], "Shown on arrival in a sector, above the choices."),
        "event_result": Kind("event_result", "Sector event result", limits["event_result"], "2.14 G3", "third",
                             ["2.11", "A.10", "2.14 G6"],
                             "Shown after the player's choice; the game shows the effects beside it."),
    }
    questions: list[dict] = list(UNDECIDED)
    return StyleGuide(gdd, facts, rules, kinds, _voice_references(gdd), questions)
