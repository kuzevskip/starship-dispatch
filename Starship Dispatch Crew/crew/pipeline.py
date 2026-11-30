"""The crew's coordination: Voice Designer -> Line Writer -> Line Reviewer, with self-correction.

The order is fixed because each step depends on the one before. Each agent starts only after
its input has passed the bridge's checks (the kick-off pattern). Agents never talk to each
other directly; they exchange checked JSON through this module and output/run-state/.
"""
import shutil
import time
from dataclasses import dataclass, field
from datetime import datetime, timezone
from pathlib import Path

from .agents import Agent, AgentCallFailed, Runner, load_agent
from .bridge import check_final, check_line, check_voice_sheets, write_json, write_text
from .contracts import CREWMATE, build_slots, lines_schema, review_schema, voice_schema
from .report import render_report

MAX_ATTEMPTS = 3        # tries per agent step, feeding errors back each time
MAX_REVIEW_ROUNDS = 3   # the first review plus up to 2 rewrite rounds


def load_crew_agents(agents_dir: Path) -> dict[str, Agent]:
    return {name: load_agent(agents_dir / f"{name}.md")
            for name in ("voice-designer", "line-writer", "line-reviewer")}


@dataclass
class RunResult:
    status: str
    lines_total: int = 0
    approved: int = 0
    unreviewed: int = 0
    defaults: int = 0
    rewrites: int = 0
    duration_s: float = 0.0
    decisions: list[dict] = field(default_factory=list)
    open_questions: list[dict] = field(default_factory=list)
    notes: list[str] = field(default_factory=list)


