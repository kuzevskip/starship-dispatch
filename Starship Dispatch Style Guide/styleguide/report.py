"""Turns a finished loop into files: the style guide, memory-lines.json, fixed copies of the audited
files, and a run report showing every attempt, score and reason (the blackboard)."""
import copy
import json
from datetime import datetime, timezone
from pathlib import Path

import jsonschema

from .guide import PASS_SCORE, StyleGuide
from .items import PLACEHOLDER_MEANINGS, Line
from .loop import Outcome

GENERATOR = "Starship Dispatch style-guide loop (Generator → Evaluator → Refiner)"
MEMORY_SCHEMA_PATH = Path(__file__).resolve().parent.parent / "schemas" / "memory-lines.schema.json"


def now() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat()


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


# --- memory-lines.json ----------------------------------------------------------------------------

def memory_lines(guide: StyleGuide, outcomes: list[Outcome]) -> dict:
    lines = []
    for o in outcomes:
        if o.escalation:
            continue
        mtype, view = o.line.id.split(".")
        lines.append({"memoryType": mtype, "view": view, "text": o.final.text, "score": o.final.score,
                      "provenance": "ai-generated",
                      "sources": list(dict.fromkeys(guide.kinds[o.line.kind].sources + ["2.14"]))})
    data = {"game": "Starship Dispatch", "contentType": "memoryLines", "schemaVersion": 1,
            "gddVersion": guide.gdd.version, "generatedAt": now(), "generator": GENERATOR,
            "placeholders": {p: PLACEHOLDER_MEANINGS[p] for p in ("{crewmate}", "{leader}", "{hazard}")},
            "views": {"crewScreen": "Crew screen, first person (4.9).",
                      "crewLog": "End-of-run Crew Log, shown as '<Name>: <text>' (2.13)."},
            "lines": lines}
    jsonschema.validate(data, json.loads(MEMORY_SCHEMA_PATH.read_text(encoding="utf-8")))
    return data


# --- Fixed copies of the audited files ---------------------------------------------------------------

def audited_files(guide: StyleGuide, outcomes: list[Outcome], audit_dir: Path, schema_dir: Path) -> dict[str, dict]:
    files: dict[str, dict] = {}
    for name in ("crew-lines.json", "hazard-text.json", "sector-events.json"):
        data = copy.deepcopy(json.loads((audit_dir / name).read_text(encoding="utf-8")))
        data["gddVersion"] = guide.gdd.version
        data["generatedAt"] = now()
        if "audited by" not in data["generator"]:
            data["generator"] = f"{data['generator']}; audited by the {GENERATOR}"
        files[name] = data
    for o in outcomes:
        if o.escalation or o.final.text == o.attempts[0].text:
            continue                # unchanged, or escalated: the shipped line stays until the developer decides
        node = files[o.line.origin]
        *path, key = o.line.location
        for step in path[:-1]:
            node = node[step]
        holder = node[path[-1]]
        holder[key] = o.final.text
        if "sources" in holder:
            holder["sources"] = list(dict.fromkeys(holder["sources"] + [v["rule"] for v in o.attempts[0].violations]))
    for name, data in files.items():
        schema = json.loads((schema_dir / name.replace(".json", ".schema.json")).read_text(encoding="utf-8"))
        jsonschema.validate(data, schema)
    return files


# --- Run report --------------------------------------------------------------------------------------

def _esc(text: str) -> str:
    return (text or "").replace("|", "\\|").replace("\n", " ")


def _rules(ev) -> str:
    return ", ".join(f"{v['rule']}{'' if v['severity'] == 'major' else ' (minor)'}" for v in ev.violations) or "none"


def summary_rows(outcomes: list[Outcome]) -> list[str]:
    rows = []
    groups: dict[str, list[Outcome]] = {}
    for o in outcomes:
        groups.setdefault(o.line.origin if o.line.origin != "new" else "memory-lines.json (new)", []).append(o)
    for name, group in groups.items():
        first = sum(o.attempts[0].score for o in group) / len(group)
        final = sum(o.final.score for o in group) / len(group)
        fixed = [o for o in group if not o.escalation and len(o.attempts) > 1]
        by_pass = {p: sum(1 for o in fixed if o.final.pass_no == p) for p in (1, 2, 3)}
        rows.append(f"| {name} | {len(group)} | {sum(1 for o in group if len(o.attempts) == 1 and o.attempts[0].passed)} | "
                    f"{len(fixed)} ({by_pass[1]} / {by_pass[2]} / {by_pass[3]}) | "
                    f"{sum(1 for o in group if o.escalation)} | {first:.0f} → {final:.0f} |")
    return rows


