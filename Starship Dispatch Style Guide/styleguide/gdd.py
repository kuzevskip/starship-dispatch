"""Copied from the assignment 4 content pipeline (pipeline/gdd.py). One change: G3's Crew Log limit (GDD v1.4).

Reads the Starship Dispatch GDD, the pipeline's only source.

Two jobs:
1. Retrieval: return any section ("2.7", "A.10") or World and Tone item ("2.14 W5") as text,
   so each agent gets the parts of the GDD it needs (see retrieval.py).
2. Facts: read the GDD's tables (crew, hazards, events, limits...) so code can check the
   agents' output against the same document. Nothing here is typed in by hand; if the GDD
   changes, the facts change with it. If a table can't be read, GDDError says which one.
"""
import re
from dataclasses import dataclass, field
from pathlib import Path

ACTIONS = ("push_deeper", "proceed", "abort")          # B.3 action names
ACTION_LABELS = {"push_deeper": "Push deeper", "proceed": "Proceed", "abort": "Abort"}


class GDDError(Exception):
    """The GDD is missing something the pipeline needs, or a table has an unexpected shape."""


@dataclass
class Section:
    id: str       # "1", "2.7", "A", "A.10"
    title: str
    level: int    # 2 for "## 1. ...", 3 for "### 1.1 ..."
    text: str     # the markdown, heading included


_H2_NUMBERED = re.compile(r"^## (\d+)\. (.+)$")
_H2_APPENDIX = re.compile(r"^## Appendix ([A-Z]) — (.+)$")
_H3 = re.compile(r"^### (\d+\.\d+|[A-Z]\.\d+) (.+)$")
_ITEM = re.compile(r"^\*\*([WCTG]\d+)\.\*\* ", re.M)
_QUOTED = re.compile(r"“([^”]+)”")


