"""Gap detection: compare the scanned codebase with the GDD's feature checklist.

Each feature gets one status:
  done     its Code types exist (no TODO() stubs left) and its Test class passes
  partial  some of its types or its test exist, but it isn't done
  missing  none of its types and no test exist yet
  blocked  a dependency isn't done, or its module doesn't exist yet
  manual   done only by the developer's check (screens, notifications); never picked automatically
A done feature stays done even if a dependency later breaks; the regression check catches that.
"""
from dataclasses import dataclass, field

from .checklist import Checklist, Feature
from .scan import Snapshot, TestRun


@dataclass
class Status:
    kind: str                      # done | partial | missing | blocked | manual
    reasons: list[str] = field(default_factory=list)
    own: str = ""                  # the status from the code alone, before dependencies are considered


def _own_status(f: Feature, snap: Snapshot, tests: dict[str, TestRun]) -> Status:
    if f.module not in snap.modules:
        return Status("blocked", [f"module '{f.module}' doesn't exist yet"], "missing")
    declared = snap.declared(f.module)
    present = [t for t in f.code_types if t in declared]
    absent = [t for t in f.code_types if t not in declared]
    stubbed = sorted({snap.file_of(t, f.module).path for t in present if snap.file_of(t, f.module).has_todo})
    reasons = []
    if absent:
        reasons.append(f"missing types: {', '.join(absent)}")
    if stubbed:
        reasons.append(f"TODO() left in {', '.join(stubbed)}")

    if f.check == "manual":
        return Status("manual", reasons or ["needs the developer's check"], "manual")
    if f.check == "types":
        if not absent and not stubbed:
            return Status("done", ["types exist"], "done")
        return Status("partial" if present else "missing", reasons, "partial" if present else "missing")

    run = tests.get(f.module)
    test_declared = f.test in snap.declared(f.module, include_tests=True)
    if not test_declared:
        reasons.append(f"no test class {f.test}")
    elif run is None or not run.build_ok:
        reasons.append("tests didn't run (the build failed)")
    elif f.test not in run.classes:
        reasons.append(f"{f.test} has no results")
    elif not run.passed(f.test):
        tests_n, failed = run.classes[f.test]
        reasons.append(f"{f.test}: {failed} of {tests_n} tests fail")
    if not reasons:
        return Status("done", [f"{f.test} passes"], "done")
    kind = "partial" if (present or test_declared) else "missing"
    return Status(kind, reasons, kind)


def classify(checklist: Checklist, snap: Snapshot, tests: dict[str, TestRun]) -> dict[str, Status]:
    statuses = {f.id: _own_status(f, snap, tests) for f in checklist}
    for f in checklist:
        st = statuses[f.id]
        if st.kind in ("done", "manual"):
            continue
        waiting = [d for d in f.deps if statuses[d].kind != "done"]
        if waiting:
            st.kind = "blocked"
            st.reasons = [f"waiting for {', '.join(waiting)}"] + [r for r in st.reasons if "module" in r]
    return statuses
