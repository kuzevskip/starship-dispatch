import pytest

from builder import writer
from builder.scan import scan
from builder.state import State

OK = "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/New.kt"
SAFETY_TEST = "core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheckTest.kt"


@pytest.mark.parametrize("path, message", [
    ("/etc/passwd.kt", "outside"),
    ("core/domain/src/../../../x.kt", "outside"),
    ("server/src/main/kotlin/A.kt", "under core/domain/src"),
    ("core/domain/build.gradle.kts", "under core/domain/src"),
    ("core/domain/src/commonMain/kotlin/A.java", "under core/domain/src"),
    ("core/data/src/commonMain/kotlin/A.kt", "under core/domain/src"),
    ("shared/src/commonMain/kotlin/A.kt", "under core/domain/src"),
    (SAFETY_TEST, "another feature's test"),
])
def test_unsafe_paths_are_rejected(path, message):
    with pytest.raises(writer.UnsafeWrite, match=message):
        writer.check_paths([{"path": path, "content": ""}], ["core/domain"], {SAFETY_TEST})


def test_empty_and_duplicate_replies_are_rejected():
    with pytest.raises(writer.UnsafeWrite, match="no files"):
        writer.check_paths([], ["core/domain"])
    with pytest.raises(writer.UnsafeWrite, match="twice"):
        writer.check_paths([{"path": OK, "content": ""}, {"path": OK, "content": ""}], ["core/domain"])


def test_protected_tests_are_every_other_features_tests(checklist, game):
    assert writer.protected_tests(scan(game), checklist["F08"]) == {SAFETY_TEST}
    assert writer.protected_tests(scan(game), checklist["F02"]) == set()


def test_undo_restores_changed_files_and_removes_new_ones(game):
    existing = "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Crew.kt"
    original = (game / existing).read_text()
    new = "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/fresh/deep/New.kt"
    written = writer.write_files(game, [{"path": existing, "content": "changed"},
                                        {"path": new, "content": "object New"}], ["core/domain"])
    assert (game / existing).read_text() == "changed" and (game / new).exists()
    writer.undo(game, written)
    assert (game / existing).read_text() == original
    assert not (game / new).exists() and not (game / new).parent.parent.exists()


def test_context_holds_cited_sections_and_existing_code(checklist, gdd, game):
    ctx = writer.build_context(checklist["F08"], checklist, gdd, scan(game))
    assert "### A.7 Memory Types" in ctx and "### 3.3 Crew Memory (Rules)" in ctx
    assert "object SafetyCheck" in ctx and "F01 Core data models" in ctx


def test_state_round_trip(tmp_path):
    path = tmp_path / "BUILDER_STATE.md"
    s = State(path)
    s.record_built("F08", "abc1234", ["a.kt"])
    s.record_failed("F16", "e: Unresolved reference | pipe")
    s.record_failed("F16", "second error")
    s.record_questions("F08", ["A.7: what about X?"])
    s.record_decision("F08", 145, "tier Never cut +50", "developer")
    s.record_run("real", ["F08"], ["F16"], 0.42, "limit")
    s.save()
    loaded = State.load(path)
    assert loaded.failures() == {"F16": 2}
    assert loaded.failed["F16"][1] == "second error"
    assert loaded.built[0][:2] == ["F08", "abc1234"]
    assert loaded.questions[0][2] == "A.7: what about X?"
    assert loaded.decisions[0][1] == "F08" and loaded.runs[0][4] == "$0.42"


def test_deleting_a_failed_row_resets_the_penalty(tmp_path):
    path = tmp_path / "BUILDER_STATE.md"
    s = State(path)
    s.record_failed("F16", "x")
    s.save()
    text = path.read_text()
    path.write_text("\n".join(line for line in text.splitlines() if not line.startswith("| F16")))
    assert State.load(path).failures() == {}


def test_success_clears_earlier_failures(tmp_path):
    s = State(tmp_path / "s.md")
    s.record_failed("F08", "x")
    s.record_built("F08", "", ["a.kt"])
    assert s.failures() == {}
