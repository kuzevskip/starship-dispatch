"""Layer 1 of the Evaluator: deterministic checks. If code can verify a rule, code verifies it.

Every violation names the style-guide rule it breaks and quotes the words that break it, so the
Refiner gets the same kind of targeted reason as from the Evaluator agent. Code violations are
always major: a line with one can't pass, whatever the agent scores it.
"""
import re
from dataclasses import dataclass

from .guide import StyleGuide
from .items import PLACEHOLDER, Line

GENDERED = re.compile(r"\b(he|she|him|her|his|hers|himself|herself)\b", re.I)
FIRST_PERSON = re.compile(r"\b(I|me|my|mine|myself|I'm|I'd|I've|I'll|we|us|our|ours|we're|we'd)\b", re.I)
NUMBER_WORDS = re.compile(r"\b(two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|"
                          r"thirty|forty|fifty|hundreds?|dozens?)\b", re.I)
DIGITS = re.compile(r"\d+")
VOID_ALONE = re.compile(r"\bvoid\b(?!\s+storm)", re.I)
PROFANITY = ["fuck", "shit", "bitch", "asshole", "cunt", "bastard", "damn", "goddamn", "hell", "crap", "piss"]
WEAPONS = re.compile(r"\b(weapons?|guns?|rifles?|pistols?|blasters?|grenades?|ammo|ammunition|bullets?|firearms?|"
                     r"open(?:ed)? fire|shoot|shooting|shots? fired)\b", re.I)
# After "passed" another hazard may follow (A.8: the mission ends after an Abort, a failed check or the last
# hazard), so a passed line can't send the crew or the cargo back to the shuttle (2.9).
MISSION_ENDS = re.compile(r"\b(shuttle|aboard|walked back|went back|headed (?:home|back)|returned|turned back|"
                          r"back to the ship|home)\b", re.I)
STORM_ARRIVES = re.compile(r"\bstorm\s+(?:has\s+|had\s+|will\s+)?arriv(?:ed|es|e|ing)\b", re.I)
QUOTES = "\"“”«»"
WORD = re.compile(r"[a-z0-9{}']+")
SHARED_WORDS = 4      # assignment 4's distinctness check: no 4 words in a row shared with another speaker


def shared_phrase(a: str, b: str, n: int = SHARED_WORDS) -> str | None:
    """The first run of n words that line a shares with line b (ignoring case and punctuation), quoted from a."""
    wa = [(m.group(0), m.start(), m.end()) for m in WORD.finditer(a.lower())]
    wb = [m.group(0) for m in WORD.finditer(b.lower())]
    grams = {tuple(wb[i:i + n]) for i in range(len(wb) - n + 1)}
    for i in range(len(wa) - n + 1):
        if tuple(w for w, _, _ in wa[i:i + n]) in grams:
            return a[wa[i][1]:wa[i + n - 1][2]]
    return None


@dataclass
class Violation:
    rule: str          # a style-guide rule id, e.g. "2.14 G3"
    problem: str
    quote: str         # the exact words in the line, or "" when the problem is what's missing
    severity: str = "major"
    by: str = "code"

    def to_json(self) -> dict:
        return {"rule": self.rule, "problem": self.problem, "quote": self.quote,
                "severity": self.severity, "by": self.by}


# Words for the ship that aren't its name, for the ship-name guard (W6).
GENERIC_SHIP = re.compile(r"\bthe\s+(?:ship|vessel|Wayfarer)\b", re.I)
# The W8 ruling's own words, which every failed Opportunity line copied.
WENT_WRONG = re.compile(r"\bwent\s+wrong\b", re.I)

def _word(text: str, word: str) -> re.Match | None:
    return re.search(rf"(?<![\w-]){re.escape(word)}(?![\w-])", text, re.I)


def filled_length(text: str, guide: StyleGuide) -> int:
    """Length with the longest possible value in every placeholder (2.14 G3 counts what the player sees)."""
    longest_name = max(len(n) for n in [m.name for m in guide.facts.crew] + ["Tomas"])
    longest_hazard = max(len(h.name) for h in guide.facts.hazards)
    t = text.replace("{hazard}", "X" * longest_hazard)
    t = PLACEHOLDER.sub("X" * longest_name, t)
    return len(t)