class Crew:
    def __init__(self, runner: Runner, game: dict, agents: dict[str, Agent], out_dir: Path, log=print):
        self.runner = runner
        self.game = game
        self.agents = agents
        self.out_dir = out_dir
        self.state_dir = out_dir / "run-state"
        self.log = log
        self.slots = build_slots(game)
        self.slot_by_id = {s["slot_id"]: s for s in self.slots}
        self.result = RunResult(status="running")

    # --- Stage 1: Voice Designer -------------------------------------------------------------

    def design_voices(self) -> list[dict]:
        crew_input = {
            "premise": self.game["premise"],
            "world_facts": self.game["world_facts"],
            "allowed_tones": self.game["allowed_tones"],
            "tone_rules": self.game["tone_rules"],
            "traits": self.game["traits"],
            "crew": self.game["crew"],
        }
        payload = {"task": "Write one voice sheet per crew member.", "input": crew_input}
        for attempt in range(1, MAX_ATTEMPTS + 1):
            self.log(f"  voice-designer: attempt {attempt}")
            try:
                data = self.runner.call(self.agents["voice-designer"], payload, voice_schema(self.game))
            except AgentCallFailed as e:
                self.log(f"    failed: {e}")
                continue
            errors = check_voice_sheets(data, self.game)
            if not errors:
                self._collect_questions("voice-designer", data)
                write_json(self.state_dir / "voice-sheets.json", data)
                return data["voice_sheets"]
            self.log(f"    rejected by the bridge: {errors}")
            for error in errors:
                self._decide("bridge", "voice-sheets", None, "format", error)
            payload = {**payload, "previous_reply": data, "errors_to_fix": errors}
        note = "Voice Designer failed every attempt; used plain voice sheets built from traits."
        self.log(f"  {note}")
        self.result.notes.append(note)
        return self._plain_voice_sheets()

    def _plain_voice_sheets(self) -> list[dict]:
        return [{
            "speaker_id": m["id"],
            "default_tone": self.game["allowed_tones"][0],
            "speech_style": f"Plain, short sentences that fit a {m['trait'].lower()} {m['class'].lower()}.",
            "never_says": ["speeches", "jokes about the crew"],
        } for m in self.game["crew"]]

    # --- Stage 2: Line Writer ----------------------------------------------------------------

    def write_lines(self, pending: dict[str, str | None], voices: list[dict], approved: dict, round_no: int) -> tuple[dict, dict]:
        """Get a line for each pending slot. Lines that fail the bridge go back; good ones stay.

        Returns the valid lines, plus notes for any slot that still has no valid line.
        """
        notes = dict(pending)
        valid: dict[str, dict] = {}
        for attempt in range(1, MAX_ATTEMPTS + 1):
            remaining = [s for s in self.slots if s["slot_id"] in notes]
            if not remaining:
                break
            self.log(f"  line-writer: round {round_no}, attempt {attempt}, {len(remaining)} lines")
            payload = {
                "task": "Write one line for each slot.",
                "input": {
                    "premise": self.game["premise"],
                    "world_facts": self.game["world_facts"],
                    "max_line_chars": self.game["max_line_chars"],
                    "allowed_tones": self.game["allowed_tones"],
                    "tone_rules": self.game["tone_rules"],
                    "voice_sheets": self._voices_for(voices, remaining),
                    "slots": remaining,
                    "revision_notes": {k: v for k, v in notes.items() if v},
                    "lines_already_used": [e["line"] for e in [*approved.values(), *valid.values()]],
                },
            }
            try:
                data = self.runner.call(self.agents["line-writer"], payload, lines_schema(self.game))
            except AgentCallFailed as e:
                self.log(f"    failed: {e}")
                continue
            self._collect_questions("line-writer", data)
            write_json(self.state_dir / f"candidate-lines-round-{round_no}-attempt-{attempt}.json", data)
            used = {e["line"].strip().casefold() for e in [*approved.values(), *valid.values()]}
            returned = set()
            for entry in data["lines"]:
                slot_id = entry["slot_id"]
                if slot_id not in notes or slot_id in returned:
                    continue
                returned.add(slot_id)
                errors = check_line(entry["line"], self.slot_by_id[slot_id], self.game, used)
                if errors:
                    notes[slot_id] = " ".join(errors)
                    self._decide("bridge", slot_id, entry["line"], "format", notes[slot_id])
                else:
                    used.add(entry["line"].strip().casefold())
                    valid[slot_id] = {"tone": entry["tone"], "line": entry["line"].strip()}
                    del notes[slot_id]
            for slot_id in notes:
                if slot_id not in returned:
                    notes[slot_id] = notes[slot_id] or "You didn't return a line for this slot."
            if notes:
                self.log(f"    {len(notes)} lines sent back")
        return valid, notes

    # --- Stage 3: Line Reviewer --------------------------------------------------------------

    def review_lines(self, candidates: dict, voices: list[dict], approved: dict, round_no: int) -> dict:
        """Get a verdict per line. Only lines still needing one are sent again."""
        verdicts: dict[str, dict] = {}
        for attempt in range(1, MAX_ATTEMPTS + 1):
            remaining = [s for s in self.slots if s["slot_id"] in candidates and s["slot_id"] not in verdicts]
            if not remaining:
                break
            self.log(f"  line-reviewer: round {round_no}, attempt {attempt}, {len(remaining)} lines")
            to_review = [{**s, **candidates[s["slot_id"]]} for s in remaining]
            payload = {
                "task": "Give one verdict per line in lines_to_review.",
                "input": {
                    "premise": self.game["premise"],
                    "world_facts": self.game["world_facts"],
                    "allowed_tones": self.game["allowed_tones"],
                    "tone_rules": self.game["tone_rules"],
                    "traits": self.game["traits"],
                    "voice_sheets": self._voices_for(voices, remaining),
                    "lines_to_review": to_review,
                    "approved_lines": [{"speaker_id": e["speaker_id"], "line": e["line"]} for e in approved.values()],
                },
            }
            try:
                data = self.runner.call(self.agents["line-reviewer"], payload, review_schema())
            except AgentCallFailed as e:
                self.log(f"    failed: {e}")
                continue
            self._collect_questions("line-reviewer", data)
            write_json(self.state_dir / f"review-round-{round_no}-attempt-{attempt}.json", data)
            for review in data["reviews"]:
                slot_id = review["slot_id"]
                consistent = (review["verdict"] == "pass") == (review["failed_check"] == "none")
                if slot_id in candidates and slot_id not in verdicts and consistent:
                    verdicts[slot_id] = review
        return verdicts

    # --- The whole run -----------------------------------------------------------------------

    def run(self) -> RunResult:
        started = time.monotonic()
        result = self.result
        shutil.rmtree(self.state_dir, ignore_errors=True)  # keep only this run's working files
        self.log(f"Crew starting: {len(self.slots)} lines to write for {self.game['game']}")
        voices = self.design_voices()

        approved: dict[str, dict] = {}
        unreviewed: dict[str, dict] = {}
        pending: dict[str, str | None] = {s["slot_id"]: None for s in self.slots}

        for round_no in range(1, MAX_REVIEW_ROUNDS + 1):
            candidates, still_pending = self.write_lines(pending, voices, approved, round_no)
            verdicts = self.review_lines(candidates, voices, approved, round_no)
            for slot_id, candidate in candidates.items():
                slot = self.slot_by_id[slot_id]
                review = verdicts.get(slot_id)
                entry = {**candidate, "speaker_id": slot["speaker_id"]}
                if review is None:
                    unreviewed[slot_id] = entry
                elif review["verdict"] == "pass":
                    approved[slot_id] = entry
                else:
                    still_pending[slot_id] = f"{review['failed_check']}: {review['reason']}"
                    self._decide("reviewer", slot_id, candidate["line"], review["failed_check"], review["reason"])
            pending = still_pending
            self.log(f"  round {round_no}: {len(approved)} approved, {len(pending)} to rewrite")
            if not pending:
                break

        doc = self._assemble(approved, unreviewed, pending)
        errors = check_final(doc, self.game, self.slots)
        if errors:
            raise RuntimeError(f"Final check failed; the game file was not written: {errors}")
        write_json(self.out_dir / "crew-quotes.json", doc)

        result.lines_total = len(doc["lines"])
        result.approved = len(approved)
        result.unreviewed = len(unreviewed)
        result.defaults = len(pending)
        result.rewrites = sum(1 for d in result.decisions if d["slot_id"] in self.slot_by_id)
        clean = not (unreviewed or pending or result.notes)
        result.status = "complete" if clean else "complete_with_warnings"
        result.duration_s = time.monotonic() - started
        write_text(self.out_dir / "run-report.md", render_report(result, self.runner, self.game))
        self.log(f"Crew finished: {result.status}, {result.lines_total} lines")
        return result

    def _assemble(self, approved: dict, unreviewed: dict, defaults: dict) -> dict:
        lines = []
        for slot in self.slots:
            slot_id = slot["slot_id"]
            base = {"slot_id": slot_id, "speaker_id": slot["speaker_id"], "kind": slot["kind"],
                    "action": slot["action"], "memory_type": slot["memory_type"]}
            if slot_id in approved:
                e = approved[slot_id]
                lines.append({**base, "tone": e["tone"], "line": e["line"],
                              "provenance": "ai-generated", "status": "approved"})
            elif slot_id in unreviewed:
                e = unreviewed[slot_id]
                lines.append({**base, "tone": e["tone"], "line": e["line"],
                              "provenance": "ai-generated", "status": "unreviewed"})
            else:
                lines.append({**base, "tone": self.game["allowed_tones"][0], "line": self._default_line(slot),
                              "provenance": "default-template", "status": "default_needs_review"})
        for fixed in self.game["fixed_lines"]:
            lines.append({**fixed, "provenance": "gdd-fixed", "status": "fixed"})
        return {
            "game": self.game["game"],
            "schema_version": 1,
            "generated_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
            "model": self.runner.model,
            "placeholder": CREWMATE,
            "lines": lines,
        }

    def _default_line(self, slot: dict) -> str:
        defaults = self.game["default_lines"]
        if slot["kind"] == "action":
            return defaults["action"][slot["action"]]
        if slot["kind"] == "memory":
            return defaults["memory"][slot["memory_type"]]
        return defaults["refusal"]

    @staticmethod
    def _voices_for(voices: list[dict], slots: list[dict]) -> list[dict]:
        speakers = {s["speaker_id"] for s in slots}
        return [v for v in voices if v["speaker_id"] in speakers]

    def _decide(self, stage: str, slot_id: str, line: str | None, check: str, reason: str) -> None:
        self.result.decisions.append({"stage": stage, "slot_id": slot_id, "line": line, "check": check, "reason": reason})

    def _collect_questions(self, agent: str, data: dict) -> None:
        for q in data.get("open_questions", []):
            if not any(known["question"] == q["question"] for known in self.result.open_questions):
                self.result.open_questions.append({"agent": agent, **q})
