"""The code-writing step: build the request for one feature, and write the reply's files safely.

The model gets the feature's checklist row, the GDD sections it cites, and the module's existing
Kotlin files as the pattern to follow. It replies with whole files. Before anything is written,
every path is checked (only Kotlin files under the src/ folder of one of the feature's Gradle modules,
nothing outside the game), and the
old content of each file is kept so a failed attempt can be undone exactly.
"""
from dataclasses import dataclass
from pathlib import Path, PurePosixPath

from .checklist import Checklist, Feature
from .gdd import GDD
from .scan import Snapshot

MAX_CODE_CHARS = 150_000   # existing code sent as context; well under the model's window
CONTRACT_APPENDIX = "B"    # GDD Appendix B: the JSON contracts (Crew Agent input and output, mission report)


def contract_sections(gdd: GDD, cited: tuple[str, ...] = ()) -> list[str]:
    """Every Appendix B section the feature's row doesn't already cite, read from the GDD (B.1, B.2...).

    They go into every brief, whatever the row cites: F08's row didn't cite B.2, so the model never saw the
    memory JSON contract and invented field names (assignment 5 feedback)."""
    return [sid for sid in gdd.sections if sid.startswith(CONTRACT_APPENDIX + ".") and sid not in cited]


def dependency_features(feature: Feature, checklist: Checklist) -> list[str]:
    """Every feature this one depends on, directly or through other features: nearest first (breadth-first),
    each once."""
    seen: list[str] = []
    queue = list(feature.deps)
    while queue:
        fid = queue.pop(0)
        if fid in seen or fid == feature.id:
            continue
        seen.append(fid)
        queue.extend(checklist[fid].deps)
    return seen


def dependency_sections(feature: Feature, checklist: Checklist) -> list[str]:
    """The GDD sections cited by the features this one depends on, directly or not, minus the ones already sent
    (its own citations and Appendix B); nearest dependencies first. F10's row cited only 3.5, so its brief lacked
    F09's A.5. Then F14's brief lacked it too, because A.5 came through F13 → F10 → F09: both models asked
    questions A.5 already answered."""
    out: list[str] = []
    for dep in dependency_features(feature, checklist):
        for sid in checklist[dep].gdd_refs:
            if sid in feature.gdd_refs or sid.startswith(CONTRACT_APPENDIX + ".") or sid in out:
                continue
            out.append(sid)
    return out

REPLY_SCHEMA = {
    "type": "object",
    "properties": {
        "files": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "path": {"type": "string"},
                    "content": {"type": "string"},
                },
                "required": ["path", "content"],
                "additionalProperties": False,
            },
        },
        "summary": {"type": "string"},
        "gdd_questions": {"type": "array", "items": {"type": "string"}},
    },
    "required": ["files", "summary", "gdd_questions"],
    "additionalProperties": False,
}


class UnsafeWrite(Exception):
    """The reply asked to write somewhere the Builder may not write."""


def build_context(feature: Feature, checklist: Checklist, gdd: GDD, snap: Snapshot) -> str:
    """The cached part of the request: GDD sections, then the existing code."""
    parts = [f"# Starship Dispatch GDD v{gdd.version}: sections cited by {feature.id}\n"]
    for sid in feature.gdd_refs:
        parts.append(gdd.section(sid).text)
    from_deps = dependency_sections(feature, checklist)
    if from_deps:
        parts.append("\n# GDD sections cited by the features this one depends on, directly or through other "
                     "features (already built)\n")
        for sid in from_deps:
            parts.append(gdd.section(sid).text)
    contracts = contract_sections(gdd, feature.gdd_refs)
    if contracts:
        parts.append("\n# Contract sections (GDD Appendix B), included in every brief: JSON field names and shapes "
                     "come from here\n")
        for sid in contracts:
            parts.append(gdd.section(sid).text)
    deps = [checklist[d] for d in feature.deps]
    parts.append("\n# Checklist rows of the features this one depends on (already built)\n")
    for d in deps:
        parts.append(f"- {d.id} {d.name} (GDD {d.gdd_cell}): types {', '.join(d.code_types)}; "
                     f"test {d.test or '-'}")
    gradle = ", ".join(f":{d.replace('/', ':')}" for d in snap.source_dirs(feature.module))
    parts.append(f"\n# Existing Kotlin files in module '{feature.module}' (Gradle: {gradle})\n")
    used = 0
    for f in snap.files:
        if f.module != feature.module:
            continue
        text = (snap.root / f.path).read_text(encoding="utf-8")
        if used + len(text) > MAX_CODE_CHARS:
            parts.append(f"(file {f.path} left out: context limit reached)")
            continue
        used += len(text)
        parts.append(f"## {f.path}\n```kotlin\n{text}\n```")
    return "\n\n".join(parts)


