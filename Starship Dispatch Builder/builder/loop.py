"""The Builder's loop: perceive → find gaps → score → (developer approves) → write → verify → commit → repeat.

Each pass re-scans the codebase and re-runs the tests, so every decision is made from what the
code is now, not from what the Builder thinks it did. The loop stops when:
  - every feature in the existing modules is done ("all requirements met"),
  - nothing left can be built yet (everything remaining is blocked or needs the developer),
  - it has built --max-features features,
  - in a planned run (several features approved at once): the plan is done, a planned feature failed, or a
    feature raised design questions the developer should answer before more code builds on it,
  - the next call could take the run over its dollar cap,
  - the developer stops it, or the API fails in a way retrying can't fix.
"""
import json
import os
import subprocess
from dataclasses import dataclass, field
from pathlib import Path
from typing import Callable

from . import gaps, priority, writer
from .agents import AgentCallFailed, FatalAPIError, Runner, estimate_cost
from .checklist import Checklist, Feature
from .gdd import GDD
from .scan import Snapshot, TestRun, run_tests, scan
from .state import State
from .transcript import Transcript

# Assumed output (code + thinking) per call, for the budget check. Calibrated on the real runs of 2026-11-24/25:
# calls cost $0.50-1.10 with ~180k-character briefs, so 16k under-estimated and two runs went past their cap.
# 40k puts the estimate near the most expensive real call (about $1.03 for a 180k brief).
EST_OUTPUT_TOKENS = 40_000


@dataclass
class Settings:
    max_features: int = 1
    budget_usd: float = 2.00
    attempts_per_feature: int = 2
    commit: bool = True
    mode: str = "real"        # "real" or "dry run"
    log_dir: Path | None = None   # where each request and reply is saved (runs/<time>/)


@dataclass
class Outcome:
    built: list[str] = field(default_factory=list)
    failed: list[str] = field(default_factory=list)
    reason: str = ""
    cost_usd: float = 0.0
    estimated_real_cost: float = 0.0   # what the calls made would cost on the real model (dry runs)


class Blackboard:
    """What the Builder sees and decides, printed as it happens."""

    def __init__(self, out: Callable[[str], None] = print):
        self.out = out

    def phase(self, title: str) -> None:
        self.out(f"\n━━ {title} " + "━" * max(3, 68 - len(title)))

    def line(self, text: str = "") -> None:
        self.out(text)

    def table(self, header: tuple[str, ...], rows: list[tuple]) -> None:
        cells = [tuple(str(c) for c in header)] + [tuple(str(c) for c in r) for r in rows]
        widths = [max(len(r[i]) for r in cells) for i in range(len(header))]
        for n, r in enumerate(cells):
            self.out("  " + "  ".join(c.ljust(w) for c, w in zip(r, widths)).rstrip())
            if n == 0:
                self.out("  " + "  ".join("─" * w for w in widths))


@dataclass
class PlannedFeature:
    feature: Feature
    score: priority.Score
    estimate: float        # one attempt; a feature can take up to attempts_per_feature


