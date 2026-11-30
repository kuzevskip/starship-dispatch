"""Plain fallback lines, used only when an item still has no approved line after the last round.

They are built from GDD names and labels, so they add no lore. Each one is marked
provenance "default-template" and listed in the run report for a human to replace.
"""
import re

from .contracts import CREWMATE, CREWMATE_A, CREWMATE_B, Item
from .gdd import Facts

CREW_DEFAULTS = {
    "push_deeper": "Deeper.",
    "proceed": "We carry on.",
    "abort": "We turn back.",
    "CREWMATE_DIED_AFTER_MY_DECISION": f"Not again. Not after {CREWMATE}.",
    "MY_DISOBEDIENCE_HURT_CREWMATE": f"Orders this time. I remember {CREWMATE}.",
    "refusal": f"I'm not flying with {CREWMATE}.",
}


def default_text(item: Item, facts: Facts) -> str:
    s = item.spec
    if item.job == "crew":
        key = s.get("action") or s.get("memoryType") or "refusal"
        return CREW_DEFAULTS[key]
    if item.job == "hazards":
        name = s["hazard"].lower()
        return {"setup": f"{s['hazard']} ahead.",
                "passed": f"The crew got past the {name}.",
                "failed": f"{CREWMATE} was injured at the {name}.",
                "aborted": f"The crew turned back at the {name}."}[item.kind]
    if item.kind == "intro":
        if item.required_placeholders:
            return f"{s['title']}: {CREWMATE_A} and {CREWMATE_B}."
        return f"{s['title']}."
    label = re.sub(r"\s*\d+\s*", " ", s["label"]).strip()     # 2.14 G6: no numbers in result lines
    text = f"{label}."
    if s.get("mustName"):
        text += f" {s['mustName'][0]} joined the crew."
    if CREWMATE in s.get("requiredPlaceholders", []):
        text += f" {CREWMATE} was injured."
    return text