def build_payload(feature: Feature, previous: dict | None = None, source_dirs: list[str] | None = None) -> dict:
    payload = {
        "task": "Implement this feature from GDD Appendix F.",
        "feature": {
            "id": feature.id,
            "name": feature.name,
            "gdd_sections": list(feature.gdd_refs),
            "module": feature.module,
            "code_types": list(feature.code_types),
            "code_note": feature.code_cell,
            "depends_on": list(feature.deps),
            "tier": feature.tier,
            "test_class": feature.test,
        },
        "allowed_paths": [f"{d}/src/**/*.kt" for d in (source_dirs or [feature.module])],
    }
    if previous:
        payload["previous_attempt"] = previous
    return payload


@dataclass
class Written:
    path: str
    old: str | None    # content before this attempt; None if the file is new


def protected_tests(snap: Snapshot, feature: Feature) -> set[str]:
    """Existing test files the Builder may not change: every one except this feature's own test.
    Otherwise it could make another feature's failing test pass by editing the test."""
    return {f.path for f in snap.files
            if f.module == feature.module and f.is_test and feature.test not in f.types}


def check_paths(files: list[dict], source_dirs: list[str], protected: set[str] = frozenset()) -> list[str]:
    """Every path must be a relative .kt path inside <dir>/src/ for one of the feature's Gradle module folders
    (e.g. "core/domain"), and not a protected test. Returns the normalized paths."""
    if not files:
        raise UnsafeWrite("The reply contained no files.")
    paths = []
    for f in files:
        raw = f["path"].strip().replace("\\", "/")
        p = PurePosixPath(raw)
        if p.is_absolute() or ".." in p.parts:
            raise UnsafeWrite(f"Path '{raw}' is outside the game project.")
        inside = any(p.parts[:len(d.split("/")) + 1] == (*d.split("/"), "src") for d in source_dirs)
        if not inside or p.suffix != ".kt":
            allowed = ", ".join(f"{d}/src/" for d in source_dirs) or "(none)"
            raise UnsafeWrite(f"Path '{raw}' isn't a Kotlin file under {allowed}.")
        if p.as_posix() in protected:
            raise UnsafeWrite(f"'{raw}' is another feature's test; the Builder may not change it.")
        paths.append(p.as_posix())
    if len(set(paths)) != len(paths):
        raise UnsafeWrite("The reply lists the same file twice.")
    return paths


def write_files(root: Path, files: list[dict], source_dirs: list[str],
                protected: set[str] = frozenset()) -> list[Written]:
    """Write the reply's files and return what was there before, for undo()."""
    paths = check_paths(files, source_dirs, protected)
    written = []
    try:
        for path, f in zip(paths, files):
            target = Path(root) / path
            old = target.read_text(encoding="utf-8") if target.exists() else None
            written.append(Written(path, old))
            target.parent.mkdir(parents=True, exist_ok=True)
            tmp = target.with_name(target.name + ".builder-tmp")
            tmp.write_text(f["content"], encoding="utf-8")
            tmp.replace(target)
    except OSError:
        undo(root, written)
        raise
    return written


def undo(root: Path, written: list[Written]) -> None:
    """Put every file back exactly as it was before the attempt."""
    for w in reversed(written):
        target = Path(root) / w.path
        if w.old is None:
            target.unlink(missing_ok=True)
            _remove_empty_dirs(target.parent, Path(root))
        else:
            target.write_text(w.old, encoding="utf-8")


def _remove_empty_dirs(folder: Path, root: Path) -> None:
    while folder != root and folder.is_dir() and not any(folder.iterdir()):
        folder.rmdir()
        folder = folder.parent
