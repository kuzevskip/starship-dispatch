#!/usr/bin/env python3
"""Run the Starship Dispatch content crew. Output: output/crew-quotes.json and output/run-report.md"""
import argparse
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dry-run", action="store_true", help="Run offline with a scripted fake API: no key, no cost")
    parser.add_argument("--model", default="claude-sonnet-5-5", help="Claude model ID")
    parser.add_argument("--effort", default="medium", choices=["low", "medium", "high"], help="Model effort level")
    args = parser.parse_args()

    from crew.agents import FatalAPIError, Runner
    from crew.bridge import write_text
    from crew.pipeline import Crew, load_crew_agents

    if args.dry_run:
        from crew.fake_client import FakeClient
        client, model, out_dir = FakeClient(), "dry-run", ROOT / "output" / "dry-run"
    else:
        import anthropic
        client, model, out_dir = anthropic.Anthropic(timeout=180.0), args.model, ROOT / "output"

    game = json.loads((ROOT / "game-data" / "crew.json").read_text(encoding="utf-8"))
    runner = Runner(client=client, model=model, effort=args.effort)
    crew = Crew(runner, game, load_crew_agents(ROOT / ".claude" / "agents"), out_dir)

    try:
        result = crew.run()
    except FatalAPIError as e:
        return _abort(out_dir, write_text, f"Stopped: {e}")
    except Exception as e:  # last resort: never end with a traceback or a half-written game file
        return _abort(out_dir, write_text, f"Stopped by an unexpected error: {type(e).__name__}: {e}")

    print(f"\n{result.lines_total} lines in {out_dir / 'crew-quotes.json'}")
    print(f"{result.approved} approved, {result.unreviewed} unreviewed, {result.defaults} default, "
          f"{result.rewrites} sent back, ${runner.cost_usd():.4f}")
    print(f"Report: {out_dir / 'run-report.md'}")
    return 0


def _abort(out_dir: Path, write_text, message: str) -> int:
    print(f"\n{message}\nNo game file was changed.", file=sys.stderr)
    write_text(out_dir / "run-report.md", f"# Crew Run Report\n\n**Status:** aborted\n\n{message}\n\nNo game file was changed.\n")
    return 2


if __name__ == "__main__":
    sys.exit(main())
