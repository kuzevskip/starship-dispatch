"""The run log: every request the Builder sends and every reply it gets, saved before anything is written.

For each attempt, in runs/<run time>/:
  <feature>-attempt<n>-request.md   the instructions, the cached context (GDD sections and existing code)
                                    and the request payload, exactly as sent
  <feature>-attempt<n>-reply.md     the model's summary, questions and every file it wrote, saved
                                    before those files touch the codebase
  <feature>-attempt<n>-result.md    the verdict: what the tests said, and whether it was kept or undone
"""
import json
from pathlib import Path


class Transcript:
    def __init__(self, log_dir: Path | None):
        self.dir = Path(log_dir) if log_dir else None

    def _write(self, name: str, text: str) -> Path | None:
        if self.dir is None:
            return None
        self.dir.mkdir(parents=True, exist_ok=True)
        path = self.dir / name
        path.write_text(text, encoding="utf-8")
        return path

    def request(self, fid: str, attempt: int, instructions: str, context: str, payload: dict) -> Path | None:
        return self._write(f"{fid}-attempt{attempt}-request.md", "\n\n".join([
            f"# {fid}, attempt {attempt}: request",
            "## System block 1: context (cached)", context,
            "## System block 2: instructions", instructions,
            "## User message: request", "```json\n" + json.dumps(payload, indent=2, ensure_ascii=False) + "\n```",
        ]))

    def reply(self, fid: str, attempt: int, reply: dict) -> Path | None:
        parts = [f"# {fid}, attempt {attempt}: reply", "## Summary", reply.get("summary", "")]
        questions = reply.get("gdd_questions", [])
        parts += ["## Questions for the developer", "\n".join(f"- {q}" for q in questions) or "None."]
        for f in reply.get("files", []):
            parts += [f"## {f['path']}", "```kotlin\n" + f["content"].rstrip() + "\n```"]
        return self._write(f"{fid}-attempt{attempt}-reply.md", "\n\n".join(parts))

    def result(self, fid: str, attempt: int, kept: bool, details: str) -> Path | None:
        verdict = "Kept: the feature's test passes and no other test broke." if kept else "Undone: every file was put back."
        return self._write(f"{fid}-attempt{attempt}-result.md",
                           f"# {fid}, attempt {attempt}: result\n\n{verdict}\n\n```\n{details.strip() or 'OK'}\n```\n")