def run_report(guide: StyleGuide, outcomes: list[Outcome], meta: dict, questions: list[dict],
               usage_rows: list[str]) -> str:
    out = [f"# Style-guide loop: run report", "",
           f"**Status:** {meta['status']} · **Run:** {meta['run']} · **GDD:** v{guide.gdd.version} · "
           f"**Model:** {meta['model']} · **Time:** {meta['seconds']:.0f} s · **Cost:** {meta['cost']}", "",
           f"Pass mark: {PASS_SCORE}/100 with no major violation. Score = the Evaluator's four dimensions "
           f"(0–25 each) − 20 per code-check violation.", "",
           "## Summary", "",
           "| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |",
           "|---|---|---|---|---|---|", *summary_rows(outcomes), ""]

    new = [o for o in outcomes if o.line.origin == "new"]
    if new:
        out += ["## New memory lines (`memory-lines.json`)", "",
                "| Memory type | View | Final line | Score | Status |", "|---|---|---|---|---|"]
        for o in new:
            mtype, view = o.line.id.split(".")
            out.append(f"| `{mtype}` | {view} | {_esc(o.final.text)} | {o.final.score} | {o.status} |")
        out.append("")

    changed = [o for o in outcomes if len(o.attempts) > 1]
    out += ["## What the loop caught and fixed", "",
            "Each line that failed, every attempt in order. Edit size is the share of the first text that changed.", ""]
    for o in changed:
        out += [f"### `{o.line.id}` ({o.status}, edit size {o.edit_size():.2f})", ""]
        for a in o.attempts:
            label = "Draft" if a.pass_no == 0 and o.line.origin == "new" else ("Shipped" if a.pass_no == 0 else f"Pass {a.pass_no}")
            out.append(f"- **{label}** ({a.score}/100, {'pass' if a.passed else 'fail'}): “{_esc(a.text)}”")
            if a.changed:
                out.append(f"  - Refiner: {_esc(a.changed)}")
            out.append(f"  - Violations: {_rules(a)}")
            for v in a.violations:
                q = f" “{_esc(v['quote'])}”" if v.get("quote") else ""
                out.append(f"    - {v['rule']} ({v['severity']}, {v['by']}){q}: {_esc(v['problem'])}")
            if a.reason:
                out.append(f"  - Reason: {_esc(a.reason)}")
        out.append("")
    if not changed:
        out += ["No line needed refining.", ""]

    escalated = [o for o in outcomes if o.escalation]
    out += ["## Escalated to the developer", ""]
    if escalated:
        for o in escalated:
            e = o.escalation
            out += [f"- **`{e['lineId']}`**: {e['problem']} Best version: “{_esc(e['bestText'])}”. "
                    f"Last reason: {_esc(e['lastReason'])}"]
        out += ["", "Escalated memory lines are left out of `memory-lines.json` (the game shows its plain line for "
                    "that type, 4.9); escalated audit lines keep their shipped text.", ""]
    else:
        out += ["None.", ""]

    dropped = [(o.line.id, d) for o in outcomes for a in o.attempts for d in a.dropped]
    out += ["## Evaluator claims code rejected", "",
            "Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the "
            "style guide. These were dropped and didn't count.", ""]
    out += [f"- `{lid}`: {d.get('rule')} “{_esc(d.get('quote', ''))}”: {d['droppedBecause']}" for lid, d in dropped] or ["None."]
    out += ["", "## Passed first time", ""]
    out += [f"- `{o.line.id}` ({o.attempts[0].score}): “{_esc(o.attempts[0].text)}”"
            for o in outcomes if len(o.attempts) == 1 and not o.escalation] or ["None."]
    out += ["", "## Open questions", ""]
    qs = [{"agent": "style guide", "question": q["question"], "whyItMatters": q["status"]}
          for q in guide.questions] + questions
    out += [f"- **{q['agent']}**: {q['question']} *{q.get('whyItMatters', '')}*" for q in qs] or ["None."]
    out += ["", "## Agents", "", "| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |",
            "|---|---|---|---|---|---|---|", *usage_rows, ""]
    return "\n".join(out)


def run_json(outcomes: list[Outcome], meta: dict) -> dict:
    return {**meta, "lines": [{"lineId": o.line.id, "kind": o.line.kind, "origin": o.line.origin, "status": o.status,
                               "editSize": o.edit_size(), "attempts": [a.to_json() for a in o.attempts],
                               "escalation": o.escalation} for o in outcomes]}
