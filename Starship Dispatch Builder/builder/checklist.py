"""The feature checklist: GDD Appendix F, read into Feature objects.

The checklist is design data, so it lives in the GDD (F.2 and F.3), never in this code. This
module only reads it and checks that it is consistent: unique IDs, known tiers, dependencies
that exist, no dependency cycles, and GDD citations that point at real sections.
"""
import re
from dataclasses import dataclass, field

from .gdd import GDD, GDDError

# Tier order from Appendix F.1, most important first.
TIERS = ("Never cut", "Minimum", "Full", "Cut 5", "Cut 4", "Cut 3", "Cut 2", "Cut 1")
TABLE_SECTIONS = ("F.2", "F.3")
COLUMNS = ("ID", "Feature", "GDD", "Module", "Code", "Depends on", "Tier", "Test")


class ChecklistError(Exception):
    """Appendix F is missing or inconsistent. The message says which row and what's wrong."""


@dataclass(frozen=True)
class Feature:
    id: str                  # "F08"
    name: str
    gdd_refs: tuple[str, ...]   # cited sections, ranges expanded: ("A.7", "3.3", "2.6")
    gdd_cell: str            # the citation as written in the GDD, for commit titles
    module: str              # "shared", "server" or "app"
    code_types: tuple[str, ...]  # main Kotlin types, e.g. ("CrewMemory",)
    code_cell: str           # as written, e.g. "`Relationships` (Bonded)"
    deps: tuple[str, ...]
    tier: str
    test: str | None         # test class that must pass, or None
    check: str               # "test", "types" (types exist) or "manual" (developer check)


@dataclass
class Checklist:
    gdd_version: str
    features: dict[str, Feature] = field(default_factory=dict)

    def __iter__(self):
        return iter(self.features.values())

    def __getitem__(self, fid: str) -> Feature:
        return self.features[fid]

    def dependents(self, fid: str) -> set[str]:
        """Every feature that depends on `fid`, directly or through other features."""
        out, stack = set(), [fid]
        while stack:
            current = stack.pop()
            for f in self.features.values():
                if current in f.deps and f.id not in out:
                    out.add(f.id)
                    stack.append(f.id)
        return out


def _strip(cell: str) -> str:
    return re.sub(r"[*`]", "", cell).strip()


def _parse_row(gdd: GDD, cells: list[str]) -> Feature:
    if len(cells) != len(COLUMNS):
        raise ChecklistError(f"Row '{' | '.join(cells)}' has {len(cells)} columns; expected {len(COLUMNS)}: "
                             f"{', '.join(COLUMNS)}.")
    fid, name, gdd_cell, module, code_cell, deps_cell, tier, test_cell = cells
    if not re.fullmatch(r"F\d\d", fid):
        raise ChecklistError(f"'{fid}' isn't a feature ID like F08.")
    try:
        refs = gdd.cited_sections(gdd_cell)
    except GDDError as e:
        raise ChecklistError(f"{fid}: {e}") from e
    if not refs:
        raise ChecklistError(f"{fid} cites no GDD section.")
    if tier not in TIERS:
        raise ChecklistError(f"{fid} has tier '{tier}'; expected one of: {', '.join(TIERS)}.")
    code_types = tuple(re.findall(r"`(\w+)`", code_cell))
    if not code_types:
        raise ChecklistError(f"{fid} names no Kotlin type in its Code column.")
    test_names = re.findall(r"`(\w+)`", test_cell)
    plain_test = _strip(test_cell).lower()
    if test_names:
        test, check = test_names[0], "test"
    elif plain_test.startswith("types exist"):
        test, check = None, "types"
    elif plain_test.startswith("developer check"):
        test, check = None, "manual"
    else:
        raise ChecklistError(f"{fid}'s Test column '{test_cell}' is neither a test class, "
                             "'Types exist' nor 'Developer check'.")
    return Feature(fid, _strip(name), tuple(refs), gdd_cell, _strip(module), code_types, code_cell,
                   tuple(re.findall(r"F\d\d", deps_cell)), tier, test, check)


def load_checklist(gdd: GDD) -> Checklist:
    checklist = Checklist(gdd.version)
    for sid in TABLE_SECTIONS:
        try:
            rows = GDD.table_after(gdd.section(sid).text)
        except GDDError as e:
            raise ChecklistError(f"Couldn't read the feature checklist in Appendix {sid}: {e}") from e
        for cells in rows:
            feature = _parse_row(gdd, cells)
            if feature.id in checklist.features:
                raise ChecklistError(f"{feature.id} appears twice in Appendix F.")
            checklist.features[feature.id] = feature
    for f in checklist:
        for d in f.deps:
            if d not in checklist.features:
                raise ChecklistError(f"{f.id} depends on {d}, which isn't in Appendix F.")
    _check_no_cycles(checklist)
    return checklist


def _check_no_cycles(checklist: Checklist) -> None:
    state: dict[str, str] = {}

    def visit(fid: str, path: list[str]) -> None:
        if state.get(fid) == "done":
            return
        if state.get(fid) == "visiting":
            raise ChecklistError("Appendix F has a dependency cycle: " + " → ".join(path + [fid]))
        state[fid] = "visiting"
        for d in checklist[fid].deps:
            visit(d, path + [fid])
        state[fid] = "done"

    for fid in checklist.features:
        visit(fid, [])
