"""The human-readable record of a run: what passed, what changed and why, and what it cost."""


def _cell(text) -> str:
    return str(text if text is not None else "—").replace("|", "\\|").replace("\n", " ")


def render_report(result, runner, game: dict) -> str:
    out = [
        f"# Crew Run Report: {game['game']}",
        "",
        f"**Status:** {result.status} · **Model:** {runner.model} · **Effort:** {runner.effort} · **Duration:** {result.duration_s:.0f}s",
        "",
        "## Output",
        "",
        "| Lines in `crew-quotes.json` | Count |",
        "|---|---|",
        f"| Written and approved by the crew | {result.approved} |",
        f"| Written, but no review was available | {result.unreviewed} |",
        f"| Default template used (needs human review) | {result.defaults} |",
        f"| Fixed lines from the GDD | {len(game['fixed_lines'])} |",
        f"| **Total** | **{result.lines_total}** |",
        "",
    ]
    if result.notes:
        out += ["## Warnings", ""] + [f"- {n}" for n in result.notes] + [""]

    out += ["## Agents", "", "| Agent | Calls | Failed attempts | Input tokens | Output tokens |", "|---|---|---|---|---|"]
    for name, u in runner.usage.items():
        out.append(f"| {name} | {u.calls} | {u.failed_attempts} | {u.input_tokens:,} | {u.output_tokens:,} |")
    total_in = sum(u.input_tokens for u in runner.usage.values())
    total_out = sum(u.output_tokens for u in runner.usage.values())
    out += ["", f"**Total:** {total_in + total_out:,} tokens · **Cost:** ${runner.cost_usd():.4f}", ""]

    out += ["## Decision Log", ""]
    if result.decisions:
        out += ["Every line sent back, and why.", "", "| Caught by | Slot | Rejected line | Check | Reason |", "|---|---|---|---|---|"]
        for d in result.decisions:
            out.append(f"| {d['stage']} | {_cell(d['slot_id'])} | {_cell(d['line'])} | {_cell(d['check'])} | {_cell(d['reason'])} |")
    else:
        out.append("Nothing was sent back in this run.")
    out.append("")

    out += ["## Open Questions", "", "Facts the agents needed but the GDD doesn't define. They were not invented.", ""]
    if result.open_questions:
        out += ["| Agent | Question | Why it matters |", "|---|---|---|"]
        for q in result.open_questions:
            out.append(f"| {q['agent']} | {_cell(q['question'])} | {_cell(q['why_it_matters'])} |")
    else:
        out.append("None.")
    out.append("")
    return "\n".join(out)
