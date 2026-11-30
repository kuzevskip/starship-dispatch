"""The whole pipeline, run offline with the fake API: the consistency loop and failure handling."""
import json

import httpx2
import anthropic
import pytest

from game.loader import load_content
from pipeline.agents import FatalAPIError, Runner
from pipeline.checks import shared_phrase
from pipeline.fake_client import TAGS, FakeClient, demo_script, reply
from pipeline.gdd import GDD
from pipeline.pipeline import Pipeline, load_agents
from tests.conftest import GDD_PATH, ROOT

URL = "https://api.anthropic.com/v1/messages"


def api_error(cls, status):
    return cls("simulated", response=httpx2.Response(status, request=httpx2.Request("POST", URL)), body=None)


def make(out_dir, script=None):
    runner = Runner(client=FakeClient(script), model="dry-run")
    return Pipeline(runner, GDD(GDD_PATH), load_agents(ROOT / ".claude" / "agents"), out_dir, log=lambda m: None)


@pytest.fixture(scope="module")
def demo(tmp_path_factory):
    out = tmp_path_factory.mktemp("demo")
    pipeline = make(out)
    return out, pipeline.run()


def test_demo_run_completes_and_the_game_loads_it(demo):
    out, result = demo
    assert result.status == "complete" and result.published
    content = load_content(out)
    assert len(content.lines) == 29 and len(content.hazards) == 12 and len(content.events) == 6
    assert content.lines["okafor.backstory"]["provenance"] == "gdd-fixed"
    assert (out / "run-report.md").exists()


def test_every_check_catches_what_it_should(demo):
    _, r = demo
    crew, hazards, events = r.stats["crew"], r.stats["hazards"], r.stats["events"]
    assert crew.code_rejected == 4            # one line too long, three using "the Wayfarer"
    assert crew.writer_retries == 1           # asked again for the item with no valid candidate
    assert crew.blind_misread == 3            # Kade's push-deeper lines read as "Proceed"
    assert crew.approved_by_round == {1: 27, 2: 1}
    assert hazards.critic_failed == 3 and hazards.approved_by_round == {1: 47, 2: 1}
    assert events.review_retries >= 1         # a review citing "9.9" was rejected and redone
    assert events.defaults == 1               # E5.C failed all 3 rounds
    assert any("Voice sheets attempt 1 rejected" in d for d in r.decisions)


def test_items_with_no_passing_line_get_a_flagged_default(demo):
    out, _ = demo
    events = json.loads((out / "sector-events.json").read_text())
    e5c = next(e for e in events["events"] if e["id"] == "E5")["choices"][2]["result"]
    assert e5c == {"text": "Decline.", "provenance": "default-template", "loreVerified": False, "sources": []}
    report = (out / "run-report.md").read_text()
    assert "## Flagged for a human" in report and "E5.C.result" in report
    assert "### Critic (12)" in report and "### Blind Reader (3)" in report


def test_chosen_lines_carry_their_critic_citations(demo):
    out, _ = demo
    hazards = json.loads((out / "hazard-text.json").read_text())
    setup = hazards["hazards"][0]["setup"]
    assert setup["provenance"] == "ai-generated" and setup["loreVerified"] and setup["sources"] == ["2.7", "2.14 G2"]


def test_crew_lines_from_different_speakers_cannot_share_a_phrase(tmp_path):
    """Every speaker's first refusal candidate uses the same frame; only the first speaker may keep it."""
    def templated(agent, job, payload, count):
        data = demo_script(agent, job, payload, count)
        if agent == "writer" and job == "crew":
            for entry in data["items"]:
                if entry["itemId"].endswith(".refusal"):
                    speaker = entry["itemId"].split(".")[0]
                    entry["candidates"][0] = {"tone": "blunt", "text": f"I'm not with {{crewmate}} on this. {TAGS[speaker]}."}
        return data

    out = tmp_path / "out"
    assert make(out, templated).run().status == "complete"
    refusals = [l["text"] for l in json.loads((out / "crew-lines.json").read_text())["lines"] if l["kind"] == "refusal"]
    assert sum(t.startswith("I'm not with") for t in refusals) == 1
    assert all(shared_phrase(a, b) is None for i, a in enumerate(refusals) for b in refusals[i + 1:])


def test_a_fatal_error_leaves_the_last_good_output_alone(tmp_path):
    out = tmp_path / "out"
    assert make(out).run().status == "complete"
    before = {p.name: p.read_text() for p in out.glob("*.*")}

    def broken(agent, job, payload, count):
        if agent == "writer":
            raise api_error(anthropic.AuthenticationError, 401)
        return demo_script(agent, job, payload, count)

    pipeline = make(out, broken)
    with pytest.raises(FatalAPIError):
        pipeline.run()
    result = pipeline.abort("Stopped: key rejected")
    assert result.status == "aborted"
    assert {p.name: p.read_text() for p in out.glob("*.*")} == before
    assert "aborted" in (pipeline.run_dir / "run-report.md").read_text()


@pytest.mark.parametrize("failure", ["rate_limit", "max_tokens", "refusal"])
def test_recoverable_failures_are_retried(tmp_path, failure):
    def flaky(agent, job, payload, count):
        if agent == "critic" and job == "hazards" and count == 1:
            if failure == "rate_limit":
                raise api_error(anthropic.RateLimitError, 429)
            return reply({}, stop_reason=failure)
        return demo_script(agent, job, payload, count)

    pipeline = make(tmp_path / "out", flaky)
    result = pipeline.run()
    assert result.status == "complete"
    assert pipeline.runner.usage["critic"].failed_attempts >= 1


def test_files_are_not_published_if_the_game_loader_rejects_them(tmp_path, monkeypatch):
    monkeypatch.setattr("pipeline.pipeline.validate_documents", lambda *docs: ["simulated loader problem"])
    out = tmp_path / "out"
    result = make(out).run()
    assert result.status == "rejected-by-loader" and not result.published
    assert not (out / "crew-lines.json").exists()
    assert "simulated loader problem" in (make(out).run_dir.parent / result.run_id / "run-report.md").read_text()
