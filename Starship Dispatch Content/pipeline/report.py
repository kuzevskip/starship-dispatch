"""Writes run-report.md: what was produced, what every check caught, what it cost."""

JOB_TITLES = {"crew": "Crew lines", "hazards": "Hazard text", "events": "Event text"}
FILES = {"crew": "crew-lines.json", "hazards": "hazard-text.json", "events": "sector-events.json"}


def _cell(text) -> str:
    return str(text).replace("|", "\\|").replace("\n", " ")


def render_report(r, estimate_model: str | None = None) -> str:
    out = ["# Content Pipeline Run Report", ""]
    cost = f"${r.cost_usd:.2f}"
    if r.estimated_cost_usd is not None:
        cost += f" (dry run; about ${r.estimated_cost_usd:.2f} on {estimate_model} at these token counts)"
    out += [f"**Status:** {r.status} · **Run:** {r.run_id} · **GDD:** v{r.gdd_version} · **Model:** {r.model} · "
            f"**Time:** {r.duration_s:.0f} s · **Cost:** {cost}", ""]
    if r.message:
        out += [r.message, ""]
    if r.status == "complete":
        out += ["The game loader accepted all three files, and they were copied to `output/`.", ""]
    if r.loader_problems:
        out += ["## Game loader problems", ""] + [f"- {_cell(p)}" for p in r.loader_problems] + [""]

    if r.stats:
        out += ["## Output", "",
                "| File | Lines | Approved in round 1 | Round 2 | Round 3 | Plain defaults (flagged) |",
                "|---|---|---|---|---|---|"]
        for job, s in r.stats.items():
            rounds = [s.approved_by_round.get(n, 0) for n in (1, 2, 3)]
            extra = " + 1 fixed line from the GDD" if job == "crew" else ""
            out.append(f"| `{FILES[job]}` | {s.items}{extra} | {rounds[0]} | {rounds[1]} | {rounds[2]} | {s.defaults} |")
        out.append("")

        out += ["## What the checks caught", "",
                "Every candidate goes through code checks first. The Blind Reader then reads it without its label, "
                "and the Critic checks it against the GDD. A candidate is used only if it passes all three.", "",
                "| Job | Candidates written | Rejected by code | Misread by the Blind Reader | Failed by the Critic |",
                "|---|---|---|---|---|"]
        for job, s in r.stats.items():
            checks = ", ".join(f"{k} {v}" for k, v in sorted(s.critic_failed_by_check.items()))
            out.append(f"| {JOB_TITLES[job]} | {s.candidates} | {s.code_rejected} | {s.blind_misread} | "
                       f"{s.critic_failed}{f' ({checks})' if checks else ''} |")
        out.append("")
        for stage, title in (("critic", "Critic"), ("blind", "Blind Reader"), ("code", "Code checks")):
            entries = [c for c in r.caught if c["stage"] == stage]
            out += [f"### {title} ({len(entries)})", ""]
            if not entries:
                out += ["Nothing caught.", ""]
                continue
            if stage == "critic":
                out += ["| Job | Item | Round | Check | GDD | Line | Reason |", "|---|---|---|---|---|---|---|"]
                out += [f"| {c['job']} | {c['itemId']} | {c['round']} | {c['check']} | {', '.join(c['refs'])} | "
                        f"{_cell(c['text'])} | {_cell(c['reason'])} |" for c in entries]
            else:
                out += ["| Job | Item | Round | Line | Problem |", "|---|---|---|---|---|"]
                out += [f"| {c['job']} | {c['itemId']} | {c['round']} | {_cell(c['text'])} | {_cell(c['reason'])} |"
                        for c in entries]
            out.append("")

        defaults = [(job, o) for job, outs in r.outcomes.items() for o in outs.values()
                    if o.provenance == "default-template"]
        out += ["## Flagged for a human", ""]
        if defaults:
            out += ["These items had no line pass every check after 3 rounds, so they use a plain default "
                    "(`provenance: default-template`, `loreVerified: false`). Replace them by hand.", ""]
            out += [f"- **{job}** `{o.item_id}`: {_cell(o.text)}" for job, o in defaults]
        else:
            out += ["Nothing. Every line passed all checks."]
        out.append("")

    if r.voice_sheets:
        out += ["## Voice sheets", "", "| Speaker | Default tone | How they talk | Never says |", "|---|---|---|---|"]
        out += [f"| {s['speakerId']} | {s['defaultTone']} | {_cell(s['speechStyle'])} | "
                f"{_cell('; '.join(s['neverSays']))} |" for s in r.voice_sheets]
        out.append("")

    if r.retrieval:
        out += ["## Retrieval", "", "Each job read only these GDD sections (the Blind Reader gets what a player knows).", "",
                "| Job | Sections | Words |", "|---|---|---|"]
        out += [f"| {job} | {', '.join(ids)} | {r.retrieval_words.get(job, '')} |" for job, ids in r.retrieval.items()]
        out.append("")

    if r.usage:
        out += ["## Agents", "", "| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |",
                "|---|---|---|---|---|---|---|"]
        for name, u in r.usage.items():
            out.append(f"| {name} | {u.calls} | {u.failed_attempts} | {u.input_tokens:,} | {u.cache_write_tokens:,} | "
                       f"{u.cache_read_tokens:,} | {u.output_tokens:,} |")
        out.append("")
        if r.estimated_cost_usd is not None:
            out += ["Dry-run token counts are estimated from the prompt and reply sizes and leave out the model's "
                    "thinking, so a real run costs more.", ""]

    if r.decisions:
        out += ["## Decision log", ""] + [f"- {_cell(d)}" for d in r.decisions] + [""]
    out += ["## Open questions", ""]
    if r.open_questions:
        out += ["Things an agent needed that the GDD doesn't define. None of them was invented; they are for the designer.", ""]
        out += [f"- **{q['agent']}** ({q['job']}): {_cell(q['question'])} *Why it matters:* {_cell(q['whyItMatters'])}"
                for q in r.open_questions]
    else:
        out += ["None."]
    out.append("")
    return "\n".join(out)
