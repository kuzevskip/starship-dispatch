#!/usr/bin/env python3
"""Does it sound like Starship Dispatch? Writes the same two lines with no GDD, and judges both versions.

Two lines, following the class exercise (one high-stakes moment, one piece of world-building):
  - high stakes:   the line when a crew member is hurt at the swarm nest (swarm_nest.failed)
  - world-building: the Ion current event's introduction (E3.intro)

The baseline is what a developer gets by asking for the line directly, with no game documents.
The pipeline's version is read from the published game files. Both go through the same code
checks and the same Critic (which reads the GDD). Output: output/baseline-comparison.md

  --dry-run   offline with the fake API (output/dry-run/baseline-comparison.md)
"""
import argparse
import os
import sys
from pathlib import Path

from pipeline.agents import Agent, AgentCallFailed, FatalAPIError, Runner
from pipeline.checks import check_reviews, check_text, write_text
from pipeline.contracts import CRITIC_CHECKS, build_items, critic_schema
from pipeline.gdd import GDD, read_facts
from pipeline.pipeline import load_agents
from pipeline.retrieval import context_for

ROOT = Path(__file__).resolve().parent
GDD_PATH = ROOT / "gdd" / "starship-dispatch-gdd-v1.2.md"

BASELINE_WRITER = Agent(
    name="baseline-writer", description="A writer with no game documents.", effort="medium",
    system="You write short text for a mobile sci-fi game. Reply with JSON: {\"text\": \"...\"}.")
BASELINE_CONTEXT = "No game documents are provided for this request."
REQUESTS = {
    "swarm_nest.failed": ("hazards", "Write the mission report line shown when a crew member is injured at a "
                                     "swarm nest during a planet mission. Use {crewmate} for the injured crew "
                                     "member's name. At most 160 characters."),
    "E3.intro": ("events", "Write the introduction for a random event where the ship meets an ion current. "
                           "The player then chooses to ride the current or stay on course. At most 240 characters."),
}


def published_text(content_dir: Path, item_id: str) -> str:
    import json
    if item_id == "swarm_nest.failed":
        doc = json.loads((content_dir / "hazard-text.json").read_text(encoding="utf-8"))
        return next(h for h in doc["hazards"] if h["id"] == "swarm_nest")["failed"]["text"]
    doc = json.loads((content_dir / "sector-events.json").read_text(encoding="utf-8"))
    return next(e for e in doc["events"] if e["id"] == "E3")["intro"]["text"]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--model", default="claude-sonnet-5-5")
    args = parser.parse_args()

    out_dir = ROOT / "output" / ("dry-run" if args.dry_run else "")
    if not (out_dir / "hazard-text.json").exists():
        print(f"No game files in {out_dir}. Run the pipeline first.", file=sys.stderr)
        return 2
    if args.dry_run:
        from pipeline.fake_client import FakeClient, demo_script
        client, model = FakeClient(_dry_script(demo_script)), "dry-run"
    else:
        if not (os.environ.get("ANTHROPIC_API_KEY") or os.environ.get("ANTHROPIC_AUTH_TOKEN")):
            print("No API key found. Set ANTHROPIC_API_KEY, or use --dry-run.", file=sys.stderr)
            return 2
        import anthropic
        client, model = anthropic.Anthropic(timeout=600.0), args.model

    gdd = GDD(GDD_PATH)
    facts = read_facts(gdd)
    items = {i.id: i for job in build_items(facts).values() for i in job}
    runner = Runner(client=client, model=model)
    critic = load_agents(ROOT / ".claude" / "agents")["critic"]
    rows = []
    try:
        for item_id, (job, request) in REQUESTS.items():
            item = items[item_id]
            baseline = runner.call(BASELINE_WRITER, BASELINE_CONTEXT, {"request": request},
                                   {"type": "object", "properties": {"text": {"type": "string"}},
                                    "required": ["text"], "additionalProperties": False})["text"].strip()
            versions = {"baseline": baseline, "pipeline": published_text(out_dir, item_id)}
            payload = {"job": job, "checks": [{"name": k, "meaning": v} for k, v in CRITIC_CHECKS.items()],
                       "items": [{"itemId": item.id, **item.spec,
                                  "candidates": [{"candidateId": f"{item.id}#{name}", "text": text}
                                                 for name, text in versions.items()]}],
                       "approvedElsewhere": []}
            reply = runner.call(critic, context_for(gdd, job), payload, critic_schema())
            reviews, _ = check_reviews(reply["reviews"], {f"{item.id}#{n}" for n in versions}, gdd)
            for name, text in versions.items():
                r = reviews.get(f"{item.id}#{name}")
                rows.append((item_id, name, text, check_text(text, item, facts), r))
    except (AgentCallFailed, FatalAPIError) as e:
        print(f"Stopped: {e}", file=sys.stderr)
        return 2

    out = ["# Does it sound like Starship Dispatch?", "",
           "The same two lines, written once with no game documents (baseline) and once by the pipeline from the GDD. "
           "Both go through the pipeline's code checks and its Critic, which reads the GDD.", "",
           "| Line | Version | Text | Code checks | Critic |", "|---|---|---|---|---|"]
    for item_id, name, text, errors, r in rows:
        code = "pass" if not errors else "; ".join(errors)
        verdict = "not reviewed" if r is None else (
            f"pass, quality {r['quality']}: {r['reason']}" if r["verdict"] == "pass"
            else f"fail, {r['failedCheck']} ({', '.join(r['gddRefs'])}): {r['reason']}")
        cell = lambda s: str(s).replace("|", "\\|")
        out.append(f"| `{item_id}` | {name} | {cell(text)} | {cell(code)} | {cell(verdict)} |")
    out += ["", f"Cost of this comparison: ${runner.cost_usd():.3f}", ""]
    write_text(out_dir / "baseline-comparison.md", "\n".join(out))
    print("\n".join(out))
    return 0


def _dry_script(demo_script):
    """In a dry run, the baseline writer returns typical generic text and the Critic fails it."""
    generic = {"swarm_nest.failed": "The alien swarm overwhelmed {crewmate}, dragging them screaming into the hive!",
               "E3.intro": "Your starship, the Nova Drifter, detects a shimmering ion current near the Kepler Rift."}

    def script(agent, job, payload, count):
        if "request" in payload:
            key = "swarm_nest.failed" if "swarm" in payload["request"] else "E3.intro"
            return {"text": generic[key]}
        data = demo_script(agent, job, payload, 1 if agent != "critic" else 2)
        for r in data.get("reviews", []):
            if r["candidateId"].endswith("#baseline"):
                r.update(verdict="fail", failedCheck="invented_fact", gddRefs=["2.14 W4", "2.14 W8"], quality=1,
                         reason="Invents names and places (and, for the swarm, an outcome) the GDD doesn't have.")
        return data
    return script


if __name__ == "__main__":
    sys.exit(main())
