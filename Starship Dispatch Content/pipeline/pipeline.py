"""Runs the whole pipeline: GDD -> three game files, checked by the game's own loader.

    Voice Designer ──> crew job ─────┐
    hazards job (Report Writer) ─────┼──> assemble ──> game loader check ──> publish
    events job  (Report Writer) ─────┘

The three jobs run in parallel; each is a JobLoop (loop.py). Nothing in output/ is replaced
until the game loader has accepted all three files, so a failed or aborted run leaves the last
good output in place. Every run keeps its own working files in output/runs/<run id>/.
"""
import time
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field
from datetime import datetime, timezone
from pathlib import Path

from game.loader import validate_documents

from .agents import Agent, AgentCallFailed, FatalAPIError, Runner, RunStopped, load_agent
from .checks import check_voice_sheets, write_json, write_text
from .contracts import PLACEHOLDERS, build_items, voice_schema
from .gdd import GDD, read_facts
from .loop import MAX_WRITER_ATTEMPTS, JobLoop, JobStats, Outcome, Shared
from .report import render_report
from .retrieval import context_for, sections_for, word_counts

AGENT_NAMES = ("voice-designer", "line-writer", "report-writer", "critic", "blind-reader")
JOBS = ("crew", "hazards", "events")
FILES = {"crew": "crew-lines.json", "hazards": "hazard-text.json", "events": "sector-events.json"}


def load_agents(agents_dir: Path) -> dict[str, Agent]:
    return {name: load_agent(agents_dir / f"{name}.md") for name in AGENT_NAMES}


@dataclass
class RunResult:
    run_id: str
    status: str = "running"          # complete | rejected-by-loader | aborted
    message: str = ""
    published: bool = False
    duration_s: float = 0.0
    gdd_version: str = ""
    model: str = ""
    retrieval: dict = field(default_factory=dict)
    retrieval_words: dict = field(default_factory=dict)
    stats: dict[str, JobStats] = field(default_factory=dict)
    outcomes: dict[str, dict[str, Outcome]] = field(default_factory=dict)
    voice_sheets: list = field(default_factory=list)
    loader_problems: list[str] = field(default_factory=list)
    caught: list = field(default_factory=list)
    decisions: list = field(default_factory=list)
    open_questions: list = field(default_factory=list)
    usage: dict = field(default_factory=dict)
    cost_usd: float = 0.0
    estimated_cost_usd: float | None = None
    files: dict = field(default_factory=dict)


