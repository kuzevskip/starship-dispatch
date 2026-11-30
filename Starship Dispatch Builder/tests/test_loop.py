"""The whole loop on a temp copy of the game, with the fake API and a fake test runner (no Gradle)."""
import json
import shutil

import pytest

from builder.agents import Runner
from builder.fake_client import FakeClient
from builder.loop import Blackboard, Builder, Settings
from builder.state import State
from conftest import ROOT, fake_test_runner

INSTRUCTIONS = (ROOT / "prompts" / "builder.md").read_text()


def approve_all(*_):
    return "y"


def make(game, gdd, checklist, tmp_path, client=None, approve=approve_all, **settings):
    lines = []
    b = Builder(game, gdd, checklist, Runner(client or FakeClient(), "claude-opus-5-5"),
                State(tmp_path / "STATE.md"), INSTRUCTIONS, Settings(commit=False, **settings), approve,
                test_runner=fake_test_runner, board=Blackboard(lines.append))
    return b, lines


def test_builds_the_top_feature_after_one_retry(game, gdd, checklist, tmp_path):
    client = FakeClient()
    b, lines = make(game, gdd, checklist, tmp_path, client)
    out = b.run()
    assert out.built == ["F08"] and out.failed == []
    assert len(client.calls) == 2
    retry = json.loads(client.calls[1]["messages"][0]["content"])
    assert "CrewMemoryTest" in retry["previous_attempt"]["error"]
    assert (game / "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/dryrun/CrewMemory.kt").exists()
    assert "--max-features" in out.reason
    state = State.load(tmp_path / "STATE.md")
    assert state.built[0][0] == "F08" and state.questions and state.decisions[0][1] == "F08"


def test_rescans_after_each_feature(game, gdd, checklist, tmp_path):
    b, _ = make(game, gdd, checklist, tmp_path, FakeClient(fail_first=False), max_features=3)
    assert b.run().built == ["F08", "F16", "F04"]


class AlwaysFails(FakeClient):
    def _stream(self, **params):
        stream = super()._stream(**params)
        data = json.loads(stream.response.content[0].text)
        for f in data["files"]:
            f["content"] += "\n// FAIL_ME\n"
        stream.response.content[0].text = json.dumps(data)
        return stream


def test_failed_feature_is_undone_recorded_and_skipped(game, gdd, checklist, tmp_path):
    before = sorted(p.relative_to(game) for p in game.rglob("*.kt"))
    b, lines = make(game, gdd, checklist, tmp_path, AlwaysFails(), max_features=1, budget_usd=100)
    out = b.run()
    assert "F08" in out.failed
    assert sorted(p.relative_to(game) for p in game.rglob("*.kt")) == before
    assert State.load(tmp_path / "STATE.md").failures()["F08"] == 1
    # After F08 failed, the loop went on to the next feature instead of retrying F08 forever.
    assert out.failed[:2] == ["F08", "F16"]


def test_regression_in_another_test_is_rejected(game, gdd, checklist, tmp_path):
    class BreaksSafety(FakeClient):
        def _files(self, feature, context, failing):
            files = super()._files(feature, context, False)
            files.append({"path": "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheck.kt",
                          "content": "package x\nobject SafetyCheck\n"})
            return files

    def runner(root, module):
        run = fake_test_runner(root, module)
        if "package x" in (root / "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheck.kt").read_text():
            run.classes["SafetyCheckTest"] = (8, 8)
        return run

    original = (game / "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheck.kt").read_text()
    b, lines = make(game, gdd, checklist, tmp_path, BreaksSafety(), max_features=1)
    b.test_runner = runner
    b.settings.attempts_per_feature = 1
    out = b.run()
    assert out.failed[0] == "F08"
    assert any("passed before now fail: SafetyCheckTest" in line for line in lines)
    assert (game / "core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheck.kt").read_text() == original


def test_developer_can_skip_or_quit(game, gdd, checklist, tmp_path):
    answers = iter(["n", "q"])
    client = FakeClient()
    b, _ = make(game, gdd, checklist, tmp_path, client, approve=lambda *_: next(answers))
    out = b.run()
    assert out.built == [] and client.calls == []
    assert out.reason == "stopped by the developer"
    decisions = State.load(tmp_path / "STATE.md").decisions
    assert [(d[1], d[4]) for d in decisions] == [("F08", "skipped by developer"), ("F16", "stopped by developer")]


def test_budget_stops_before_a_call(game, gdd, checklist, tmp_path):
    client = FakeClient()
    b, _ = make(game, gdd, checklist, tmp_path, client, budget_usd=0.05)
    out = b.run()
    assert client.calls == [] and out.reason.startswith("budget")


def test_broken_build_stops_before_anything(game, gdd, checklist, tmp_path):
    (game / "core/domain/src/commonMain/kotlin/Broken.kt").write_text("COMPILE_ERROR")
    client = FakeClient()
    b, _ = make(game, gdd, checklist, tmp_path, client)
    out = b.run()
    assert client.calls == [] and "doesn't build" in out.reason


