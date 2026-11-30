"""Code checks ("the bridge"): every rule a program can decide is checked before any agent judges a line.

Agents only see lines that pass these checks, and every error message says what to fix, so it
can go straight back to the writer. Each message names the GDD rule it comes from.
"""
import json
import os
import re
import tempfile
from pathlib import Path

from .contracts import Item
from .gdd import GDD, Facts

PLACEHOLDER = re.compile(r"\{[^{}]*\}")
GENDERED = re.compile(r"\b(he|she|him|her|his|hers|himself|herself)\b", re.I)
NUMBER_WORDS = re.compile(r"\b(two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|"
                          r"thirty|forty|fifty|hundreds?|dozens?)\b", re.I)
DIGITS = re.compile(r"\d+")
LOST_TO_VOID = re.compile(r"\bvoid\b(?!\s+storm)", re.I)
# "dead" and "bodies" are left to the Critic: "the drill was dead" and "winged bodies" are fine.
DEATH_WORDS = re.compile(r"\b(kill|killed|kills|died|dies|death|corpse)\b", re.I)
STORM_LATER = re.compile(r"\b(later|delay|delayed|delays|buys? time|bought time|slow(?:s|ed)?|behind us)\b", re.I)
STORM_SOONER = re.compile(r"\b(sooner|earlier|faster|closer)\b", re.I)   # not "gained": "gained 2 hours" means later
PROFANITY = ["fuck", "shit", "bitch", "asshole", "cunt", "bastard", "damn", "goddamn", "hell", "crap", "piss"]
WEAPONS = re.compile(r"\b(weapons?|guns?|rifles?|pistols?|blasters?|grenades?|ammo|ammunition|bullets?|firearms?|"
                     r"open(?:ed)? fire|shoot|shooting|shots? fired|warning shots?|fired (?:at|on|upon))\b", re.I)
STORM_ARRIVES = re.compile(r"\bstorm\s+(?:has\s+|had\s+|will\s+)?arriv(?:ed|es|e|ing)\b", re.I)
PRONOUN_SETS = {"he/him": {"he", "him", "his", "himself"}, "she/her": {"she", "her", "hers", "herself"}}


def _has_word(text: str, word: str) -> bool:
    return re.search(rf"(?<![\w-]){re.escape(word)}(?![\w-])", text, re.I) is not None