class Pipeline:
    def __init__(self, runner: Runner, gdd: GDD, agents: dict[str, Agent], out_dir: Path,
                 log=print, candidates: int = 3, seed: int = 7, estimate_model: str | None = None):
        self.runner = runner
        self.gdd = gdd
        self.agents = agents
        self.out_dir = Path(out_dir)
        self.log = log
        self.candidates = candidates
        self.seed = seed
        self.estimate_model = estimate_model
        self.run_id = datetime.now(timezone.utc).strftime("%Y%m%d-%H%M%S-%f")
        self.run_dir = self.out_dir / "runs" / self.run_id
        self.result = RunResult(run_id=self.run_id, gdd_version=gdd.version, model=runner.model)

    # --- Entry point -------------------------------------------------------------------------

    def run(self) -> RunResult:
        start = time.time()
        facts = read_facts(self.gdd)
        items = build_items(facts)
        contexts = {job: context_for(self.gdd, job) for job in (*JOBS, "blind")}
        self.result.retrieval = {job: sections_for(job) for job in (*JOBS, "blind")}
        self.result.retrieval_words = word_counts(self.gdd)
        shared = Shared(self.runner, self.agents, self.gdd, facts, contexts, self.log,
                        candidates_per_item=self.candidates, seed=self.seed)
        write_json(self.run_dir / "retrieval.json", self.result.retrieval)
        self.log(f"GDD v{self.gdd.version}: {sum(len(v) for v in items.values())} lines to write "
                 f"({', '.join(f'{len(v)} {k}' for k, v in items.items())})")

        loops = {}
        with ThreadPoolExecutor(max_workers=3) as pool:
            futures = {
                "crew": pool.submit(self._crew_job, items["crew"], shared, facts, loops),
                "hazards": pool.submit(self._plain_job, "hazards", items["hazards"], shared, loops),
                "events": pool.submit(self._plain_job, "events", items["events"], shared, loops),
            }
            errors = {}
            for job, future in futures.items():
                try:
                    self.result.outcomes[job] = future.result()
                except BaseException as e:  # noqa: BLE001 - every job error is reported below
                    self.runner.stop.set()
                    errors[job] = e
        self.result.stats = {job: loop.stats for job, loop in loops.items()}
        self._collect(shared)
        if errors:
            fatal = next((e for e in errors.values() if isinstance(e, FatalAPIError)), None)
            raise fatal or next(e for e in errors.values() if not isinstance(e, RunStopped))

        generated_at = datetime.now(timezone.utc).isoformat(timespec="seconds")
        docs = assemble(facts, items, self.result.outcomes, generated_at, self.gdd.version)
        for job, doc in docs.items():
            write_json(self.run_dir / FILES[job], doc)
        self.result.loader_problems = validate_documents(docs["crew"], docs["hazards"], docs["events"])
        self.result.duration_s = time.time() - start
        if self.result.loader_problems:
            self.result.status = "rejected-by-loader"
            self.result.message = "The game loader rejected the files, so output/ was not changed."
        else:
            self.result.status = "complete"
            self._publish()
        self._finish()
        return self.result

    def abort(self, message: str) -> RunResult:
        """Record an aborted run in its own folder. output/ keeps the last good files."""
        self.result.status = "aborted"
        self.result.message = message
        self._finish(publish_report=False)
        return self.result

    # --- Jobs --------------------------------------------------------------------------------

    def _crew_job(self, crew_items, shared: Shared, facts, loops) -> dict[str, Outcome]:
        sheets = self.design_voices(shared, facts)
        loop = JobLoop("crew", crew_items, shared, voice_sheets=sheets)
        loops["crew"] = loop
        return loop.run()

    @staticmethod
    def _plain_job(job, job_items, shared: Shared, loops) -> dict[str, Outcome]:
        loop = JobLoop(job, job_items, shared)
        loops[job] = loop
        return loop.run()

    def design_voices(self, shared: Shared, facts) -> list[dict]:
        agent = self.agents["voice-designer"]
        payload = {"crew": [{"speakerId": m.id, "name": m.name, "class": m.cls, "trait": m.trait, "rank": m.rank,
                             "pronouns": m.pronouns, "joins": m.joins,
                             "traitTendsTo": facts.traits[m.trait]["tends_to"],
                             "allowedActions": facts.traits[m.trait]["allowed_actions"]} for m in facts.crew],
                   "tones": facts.tones}
        for attempt in range(1, MAX_WRITER_ATTEMPTS + 1):
            try:
                reply = self.runner.call(agent, shared.contexts["crew"], payload, voice_schema(facts))
            except AgentCallFailed as e:
                self.log(f"[crew] Voice Designer attempt {attempt} failed: {e}")
                continue
            for q in reply.get("openQuestions", []):
                shared.add("open_questions", {"agent": agent.name, "job": "crew", **q})
            errors = check_voice_sheets(reply["voiceSheets"], facts)
            if not errors:
                order = [m.id for m in facts.crew]
                sheets = sorted(reply["voiceSheets"], key=lambda s: order.index(s["speakerId"]))
                self.result.voice_sheets = sheets
                write_json(self.run_dir / "voice-sheets.json", sheets)
                shared.add("decisions", f"[crew] Voice sheets accepted on attempt {attempt}.")
                self.log(f"[crew] voice sheets accepted (attempt {attempt})")
                return sheets
            shared.add("decisions", f"[crew] Voice sheets attempt {attempt} rejected: {'; '.join(errors)}")
            self.log(f"[crew] voice sheets rejected: {errors[0]}")
            payload = {**payload, "problemsWithYourLastReply": errors}
        raise RuntimeError(f"The Voice Designer gave no usable voice sheets in {MAX_WRITER_ATTEMPTS} attempts.")

    # --- Output ------------------------------------------------------------------------------

    def _collect(self, shared: Shared) -> None:
        self.result.caught = list(shared.caught)
        self.result.decisions = list(shared.decisions)
        self.result.open_questions = list(shared.open_questions)

    def _publish(self) -> None:
        """Copy the accepted files into output/, one atomic replace per file."""
        for job, name in FILES.items():
            write_text(self.out_dir / name, (self.run_dir / name).read_text(encoding="utf-8"))
            self.result.files[job] = str(self.out_dir / name)
        self.result.published = True

    def _finish(self, publish_report: bool = True) -> None:
        self.result.usage = dict(self.runner.usage)
        self.result.cost_usd = self.runner.cost_usd()
        if self.estimate_model:
            self.result.estimated_cost_usd = self.runner.cost_usd(self.estimate_model)
        report = render_report(self.result, self.estimate_model)
        write_text(self.run_dir / "run-report.md", report)
        if publish_report and self.result.published:
            write_text(self.out_dir / "run-report.md", report)


