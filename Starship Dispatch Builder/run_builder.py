#!/usr/bin/env python3
"""Starship Dispatch Builder: reads the GDD's feature checklist, scans the game's codebase,
decides what to build next, and writes it.

Each pass: scan the code and run the tests → find the gaps against GDD Appendix F → score them →
ask the developer → write the code with Claude → run the tests → commit, or undo → scan again.
Progress, decisions and questions are kept in BUILDER_STATE.md.

  --dry-run         offline with a scripted fake API, on a temporary copy of the game (no key, no cost)
  --yes             don't ask before each feature
  --max-features N  build up to N features (default 1). With N > 1 the run starts with a plan: the top N
                    eligible features and their estimated cost, approved once; then it builds them in
                    order, stopping early if one fails or raises a design question
  --budget USD      never start a call that could take the run over this (default 2.00)
"""
import argparse
import os
from datetime import datetime
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
CAPSTONE = ROOT.parent
DEFAULT_GAME = CAPSTONE / "Starship Dispatch"
DEFAULT_GDD = CAPSTONE / "Starship Dispatch GDD" / "source" / "starship-dispatch-gdd-v1.5.md"
DRY_RUN_DIR = ROOT / "output" / "dry-run"


def ask(feature, score, estimate) -> str:
    while True:
        try:
            answer = input(f"\nBuild {feature.id} {feature.name}? [y]es / [n]o, skip it / [q]uit: ").strip().lower()
        except EOFError:
            return "q"
        if answer[:1] in ("y", "n", "q"):
            return answer[:1]


def yes(feature, score, estimate) -> str:
    return "y"


yes.auto = True


def ask_plan(planned, budget) -> str:
    while True:
        try:
            answer = input(f"\nBuild these {len(planned)} features in this run, within ${budget:.2f}? "
                           "[y]es / [o]ne at a time instead / [q]uit: ").strip().lower()
        except EOFError:
            return "q"
        if answer[:1] in ("y", "o", "q"):
            return answer[:1]


def yes_plan(planned, budget) -> str:
    return "y"


yes_plan.auto = True


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dry-run", action="store_true", help="offline, fake API, temporary copy of the game")
    parser.add_argument("--yes", action="store_true", help="don't ask before each feature")
    parser.add_argument("--max-features", type=int, default=1, help="features to build this run (default 1)")
    parser.add_argument("--budget", type=float, default=2.00, help="dollar cap for this run (default 2.00)")
    parser.add_argument("--model", default="claude-opus-5-5", help="Claude model ID (default claude-opus-5-5)")
    parser.add_argument("--effort", default="high", choices=["low", "medium", "high", "xhigh"],
                        help="effort level (default high)")
    parser.add_argument("--game", type=Path, default=DEFAULT_GAME, help="the game project's root")
    parser.add_argument("--gdd", type=Path, default=DEFAULT_GDD, help="the GDD markdown with Appendix F")
    parser.add_argument("--state", type=Path, default=ROOT / "BUILDER_STATE.md", help="the state file")
    parser.add_argument("--no-commit", action="store_true", help="write and verify, but don't git commit")
    args = parser.parse_args()

    from builder.agents import Runner
    from builder.checklist import ChecklistError, load_checklist
    from builder.gdd import GDD, GDDError
    from builder.loop import Builder, Settings
    from builder.state import State

    try:
        gdd = GDD(args.gdd)
        checklist = load_checklist(gdd)
    except (GDDError, ChecklistError, OSError) as e:
        print(f"Can't read the feature checklist: {e}\nNothing was changed.", file=sys.stderr)
        return 2
    if not (args.game / "gradlew").exists():
        print(f"No Gradle project at {args.game} (no gradlew). Nothing was changed.", file=sys.stderr)
        return 2

    if args.dry_run:
        from builder.fake_client import FakeClient
        # Never touch the real game in a dry run: work on a fresh copy, outside git.
        shutil.rmtree(DRY_RUN_DIR, ignore_errors=True)
        game = DRY_RUN_DIR / "game"
        shutil.copytree(args.game, game, ignore=shutil.ignore_patterns("build", ".gradle", ".kotlin", ".idea"))
        state = State.load(DRY_RUN_DIR / "BUILDER_STATE.md")
        runner = Runner(FakeClient(), "fake-model", args.effort)
        settings = Settings(args.max_features, args.budget, commit=False, mode="dry run",
                            log_dir=DRY_RUN_DIR / "runs" / datetime.now().strftime("%Y-%m-%d_%H%M%S"))
        approve, approve_plan, cost_model = yes, yes_plan, args.model
        print(f"Dry run: fake API, working on a copy of the game in {game}")
    else:
        if not (os.environ.get("ANTHROPIC_API_KEY") or os.environ.get("ANTHROPIC_AUTH_TOKEN")):
            print("No API key found. Set ANTHROPIC_API_KEY (see README), or try it offline with:\n"
                  "  python run_builder.py --dry-run\nNothing was changed.", file=sys.stderr)
            return 2
        import anthropic
        game = args.game
        state = State.load(args.state)
        runner = Runner(anthropic.Anthropic(), args.model, args.effort)
        settings = Settings(args.max_features, args.budget, commit=not args.no_commit, mode="real",
                            log_dir=ROOT / "runs" / datetime.now().strftime("%Y-%m-%d_%H%M%S"))
        approve, cost_model = (yes if args.yes else ask), args.model
        approve_plan = yes_plan if args.yes else ask_plan

    instructions = (ROOT / "prompts" / "builder.md").read_text(encoding="utf-8")
    builder = Builder(game, gdd, checklist, runner, state, instructions, settings, approve, cost_model=cost_model,
                      approve_plan=approve_plan)
    print(f"GDD v{gdd.version}: {len(checklist.features)} features in Appendix F · model {args.model} · "
          f"up to {settings.max_features} feature(s), ${settings.budget_usd:.2f} cap")
    outcome = builder.run()

    print("\n━━ Done " + "━" * 64)
    print(f"  built: {', '.join(outcome.built) or 'nothing'} · failed: {', '.join(outcome.failed) or 'nothing'}")
    print(f"  stopped because: {outcome.reason}")
    if args.dry_run:
        u = runner.usage
        print(f"  fake calls: {u.calls} · a real run of these calls on {args.model} would cost about "
              f"${outcome.estimated_real_cost:.2f} (estimate: prompt size plus 16k output tokens per call)")
    else:
        print(f"  cost: ${outcome.cost_usd:.2f} ({runner.usage.calls} calls, {runner.usage.input_tokens:,} input, "
              f"{runner.usage.cache_read_tokens:,} cached, {runner.usage.output_tokens:,} output tokens)")
    print(f"  state: {state.path}")
    return 0 if not outcome.failed else 1


if __name__ == "__main__":
    sys.exit(main())