def names_ship(text: str, ship: str) -> bool:
    """The ship is named as W6 allows: 'Wayfarer', not only 'the Wayfarer'."""
    return any(not re.search(r"\bthe\s+$", text[:m.start()], re.I)
               for m in re.finditer(rf"(?<![\w-]){re.escape(ship)}(?![\w-])", text))


def check(line: Line, text: str, guide: StyleGuide,
          others: list[tuple[str, str]] | None = None, original: str | None = None) -> list[Violation]:
    """`others`: (speaker, text) of the other lines in the same slot, for the distinctness check.
    `original`: the line before any refinement (as assignment 4 shipped it, or as drafted), for the ship-name
    guard; a rerun from later fixes still compares with the shipped text."""
    t = (text or "").strip()
    if not t:
        return [Violation("2.14 G1", "The line is empty.", "")]
    out: list[Violation] = []
    kind = guide.kinds[line.kind]
    without_ph = PLACEHOLDER.sub("", t)

    if "\n" in t:
        out.append(Violation("2.14 G1", "Write one line, with no line breaks.", "\n"))
    q = next((c for c in t if c in QUOTES), None)
    if q:
        out.append(Violation("2.14 G2", "No quotation marks: the game adds its own around dialogue.", q))

    # Placeholders (4.9 for memory lines; the audit files' own placeholder lists otherwise).
    template_rule = "4.9" if line.kind in ("memory_line", "crew_log_line") else "2.14 G1"
    found = PLACEHOLDER.findall(t)
    for p in sorted({p for p in found if p not in line.allowed}):
        out.append(Violation(template_rule, f"Placeholder not allowed here (allowed: {', '.join(line.allowed) or 'none'}).", p))
    for p in line.required:
        if t.count(p) != 1:
            out.append(Violation(template_rule, f"Must contain {p} exactly once: the game fills it in.",
                                 p if p in t else ""))
    if found and (m := GENDERED.search(without_ph)):
        out.append(Violation("2.14 C1", "No he/she/him/her in a line with a placeholder: the name could be "
                                        "anyone's, and names establish no pronouns.", m.group(0)))
    if line.kind == "crew_log_line" and (m := GENDERED.search(without_ph)):
        if not found:
            out.append(Violation("2.14 C1", "The Crew Log line can belong to any crew member: no he/she.", m.group(0)))

    # Names: in templates, people are placeholders.
    for name in [m.name for m in guide.facts.crew] + ["Tomas"]:
        if (m := _word(t, name)) and name not in line.names_allowed:
            rule = template_rule if line.kind in ("memory_line", "crew_log_line") else "2.14 W8"
            out.append(Violation(rule, f"Don't write the name {name}; this line is used for any crew member, "
                                       "so names come from placeholders.", m.group(0)))

    # Person (2.14 G2).
    if kind.person == "first" and line.kind == "memory_line" and not FIRST_PERSON.search(without_ph):
        out.append(Violation("2.14 G2", "Crew screen memory lines are first person (I, me, my).", ""))
    if kind.person == "third" and (m := FIRST_PERSON.search(without_ph)):
        out.append(Violation("2.14 G2", f"This is third-person text; '{m.group(0)}' makes it first person.", m.group(0)))
    if line.kind == "crew_log_line" and t[0].isupper() and not t.startswith("{"):
        out.append(Violation("2.13", "Crew Log lines follow '<Name>: ', so they start lowercase (as in 2.13).", t.split()[0]))

    # Length (2.14 G3).
    n = filled_length(t, guide)
    if n > kind.limit:
        out.append(Violation("2.14 G3", f"Too long: {n} characters with the longest name and hazard filled in; "
                                        f"the limit is {kind.limit}.", t[-20:]))

    # Vocabulary (2.14 G4, W6, W9, T2).
    for phrase in guide.facts.banned_phrases:
        if m := _word(t, phrase):
            rule = {"the Wayfarer": "2.14 W6", "to the void": "2.14 W9"}.get(phrase, "2.14 G4")
            out.append(Violation(rule, f"'{phrase}' is ruled out by World and Tone.", m.group(0)))
    if (m := VOID_ALONE.search(t)) and not any(v.rule == "2.14 W9" for v in out):
        out.append(Violation("2.14 W9", "Say 'void storm', never 'the void': nobody is lost to the void.", m.group(0)))
    for word in PROFANITY:
        if m := _word(t, word):
            out.append(Violation("2.14 T2", "No profanity.", m.group(0)))

    # Numbers (2.14 W8; G6 for event results).
    nums_rule = "2.14 G6" if line.kind == "event_result" else "2.14 W8"
    for d in DIGITS.findall(without_ph):
        if int(d) not in line.numbers_allowed:
            out.append(Violation(nums_rule, "No numbers: the line can't state amounts or counts the game "
                                            "doesn't supply (event results: the game shows the effects).", d))
            break
    for w in NUMBER_WORDS.findall(without_ph):
        if w.lower() not in line.words_allowed:
            out.append(Violation(nums_rule, "No counts such as 'two' or 'a dozen'; they invent facts.", w))
            break

    # Upgrades (2.14 W10).
    for name in guide.facts.upgrades:
        if m := _word(t, name):
            out.append(Violation("2.14 W10", f"Don't mention the {name}: upgrades exist only once bought.", m.group(0)))

    # Kind-specific rules.
    if line.kind == "hazard_text" and line.spec.get("outcome") == "passed" and (m := MISSION_ENDS.search(t)):
        out.append(Violation("2.9", "After 'passed', another hazard may follow (A.8), so the line can't send the "
                                    "crew or the cargo back to the shuttle.", m.group(0)))
    if line.kind == "hazard_text" and (m := WEAPONS.search(t)):
        out.append(Violation("2.14 G5", "No weapons in hazard text: it's shown whoever is aboard.", m.group(0)))
    if line.kind in ("event_intro", "event_result") and (m := STORM_ARRIVES.search(t)):
        out.append(Violation("2.14 G6", "The storm's arrival moves sooner or later; the storm never arrives.", m.group(0)))
    # Each crew member speaks in their own voice (1.4): a quote can't share 4 words in a row with another
    # crew member's quote for the same vote or memory. Added after run 2, when a fix copied Vasquez's line.
    if line.kind == "crew_quote":
        for speaker, other in others or []:
            if speaker != line.spec.get("speaker") and (phrase := shared_phrase(t, other)):
                out.append(Violation("1.4", f"Shares '{phrase}' with {speaker}'s line for the same slot "
                                            f"(“{other}”). Give {line.spec.get('speaker')} their own words.", phrase))
                break
    # Failed Opportunity hazards say it in their own words (2.14 W8). Added after the rerun of 2026-11-29, when all
    # three lines still copied "went wrong" and the Evaluator passed them.
    if (line.kind == "hazard_text" and line.spec.get("category") == "Opportunity"
            and line.spec.get("outcome") == "failed" and (m := WENT_WRONG.search(t))):
        out.append(Violation("2.14 W8", "A failed Opportunity line says in its own words that the attempt failed; "
                                        "it never uses 'went wrong'.", m.group(0)))
    # The ship keeps its name through a refine (W6 allows "Wayfarer"; only "the Wayfarer" is ruled out). Added after
    # run 2, when 8 event lines lost the name after the Evaluator misread W6. Only a line that still refers to the ship
    # ("the ship", "the vessel") fails; a refine may drop the ship altogether. The rerun of 2026-11-29 showed the
    # Refiner needs the words to replace: a message with no quote was read as "the ship isn't named, so W6 holds".
    ship = guide.facts.ship
    if (original and t != original.strip() and _word(original, ship) and not names_ship(t, ship)
            and (m := GENERIC_SHIP.search(t))):
        out.append(Violation("2.14 W6", f"This line said {ship} before it was refined: write '{ship}' in place of "
                                        f"'{m.group(0)}' (W6 allows '{ship}'; only 'the {ship}' is ruled out).",
                             m.group(0)))
    return out
