"""BUILDER_STATE.md: the Builder's memory between runs, as a Markdown file the developer can read and edit.

Sections:
  Built      features the Builder finished, with commit and files (a log; the code is the truth)
  Failed     attempts that didn't pass, with the last error (lowers the feature's priority)
  Questions  design questions the model raised instead of inventing an answer
  Decisions  what the Builder picked, its score breakdown, and who approved it
  Next       the ranked list from the latest scan (rewritten every time)
  Runs       one line per run: date, mode, features built, cost
The Built, Failed, Questions, Decisions and Runs tables are read back at the start of each run, so
editing them changes what the Builder does: deleting a Failed row resets that feature's penalty.
"""
import re
from dataclasses import dataclass, field
from datetime import datetime
from pathlib import Path

SECTIONS = {
    "Built": ("Feature", "Commit", "Date", "Files"),
    "Failed": ("Feature", "Attempts", "Last error"),
    "Questions": ("Feature", "Date", "Question"),
    "Decisions": ("Date", "Picked", "Score", "Why", "Approved"),
    "Runs": ("Date", "Mode", "Built", "Failed", "Cost", "Stopped because"),
}


def now() -> str:
    return datetime.now().strftime("%Y-%m-%d %H:%M")


def _cell(text: str) -> str:
    return " ".join(str(text).replace("|", "/").split())


@dataclass
class State:
    path: Path
    built: list[list[str]] = field(default_factory=list)
    failed: dict[str, tuple[int, str]] = field(default_factory=dict)    # feature -> (attempts, last error)
    questions: list[list[str]] = field(default_factory=list)
    decisions: list[list[str]] = field(default_factory=list)
    runs: list[list[str]] = field(default_factory=list)
    next_table: list[list[str]] = field(default_factory=list)
    blocked: list[str] = field(default_factory=list)
    header: dict[str, str] = field(default_factory=dict)

    # --- Reading ---------------------------------------------------------------------------

    @classmethod
    def load(cls, path: Path) -> "State":
        state = cls(Path(path))
        if not state.path.exists():
            return state
        text = state.path.read_text(encoding="utf-8")
        tables = _tables_by_heading(text)
        state.built = tables.get("Built", [])
        state.failed = {r[0]: (int(r[1]) if r[1].isdigit() else 1, r[2]) for r in tables.get("Failed", []) if len(r) >= 3}
        state.questions = tables.get("Questions", [])
        state.decisions = tables.get("Decisions", [])
        state.runs = tables.get("Runs", [])
        return state

    def failures(self) -> dict[str, int]:
        return {fid: n for fid, (n, _) in self.failed.items()}

    # --- Recording -------------------------------------------------------------------------

    def record_built(self, fid: str, commit: str, files: list[str]) -> None:
        self.built.append([fid, commit or "not committed", now(), ", ".join(f"`{f}`" for f in files)])
        self.failed.pop(fid, None)

    def record_failed(self, fid: str, error: str) -> None:
        attempts, _ = self.failed.get(fid, (0, ""))
        self.failed[fid] = (attempts + 1, error[:600])

    def record_questions(self, fid: str, questions: list[str]) -> None:
        for q in questions:
            self.questions.append([fid, now(), q])

    def record_plan(self, fids: list[str], status: str) -> None:
        """A run plan: several features approved (or not) with one answer, before the run builds any."""
        self.decisions.append([now(), "Plan: " + ", ".join(fids), "", "one approval for the whole run", status])

    def record_decision(self, fid: str, total: int, why: str, approved: str) -> None:
        self.decisions.append([now(), fid, str(total), why, approved])

    def record_run(self, mode: str, built: list[str], failed: list[str], cost: float, reason: str) -> None:
        self.runs.append([now(), mode, ", ".join(built) or "—", ", ".join(failed) or "—", f"${cost:.2f}", reason])

    # --- Writing ---------------------------------------------------------------------------

    def save(self) -> None:
        lines = ["# Builder State", ""]
        lines += [f"- **{k}:** {v}" for k, v in self.header.items()]
        lines += ["", "This file is the Builder's memory. It is read at the start of every run; "
                      "you can edit it (for example, delete a Failed row to retry a feature at full priority).", ""]
        lines += _section("Next", ("Rank", "Feature", "Score", "Why"), self.next_table,
                          "Ranked from the latest scan. Only eligible features are listed.")
        if self.blocked:
            lines += ["## Blocked", ""] + [f"- {b}" for b in self.blocked] + [""]
        lines += _section("Built", SECTIONS["Built"], self.built)
        lines += _section("Failed", SECTIONS["Failed"],
                          [[fid, str(n), err] for fid, (n, err) in sorted(self.failed.items())])
        lines += _section("Questions", SECTIONS["Questions"], self.questions,
                          "Design questions the GDD doesn't answer yet. The developer decides; the Builder never does.")
        lines += _section("Decisions", SECTIONS["Decisions"], self.decisions)
        lines += _section("Runs", SECTIONS["Runs"], self.runs)
        self.path.parent.mkdir(parents=True, exist_ok=True)
        tmp = self.path.with_name(self.path.name + ".tmp")
        tmp.write_text("\n".join(lines).rstrip() + "\n", encoding="utf-8")
        tmp.replace(self.path)


def _section(title: str, header: tuple[str, ...], rows: list[list[str]], note: str = "") -> list[str]:
    out = [f"## {title}", ""]
    if note:
        out += [note, ""]
    if not rows:
        return out + ["None yet.", ""]
    out.append("| " + " | ".join(header) + " |")
    out.append("|" + "---|" * len(header))
    out += ["| " + " | ".join(_cell(c) for c in row) + " |" for row in rows]
    return out + [""]


def _tables_by_heading(text: str) -> dict[str, list[list[str]]]:
    tables: dict[str, list[list[str]]] = {}
    heading = None
    for line in text.splitlines():
        m = re.match(r"^## (\w+)", line)
        if m:
            heading = m.group(1)
            continue
        if heading and line.startswith("|") and not re.match(r"^\|(\s*-+\s*\|)+\s*$", line):
            cells = [c.strip() for c in line.strip().strip("|").split("|")]
            if heading in SECTIONS and tuple(cells) == SECTIONS[heading]:
                continue  # header row
            tables.setdefault(heading, []).append(cells)
    return tables
