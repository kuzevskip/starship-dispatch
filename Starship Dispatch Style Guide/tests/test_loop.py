"""The Generate → Evaluate → Refine loop, on the fake API."""
import json
import shutil

import jsonschema
import pytest

import run_style_guide
from styleguide.agents import Runner
from styleguide.fake_client import FakeClient
from styleguide.items import Line, audit_items, memory_items
from styleguide.loop import BudgetReached, Loop
from conftest import ROOT


@pytest.fixture
def loop(guide, tmp_path):
    return Loop(guide, Runner(FakeClient(), "claude-sonnet-5-5"), tmp_path / "run", ROOT / ".claude" / "agents",
                log=lambda *_: None)


def _line(guide, lid="CREWMATE_DIED_AFTER_MY_DECISION.crewScreen") -> Line:
    return next(x for x in memory_items(guide.gdd) if x.id == lid)


GOOD = "{crewmate} died at the {hazard}. I pushed us deeper."
FULL = {"world": 24, "voice": 23, "form": 24, "fit": 23}     # 94


def test_score_is_the_evaluator_total_minus_20_per_code_violation(loop, guide):
    ev = loop.score(_line(guide), GOOD, {"scores": FULL, "violations": [], "reason": "fine"})
    assert (ev.score, ev.passed) == (94, True)
    # A pronoun instead of {crewmate}: two code violations (missing placeholder, pronoun)
    ev = loop.score(_line(guide), "She died at the {hazard}. I pushed us deeper.", {"scores": FULL, "violations": []})
    assert ev.score == 94 - 2 * 20 and not ev.passed
    assert {v["by"] for v in ev.violations} == {"code"}


def test_a_minor_violation_can_pass_but_a_major_one_cannot(loop, guide):
    minor = {"rule": "2.14 T1", "quote": "deeper", "severity": "minor", "problem": "p", "fix": "f"}
    assert loop.score(_line(guide), GOOD, {"scores": FULL, "violations": [minor]}).passed
    major = {**minor, "severity": "major"}
    assert not loop.score(_line(guide), GOOD, {"scores": FULL, "violations": [major]}).passed


def test_code_drops_evaluator_claims_it_cannot_verify(loop, guide):
    review = {"scores": FULL, "violations": [
        {"rule": "2.14 G4", "quote": "dropship", "severity": "major", "problem": "p", "fix": "f"},   # not in the line
        {"rule": "2.14 Z9", "quote": "deeper", "severity": "major", "problem": "p", "fix": "f"},     # no such rule
        {"rule": "W8", "quote": "pushed us deeper", "severity": "minor", "problem": "p", "fix": "f"},  # short id is fine
        {"rule": "2.9", "quote": "died", "severity": "minor", "problem": "p", "fix": "f"},           # a GDD fact section
    ]}
    ev = loop.score(_line(guide), GOOD, review)
    assert [d["droppedBecause"] for d in ev.dropped] == ["quotes words that aren't in the line",
                                                        "cites a rule that isn't in the style guide"]
    assert [v["rule"] for v in ev.violations] == ["2.14 W8", "2.9"]
    assert ev.passed


def test_scores_are_clamped_to_the_rubric(loop, guide):
    ev = loop.score(_line(guide), GOOD, {"scores": {"world": 99, "voice": -5, "form": 25, "fit": 25}, "violations": []})
    assert ev.scores == {"world": 25, "voice": 0, "form": 25, "fit": 25}


def test_the_loop_fixes_what_it_can_and_escalates_after_three_passes(loop, guide):
    outcomes = {o.line.id: o for o in loop.run(memory_items(guide.gdd))}
    # Code caught a pronoun; the Refiner fixed it in pass 1.
    fixed = outcomes["MY_DISOBEDIENCE_HURT_CREWMATE.crewScreen"]
    assert fixed.status == "fixed in pass 1"
    assert "{crewmate} got hurt" in fixed.final.text
    assert fixed.edit_size() < 0.3            # a targeted edit, not a rewrite
    # The Evaluator caught an invented injury detail; the Refiner cut it.
    assert outcomes["HURT_BY_CREWMATE_PUSH.crewScreen"].final.text == "I was hurt at the {hazard} because {leader} pushed deeper."
    # The fake Refiner never fixes the sentimental line: the circuit breaker stops after pass 3.
    esc = outcomes["PROTECTED_BY.crewScreen"]
    assert esc.status == "escalated"
    assert [a.pass_no for a in esc.attempts] == [0, 1, 2, 3]
    assert "2.14 T1" in esc.escalation["problem"]
    assert outcomes["CREWMATE_DIED_AFTER_MY_DECISION.crewScreen"].status == "passed first time"


