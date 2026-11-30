"""Tests the crew's coordination and failure handling with a fake API (no key, no cost)."""
import json
from pathlib import Path

import anthropic
import httpx2
import pytest
from jsonschema import Draft202012Validator

from crew.agents import FatalAPIError, Runner, load_agent
from crew.bridge import check_line
from crew.contracts import build_slots, final_schema
from crew.fake_client import FakeClient, demo_script, good_lines, good_reviews, good_voice, reply
from crew.pipeline import Crew, load_crew_agents

ROOT = Path(__file__).resolve().parent.parent
GAME = json.loads((ROOT / "game-data" / "crew.json").read_text(encoding="utf-8"))
URL = "https://api.anthropic.com/v1/messages"


def api_error(cls, status):
    return cls("simulated", response=httpx2.Response(status, request=httpx2.Request("POST", URL)), body=None)


def all_good(agent, payload, count):
    return reply({"voice": good_voice, "writer": good_lines, "reviewer": good_reviews}[agent](payload))


def run(script, tmp_path):
    client = FakeClient(script)
    runner = Runner(client=client, model="dry-run")
    crew = Crew(runner, GAME, load_crew_agents(ROOT / ".claude" / "agents"), tmp_path, log=lambda *_: None)
    result = crew.run()
    doc = json.loads((tmp_path / "crew-quotes.json").read_text(encoding="utf-8"))
    return result, doc, client


def payloads(client, schema_key):
    return [json.loads(c["messages"][0]["content"]) for c in client.calls
            if schema_key in c["output_config"]["format"]["schema"]["properties"]]


def test_required_lines_cover_every_crew_member():
    slots = build_slots(GAME)
    assert len(slots) == 32  # 14 actions + 12 strong memories + 6 refusals
    assert {s["speaker_id"] for s in slots} == {m["id"] for m in GAME["crew"]}
    # Each trait only gets lines for actions it's allowed to take.
    assert "okafor.action.abort" not in {s["slot_id"] for s in slots}
    assert "lin.action.push_deeper" not in {s["slot_id"] for s in slots}


def test_agent_files_use_the_subagent_format():
    for name in ("voice-designer", "line-writer", "line-reviewer"):
        agent = load_agent(ROOT / ".claude" / "agents" / f"{name}.md")
        assert agent.name == name and agent.description
        assert "Never invent design facts" in agent.system


def test_happy_path_writes_a_valid_game_file(tmp_path):
    result, doc, _ = run(all_good, tmp_path)
    assert result.status == "complete" and result.approved == 32
    assert len(doc["lines"]) == 33
    assert not list(Draft202012Validator(final_schema(GAME)).iter_errors(doc))
    backstory = next(l for l in doc["lines"] if l["slot_id"] == "okafor.backstory")
    assert backstory["line"] == "Not again. Not like Tomas." and backstory["provenance"] == "gdd-fixed"
    assert (tmp_path / "run-report.md").exists()


def test_every_agent_runs_in_order_with_its_input_ready(tmp_path):
    _, _, client = run(all_good, tmp_path)
    order = [next(iter(c["output_config"]["format"]["schema"]["properties"])) for c in client.calls]
    assert order == ["voice_sheets", "lines", "reviews"]
    writer_input = payloads(client, "lines")[0]["input"]
    assert len(writer_input["voice_sheets"]) == 6  # the Writer receives the Designer's output


def test_demo_script_self_corrects_at_every_stage(tmp_path):
    result, doc, _ = run(demo_script, tmp_path)
    assert result.status == "complete" and len(doc["lines"]) == 33
    stages = {d["stage"] for d in result.decisions}
    assert stages == {"bridge", "reviewer"}
    assert any(d["slot_id"] == "voice-sheets" for d in result.decisions)


def test_malformed_voice_sheets_get_the_error_back(tmp_path):
    _, _, client = run(demo_script, tmp_path)
    second_try = payloads(client, "voice_sheets")[1]
    assert "Missing voice sheet" in second_try["errors_to_fix"][0]
    assert "previous_reply" in second_try


def test_only_rejected_lines_are_sent_back(tmp_path):
    _, _, client = run(demo_script, tmp_path)
    writer_calls = payloads(client, "lines")
    assert len(writer_calls[0]["input"]["slots"]) == 32
    assert len(writer_calls[1]["input"]["slots"]) == 2
    assert len(writer_calls[2]["input"]["slots"]) == 1
    assert writer_calls[1]["input"]["revision_notes"]
    # Approved lines leave the active work but stay available for checking distinctness.
    assert len(payloads(client, "reviews")[1]["input"]["lines_to_review"]) == 1
    assert len(payloads(client, "reviews")[1]["input"]["approved_lines"]) == 31


def test_a_line_that_never_passes_gets_a_flagged_default(tmp_path):
    def script(agent, payload, count):
        if agent == "reviewer":
            data = good_reviews(payload)
            for review in data["reviews"]:
                if review["slot_id"] == "lin.refusal":
                    review.update(verdict="fail", failed_check="in_character", reason="Not Lin.")
            return reply(data)
        return all_good(agent, payload, count)

    result, doc, _ = run(script, tmp_path)
    line = next(l for l in doc["lines"] if l["slot_id"] == "lin.refusal")
    assert line["status"] == "default_needs_review" and line["provenance"] == "default-template"
    assert "{crewmate}" in line["line"]
    assert result.status == "complete_with_warnings" and result.defaults == 1


