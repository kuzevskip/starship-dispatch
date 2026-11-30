"""Run the Starship Dispatch style-guide loop.

  --guide-only   write output/style-guide.json from the GDD and stop (no API calls)
  --dry-run      run offline with a scripted fake API: no key, no cost (output/dry-run/)
  --job          all (default), memory (new memory lines only) or audit (assignment 4's lines only)
  --lines        only these line IDs (comma-separated), e.g. to refine a few audit lines again
  --audit-from   the folder whose crew-lines/hazard-text/sector-events files the audit starts from
                 (default audit-input/; output/audit/ continues from the last run's fixes)
  --cap          the most a real run may spend, in USD (required for a real run)
  --publish-to-game  after you've reviewed a run: validate output/ against the schemas, list every line that
                     would change in the game, and on your "y" copy the files into the game's content/ and run
                     its content tests (the old files go back if they fail). No API calls.
     --yes           publish without asking (the changes are still listed and logged)
     --build-web     then build the web game and zip it for itch.io (../Release/starship-dispatch-web.zip)

A real run needs ANTHROPIC_API_KEY. Nothing in output/ changes unless the run completes, and nothing reaches the
game until you publish it.
"""
import argparse
import os
import shutil
import sys
import time
from datetime import datetime
from pathlib import Path

from styleguide import publish, report
from styleguide.agents import ESTIMATE_MODEL, FatalAPIError, Runner, RunStopped
from styleguide.gdd import GDD
from styleguide.guide import build
from styleguide.items import audit_items, memory_items
from styleguide.loop import BudgetReached, Loop

ROOT = Path(__file__).resolve().parent
GDD_PATH = ROOT / "gdd" / "starship-dispatch-gdd-v1.5.md"
AUDIT_DIR = ROOT / "audit-input"
AGENTS_DIR = ROOT / ".claude" / "agents"
GAME_DIR = ROOT.parent / "Starship Dispatch"
RELEASE_ZIP = ROOT.parent / "Release" / "starship-dispatch-web.zip"
DEFAULT_MODEL = "claude-sonnet-5-5"