def test_the_refiner_gets_the_reason_violations_and_earlier_attempts(loop, guide, tmp_path):
    loop.run(memory_items(guide.gdd))
    calls = sorted((tmp_path / "run" / "calls").glob("*-refiner.json"))
    assert len(calls) == 3
    last = json.loads(calls[-1].read_text())["request"]
    assert last["pass"].startswith("Pass 3 of 3")
    entry = last["lines"][0]
    assert entry["lineId"] == "PROTECTED_BY.crewScreen"
    assert entry["violations"][0]["rule"] == "2.14 T1" and entry["violations"][0]["quote"]
    assert len(entry["previousAttempts"]) == 2


def test_every_request_and_reply_is_saved(loop, guide, tmp_path):
    loop.run(memory_items(guide.gdd)[:2])
    files = sorted((tmp_path / "run" / "calls").iterdir())
    assert files and all("reply" in json.loads(f.read_text()) for f in files)
    assert (tmp_path / "run" / "context.md").read_text().startswith("# Starship Dispatch style guide")


def test_the_budget_cap_stops_the_loop_before_the_next_call(guide, tmp_path):
    loop = Loop(guide, Runner(FakeClient(), "claude-sonnet-5-5"), tmp_path / "run", ROOT / ".claude" / "agents",
                cap_usd=0.0, log=lambda *_: None)
    with pytest.raises(BudgetReached):
        loop.run(memory_items(guide.gdd))


def test_the_audit_fixes_the_weak_hazard_lines_assignment_4_admitted_to(loop, guide):
    lines = audit_items(ROOT / "audit-input", guide.facts)
    outcomes = {o.line.id: o for o in loop.run(lines)}
    assert outcomes["hazard:rich_deep_vein.failed"].final.text.endswith("that share of the cargo was lost.")
    assert "shuttle" not in outcomes["hazard:derelict_cargo_pod.passed"].final.text
    assert outcomes["hazard:cave_in.setup"].status == "passed first time"


def test_a_dry_run_writes_valid_files_and_leaves_the_published_output_alone(tmp_path):
    assert run_style_guide.main(["--dry-run", "--out", str(tmp_path)]) == 0
    runs = list((tmp_path / "dry-run").iterdir())
    assert len(runs) == 1
    run = runs[0]
    assert sorted(p.name for p in tmp_path.iterdir()) == ["dry-run"]     # nothing published
    memory = json.loads((run / "memory-lines.json").read_text())
    jsonschema.validate(memory, json.loads((ROOT / "schemas" / "memory-lines.schema.json").read_text()))
    assert len(memory["lines"]) == 13          # the escalated line is left out
    assert not any(x["memoryType"] == "PROTECTED_BY" and x["view"] == "crewScreen" for x in memory["lines"])
    # The fixed audit files keep everything except the fixed lines.
    before = json.loads((ROOT / "audit-input" / "crew-lines.json").read_text())
    after = json.loads((run / "audit" / "crew-lines.json").read_text())
    assert [x["text"] for x in before["lines"]] == [x["text"] for x in after["lines"]]
    report = (run / "run-report.md").read_text()
    for heading in ("## Summary", "## What the loop caught and fixed", "## Escalated to the developer",
                    "## Evaluator claims code rejected", "## Open questions"):
        assert heading in report
    assert "event:E3.intro" in report        # the dropped claim is shown


def test_a_real_run_needs_a_cap(capsys):
    with pytest.raises(SystemExit):
        run_style_guide.main([])
    assert "--cap" in capsys.readouterr().err


def test_guide_only_writes_the_style_guide(tmp_path):
    assert run_style_guide.main(["--guide-only", "--out", str(tmp_path)]) == 0
    data = json.loads((tmp_path / "style-guide.json").read_text())
    assert len(data["rules"]) == 30 and data["gddVersion"] == "1.5"


def test_the_w8_rulings_come_from_the_gdd_and_the_open_question_is_listed(guide):
    assert guide.gdd.version == "1.5"
    assert "In hazard text, sensory detail means what the hazard itself looks" in guide.rules["2.14 W8"].text
    assert "Developer ruling" not in guide.rules["2.14 W8"].text      # no longer patched on by code
    text = guide.prompt_text()
    assert "## Undecided (don't score these either way)" in text
    assert "Captain's order in force" in text


def test_the_evaluator_sees_the_other_lines_in_the_same_slot(loop, guide, tmp_path):
    lines = [x for x in audit_items(ROOT / "audit-input", guide.facts) if x.id.startswith("crew:")]
    loop.run(lines)
    entries = [e for f in sorted((tmp_path / "run" / "calls").glob("*-evaluator.json"))
               for e in json.loads(f.read_text())["request"]["lines"]]
    entry = next(e for e in entries if e["lineId"] == "crew:vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION")
    others = entry["otherLinesInThisSlot"]
    assert entry["text"] not in others
    assert any("{crewmate}" in t for t in others) and len(others) >= 3   # the other crew's quotes for this memory