def assemble(facts, items, outcomes, generated_at: str, gdd_version: str) -> dict[str, dict]:
    """Build the three game files from the chosen lines plus the facts copied from the GDD."""

    def header(content_type: str, placeholders: list[str]) -> dict:
        return {"game": "Starship Dispatch", "contentType": content_type, "schemaVersion": 1,
                "gddVersion": gdd_version, "generatedAt": generated_at,
                "generator": "Starship Dispatch content pipeline",
                "placeholders": {p: PLACEHOLDERS[p] for p in placeholders}}

    def text(o: Outcome) -> dict:
        return {"text": o.text, "provenance": o.provenance, "loreVerified": o.lore_verified, "sources": o.sources}

    lines = []
    backstory = facts.backstory_line
    for m in facts.crew:
        for item in (i for i in items["crew"] if i.spec["speakerId"] == m.id):
            o = outcomes["crew"][item.id]
            lines.append({"id": item.id, "speakerId": m.id, "kind": item.kind,
                          "action": item.spec.get("action"), "memoryType": item.spec.get("memoryType"),
                          "tone": o.tone, **text(o)})
        if m.id == backstory["speaker_id"]:
            lines.append({"id": f"{m.id}.backstory", "speakerId": m.id, "kind": "backstory", "action": "abort",
                          "memoryType": backstory["memory_type"], "tone": backstory["tone"],
                          "text": backstory["text"], "provenance": "gdd-fixed", "loreVerified": True,
                          "sources": ["2.2", "2.6", "2.14 T4"]})
    crew_doc = {**header("crewLines", ["{crewmate}"]), "lines": lines}

    hazards = []
    for h in facts.hazards:
        entry = {"id": h.id, "name": h.name, "category": h.category, "counteredBy": h.countered_by}
        for kind in ("setup", "passed", "failed", "aborted"):
            entry[kind] = text(outcomes["hazards"][f"{h.id}.{kind}"])
        hazards.append(entry)
    hazard_doc = {**header("hazardText", ["{crewmate}"]), "hazards": hazards}

    events = []
    for e in facts.events:
        choices = [{"key": c.key, "label": c.label, "effects": c.effects, "effectText": c.effect_text,
                    "result": text(outcomes["events"][f"{e.id}.{c.key}.result"])} for c in e.choices]
        events.append({"id": e.id, "title": e.title, "drawnWhen": e.drawn_when,
                       "intro": text(outcomes["events"][f"{e.id}.intro"]), "choices": choices})
    event_doc = {**header("sectorEvents", ["{crewmate}", "{crewmateA}", "{crewmateB}"]), "events": events}
    return {"crew": crew_doc, "hazards": hazard_doc, "events": event_doc}