def main(argv=None) -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--guide-only", action="store_true")
    p.add_argument("--dry-run", action="store_true")
    p.add_argument("--job", choices=["all", "memory", "audit"], default="all")
    p.add_argument("--model", default=DEFAULT_MODEL)
    p.add_argument("--lines", help="comma-separated line IDs to run (default: all lines of the job)")
    p.add_argument("--audit-from", type=Path, default=AUDIT_DIR)
    p.add_argument("--cap", type=float, help="spending cap in USD (required for a real run)")
    p.add_argument("--publish-to-game", action="store_true")
    p.add_argument("--yes", action="store_true", help="with --publish-to-game: don't ask for confirmation")
    p.add_argument("--build-web", action="store_true", help="with --publish-to-game: build and zip the web game")
    p.add_argument("--game", type=Path, default=GAME_DIR, help=argparse.SUPPRESS)          # tests use a temp game
    p.add_argument("--workers", type=int, default=4)
    p.add_argument("--out", type=Path, default=ROOT / "output", help=argparse.SUPPRESS)   # tests use a temp folder
    args = p.parse_args(argv)

    out: Path = args.out
    if args.publish_to_game:
        return publish_to_game(out, args.game, args.yes, args.build_web)

    guide = build(GDD(GDD_PATH))
    if args.guide_only:
        report.write_json(out / "style-guide.json", guide.to_json())
        print(f"Wrote {out / 'style-guide.json'}: {len(guide.rules)} rules from GDD v{guide.gdd.version}.")
        return 0

    if args.dry_run:
        from styleguide.fake_client import FakeClient
        client = FakeClient()
    else:
        if args.cap is None:
            p.error("a real run needs --cap (the most it may spend, in USD); estimate it with --dry-run first")
        if not os.environ.get("ANTHROPIC_API_KEY"):
            p.error("ANTHROPIC_API_KEY isn't set")
        import anthropic
        client = anthropic.Anthropic()

    lines = []
    if args.job in ("all", "memory"):
        lines += memory_items(guide.gdd)
    if args.job in ("all", "audit"):
        lines += audit_items(args.audit_from, guide.facts)
        if args.audit_from.resolve() != AUDIT_DIR.resolve():     # the ship-name guard compares with these
            shipped = {ln.id: ln.text for ln in audit_items(AUDIT_DIR, guide.facts)}
            for ln in lines:
                ln.shipped = shipped.get(ln.id)
    every_line = list(lines)          # the agents and the distinctness check see whole slots, even with --lines
    if args.lines:
        wanted = {x.strip() for x in args.lines.split(",") if x.strip()}
        unknown = wanted - {ln.id for ln in lines}
        if unknown:
            p.error(f"unknown line IDs: {', '.join(sorted(unknown))}")
        lines = [ln for ln in lines if ln.id in wanted]

    stamp = datetime.now().strftime("%Y%m%d-%H%M%S")
    run_dir = (out / "dry-run" if args.dry_run else out / "runs") / stamp
    runner = Runner(client, args.model)
    loop = Loop(guide, runner, run_dir, AGENTS_DIR, cap_usd=None if args.dry_run else args.cap, workers=args.workers)
    print(f"Run {stamp}: {len(lines)} lines, model {args.model}" + (" (dry run)" if args.dry_run else f", cap ${args.cap:.2f}"))

    started = time.time()
    status, outcomes = "complete", []
    try:
        outcomes = loop.run(lines, context=every_line)
    except (BudgetReached, FatalAPIError, RunStopped) as e:
        status = f"stopped: {e}"
    seconds = time.time() - started

    cost = f"${runner.cost_usd():.2f}"
    if args.dry_run:
        cost += f" (fake API; a real run on {ESTIMATE_MODEL} would cost about ${runner.cost_usd(ESTIMATE_MODEL):.2f})"
    meta = {"status": status, "run": stamp, "model": args.model, "seconds": seconds, "cost": cost,
            "gddVersion": guide.gdd.version}
    usage_rows = [f"| {name} | {u.calls} | {u.failed_attempts} | {u.input_tokens:,} | {u.cache_write_tokens:,} | "
                  f"{u.cache_read_tokens:,} | {u.output_tokens:,} |" for name, u in runner.usage.items()]

    if status != "complete":
        print(f"\nStatus: {status}\nCost: {cost}\nNothing in {out} changed. Requests and replies: {run_dir / 'calls'}")
        return 1

    report.write_json(run_dir / "style-guide.json", guide.to_json())
    new = [o for o in outcomes if o.line.origin == "new"]
    audited = [o for o in outcomes if o.line.origin != "new"]
    if new:
        report.write_json(run_dir / "memory-lines.json", report.memory_lines(guide, new))
    if audited:
        for name, data in report.audited_files(guide, audited, args.audit_from, AUDIT_DIR / "schemas").items():
            report.write_json(run_dir / "audit" / name, data)
    report.write_json(run_dir / "run.json", report.run_json(outcomes, meta))
    (run_dir / "run-report.md").write_text(report.run_report(guide, outcomes, meta, loop.questions, usage_rows),
                                           encoding="utf-8")

    if not args.dry_run:      # publish the finished run into output/
        for name in ("style-guide.json", "memory-lines.json", "run-report.md", "run.json"):
            if (run_dir / name).exists():
                shutil.copy2(run_dir / name, out / name)
        if (run_dir / "audit").exists():
            shutil.copytree(run_dir / "audit", out / "audit", dirs_exist_ok=True)

    escalated = sum(1 for o in outcomes if o.escalation)
    fixed = sum(1 for o in outcomes if len(o.attempts) > 1 and not o.escalation)
    print(f"\nStatus: complete · {seconds:.0f} s · {cost}")
    print(f"{len(outcomes)} lines: {len(outcomes) - fixed - escalated} passed first time, {fixed} fixed, {escalated} escalated")
    print(f"Report: {run_dir / 'run-report.md'}")
    if not args.dry_run:
        print("Read the report, then put the lines in the game with --publish-to-game.")
    return 0


def _confirm(todo: list[publish.Change]) -> bool:
    """Show every line that would change in the game, and ask."""
    print(f"{len(todo)} line(s) would change in the game:\n")
    for c in todo:
        print(f"  {c.file}  {c.where}")
        if c.old is not None:
            print(f"    was: {c.old}")
        print(f"    now: {c.new}\n")
    try:
        return input("Publish these to the game? [y/N] ").strip().lower() in ("y", "yes")
    except EOFError:
        return False


def _confirm_without_asking(todo: list[publish.Change]) -> bool:
    """--yes: the changes are still listed, and logged."""
    for c in todo:
        print(f"  {c.file}  {c.where}: {c.new}")
    print(f"{len(todo)} line(s); publishing without asking (--yes).")
    return True


def publish_to_game(out: Path, game: Path, yes: bool, web: bool) -> int:
    """The Import step: validate, review, copy, test (publish.py)."""
    srcs = publish.sources(out, ROOT / "schemas" / "memory-lines.schema.json", AUDIT_DIR / "schemas")
    confirm = _confirm_without_asking if yes else _confirm
    print(f"Publishing {', '.join(s.name for s in srcs) or 'nothing'} from {out} to {game / 'content'}")
    result = publish.publish(srcs, game / "content", lambda: publish.content_tests(game), confirm,
                             out / "publish-log.md")
    print(result.message)
    if not result.ok:
        return 1
    if web:
        print("Building the web game…")
        passed, message = publish.build_web(game, RELEASE_ZIP)
        print(message if passed else "The web build failed:\n" + "\n".join(message.strip().splitlines()[-25:]))
        return 0 if passed else 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
