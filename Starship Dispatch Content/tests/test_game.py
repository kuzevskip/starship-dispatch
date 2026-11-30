"""The game side: rules data vs the GDD, the content loader, the stub screens and the CLI."""
import copy
import json
import os
import subprocess
import sys

import pytest

from game import rules_data as R
from game.loader import ContentError, fill, load_content, validate_documents
from pipeline.agents import Runner
from pipeline.fake_client import FakeClient
from pipeline.gdd import GDD
from pipeline.pipeline import Pipeline, load_agents
from tests.conftest import GDD_PATH, ROOT


@pytest.fixture(scope="module")
def content_dir(tmp_path_factory):
    out = tmp_path_factory.mktemp("content")
    runner = Runner(client=FakeClient(), model="dry-run")
    Pipeline(runner, GDD(GDD_PATH), load_agents(ROOT / ".claude" / "agents"), out, log=lambda m: None).run()
    return out


@pytest.fixture()
def docs(content_dir):
    return {k: json.loads((content_dir / f).read_text()) for k, f in
            (("crew", "crew-lines.json"), ("hazards", "hazard-text.json"), ("events", "sector-events.json"))}


def test_rules_data_matches_the_gdd(facts):
    assert [(m["id"], m["class"], m["trait"], m["rank"], m["joins"], m["pronouns"]) for m in R.CREW] == \
           [(m.id, m.cls, m.trait, m.rank, m.joins, m.pronouns) for m in facts.crew]
    assert R.TRAIT_ACTIONS == {t: v["allowed_actions"] for t, v in facts.traits.items()}
    assert R.STRONG_MEMORIES == list(facts.strong_memories)
    assert R.TRAIT_MEMORIES == {t: v["memories"] for t, v in facts.traits.items()}
    assert R.HAZARDS == [{"id": h.id, "name": h.name, "category": h.category, "counteredBy": h.countered_by}
                         for h in facts.hazards]
    for rule, e in zip(R.EVENTS, facts.events):
        assert (rule["id"], rule["title"], bool(rule.get("pairEvent"))) == (e.id, e.title, e.pair_event)
        assert rule["choices"] == [{"key": c.key, "label": c.label, "effects": c.effects} for c in e.choices]
    assert all(R.LIMITS[k] == facts.limits[k] for k in R.LIMITS)


def test_loader_accepts_pipeline_output(content_dir):
    content = load_content(content_dir)
    assert content.crew_line("lin", "action", "abort")["speakerId"] == "lin"


@pytest.mark.parametrize("break_it, expected", [
    (lambda d: d["crew"]["lines"].pop(0), "no line reyes.action.push_deeper"),
    (lambda d: d["crew"]["lines"].append({**d["crew"]["lines"][2], "id": "okafor.action.abort", "speakerId": "okafor",
                                          "action": "abort"}), "can't abort"),
    (lambda d: d["crew"]["lines"][0].update(text="Deeper " * 20), "the limit is 80"),
    (lambda d: d["crew"]["lines"].append({**d["crew"]["lines"][3], "id": "lin.memory.MY_DISOBEDIENCE_HURT_CREWMATE",
                                          "speakerId": "lin", "memoryType": "MY_DISOBEDIENCE_HURT_CREWMATE"}),
     "can never form"),
    (lambda d: d["crew"]["lines"][0].update(text="Deeper, {captain}."), "can't fill {captain}"),
    (lambda d: d["hazards"]["hazards"][0]["failed"].update(text="Someone was hurt."), "missing {crewmate}"),
    (lambda d: d["events"]["events"][0]["choices"][0]["effects"].update(stormDelayHours=2), "effects differ"),
    (lambda d: d["events"]["events"][5]["intro"].update(text="Old grudge."), "missing {crewmateA}"),
    (lambda d: d["crew"]["lines"][0].update(provenance="made-up"), "crew-lines.json"),
])
def test_loader_rejects_broken_content(docs, break_it, expected):
    broken = copy.deepcopy(docs)
    break_it(broken)
    problems = validate_documents(broken["crew"], broken["hazards"], broken["events"])
    assert any(expected in p for p in problems), problems


def test_fill_replaces_placeholders_and_refuses_leftovers():
    assert fill("Not after {crewmate}.", crewmate="Reyes") == "Not after Reyes."
    with pytest.raises(ContentError):
        fill("{crewmateA} and {crewmateB}", crewmateA="Lin")


def run(*args, env=None):
    return subprocess.run([sys.executable, *args], cwd=ROOT, capture_output=True, text=True, env=env, timeout=120)


def test_stub_plays_the_tutorial_from_loaded_content(content_dir):
    done = run("play_stub.py", "--content", str(content_dir), "--tutorial", "--seed", "1", "--event", "E4",
               "--choice", "A")
    assert done.returncode == 0, done.stderr
    assert '"Not again. Not like Tomas."  [okafor.backstory]' in done.stdout
    assert "Acted against type — remembers Tomas" in done.stdout
    assert "{crewmate}" not in done.stdout


def test_stub_refuses_content_the_loader_rejects(tmp_path):
    done = run("play_stub.py", "--content", str(tmp_path))
    assert done.returncode == 1 and "Missing content file" in done.stderr


def test_cli_without_a_key_explains_and_changes_nothing():
    env = {k: v for k, v in os.environ.items() if k not in ("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN")}
    done = run("run_pipeline.py", env=env)
    assert done.returncode == 2
    assert "No API key found" in done.stderr and "--dry-run" in done.stderr
    assert "Traceback" not in done.stderr