def test_unsafe_reply_is_rejected_and_retried(game, gdd, checklist, tmp_path):
    class Escapes(FakeClient):
        def _files(self, feature, context, failing):
            if len(self.calls) == 1:
                return [{"path": "../outside.kt", "content": "x"}]
            return super()._files(feature, context, False)

    b, lines = make(game, gdd, checklist, tmp_path, Escapes())
    assert b.run().built == ["F08"]
    assert any("outside the game project" in line for line in lines)
    assert not (game.parent / "outside.kt").exists()


@pytest.mark.skipif(shutil.which("java") is None, reason="needs a JDK for Gradle")
def test_real_gradle_end_to_end(game, gdd, checklist, tmp_path):
    """One real Gradle run on the temp copy: the fake's failing first attempt, then success."""
    lines = []
    b = Builder(game, gdd, checklist, Runner(FakeClient(), "claude-opus-5-5"), State(tmp_path / "S.md"),
                INSTRUCTIONS, Settings(commit=False), approve_all, board=Blackboard(lines.append))
    out = b.run()
    assert out.built == ["F08"], "\n".join(lines)
    assert any("CrewMemoryTest: 1 of 1 tests fail" in line for line in lines)


def test_every_request_and_reply_is_saved_before_writing(game, gdd, checklist, tmp_path):
    logs = tmp_path / "runs"
    b, lines = make(game, gdd, checklist, tmp_path, log_dir=logs)
    b.run()
    names = sorted(p.name for p in logs.iterdir())
    assert names == ["F08-attempt1-reply.md", "F08-attempt1-request.md", "F08-attempt1-result.md",
                     "F08-attempt2-reply.md", "F08-attempt2-request.md", "F08-attempt2-result.md"]
    request = (logs / "F08-attempt2-request.md").read_text()
    assert "### A.7 Memory Types" in request and "object SafetyCheck" in request
    assert '"previous_attempt"' in request and "You are the Builder" in request
    assert "object CrewMemory" in (logs / "F08-attempt1-reply.md").read_text()
    assert "Undone" in (logs / "F08-attempt1-result.md").read_text()
    assert "Kept" in (logs / "F08-attempt2-result.md").read_text()
    order = [l for l in lines if "reply saved before writing" in l or l.strip().startswith("created ")]
    assert "reply saved" in order[0]   # logged before any file was created


def test_state_file_holds_relative_paths_only(game, gdd, checklist, tmp_path):
    b, _ = make(game, gdd, checklist, tmp_path, log_dir=tmp_path / "runs" / "now")
    b.run()
    text = (tmp_path / "STATE.md").read_text()
    assert "- **Game:** game" in text and "- **Prompts and replies of the last run:** runs/now" in text
    assert str(tmp_path) not in text


# --- Assignment 5 feedback: contract sections in every brief; several features in one approved run ----------

def test_every_brief_includes_the_contract_sections_once(game, gdd, checklist):
    from builder import writer
    snap = __import__("builder.scan", fromlist=["scan"]).scan(game)
    f16 = writer.build_context(checklist["F16"], checklist, gdd, snap)      # its row cites 2.10, A.9 only
    for sid in ("B.1", "B.2", "B.3", "B.4", "B.5"):
        assert f16.count(gdd.section(sid).text) == 1, sid
    assert "Contract sections (GDD Appendix B)" in f16
    f08 = writer.build_context(checklist["F08"], checklist, gdd, snap)      # cites B.1 and B.2 itself
    assert f08.count(gdd.section("B.2").text) == 1
    assert writer.contract_sections(gdd, checklist["F08"].gdd_refs) == ["B.3", "B.4", "B.5"]


def make_planned(game, gdd, checklist, tmp_path, plan_answer, client=None, **settings):
    asked, per_feature = [], []

    def approve_plan(planned, budget):
        asked.append([p.feature.id for p in planned])
        return plan_answer

    def approve(feature, *_):
        per_feature.append(feature.id)
        return "y"

    lines = []
    b = Builder(game, gdd, checklist, Runner(client or FakeClient(fail_first=False), "claude-opus-5-5"),
                State(tmp_path / "STATE.md"), INSTRUCTIONS, Settings(commit=False, **settings), approve,
                test_runner=fake_test_runner, board=Blackboard(lines.append), approve_plan=approve_plan)
    return b, asked, per_feature, lines


def test_a_planned_run_is_approved_once_and_builds_the_plan(game, gdd, checklist, tmp_path):
    b, asked, per_feature, lines = make_planned(game, gdd, checklist, tmp_path, "y", max_features=3, budget_usd=100)
    out = b.run()
    assert len(asked) == 1 and len(asked[0]) == 3          # one question, naming three features
    assert per_feature == []                                # no per-feature questions after that
    assert out.built == asked[0]
    assert any("Plan for this run: 3 feature(s)" in line for line in lines)
    state = (tmp_path / "STATE.md").read_text()
    assert "Plan: " + ", ".join(asked[0]) in state and "developer, run plan" in state


