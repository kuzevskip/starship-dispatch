#!/usr/bin/env python3
"""Generate Starship Dispatch's fixed game text from the GDD.

Writes output/crew-lines.json, output/hazard-text.json, output/sector-events.json and
output/run-report.md. A run that fails or is stopped leaves those files as they were; its
working files and report are kept in output/runs/<run id>/.

  --dry-run   run offline with a scripted fake API: no key, no cost (output/dry-run/)
"""
import argparse
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
DEFAULT_GDD = ROOT / "gdd" / "starship-dispatch-gdd-v1.2.md"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dry-run", action="store_true", help="run offline with a scripted fake API (no key, no cost)")
    parser.add_argument("--model", default="claude-sonnet-5-5", help="Claude model ID (default: claude-sonnet-5-5)")
    parser.add_argument("--effort", default="medium", choices=["low", "medium", "high"],
                        help="effort for agents that don't set their own (default: medium)")
    parser.add_argument("--candidates", type=int, default=3, help="candidate lines per item (default: 3)")
    parser.add_argument("--gdd", type=Path, default=DEFAULT_GDD, help="path to the GDD markdown")
    args = parser.parse_args()

    from pipeline.agents import ESTIMATE_MODEL, FatalAPIError, Runner
    from pipeline.gdd import GDD, GDDError
    from pipeline.pipeline import Pipeline, load_agents

    if not args.dry_run and not (os.environ.get("ANTHROPIC_API_KEY") or os.environ.get("ANTHROPIC_AUTH_TOKEN")):
        print("No API key found. Set ANTHROPIC_API_KEY in your environment (see README, 'Running it'),\n"
              "or try the pipeline offline with:  python run_pipeline.py --dry-run\nNothing was changed.",
              file=sys.stderr)
        return 2
    try:
        gdd = GDD(args.gdd)
    except (GDDError, OSError) as e:
        print(f"Can't use the GDD at {args.gdd}: {e}\nNothing was changed.", file=sys.stderr)
        return 2

    if args.dry_run:
        from pipeline.fake_client import FakeClient
        client, model, out_dir, estimate = FakeClient(), "dry-run", ROOT / "output" / "dry-run", ESTIMATE_MODEL
    else:
        import anthropic
        client, model, out_dir, estimate = anthropic.Anthropic(timeout=600.0), args.model, ROOT / "output", None

    runner = Runner(client=client, model=model, effort=args.effort)
    pipeline = Pipeline(runner, gdd, load_agents(ROOT / ".claude" / "agents"), out_dir,
                        candidates=args.candidates, estimate_model=estimate)
    try:
        result = pipeline.run()
    except (FatalAPIError, GDDError) as e:
        return _abort(pipeline, f"Stopped: {e}")
    except KeyboardInterrupt:
        runner.stop.set()
        return _abort(pipeline, "Stopped by the user.")
    except Exception as e:  # last resort: never end with a traceback or a half-written game file
        return _abort(pipeline, f"Stopped by an unexpected error: {type(e).__name__}: {e}")

    print()
    for job, s in result.stats.items():
        print(f"{job:8} {s.items} items · {s.candidates} candidates · code rejected {s.code_rejected} · "
              f"Blind Reader misread {s.blind_misread} · Critic failed {s.critic_failed} · defaults {s.defaults}")
    cost = f"${result.cost_usd:.2f}"
    if result.estimated_cost_usd is not None:
        cost += f" (a real run on {estimate} would cost roughly ${result.estimated_cost_usd:.2f} plus thinking)"
    print(f"\nStatus: {result.status} · {result.duration_s:.0f} s · {cost}")
    if result.published:
        print(f"Game files: {out_dir}/crew-lines.json, hazard-text.json, sector-events.json")
        print(f"Report:     {out_dir / 'run-report.md'}")
        return 0
    print(f"{result.message}\nReport: {pipeline.run_dir / 'run-report.md'}", file=sys.stderr)
    return 1


def _abort(pipeline, message: str) -> int:
    pipeline.abort(message)
    print(f"\n{message}\nThe game files in {pipeline.out_dir} were not changed.\n"
          f"Report: {pipeline.run_dir / 'run-report.md'}", file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main())