def slug(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", "_", text.lower()).strip("_")


def plain(text: str) -> str:
    """Remove markdown emphasis and code marks."""
    return re.sub(r"[*`]", "", text).strip()


class GDD:
    def __init__(self, path: Path):
        self.path = Path(path)
        self.text = self.path.read_text(encoding="utf-8")
        match = re.search(r"\*\*Version (\d+\.\d+)\*\*", self.text)
        if not match:
            raise GDDError("The GDD has no '**Version x.y**' line.")
        self.version = match.group(1)
        self.sections = self._split_sections()
        if "2.14" not in self.sections:
            raise GDDError("The GDD has no Section 2.14 World and Tone. The pipeline needs it as the source "
                           "for the game's world and voice, so it won't run without it.")
        self.items = self._split_items(self.sections["2.14"].text)

    # --- Retrieval ---------------------------------------------------------------------------

    def _split_sections(self) -> dict[str, Section]:
        lines = self.text.split("\n")
        starts = []  # (line index, id, title, level)
        fence = False
        for i, line in enumerate(lines):
            if line.startswith("```"):
                fence = not fence
            if fence:
                continue
            for pattern, level in ((_H2_NUMBERED, 2), (_H2_APPENDIX, 2), (_H3, 3)):
                m = pattern.match(line)
                if m:
                    starts.append((i, m.group(1), m.group(2).strip(), level))
                    break
        sections = {}
        for n, (i, sid, title, level) in enumerate(starts):
            end = len(lines)
            for j, _, _, other_level in starts[n + 1:]:
                if other_level <= level:
                    end = j
                    break
            body = "\n".join(lines[i:end]).strip()
            body = re.sub(r"\n---\s*$", "", body).strip()
            sections[sid] = Section(sid, title, level, body)
        return sections

    @staticmethod
    def _split_items(text: str) -> dict[str, str]:
        marks = list(_ITEM.finditer(text))
        items = {}
        for n, m in enumerate(marks):
            end = marks[n + 1].start() if n + 1 < len(marks) else len(text)
            chunk = text[m.start():end]
            chunk = re.split(r"\n\*\*[A-Z][a-z ]+\*\*\n", chunk)[0]  # stop at "**Crew**", "**Tone**"...
            items[f"2.14 {m.group(1)}"] = chunk.strip()
        if not items:
            raise GDDError("Section 2.14 has no numbered items such as '**W1.**'.")
        return items

    def section(self, sid: str) -> Section:
        if sid not in self.sections:
            raise GDDError(f"The GDD has no section {sid}.")
        return self.sections[sid]

    def item(self, iid: str) -> str:
        if iid not in self.items:
            raise GDDError(f"Section 2.14 has no item {iid.split()[-1]}.")
        return self.items[iid]

    def valid_refs(self) -> set[str]:
        return set(self.sections) | set(self.items)

    def refs_in(self, text: str) -> list[str | None]:
        """Every section id mentioned in a citation, e.g. '2.14 W8, C5' -> ['2.14 W8', '2.14 C5'].

        Returns [None] when the text mentions nothing that exists, so the citation can be rejected.
        """
        tokens = re.findall(r"(?:Appendix [A-Z]\b|\d+\.\d+(?:\s*[-–:]?\s*[WCTG]\d+)?|[A-Z]\.\d+|\b[WCTG]\d+\b)", text)
        found = [self.normalize_ref(t) for t in tokens]
        found = [f for f in found if f]
        return list(dict.fromkeys(found)) or [None]

    def normalize_ref(self, ref: str) -> str | None:
        """'§2.7', 'Section A.10', '2.14-W8' or 'W8' -> the canonical id, or None if it doesn't exist."""
        r = re.sub(r"^(§|section|sec\.?|gdd)\s*", "", ref.strip(), flags=re.I).strip()
        r = re.sub(r"^2\.14\s*[-–:]?\s*([WCTG]\d+)$", r"2.14 \1", r)
        if re.fullmatch(r"[WCTG]\d+", r):
            r = f"2.14 {r}"
        r = re.sub(r"^Appendix ([A-Z])$", r"\1", r)
        return r if r in self.valid_refs() else None

    # --- Tables ------------------------------------------------------------------------------

    @staticmethod
    def table_after(text: str, marker: str | None = None) -> list[list[str]]:
        """Rows (without the header) of the first markdown table after `marker` in `text`."""
        if marker is not None:
            pos = text.find(marker)
            if pos < 0:
                raise GDDError(f"Couldn't find '{marker}'.")
            text = text[pos:]
        rows, started = [], False
        for line in text.split("\n"):
            if line.startswith("|"):
                started = True
                cells = [c.strip() for c in line.strip().strip("|").split("|")]
                rows.append(cells)
            elif started:
                break
        if len(rows) < 3:
            raise GDDError(f"No table found after '{marker}'.")
        return rows[2:]  # skip header and the |---| line


@dataclass
class CrewMember:
    id: str
    name: str
    cls: str
    trait: str
    rank: int
    joins: str            # "start" or "sector event"
    pronouns: str         # from 2.14 C1, e.g. "she/her"


@dataclass
class Hazard:
    id: str
    name: str             # "Cave-in"
    category: str         # "Structural"
    countered_by: str     # "Engineer" or "No one"


@dataclass
class Choice:
    key: str              # "A"
    label: str            # "Rescue them"
    effects: dict
    effect_text: str      # shown to the player, built from `effects`


@dataclass
class Event:
    id: str               # "E1"
    title: str
    drawn_when: str | None
    choices: list[Choice]
    recruit: str | None   # crew id that can join through this event
    pair_event: bool      # involves two named crew members (E6)


@dataclass
class Facts:
    version: str
    crew: list[CrewMember]
    traits: dict[str, dict]              # trait -> {"tends_to", "allowed_actions", "allowed_by_order", "usual_choice", "memories"}
    actions: dict[str, str]              # action id -> what it does (2.9)
    strong_memories: dict[str, dict]     # memory type -> {"adds", "recorded_for", "applies_when", "fallback"}
    hazards: list[Hazard]
    events: list[Event]
    tones: list[str]
    limits: dict[str, int]
    banned_phrases: list[str]            # from "never “...”" in 2.14
    ship: str                            # the ship's name, from W6 ("Use **Wayfarer** ...")
    upgrades: list[str]                  # 2.12 module names
    rules: dict[str, str]                # optional 2.14 rules found in the GDD -> the item that sets them
    backstory_line: dict                 # Okafor's fixed line from 2.2
    refusal_situation: str
    death_line_example: str

    def crew_by_id(self) -> dict[str, CrewMember]:
        return {m.id: m for m in self.crew}

    def hazard_by_id(self) -> dict[str, Hazard]:
        return {h.id: h for h in self.hazards}

    def event_by_id(self) -> dict[str, Event]:
        return {e.id: e for e in self.events}


def read_facts(gdd: GDD) -> Facts:
    pronouns = _pronouns(gdd)
    crew = _crew(gdd, pronouns)
    traits = _traits(gdd)
    strong_memories = _strong_memories(gdd)
    for trait, mtypes in _memories_by_trait(gdd, traits, strong_memories).items():
        traits[trait]["memories"] = mtypes
    return Facts(
        version=gdd.version,
        crew=crew,
        traits=traits,
        actions=_actions(gdd),
        strong_memories=strong_memories,
        hazards=_hazards(gdd),
        events=_events(gdd, crew),
        tones=_tones(gdd),
        limits=_limits(gdd),
        banned_phrases=_banned_phrases(gdd),
        ship=_ship(gdd),
        upgrades=[plain(row[0]) for row in gdd.table_after(gdd.section("2.12").text)],
        rules=_optional_rules(gdd),
        backstory_line=_backstory_line(gdd),
        refusal_situation=_refusal_situation(gdd),
        death_line_example=_death_line(gdd),
    )


# --- Readers for each table ------------------------------------------------------------------

def _pronouns(gdd: GDD) -> dict[str, str]:
    found = dict(re.findall(r"(\w+) \*\*(\w+/\w+)\*\*", gdd.item("2.14 C1")))
    if not found:
        raise GDDError("2.14 C1 lists no pronouns in the form 'Name **she/her**'.")
    return {name.lower(): p for name, p in found.items()}


def _crew(gdd: GDD, pronouns: dict[str, str]) -> list[CrewMember]:
    text = gdd.section("2.6").text
    crew = []
    for name, cls, trait, rank in gdd.table_after(text, "**Starting crew:**"):
        crew.append(CrewMember(slug(name), name, cls, trait, int(rank), "start", pronouns.get(slug(name), "")))
    recruits = re.findall(r"\*\*(\w+)\*\*, (\w+), (\w+), Rank (\d)", text.split("**Recruits**", 1)[-1].split("\n")[0])
    if not recruits:
        raise GDDError("2.6 lists no recruits in the form '**Kade**, Pilot, Reckless, Rank 1'.")
    for name, cls, trait, rank in recruits:
        crew.append(CrewMember(slug(name), name, cls, trait, int(rank), "sector event", pronouns.get(slug(name), "")))
    missing = [m.name for m in crew if not m.pronouns]
    if missing:
        raise GDDError(f"2.14 C1 gives no pronouns for: {', '.join(missing)}.")
    return crew


def _actions_in(cell: str) -> list[str]:
    if "all three" in cell:
        return list(ACTIONS)
    found = {a for a, label in ACTION_LABELS.items() if label.lower() in cell.lower()}
    return [a for a in ACTIONS if a in found]


def _orders(gdd: GDD) -> list[str]:
    orders = [plain(row[0]) for row in gdd.table_after(gdd.section("2.8").text)]
    if not orders:
        raise GDDError("2.8 lists no Captain's Orders.")
    return orders


def _allowed_by_order(cell: str, orders: list[str]) -> dict[str, list[str]]:
    """A.5's 'Allowed actions' cell -> actions per order. Loyal's cell differs by order; the rest don't."""
    per_order = dict(re.findall(r'"([^"]+)": ([^·]+)', cell))
    if not per_order:
        return {order: _actions_in(cell) for order in orders}
    if set(per_order) != set(orders):
        raise GDDError(f"A.5 gives allowed actions for {sorted(per_order)}, but 2.8's orders are {orders}.")
    return {order: _actions_in(per_order[order]) for order in orders}


def _traits(gdd: GDD) -> dict[str, dict]:
    tends = {plain(t): plain(how) for t, how in gdd.table_after(gdd.section("2.6").text, "**Traits** never change")}
    orders = _orders(gdd)
    traits = {}
    for trait, allowed, usual in gdd.table_after(gdd.section("A.5").text):
        trait = plain(trait)
        by_order = _allowed_by_order(allowed, orders)
        traits[trait] = {"tends_to": tends.get(trait, ""),
                         "allowed_actions": [a for a in ACTIONS if any(a in v for v in by_order.values())],
                         "allowed_by_order": by_order, "usual_choice": plain(usual)}
    if not traits:
        raise GDDError("A.5 has no trait table.")
    return traits


def _memories_by_trait(gdd: GDD, traits: dict, memories: dict) -> dict[str, list[str]]:
    """Which strong memories each trait can ever form, from the rules in A.2 and A.7.

    - A memory recorded for crew who voted an action (A.7: "everyone who voted Push deeper") needs a
      trait that can vote that action under some order.
    - A memory recorded when the leader was Disobeyed and a crewmate was injured needs a trait that can
      take a disobedient action (A.2: "Abort under 'Bring it home', Push deeper under 'Nobody gets hurt'")
      that can injure anyone. An action with "No check" in A.2's Safety column can't (Abort).
    Actions added by a strong memory don't count: A.2 says no disobedience memory forms from them, and
    under the current rules they unlock neither memory for any trait.
    """
    a2 = gdd.section("A.2").text
    m = re.search(r"\*\*Disobeyed:\*\*[^(]*\(([^)]+)\)", a2)
    if not m:
        raise GDDError("A.2 doesn't say which decisions count as Disobeyed.")
    label_to_action = {v: k for k, v in ACTION_LABELS.items()}
    disobedient = [(label_to_action[a], o) for a, o in re.findall(r'(Push deeper|Proceed|Abort) under "([^"]+)"', m.group(1))]
    can_injure = {label_to_action[plain(row[0])]: plain(row[2]) != "No check"
                  for row in gdd.table_after(a2) if plain(row[0]) in label_to_action}
    result = {}
    for trait, info in traits.items():
        can_vote = set(info["allowed_actions"])
        result[trait] = []
        for mtype, mem in memories.items():
            recorded = mem["recorded_for"]
            if "Disobeyed" in recorded and "injured" in recorded:
                ok = any(a in info["allowed_by_order"].get(order, []) and can_injure[a] for a, order in disobedient)
            else:
                needed = [a for a, label in ACTION_LABELS.items() if f"voted {label}" in recorded]
                if not needed:
                    raise GDDError(f"A.7 doesn't say who can form {mtype}.")
                ok = any(a in can_vote for a in needed)
            if ok:
                result[trait].append(mtype)
    return result


def _actions(gdd: GDD) -> dict[str, str]:
    actions = {}
    for row in gdd.table_after(gdd.section("2.9").text, "| Action |"):
        label = plain(row[0])
        for aid, alabel in ACTION_LABELS.items():
            if label == alabel:
                actions[aid] = f"Cargo: {plain(row[1])}. Risk: {plain(row[2])}. Time: {plain(row[3])}."
    if set(actions) != set(ACTIONS):
        raise GDDError("2.9's action table doesn't define Push deeper, Proceed and Abort.")
    return actions


def _strong_memories(gdd: GDD) -> dict[str, dict]:
    memories = {}
    for mtype, adds, fallback in gdd.table_after(gdd.section("A.5").text, "| Strong memory |"):
        memories[plain(mtype)] = {"adds": plain(adds), "fallback": plain(fallback)}
    for row in gdd.table_after(gdd.section("A.7").text):
        mtype = plain(row[0])
        if mtype in memories:
            memories[mtype].update(recorded_for=plain(row[2]), applies_when=plain(row[3]))
    if len(memories) < 2 or any("applies_when" not in m for m in memories.values()):
        raise GDDError("A.5 and A.7 don't both describe the strong memory types.")
    return memories


def _hazards(gdd: GDD) -> list[Hazard]:
    hazards = []
    for category, names, counter in gdd.table_after(gdd.section("2.7").text):
        for name in [n.strip() for n in names.split(",")]:
            display = name[0].upper() + name[1:]
            hazards.append(Hazard(slug(name), display, plain(category), plain(counter)))
    if len(hazards) != 12:
        raise GDDError(f"2.7 lists {len(hazards)} hazards; the GDD says there are 12.")
    return hazards


def _tones(gdd: GDD) -> list[str]:
    tones = re.findall(r"\*\*(\w+)\*\* \(", gdd.item("2.14 T3"))
    if not tones:
        raise GDDError("2.14 T3 names no tones in the form '**blunt** (...)'.")
    return tones


_LIMIT_KEYS = {
    "crew quotes": "crew_quote", "memory lines": "memory_line", "hazard setup": "hazard_text",
    "event introduction": "event_intro", "choice label": "choice_label", "event result": "event_result",
    "crew log lines": "crew_log_line",
}


def _limits(gdd: GDD) -> dict[str, int]:
    text = plain(gdd.item("2.14 G3")).split("Keep effects")[0]
    limits = {}
    for part in text.split(";"):
        m = re.search(r"(.+?):\s*(\d+)\s*\.?\s*$", part.strip())
        if not m:
            continue
        for phrase, key in _LIMIT_KEYS.items():
            if phrase in m.group(1).lower():
                limits[key] = int(m.group(2))
    missing = sorted(set(_LIMIT_KEYS.values()) - set(limits))
    if missing:
        raise GDDError(f"2.14 G3 gives no character limit for: {', '.join(missing)}.")
    return limits


def _banned_phrases(gdd: GDD) -> list[str]:
    """Quoted phrases in a 'never ...' clause of 2.14, e.g. W6: never “the Wayfarer”."""
    phrases = []
    for text in gdd.items.values():
        for m in re.finditer(r"\bnever\b(.*?)(?:;|\.(?:\s|$)|$)", text, flags=re.S):
            phrases += _QUOTED.findall(m.group(1))
    return sorted(set(phrases))


def _ship(gdd: GDD) -> str:
    """The ship's name: W6 says to use it (e.g. 'Use **Wayfarer** or “the ship”')."""
    m = re.search(r"\bUse \*\*([A-Z][\w-]*)\*\*", gdd.item("2.14 W6"))
    if not m:
        raise GDDError("2.14 W6 doesn't name the ship ('Use **<name>** ...').")
    return m.group(1)


# Rules a 2.14 item may set. Each is checked by code only if the GDD has an item saying it.
_OPTIONAL_RULES = {
    "upgrades_not_assumed": ("W", "never assumes an upgrade"),
    "no_weapons_in_hazards": ("G", "no weapons"),
    "event_results_without_numbers": ("G", "without numbers"),
    "storm_never_arrives": ("G", "never as the storm arriving"),
}


def _optional_rules(gdd: GDD) -> dict[str, str]:
    rules = {}
    for rule, (prefix, phrase) in _OPTIONAL_RULES.items():
        for iid, text in gdd.items.items():
            if iid.split()[-1].startswith(prefix) and phrase in plain(text):
                rules[rule] = iid
    return rules


def _backstory_line(gdd: GDD) -> dict:
    m = re.search(r"Reckless (\w+) votes \*\*Abort\*\*: \*\"([^\"]+)\"\*", gdd.section("2.2").text)
    if not m:
        raise GDDError("2.2 doesn't contain the tutorial's backstory quote.")
    speaker, line = slug(m.group(1)), m.group(2)
    tone = None
    for row in gdd.table_after(gdd.item("2.14 T4")):
        if plain(row[1]).strip("“”\"") == line:
            tone = plain(row[2]).split(";")[0].strip().lower()
    if tone is None:
        raise GDDError("2.14 T4 doesn't give a tone for the backstory quote.")
    return {"speaker_id": speaker, "text": line, "tone": tone, "memory_type": "CREWMATE_DIED_AFTER_MY_DECISION"}


def _refusal_situation(gdd: GDD) -> str:
    m = re.search(r"crew in Distrust can't be selected together, and one says why", gdd.section("2.3").text)
    if not m:
        raise GDDError("2.3 doesn't describe what happens when crew in Distrust are put together.")
    return ("The Captain tries to put this crew member on a shuttle with a crewmate they distrust. "
            "From 2.3: crew in Distrust can't be selected together, and one says why. "
            "This line is that crew member saying why; {crewmate} is the crewmate they distrust.")


def _death_line(gdd: GDD) -> str:
    m = re.search(r"\*(\w+ was killed at the [a-z ]+\.)", gdd.section("2.2").text)
    if not m:
        raise GDDError("2.2 has no example death line such as '*Reyes was killed at the swarm nest.'")
    return m.group(1)


# --- Sector events (A.10) --------------------------------------------------------------------

_EFFECT_PATTERNS = [
    (re.compile(r"(\w+) joins"), lambda m, crew: {"recruit": _crew_id(m.group(1), crew)}),
    (re.compile(r"storm (\d+)h (sooner|later)"),
     lambda m, crew: {"stormDelayHours": int(m.group(1)) * (1 if m.group(2) == "later" else -1)}),
    (re.compile(r"([+−-])(\d+) (fuel|ore)"),
     lambda m, crew: {m.group(3): int(m.group(2)) * (1 if m.group(1) == "+" else -1)}),
    (re.compile(r"Trade (\d+) (fuel|ore) for (\d+) (fuel|ore)"),
     lambda m, crew: {m.group(2): -int(m.group(1)), m.group(4): int(m.group(3))}),
    (re.compile(r"all injured crew recover now"), lambda m, crew: {"healAllInjured": True}),
    (re.compile(r"a random crew member is injured"), lambda m, crew: {"injureRandomCrewmate": True}),
    (re.compile(r"both scores ([+−-])(\d+)"),
     lambda m, crew: {"pairScoreChange": int(m.group(2)) * (1 if m.group(1) == "+" else -1)}),
]


def _crew_id(name: str, crew: list[CrewMember]) -> str:
    for m in crew:
        if m.name == name:
            return m.id
    raise GDDError(f"A.10 says {name} joins, but {name} isn't in the crew list (2.6).")


def parse_effects(text: str, crew: list[CrewMember]) -> dict:
    effects = {}
    for clause in [c.strip() for c in text.split(";") if c.strip()]:
        for pattern, build in _EFFECT_PATTERNS:
            m = pattern.fullmatch(clause)
            if m:
                effects.update(build(m, crew))
                break
        else:
            raise GDDError(f"A.10 has an effect the pipeline doesn't understand: '{clause}'.")
    return effects


def effect_text(effects: dict, crew: list[CrewMember]) -> str:
    names = {m.id: m.name for m in crew}
    parts = []
    if "recruit" in effects:
        parts.append(f"{names[effects['recruit']]} joins the crew")
    for resource in ("fuel", "ore"):
        if resource in effects:
            n = effects[resource]
            parts.append(f"{'+' if n > 0 else '−'}{abs(n)} {resource}")
    if effects.get("healAllInjured"):
        parts.append("All injured crew recover now")
    if effects.get("injureRandomCrewmate"):
        parts.append("A random crew member is injured")
    if "pairScoreChange" in effects:
        n = effects["pairScoreChange"]
        parts.append(f"Both crew members' scores {'+' if n > 0 else '−'}{abs(n)}")
    if "stormDelayHours" in effects:
        h = effects["stormDelayHours"]
        parts.append(f"The storm arrives {abs(h)}h {'later' if h > 0 else 'sooner'}")
    return " · ".join(parts) if parts else "No effect"


def _events(gdd: GDD, crew: list[CrewMember]) -> list[Event]:
    events = []
    for eid, title, drawn, choices_cell in gdd.table_after(gdd.section("A.10").text):
        title = plain(title)
        choices = []
        for part in choices_cell.split(" · "):
            m = re.fullmatch(r"([A-C])\) (.+)", part.strip())
            if not m:
                raise GDDError(f"A.10 {eid}: can't read the choice '{part}'.")
            key, rest = m.groups()
            if ": " in rest:
                label, effects_src = rest.split(": ", 1)
                effects = parse_effects(effects_src, crew)
            else:
                label = rest
                effects = parse_effects(rest, crew) if rest.startswith("Trade ") else {}
            choices.append(Choice(key, label.strip(), effects, effect_text(effects, crew)))
        recruit = next((c.effects["recruit"] for c in choices if "recruit" in c.effects), None)
        drawn_when = None if plain(drawn) in ("—", "-", "") else plain(drawn)
        events.append(Event(plain(eid), title, drawn_when, choices, recruit,
                            pair_event=bool(drawn_when and drawn_when.startswith("Two crew"))))
    if len(events) != 6:
        raise GDDError(f"A.10 lists {len(events)} events; the GDD says there are 6.")
    return events