@pytest.mark.parametrize("bad", [
    reply(stop_reason="refusal"),
    reply(stop_reason="max_tokens", text='{"lines": ['),
    reply(text="this is not json"),
    reply(stop_reason="end_turn", text=""),
])
def test_unusable_replies_count_as_failed_attempts(tmp_path, bad):
    def script(agent, payload, count):
        return bad if agent == "writer" and count == 1 else all_good(agent, payload, count)

    result, doc, _ = run(script, tmp_path)
    assert result.approved == 32 and len(doc["lines"]) == 33


def test_a_full_outage_still_finishes_with_a_valid_file(tmp_path):
    def script(agent, payload, count):
        raise api_error(anthropic.RateLimitError, 429)

    result, doc, _ = run(script, tmp_path)
    assert result.status == "complete_with_warnings" and result.defaults == 32
    assert all(l["status"] in ("default_needs_review", "fixed") for l in doc["lines"])
    assert result.notes  # the plain voice sheets are reported


def test_reviewer_outage_keeps_lines_but_marks_them_unreviewed(tmp_path):
    def script(agent, payload, count):
        if agent == "reviewer":
            raise api_error(anthropic.InternalServerError, 500)
        return all_good(agent, payload, count)

    result, doc, _ = run(script, tmp_path)
    assert result.unreviewed == 32 and result.status == "complete_with_warnings"
    assert all(l["status"] in ("unreviewed", "fixed") for l in doc["lines"])


@pytest.mark.parametrize("cls,status", [
    (anthropic.AuthenticationError, 401),
    (anthropic.BadRequestError, 400),
    (anthropic.NotFoundError, 404),
])
def test_fatal_errors_stop_without_touching_the_game_file(tmp_path, cls, status):
    existing = tmp_path / "crew-quotes.json"
    existing.write_text('{"keep": "me"}', encoding="utf-8")

    def script(agent, payload, count):
        raise api_error(cls, status)

    runner = Runner(client=FakeClient(script), model="dry-run")
    crew = Crew(runner, GAME, load_crew_agents(ROOT / ".claude" / "agents"), tmp_path, log=lambda *_: None)
    with pytest.raises(FatalAPIError):
        crew.run()
    assert json.loads(existing.read_text(encoding="utf-8")) == {"keep": "me"}


@pytest.mark.parametrize("line,expected", [
    ("Word " * 30, "too long"),
    ("Tell Okafor to hurry.", "directly"),
    ("Not like {crewmate}.", "must not include"),
    ("Keep {friend} safe.", "only allowed placeholder"),
    ('"Keep going."', "speech marks"),
    ("Keep going, shit.", "banned"),
    ("Already used.", "already used"),
    ("   ", "empty"),
])
def test_bridge_rejects_bad_action_lines(line, expected):
    slot = next(s for s in build_slots(GAME) if s["slot_id"] == "okafor.action.push_deeper")
    errors = check_line(line, slot, GAME, used={"already used."})
    assert any(expected in e for e in errors)


def test_bridge_requires_the_placeholder_on_memory_lines():
    slot = next(s for s in build_slots(GAME) if s["kind"] == "memory")
    assert any("must include" in e for e in check_line("Not again.", slot, GAME, set()))
    assert not check_line("Not like {crewmate}.", slot, GAME, set())


def test_requests_use_structured_output_and_refusal_fallback(tmp_path):
    _, _, client = run(all_good, tmp_path)
    call = client.calls[0]
    assert call["output_config"]["format"]["type"] == "json_schema"
    assert call["fallbacks"] == "default" and "server-side-fallback-2026-07-01" in call["betas"]
    assert "temperature" not in call and "thinking" not in call


def _sheets(**changes):
    data = good_voice({"input": {"crew": GAME["crew"]}})
    data["voice_sheets"][0].update(changes)
    return data


def test_haunted_is_never_a_default_tone():
    from crew.bridge import check_voice_sheets
    assert any("reserved" in e for e in check_voice_sheets(_sheets(default_tone="haunted"), GAME))


def test_voice_sheets_cant_assume_gender():
    from crew.bridge import check_voice_sheets
    errors = check_voice_sheets(_sheets(speech_style="Checks on others before himself."), GAME)
    assert any("gendered" in e for e in errors)


@pytest.mark.parametrize("word", ["fuel", "Ore"])
def test_lines_cant_name_a_resource(word):
    slot = next(s for s in build_slots(GAME) if s["slot_id"] == "okafor.action.push_deeper")
    assert any("reused on both" in e for e in check_line(f"More {word} ahead.", slot, GAME, set()))


def test_lines_can_contain_resource_words_inside_other_words():
    slot = next(s for s in build_slots(GAME) if s["slot_id"] == "okafor.action.push_deeper")
    assert not check_line("Before we go, more score ahead.", slot, GAME, set())


def test_agents_receive_world_facts_and_tone_rules(tmp_path):
    _, _, client = run(all_good, tmp_path)
    for key in ("voice_sheets", "lines", "reviews"):
        agent_input = payloads(client, key)[0]["input"]
        assert agent_input["world_facts"] and agent_input["tone_rules"]


def test_each_run_clears_the_previous_working_files(tmp_path):
    stale = tmp_path / "run-state" / "candidate-lines-round-9-attempt-9.json"
    stale.parent.mkdir()
    stale.write_text("{}", encoding="utf-8")
    run(all_good, tmp_path)
    assert not stale.exists()
    assert (tmp_path / "run-state" / "voice-sheets.json").exists()
