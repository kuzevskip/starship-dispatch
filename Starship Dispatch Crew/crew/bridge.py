"""The bridge between the agents and the game: catches bad output before it reaches a game file.

Every error message here is written to be sent straight back to the agent that caused it.
This is also the only module that writes to disk.
"""
import json
import os
import re
import tempfile
from pathlib import Path

from jsonschema import Draft202012Validator

from .contracts import CREWMATE, final_schema


def check_voice_sheets(data: dict, game: dict) -> list[str]:
    errors = []
    expected = {m["id"] for m in game["crew"]}
    seen = [sheet["speaker_id"] for sheet in data["voice_sheets"]]
    for missing in sorted(expected - set(seen)):
        errors.append(f"Missing voice sheet for '{missing}'.")
    for speaker in sorted({s for s in seen if seen.count(s) > 1}):
        errors.append(f"More than one voice sheet for '{speaker}'.")
    for sheet in data["voice_sheets"]:
        if sheet["default_tone"] == "haunted":
            errors.append(f"default_tone for '{sheet['speaker_id']}' can't be haunted: it's reserved for memory lines.")
        if re.search(r"\b(he|she|him|her|his|hers|himself|herself)\b", sheet["speech_style"], re.IGNORECASE):
            errors.append(f"speech_style for '{sheet['speaker_id']}' uses a gendered pronoun; the GDD doesn't define gender.")
        words = len(sheet["speech_style"].split())
        if not 1 <= words <= 30:
            errors.append(f"speech_style for '{sheet['speaker_id']}' has {words} words; it must have 1 to 30.")
        if not 2 <= len(sheet["never_says"]) <= 4:
            errors.append(f"never_says for '{sheet['speaker_id']}' has {len(sheet['never_says'])} items; it must have 2 to 4.")
    return errors


def _longest_name(game: dict) -> str:
    return max((m["name"] for m in game["crew"]), key=len)


def check_line(line: str, slot: dict, game: dict, used: set[str]) -> list[str]:
    """Checks code can make with certainty. Character and invented facts are left to the Reviewer."""
    errors = []
    text = line.strip()
    if not text:
        return ["The line is empty."]
    if "\n" in text:
        errors.append("The line must be a single line of text.")
    if len(text.replace(CREWMATE, _longest_name(game))) > game["max_line_chars"]:
        errors.append(f"The line is too long: it must fit in {game['max_line_chars']} characters with the crewmate's name filled in.")
    has_placeholder = CREWMATE in text
    if slot["requires_crewmate_placeholder"] and not has_placeholder:
        errors.append(f"The line must include the exact text {CREWMATE}.")
    if not slot["requires_crewmate_placeholder"] and has_placeholder:
        errors.append(f"This line must not include {CREWMATE}.")
    if re.search(r"[{}]", text.replace(CREWMATE, "")):
        errors.append(f"The only allowed placeholder is {CREWMATE}.")
    if text[0] in "\"'“" or text[-1] in "\"”":
        errors.append("Write the line without speech marks.")
    for name in [m["name"] for m in game["crew"]] + ["Tomas"]:
        if re.search(rf"\b{name}\b", text):
            errors.append(f"The line names '{name}' directly; use {CREWMATE} instead.")
    for word in game["banned_in_lines"]:
        if re.search(rf"\b{word}\b", text, re.IGNORECASE):
            errors.append(f"The line says '{word}', but it's reused on both fuel and ore planets; say something general.")
    for word in game["banned_words"]:
        if re.search(rf"\b{word}", text, re.IGNORECASE):
            errors.append("The line contains a banned word.")
    if text.casefold() in used:
        errors.append("This exact line is already used; every line must be different.")
    return errors


def check_final(doc: dict, game: dict, slots: list[dict]) -> list[str]:
    """The last gate before the game file is written."""
    errors = [e.message for e in Draft202012Validator(final_schema(game)).iter_errors(doc)]
    if errors:
        return errors
    expected = [s["slot_id"] for s in slots] + [f["slot_id"] for f in game["fixed_lines"]]
    actual = [entry["slot_id"] for entry in doc["lines"]]
    if sorted(expected) != sorted(actual):
        errors.append(f"Coverage mismatch: expected {len(expected)} lines, got {len(actual)}.")
    limit = game["max_line_chars"]
    longest = _longest_name(game)
    for entry in doc["lines"]:
        if len(entry["line"].replace(CREWMATE, longest)) > limit:
            errors.append(f"{entry['slot_id']}: longer than {limit} characters.")
    return errors


def write_json(path: Path, data: dict) -> None:
    write_text(path, json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def write_text(path: Path, text: str) -> None:
    """Write through a temp file, so a failed run can never leave a half-written file."""
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp = tempfile.mkstemp(dir=path.parent, suffix=".tmp")
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            f.write(text)
        os.replace(tmp, path)
    except BaseException:
        if os.path.exists(tmp):
            os.unlink(tmp)
        raise
