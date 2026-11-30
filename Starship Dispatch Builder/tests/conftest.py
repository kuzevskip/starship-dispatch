import shutil
import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from builder.checklist import load_checklist  # noqa: E402
from builder.gdd import GDD  # noqa: E402
from builder.scan import TestRun, read_results, scan  # noqa: E402

CAPSTONE = ROOT.parent
SEED_GAME = ROOT / "tests" / "fixtures" / "seed-game"   # the starter state, fixed (see FIXTURE.md)
REAL_GDD = CAPSTONE / "Starship Dispatch GDD" / "source" / "starship-dispatch-gdd-v1.5.md"


@pytest.fixture(scope="session")
def gdd():
    return GDD(REAL_GDD)


@pytest.fixture(scope="session")
def checklist(gdd):
    return load_checklist(gdd)


@pytest.fixture
def game(tmp_path):
    """A copy of the seed game in a temp folder. Tests never touch the real game."""
    target = tmp_path / "game"
    shutil.copytree(SEED_GAME, target, ignore=shutil.ignore_patterns("build", ".gradle", ".kotlin", ".idea"))
    return target


def fake_test_runner(root: Path, module: str) -> TestRun:
    """Stands in for Gradle: every test class in the module 'runs'. A test file containing
    "not F" fails (the fake client's broken first attempt); "COMPILE_ERROR" anywhere breaks the build."""
    snap = scan(root)
    files = [f for f in snap.files if f.module == module]
    texts = {f.path: (root / f.path).read_text(encoding="utf-8") for f in files}
    if any("COMPILE_ERROR" in t for t in texts.values()):
        return TestRun(module, build_ok=False, output="e: Unresolved reference COMPILE_ERROR")
    classes, failures = {}, []
    for f in files:
        if f.is_test:
            for t in f.types:
                bad = '"not F' in texts[f.path] or "FAIL_ME" in texts[f.path]
                classes[t] = (1, 1 if bad else 0)
                if bad:
                    failures.append(f"{t}.placeholder: expected something else")
    return TestRun(module, build_ok=True, classes=classes, failures=failures)