def check_text(text: str, item: Item, facts: Facts, tone: str | None = None) -> list[str]:
    """Problems with one candidate line. An empty list means it passed."""
    t = (text or "").strip()
    if not t:
        return ["The line is empty."]
    errors = []
    if "\n" in t:
        errors.append("Write one line, with no line breaks.")
    if any(c in t for c in "\"“”«»"):
        errors.append("No quotation marks: the game adds its own around dialogue, and narration has none.")

    # Placeholders the game fills in.
    found = PLACEHOLDER.findall(t)
    unknown = sorted({p for p in found if p not in item.allowed_placeholders})
    if unknown:
        allowed = ", ".join(item.allowed_placeholders) or "none"
        errors.append(f"Placeholder not allowed in this line: {', '.join(unknown)} (allowed: {allowed}).")
    for p in item.required_placeholders:
        if t.count(p) != 1:
            errors.append(f"Must contain {p} exactly once, where the game puts the name.")
    if "{" in PLACEHOLDER.sub("", t) or "}" in PLACEHOLDER.sub("", t):
        errors.append("Stray curly brace; only use the exact placeholders listed.")
    if found and GENDERED.search(PLACEHOLDER.sub("", t)):
        errors.append("Don't use he/she/him/her in a line with a placeholder: the name could be anyone's (2.14 C1).")

    # Length, with the longest crew name filled in (2.14 G3).
    longest = max(len(m.name) for m in facts.crew)
    length = len(PLACEHOLDER.sub("X" * longest, t))
    if length > item.limit:
        errors.append(f"Too long: {length} characters with a name filled in; the limit is {item.limit} (2.14 G3).")

    # Names: only {placeholders}, plus names this item is allowed to use.
    for name in [m.name for m in facts.crew] + ["Tomas"]:
        if _has_word(t, name) and name not in item.allowed_names:
            errors.append(f"Don't write the name {name}; use a placeholder where a name is needed.")
    for name in item.required_names:
        if not _has_word(t, name):
            errors.append(f"Must name {name}: this choice makes {name} join the crew (A.10).")

    # Numbers and counts the GDD doesn't give for this line.
    bad_numbers = sorted({int(n) for n in DIGITS.findall(t)} - item.allowed_numbers)
    if bad_numbers:
        errors.append(f"Numbers that aren't part of this item's effects: {bad_numbers}.")
    counts = [w for w in NUMBER_WORDS.findall(t) if w.lower() not in item.allowed_words]
    if counts:
        errors.append("Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8).")

    # Words and phrases 2.14 forbids, profanity and loss "to the void".
    for phrase in facts.banned_phrases:
        if _has_word(t, phrase):
            errors.append(f"'{phrase}' is ruled out by World and Tone (2.14).")
    if LOST_TO_VOID.search(t):
        errors.append("Say 'void storm', never 'the void': crew are never lost to it (2.14 W9).")
    for word in PROFANITY:
        if _has_word(t, word):
            errors.append(f"No profanity ('{word}') (2.14 T2).")

    # Crew lines and hazard text are reused on fuel and ore planets alike (2.5).
    if item.job in ("crew", "hazards"):
        for word in ("fuel", "ore"):
            if _has_word(t, word) and word not in item.allowed_words:
                errors.append(f"Don't mention {word}: this line is used on both fuel and ore planets (2.5).")
        if "★" in t:
            errors.append("Don't mention the danger rating: the line is used at every rating.")

    # 2.14 W10: upgrades exist only once bought.
    if "upgrades_not_assumed" in facts.rules:
        for name in facts.upgrades:
            if _has_word(t, name):  # full names only: "a cargo bay" or "the refinery" (E4) are fine
                errors.append(f"Don't mention the {name}: upgrades exist only once bought ({facts.rules['upgrades_not_assumed']}).")
                break

    if item.job == "crew":
        if tone == "haunted" and item.kind != "memory":
            errors.append("The haunted tone is only for memory quotes (2.14 T3).")
    if item.job == "hazards":
        if DEATH_WORDS.search(t):
            errors.append("No deaths in hazard text: the game adds its own line when someone dies (2.2).")
        if "no_weapons_in_hazards" in facts.rules and WEAPONS.search(t):
            errors.append("No weapons in hazard text: the line is shown whoever is aboard "
                          f"({facts.rules['no_weapons_in_hazards']}).")
        own = item.spec["hazard"].lower()
        for h in facts.hazards:
            if h.name.lower() != own and h.name.lower() in t.lower():
                errors.append(f"Names another hazard ({h.name}).")
    if item.job == "events":
        if "storm_never_arrives" in facts.rules and STORM_ARRIVES.search(t):
            errors.append("Say the storm's arrival moved sooner or later, never that the storm arrived "
                          f"({facts.rules['storm_never_arrives']}).")
        hours = item.effects.get("stormDelayHours")
        if hours is not None and hours < 0 and STORM_LATER.search(t):
            errors.append("This choice brings the storm sooner (A.10); the line suggests it buys time.")
        if hours is not None and hours > 0 and STORM_SOONER.search(t):
            errors.append("This choice makes the storm arrive later (A.10); the line suggests the opposite.")
    return errors


def _words(text: str) -> list[str]:
    return re.findall(r"[a-z0-9{}']+", text.lower())


def shared_phrase(a: str, b: str, n: int = 4) -> str | None:
    """The first run of n words two lines share (ignoring case and punctuation), or None."""
    wa, wb = _words(a), _words(b)
    grams = {tuple(wb[i:i + n]) for i in range(len(wb) - n + 1)}
    for i in range(len(wa) - n + 1):
        if tuple(wa[i:i + n]) in grams:
            return " ".join(wa[i:i + n])
    return None