def test_the_opportunity_failure_ruling_is_part_of_w8(guide):
    assert "A failed Opportunity hazard line names no cause" in guide.rules["2.14 W8"].text


def test_a_run_on_a_few_lines_still_sees_and_checks_the_whole_slot(loop, guide, tmp_path):
    every = [x for x in audit_items(ROOT / "audit-input", guide.facts) if x.id.startswith("crew:")]
    kade = next(x for x in every if x.id == "crew:kade.memory.CREWMATE_DIED_AFTER_MY_DECISION")
    kade.text = "{crewmate} died on a push I voted for. Abort, Captain. Turn us back."    # run 2's fix
    loop.run([kade], context=every)
    request = json.loads(next((tmp_path / "run" / "calls").glob("*-evaluator.json")).read_text())["request"]
    entry = request["lines"][0]
    assert [e["lineId"] for e in request["lines"]] == [kade.id]      # only the chosen line is evaluated
    assert "{crewmate} died on a push I voted for. The math changed." in entry["otherLinesInThisSlot"]
    first = loop.score(kade, kade.text, {"scores": FULL, "violations": [], "reason": ""})
    assert [v["rule"] for v in first.violations] == ["1.4"] and not first.passed


def _event_line(guide) -> Line:
    """E3's hold result: "The helm held course and the ion current passed by. Wayfarer's drive stayed even." """
    return next(x for x in audit_items(ROOT / "audit-input", guide.facts)
                if x.kind == "event_result" and "Wayfarer's" in (x.text or ""))


def test_a_w6_claim_against_the_ship_name_itself_is_dropped(loop, guide):
    line = _event_line(guide)
    misread = {"rule": "2.14 W6", "quote": "Wayfarer", "severity": "major", "problem": "p", "fix": "say 'the ship'"}
    ev = loop.score(line, line.text, {"scores": FULL, "violations": [misread, {**misread, "quote": "Wayfarer's"}]})
    assert [d["droppedBecause"] for d in ev.dropped] == ["W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out"] * 2
    assert ev.passed
    # A real W6 violation still stands.
    real = {**misread, "quote": "the Wayfarer"}
    text = line.text.replace("Wayfarer", "the Wayfarer", 1)
    assert not loop.score(line, text, {"scores": FULL, "violations": [real]}).passed


def test_a_fix_that_drops_the_ship_name_fails_and_goes_back_to_the_refiner(loop, guide):
    line = _event_line(guide)
    dropped = line.text.replace("Wayfarer", "the ship")
    ev = loop.score(line, dropped, {"scores": FULL, "violations": []}, pass_no=1)
    assert not ev.passed
    guard = next(v for v in ev.violations if v["rule"] == "2.14 W6")
    assert guard["by"] == "code" and "before it was refined" in guard["problem"]
    assert guard["quote"] == "the ship"           # the words to replace (a quote-less message misled the Refiner)


def test_a_rerun_from_later_fixes_restores_the_ship_name(tmp_path, monkeypatch):
    """Run 2 published 8 event lines that said "the ship" for "Wayfarer". A rerun from those fixes compares with
    the shipped text, so those lines fail on the first evaluation and go to the Refiner; the other lines stay as
    fixed. Run 6 has since fixed output/audit, so the test makes its own copy with run 2's two lines."""
    out = tmp_path / "out"
    fixes = tmp_path / "fixes"
    shutil.copytree(ROOT / "output" / "audit", fixes)
    events = json.loads((fixes / "sector-events.json").read_text(encoding="utf-8"))
    run2 = {("E2", "C"): "The crew left the frigate where it lay. The ship turned away, and the wreck fell behind.",
            ("E3", "B"): "The ship held course and the ion current passed by."}
    for e in events["events"]:
        for c in e["choices"]:
            if (e["id"], c["key"]) in run2:
                c["result"]["text"] = run2[(e["id"], c["key"])]
    (fixes / "sector-events.json").write_text(json.dumps(events, indent=2), encoding="utf-8")
    seen = {}
    real_score = Loop.score

    def spy(self, line, text, review, pass_no=0, changed=""):
        ev = real_score(self, line, text, review, pass_no, changed)
        if pass_no == 0:
            seen[line.id] = any("before it was refined" in v["problem"] for v in ev.violations)
        return ev
    monkeypatch.setattr(Loop, "score", spy)
    ids = "event:E2.C.result,event:E3.B.result,event:E5.A.result"
    assert run_style_guide.main(["--dry-run", "--job", "audit", "--audit-from", str(fixes),
                                 "--lines", ids, "--out", str(out)]) == 0
    assert seen == {"event:E2.C.result": True, "event:E3.B.result": True, "event:E5.A.result": False}