class Builder:
    def __init__(self, game_root: Path, gdd: GDD, checklist: Checklist, runner: Runner, state: State,
                 instructions: str, settings: Settings,
                 approve: Callable[[Feature, priority.Score, float], str],
                 test_runner: Callable[[Path, str], TestRun] = run_tests,
                 board: Blackboard | None = None, cost_model: str | None = None,
                 approve_plan: Callable[[list[PlannedFeature], float], str] | None = None):
        self.root = Path(game_root)
        self.gdd, self.checklist, self.runner, self.state = gdd, checklist, runner, state
        self.instructions, self.settings, self.approve = instructions, settings, approve
        self.test_runner = test_runner
        self.board = board or Blackboard()
        self.cost_model = cost_model or runner.model   # dry runs estimate on the real model
        self.outcome = Outcome()
        self.skipped: set[str] = set()
        # Planned run: with more than one feature allowed, the developer approves the whole list once (GDD 4.2: the
        # developer approves each task; here every task is named before the run starts).
        self.approve_plan = approve_plan
        self.plan: list[str] | None = None      # approved feature IDs, in order; None = approve one at a time
        self.last_questions: list[str] = []
        self.log = Transcript(settings.log_dir)

    def relative(self, path: Path) -> str:
        """A path as seen from the state file's folder, so the state file holds no machine-specific paths."""
        return Path(os.path.relpath(Path(path).resolve(), self.state.path.parent.resolve())).as_posix()

    # --- Perception ------------------------------------------------------------------------

    def perceive(self) -> tuple[Snapshot, dict[str, TestRun]]:
        self.board.phase("Scan the codebase")
        snap = scan(self.root)
        tests = {}
        for module in snap.modules:
            if snap.testable(module):
                self.board.line(f"  running {module} tests…")
                tests[module] = self.test_runner(self.root, module)
        main = sum(1 for f in snap.files if not f.is_test)
        self.board.line(f"  modules: {', '.join(snap.modules) or 'none'} · {main} main files, "
                        f"{len(snap.files) - main} test files")
        for module, run in tests.items():
            passing = len(run.passing_classes())
            self.board.line(f"  {module} tests: {'build OK' if run.build_ok else 'BUILD FAILED'}, "
                            f"{passing} of {len(run.classes)} test classes pass")
        return snap, tests

    # --- The loop --------------------------------------------------------------------------

    def run(self) -> Outcome:
        self.state.header = {"GDD": f"v{self.gdd.version} ({self.gdd.path.name})", "Game": self.relative(self.root),
                             "Model": self.runner.model, "Last run": self.settings.mode,
                             "Prompts and replies of the last run":
                                 self.relative(self.settings.log_dir) if self.settings.log_dir else "not saved"}
        try:
            snap, tests = self.perceive()
            broken = [m for m, r in tests.items() if not r.build_ok]
            if broken:
                self.board.line("\n" + "\n".join(tests[m].output for m in broken))
                self.outcome.reason = f"the {', '.join(broken)} module doesn't build; fix it before running the Builder"
                return self.outcome
            while True:
                statuses = gaps.classify(self.checklist, snap, tests)
                scores = priority.rank(self.checklist, statuses, self.state.failures())
                self.show_gaps(statuses, scores)
                self.state.save()

                eligible = [s for s in scores if s.eligible and s.feature not in self.skipped
                            and s.feature not in self.outcome.failed]
                if not eligible:
                    self.outcome.reason = self.why_nothing_left(statuses)
                    break
                if len(self.outcome.built) >= self.settings.max_features:
                    self.outcome.reason = f"built {len(self.outcome.built)} feature(s), the limit for this run (--max-features)"
                    break
                if self.plan is None and self.approve_plan and self.settings.max_features > 1:
                    answer = self.ask_for_plan(eligible, snap)
                    if answer == "q":
                        self.outcome.reason = "stopped by the developer (plan not approved)"
                        break
                if self.plan is not None:
                    planned = [s for s in eligible if s.feature in self.plan and s.feature not in self.outcome.built]
                    if not planned:
                        self.outcome.reason = "the approved plan is done"
                        break
                    pick = min(planned, key=lambda s: self.plan.index(s.feature))
                else:
                    pick = eligible[0]
                feature = self.checklist[pick.feature]
                context = writer.build_context(feature, self.checklist, self.gdd, snap)
                estimate = self.estimate(context, writer.build_payload(feature))
                if not self.affordable(estimate):
                    break

                self.board.phase(f"Decide: {feature.id} {feature.name}")
                self.board.line(f"  score {pick.total}: {pick.explain()}")
                self.board.line(f"  GDD {feature.gdd_cell} · types {', '.join(feature.code_types)} · test {feature.test}")
                self.board.line(f"  estimated cost per attempt: about ${estimate:.2f}")
                answer = "y" if self.plan is not None else self.approve(feature, pick, estimate)
                if answer == "q":
                    self.state.record_decision(feature.id, pick.total, pick.explain(), "stopped by developer")
                    self.outcome.reason = "stopped by the developer"
                    break
                if answer != "y":
                    self.state.record_decision(feature.id, pick.total, pick.explain(), "skipped by developer")
                    self.skipped.add(feature.id)
                    continue
                if self.plan is not None:
                    approved_by = "run plan (--yes)" if getattr(self.approve_plan, "auto", False) else "developer, run plan"
                else:
                    approved_by = "--yes" if getattr(self.approve, "auto", False) else "developer"
                self.state.record_decision(feature.id, pick.total, pick.explain(), approved_by)

                snap, tests = self.build_feature(feature, pick, context, snap, tests)
                self.state.save()
                if self.plan is not None:
                    if feature.id in self.outcome.failed:
                        self.outcome.reason = (f"{feature.id} failed, so the rest of the plan wasn't started "
                                               "(see its error in the state file)")
                        break
                    if self.last_questions:
                        self.outcome.reason = (f"{feature.id} raised {len(self.last_questions)} design question(s); "
                                               "answer them in the GDD before more code builds on it (state file)")
                        break
        except FatalAPIError as e:
            self.outcome.reason = f"API error that retrying can't fix: {e}"
        except KeyboardInterrupt:
            self.outcome.reason = "interrupted (any half-written feature was undone)"
        finally:
            self.outcome.cost_usd = self.runner.cost_usd()
            self.state.record_run(self.settings.mode, self.outcome.built, self.outcome.failed,
                                  self.outcome.cost_usd, self.outcome.reason)
            self.state.save()
        return self.outcome

    def ask_for_plan(self, eligible: list[priority.Score], snap: Snapshot) -> str:
        """Show the run plan (the top eligible features, up to --max-features) and ask once. Returns the answer:
        "y" (build the plan), "o" (approve one at a time instead) or "q"."""
        planned = []
        for s in eligible[:self.settings.max_features]:
            f = self.checklist[s.feature]
            context = writer.build_context(f, self.checklist, self.gdd, snap)
            planned.append(PlannedFeature(f, s, self.estimate(context, writer.build_payload(f))))
        total = sum(p.estimate for p in planned)
        worst = total * self.settings.attempts_per_feature
        self.board.phase(f"Plan for this run: {len(planned)} feature(s)")
        self.board.table(("#", "ID", "Feature", "Score", "Est. per attempt"),
                         [(n + 1, p.feature.id, p.feature.name[:44], p.score.total, f"${p.estimate:.2f}")
                          for n, p in enumerate(planned)])
        self.board.line(f"  about ${total:.2f} if each passes first time, up to ${worst:.2f} with retries; "
                        f"the run stops before ${self.settings.budget_usd:.2f}")
        self.board.line("  The run stops early if a feature fails or raises design questions.")
        answer = self.approve_plan(planned, self.settings.budget_usd)
        if answer == "y":
            self.plan = [p.feature.id for p in planned]
            self.state.record_plan(self.plan, "approved" if not getattr(self.approve_plan, "auto", False) else "approved (--yes)")
        elif answer == "o":
            self.board.line("  approving one feature at a time instead")
            self.approve_plan = None
        else:
            self.state.record_plan([p.feature.id for p in planned], "not approved")
        return answer

    def show_gaps(self, statuses: dict[str, gaps.Status], scores: list[priority.Score]) -> None:
        self.board.phase("Gaps against GDD Appendix F")
        counts = {}
        for st in statuses.values():
            counts[st.kind] = counts.get(st.kind, 0) + 1
        self.board.line("  " + " · ".join(f"{k} {counts[k]}" for k in
                                         ("done", "partial", "missing", "blocked", "manual") if k in counts))
        eligible = [s for s in scores if s.eligible]
        self.board.phase("Priority scores (eligible features)")
        rows = [(n + 1, s.feature, self.checklist[s.feature].name[:44], s.total, s.explain())
                for n, s in enumerate(eligible)]
        self.board.table(("#", "ID", "Feature", "Score", "Why"), rows)
        self.state.next_table = [[str(r[0]), f"{r[1]} {self.checklist[r[1]].name}", str(r[3]), r[4]] for r in rows]
        blocked = [s for s in scores if not s.eligible and s.reason != "done"]
        self.state.blocked = [f"{s.feature} {self.checklist[s.feature].name}: {s.reason.removeprefix('blocked: ')}"
                              for s in blocked]
        no_module = [s for s in blocked if "module" in s.reason]
        modules = sorted({self.checklist[s.feature].module for s in no_module})
        manual = [s for s in blocked if s.reason.startswith("needs")]
        waiting = len(blocked) - len(no_module) - len(manual)
        parts = [f"{waiting} waiting for other features"]
        if no_module:
            parts.append(f"{len(no_module)} for modules that don't exist yet ({', '.join(modules)})")
        if manual:
            parts.append(f"{len(manual)} for the developer's check")
        self.board.line("  not eligible yet: " + ", ".join(parts))

    def why_nothing_left(self, statuses: dict[str, gaps.Status]) -> str:
        open_ = [fid for fid, st in statuses.items() if st.kind not in ("done", "manual")
                 and not any("module" in r for r in st.reasons)]
        if not open_:
            return "all requirements met: every feature in the existing modules is done"
        if self.skipped or self.outcome.failed:
            return "nothing left to try this run (the rest was skipped, failed, or is waiting for those)"
        return "nothing left that can be built now"

    # --- Cost ------------------------------------------------------------------------------

    def estimate(self, context: str, payload: dict) -> float:
        chars = len(context) + len(self.instructions) + len(json.dumps(payload))
        return estimate_cost(self.cost_model, chars, EST_OUTPUT_TOKENS)

    def affordable(self, estimate: float) -> bool:
        spent = self.runner.cost_usd()
        if spent + estimate > self.settings.budget_usd:
            self.outcome.reason = (f"budget: the next call could cost about ${estimate:.2f} and "
                                   f"${self.settings.budget_usd - spent:.2f} of ${self.settings.budget_usd:.2f} is left")
            return False
        return True

    # --- Write, verify, commit -------------------------------------------------------------

    def build_feature(self, feature: Feature, pick: priority.Score, context: str,
                      snap: Snapshot, tests: dict[str, TestRun]) -> tuple[Snapshot, dict[str, TestRun]]:
        module = feature.module
        self.last_questions = []
        before = tests[module].passing_classes()
        protected = writer.protected_tests(snap, feature)
        previous, error, questions = None, "", []
        attempt_error = ""   # the last real attempt's error; a budget stop must not replace it in the state file
        earlier = self.state.failed.get(feature.id)
        if earlier and earlier[1]:
            # An earlier run failed this feature: start from its error, as a retry within one run does.
            previous = {"files": [], "error": "An earlier run's attempt at this feature failed:\n" + earlier[1]}
            self.board.line(f"  carrying the error from an earlier run: {earlier[1].splitlines()[0][:150]}")
        for attempt in range(1, self.settings.attempts_per_feature + 1):
            payload = writer.build_payload(feature, previous, snap.source_dirs(module))
            if attempt > 1 and not self.affordable(self.estimate(context, payload)):
                error = self.outcome.reason
                break
            self.board.phase(f"Write {feature.id}, attempt {attempt} of {self.settings.attempts_per_feature}")
            code_files = [f for f in snap.files if f.module == module]
            self.board.line(f"  context: GDD {', '.join(feature.gdd_refs)} · {len(feature.deps)} dependency row{'s' if len(feature.deps) != 1 else ''} · "
                            f"{len(code_files)} Kotlin files · {len(context):,} characters"
                            + (" · with the previous attempt's error" if previous else ""))
            saved = self.log.request(feature.id, attempt, self.instructions, context, payload)
            if saved:
                self.board.line(f"  request saved: {saved}")
            calls_before = self.runner.usage.calls
            try:
                reply = self.runner.call(self.instructions, context, payload, writer.REPLY_SCHEMA)
            except AgentCallFailed as e:
                error = str(e)
                self.board.line(f"  call failed: {error}")
                previous = {"files": [], "error": error}
                continue
            finally:
                if self.runner.usage.calls > calls_before:
                    self.outcome.estimated_real_cost += self.estimate(context, payload)
                self.board.line(f"  cost so far: ${self.runner.cost_usd():.2f}")
            questions += [q for q in reply.get("gdd_questions", []) if q not in questions]
            self.last_questions = questions
            self.board.line(f"  reply: {reply.get('summary', '').strip()[:300]}")
            for f in reply.get("files", []):
                self.board.line(f"    {f['path']} ({f['content'].count(chr(10)) + 1} lines)")
            for q in reply.get("gdd_questions", []):
                self.board.line(f"    question: {q[:200]}")
            saved = self.log.reply(feature.id, attempt, reply)
            if saved:
                self.board.line(f"  reply saved before writing: {saved}")
            written = []
            try:
                written = writer.write_files(self.root, reply["files"], snap.source_dirs(module), protected)
                for w in written:
                    self.board.line(f"  {'changed' if w.old is not None else 'created'} {w.path}")
                self.board.line(f"  verifying: running {module} tests…")
                run = self.test_runner(self.root, module)
                new_snap = scan(self.root)
                error = self.verdict(feature, new_snap, run, before)
            except writer.UnsafeWrite as e:
                error = f"rejected before writing: {e}"
            except BaseException:
                writer.undo(self.root, written)
                raise
            self.log.result(feature.id, attempt, kept=not error, details=error)
            if not error:
                self.board.line(f"  ✓ {feature.test or 'types'} pass, no other test broke")
                commit = self.commit(feature, pick, reply, [w.path for w in written], attempt)
                self.state.record_built(feature.id, commit, [w.path for w in written])
                self.state.record_questions(feature.id, questions)
                self.outcome.built.append(feature.id)
                tests = dict(tests)
                tests[module] = run
                return new_snap, tests
            self.board.line("  ✗ " + error.splitlines()[0][:200])
            writer.undo(self.root, written)
            previous = {"files": reply["files"], "error": error}
            attempt_error = error
        self.board.line(f"  {feature.id} failed; its files were put back as they were")
        if attempt_error and error != attempt_error:
            error = f"{attempt_error}\n(The retry wasn't made: {error})"
        self.state.record_failed(feature.id, error)
        self.state.record_questions(feature.id, questions)
        self.outcome.failed.append(feature.id)
        return scan(self.root), tests

    def verdict(self, feature: Feature, snap: Snapshot, run: TestRun, before: set[str]) -> str:
        """Empty string if the feature is done and nothing else broke; otherwise what went wrong."""
        if not run.build_ok:
            return "The code didn't compile, or no tests ran:\n" + run.output
        problems = []
        own = gaps._own_status(feature, snap, {feature.module: run})
        if own.kind != "done":
            problems.append("The feature isn't done: " + "; ".join(own.reasons))
        broken = sorted(before - run.passing_classes())
        if broken:
            problems.append("Tests that passed before now fail: " + ", ".join(broken))
        if problems and run.failures:
            problems.append("Failed tests:\n" + "\n".join(run.failures[:20]))
        return "\n".join(problems)

    def commit(self, feature: Feature, pick: priority.Score, reply: dict, paths: list[str], attempt: int) -> str:
        if not self.settings.commit:
            return ""
        top = subprocess.run(["git", "rev-parse", "--show-toplevel"], cwd=self.root, capture_output=True, text=True)
        if top.returncode:
            self.board.line("  (not a git repository: not committed)")
            return ""
        name = feature.name if len(feature.name) <= 60 else feature.name[:57].rsplit(" ", 1)[0] + "…"
        title = f"{feature.id} {name} ({feature.gdd_cell})"
        body = (f"{reply.get('summary', '').strip()}\n\n"
                f"Written by the Starship Dispatch Builder ({self.runner.model}, attempt {attempt}); "
                f"priority score {pick.total}: {pick.explain()}.\n\n"
                f"Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>")
        subprocess.run(["git", "add", "--", *paths], cwd=self.root, check=True, capture_output=True)
        done = subprocess.run(["git", "commit", "-m", title, "-m", body, "--", *paths], cwd=self.root,
                              capture_output=True, text=True)
        if done.returncode:
            self.board.line(f"  commit failed: {done.stderr.strip()[:200]}")
            return ""
        sha = subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=self.root,
                             capture_output=True, text=True).stdout.strip()
        self.board.line(f"  committed {sha}: {title}")
        return sha