def check_voice_sheets(sheets: list[dict], facts: Facts) -> list[str]:
    errors = []
    by_id = {}
    for s in sheets:
        if s["speakerId"] in by_id:
            errors.append(f"Two voice sheets for {s['speakerId']}.")
        by_id[s["speakerId"]] = s
    for m in facts.crew:
        s = by_id.get(m.id)
        if s is None:
            errors.append(f"No voice sheet for {m.id}.")
            continue
        if s["defaultTone"] == "haunted":
            errors.append(f"{m.id}: haunted can't be a default tone; it's only for memory quotes (2.14 T3).")
        words = len(s["speechStyle"].split())
        if not 1 <= words <= 30:
            errors.append(f"{m.id}: speechStyle has {words} words; use 1 to 30.")
        if not 2 <= len(s["neverSays"]) <= 4:
            errors.append(f"{m.id}: neverSays needs 2 to 4 items, not {len(s['neverSays'])}.")
        used = {w.lower() for w in re.findall(r"[A-Za-z]+", s["speechStyle"])}
        for pronouns, words_set in PRONOUN_SETS.items():
            if m.pronouns != pronouns and used & words_set:
                errors.append(f"{m.id}: uses {pronouns.split('/')[0]}-pronouns, but 2.14 C1 gives {m.pronouns}.")
    return errors


def check_reviews(reviews: list[dict], candidate_ids: set[str], gdd: GDD) -> tuple[dict[str, dict], list[str]]:
    """Keep the Critic's reviews that are well formed and cite real GDD sections."""
    valid, errors, seen = {}, [], set()
    for r in reviews:
        cid = r["candidateId"]
        if cid not in candidate_ids:
            errors.append(f"Review for an unknown candidate: {cid}.")
            continue
        if cid in seen:
            errors.append(f"Two reviews for {cid}.")
            continue
        seen.add(cid)
        problems = []
        if (r["verdict"] == "pass") != (r["failedCheck"] == "none"):
            problems.append("failedCheck must be 'none' exactly when the verdict is 'pass'")
        if not 1 <= r["quality"] <= 5:
            problems.append("quality must be 1 to 5")
        per_ref = [gdd.refs_in(x) for x in r["gddRefs"]]
        refs = [ref for found in per_ref for ref in found]
        if not r["gddRefs"]:
            problems.append("cite at least one GDD section")
        elif None in refs:
            bad = [x for x, found in zip(r["gddRefs"], per_ref) if None in found]
            problems.append(f"cites sections that don't exist: {', '.join(bad)}")
        if problems:
            errors.append(f"{cid}: " + "; ".join(problems) + ".")
            continue
        valid[cid] = {**r, "gddRefs": list(dict.fromkeys(refs))}
    missing = sorted(candidate_ids - seen)
    if missing:
        errors.append(f"No review for: {', '.join(missing[:10])}{' ...' if len(missing) > 10 else ''}.")
    return valid, errors


def _plain(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", " ", text.lower()).strip()


def check_answers(answers: list[dict], questions: dict[str, dict]) -> tuple[dict[str, str], list[str]]:
    """Match each answer to one of its question's options, ignoring case and punctuation."""
    valid, errors = {}, []
    for a in answers:
        q = questions.get(a["questionId"])
        if q is None:
            errors.append(f"Answer to an unknown question: {a['questionId']}.")
            continue
        match = next((o for o in q["options"] if _plain(o) == _plain(a["answer"])), None)
        if match is None:
            errors.append(f"{a['questionId']}: '{a['answer']}' isn't one of the options.")
        else:
            valid[a["questionId"]] = match
    missing = sorted(set(questions) - set(valid))
    if missing:
        errors.append(f"No valid answer for: {', '.join(missing[:10])}{' ...' if len(missing) > 10 else ''}.")
    return valid, errors


# --- Safe file writing ---------------------------------------------------------------------

def write_text(path: Path, text: str) -> None:
    """Write via a temporary file and rename, so a crash never leaves a half-written file."""
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp = tempfile.mkstemp(dir=path.parent, prefix=f".{path.name}.")
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            f.write(text)
        os.replace(tmp, path)
    except BaseException:
        Path(tmp).unlink(missing_ok=True)
        raise


def write_json(path: Path, data) -> None:
    write_text(path, json.dumps(data, indent=2, ensure_ascii=False) + "\n")
