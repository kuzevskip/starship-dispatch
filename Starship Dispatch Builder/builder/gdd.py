"""Reads the Starship Dispatch GDD: splits it into numbered sections and reads its tables.

Adapted from the content pipeline (assignment 4, pipeline/gdd.py). The Builder needs two things
from it: the feature checklist (Appendix F) and the text of the sections each feature cites,
so the code-writing step works from the GDD and nothing else.
"""
import re
from dataclasses import dataclass
from pathlib import Path


class GDDError(Exception):
    """The GDD is missing something the Builder needs, or a table has an unexpected shape."""


@dataclass
class Section:
    id: str       # "1", "2.7", "A", "A.10"
    title: str
    level: int    # 2 for "## 1. ...", 3 for "### 1.1 ..."
    text: str     # the markdown, heading included


_H2_NUMBERED = re.compile(r"^## (\d+)\. (.+)$")
_H2_APPENDIX = re.compile(r"^## Appendix ([A-Z]) — (.+)$")
_H3 = re.compile(r"^### (\d+\.\d+|[A-Z]\.\d+) (.+)$")
# "2.5", "A.10", or a range such as "2.5–2.8" / "B.1–B.5"
_REF = re.compile(r"\b(\d+|[A-Z])\.(\d+)(?:\s*[–-]\s*(?:\1\.)?(\d+))?\b")


class GDD:
    def __init__(self, path: Path):
        self.path = Path(path)
        self.text = self.path.read_text(encoding="utf-8")
        match = re.search(r"\*\*Version (\d+\.\d+)\*\*", self.text)
        if not match:
            raise GDDError("The GDD has no '**Version x.y**' line.")
        self.version = match.group(1)
        self.sections = self._split_sections()

    def _split_sections(self) -> dict[str, Section]:
        lines = self.text.split("\n")
        starts = []  # (line index, id, title, level)
        fence = False
        for i, line in enumerate(lines):
            if line.startswith("```"):
                fence = not fence
            if fence:
                continue
            for pattern, level in ((_H2_NUMBERED, 2), (_H2_APPENDIX, 2), (_H3, 3)):
                m = pattern.match(line)
                if m:
                    starts.append((i, m.group(1), m.group(2).strip(), level))
                    break
        sections = {}
        for n, (i, sid, title, level) in enumerate(starts):
            end = len(lines)
            for j, _, _, other_level in starts[n + 1:]:
                if other_level <= level:
                    end = j
                    break
            body = "\n".join(lines[i:end]).strip()
            body = re.sub(r"\n---\s*$", "", body).strip()
            sections[sid] = Section(sid, title, level, body)
        return sections

    def section(self, sid: str) -> Section:
        if sid not in self.sections:
            raise GDDError(f"The GDD has no section {sid}.")
        return self.sections[sid]

    def cited_sections(self, text: str) -> list[str]:
        """Section ids cited in a cell such as '2.5–2.8, A.2' or '4.6 (stage 7)', ranges expanded.

        Raises GDDError if a citation points at a section that doesn't exist.
        """
        found = []
        for m in _REF.finditer(text):
            head, first, last = m.group(1), int(m.group(2)), m.group(3)
            for n in range(first, int(last) + 1 if last else first + 1):
                sid = f"{head}.{n}"
                if sid not in self.sections:
                    raise GDDError(f"'{text}' cites section {sid}, which the GDD doesn't have.")
                found.append(sid)
        return list(dict.fromkeys(found))

    @staticmethod
    def table_after(text: str, marker: str | None = None) -> list[list[str]]:
        """Rows (without the header) of the first markdown table after `marker` in `text`."""
        if marker is not None:
            pos = text.find(marker)
            if pos < 0:
                raise GDDError(f"Couldn't find '{marker}'.")
            text = text[pos:]
        rows, started = [], False
        for line in text.split("\n"):
            if line.startswith("|"):
                started = True
                rows.append([c.strip() for c in line.strip().strip("|").split("|")])
            elif started:
                break
        if len(rows) < 3:
            raise GDDError(f"No table found after '{marker}'.")
        return rows[2:]  # skip header and the |---| line