def test_a_planned_run_only_builds_what_was_approved(game, gdd, checklist, tmp_path):
    # At the start: F08 145, F16 100, F04 95, F06 80, ... Building F08 unblocks F09 (95), which a fresh ranking
    # would pick before F06. The approved plan holds: F06 is built, F09 isn't.
    b, asked, _, _ = make_planned(game, gdd, checklist, tmp_path, "y", max_features=4, budget_usd=100)
    out = b.run()
    assert asked == [["F08", "F16", "F04", "F06"]]
    assert out.built == ["F08", "F16", "F04", "F06"]


def test_one_at_a_time_falls_back_to_asking_per_feature(game, gdd, checklist, tmp_path):
    b, asked, per_feature, _ = make_planned(game, gdd, checklist, tmp_path, "o", max_features=2, budget_usd=100)
    out = b.run()
    assert len(asked) == 1 and per_feature == out.built and len(out.built) == 2


def test_quitting_the_plan_builds_nothing(game, gdd, checklist, tmp_path):
    b, _, per_feature, _ = make_planned(game, gdd, checklist, tmp_path, "q", max_features=3)
    out = b.run()
    assert out.built == [] and per_feature == [] and "plan not approved" in out.reason


def test_a_planned_run_stops_when_a_feature_raises_design_questions(game, gdd, checklist, tmp_path):
    # The default fake asks one design question in its first (failing) reply.
    b, asked, _, _ = make_planned(game, gdd, checklist, tmp_path, "y", client=FakeClient(), max_features=3, budget_usd=100)
    out = b.run()
    assert out.built == asked[0][:1]
    assert "raised 1 design question" in out.reason


def test_a_planned_run_stops_when_a_feature_fails(game, gdd, checklist, tmp_path):
    b, asked, _, _ = make_planned(game, gdd, checklist, tmp_path, "y", client=AlwaysFails(), max_features=3, budget_usd=100)
    out = b.run()
    assert out.built == [] and out.failed == asked[0][:1]
    assert "rest of the plan wasn't started" in out.reason


def test_every_brief_includes_the_sections_its_dependencies_cite(game, gdd, checklist):
    from builder import writer
    snap = __import__("builder.scan", fromlist=["scan"]).scan(game)
    f10 = checklist["F10"]                         # cites 3.5; depends on F09, which cites A.5 and 3.2
    assert writer.dependency_sections(f10, checklist)[:2] == ["A.5", "3.2"]   # F09 first, then its own dependencies
    brief = writer.build_context(f10, checklist, gdd, snap)
    assert brief.count(gdd.section("A.5").text) == 1 and brief.count(gdd.section("3.5").text) == 1
    # A section the feature cites itself, or an Appendix B section, isn't repeated.
    f08 = checklist["F08"]                         # cites A.7, 3.3, 2.6, B.1, B.2; depends on F01 (2.5–2.8, A.2)
    deps = writer.dependency_sections(f08, checklist)
    assert "2.6" not in deps and not any(s.startswith("B.") for s in deps)


# --- A failure carries into the next run -------------------------------------------------------------------

def test_a_budget_stop_keeps_the_attempts_real_error(game, gdd, checklist, tmp_path):
    b, _ = make(game, gdd, checklist, tmp_path, AlwaysFails(), max_features=1, budget_usd=100)
    calls = {"n": 0}
    real = b.affordable

    def affordable(estimate):            # checked when picking the feature (fits), then before the retry (doesn't)
        calls["n"] += 1
        return real(estimate) if calls["n"] <= 1 else (setattr(b.outcome, "reason", "budget: no room") or False)
    b.affordable = affordable
    out = b.run()
    assert out.failed == ["F08"]
    error = State.load(tmp_path / "STATE.md").failed["F08"][1]
    assert "CrewMemoryTest" in error and "The retry wasn't made: budget" in error


def test_the_next_run_starts_from_an_earlier_runs_error(game, gdd, checklist, tmp_path):
    state = State(tmp_path / "STATE.md")
    state.record_failed("F08", "The feature isn't done: CrewMemoryTest: expected:<134> but was:<200>")
    state.save()
    client = FakeClient(fail_first=False)
    lines = []
    b = Builder(game, gdd, checklist, Runner(client, "claude-opus-5-5"), State.load(tmp_path / "STATE.md"),
                INSTRUCTIONS, Settings(commit=False, budget_usd=100), approve_all,
                test_runner=fake_test_runner, board=Blackboard(lines.append))
    out = b.run()
    first = json.loads(client.calls[0]["messages"][0]["content"])
    assert "expected:<134> but was:<200>" in first["previous_attempt"]["error"]
    assert "earlier run" in first["previous_attempt"]["error"]
    assert any("carrying the error from an earlier run" in line for line in lines)
    assert out.built == ["F08"]


def test_a_brief_includes_the_sections_of_dependencies_of_dependencies(game, gdd, checklist):
    from builder import writer
    f14 = checklist["F14"]                         # F14 → F13 → F10 → F09, which cites A.5
    assert "F09" not in f14.deps and "F09" in writer.dependency_features(f14, checklist)
    assert "A.5" in writer.dependency_sections(f14, checklist)
    # Nearest first: F13's own sections come before F09's.
    deps = writer.dependency_sections(f14, checklist)
    assert deps.index(checklist["F13"].gdd_refs[0]) < deps.index("A.5")
