"""Publish reviewed output into the game: the Import step (GDD v1.5 4.9).

The loop writes its files to output/. After the developer has read the run report, this copies them into the game's
content/ folder, where Gradle embeds them at build time and the game's loaders read them. Nothing is reformatted.

1. Validate: every file parses and matches its JSON schema, or nothing is copied.
2. Review: every line that would change in the game is listed (old → new), and the developer confirms.
3. Import: the game's current files are kept aside, the new ones copied in, and the game's content tests run.
   If they fail, the old files go back.
4. Log: what was published is appended to output/publish-log.md.
"""
import json
import shutil
import subprocess
import tempfile
from dataclasses import dataclass, field
from datetime import datetime
from pathlib import Path
from typing import Callable

import jsonschema


@dataclass
class Source:
    """One file the loop writes, and the schema it must match."""
    name: str          # the file name, the same in output/ and the game's content/
    path: Path         # where the loop wrote it
    schema: Path


@dataclass
class Change:
    file: str
    where: str         # the line's place in the file, built from its ids (e.g. events.E1.choices.A.result)
    old: str | None    # None: a line the game doesn't have yet
    new: str


@dataclass
class PublishResult:
    ok: bool
    message: str
    changes: list[Change] = field(default_factory=list)
    published: list[str] = field(default_factory=list)


def sources(output_dir: Path, memory_schema: Path, audit_schemas: Path) -> list[Source]:
    """The files the loop publishes: the memory lines and the three audited content files."""
    found = [Source("memory-lines.json", output_dir / "memory-lines.json", memory_schema)]
    for name in ("crew-lines.json", "hazard-text.json", "sector-events.json"):
        found.append(Source(name, output_dir / "audit" / name, audit_schemas / name.replace(".json", ".schema.json")))
    return [s for s in found if s.path.exists()]


def validate(srcs: list[Source]) -> list[str]:
    """Every file parses and matches its schema. Returns the problems, one per file."""
    problems = []
    for s in srcs:
        try:
            data = json.loads(s.path.read_text(encoding="utf-8"))
            jsonschema.validate(data, json.loads(s.schema.read_text(encoding="utf-8")))
        except json.JSONDecodeError as e:
            problems.append(f"{s.name}: not valid JSON ({e.msg}, line {e.lineno})")
        except jsonschema.ValidationError as e:
            where = ".".join(str(p) for p in e.absolute_path) or "the top level"
            problems.append(f"{s.name}: doesn't match its schema at {where}: {e.message}")
    return problems


def texts(data, where: str = "") -> dict[str, str]:
    """Every line of text in a content file, keyed by its place in the file. A line is a "text" string; ids and
    keys name the place, so a line keeps its key when lines around it are added or removed."""
    found: dict[str, str] = {}
    if isinstance(data, dict):
        if isinstance(data.get("text"), str):
            found[where or "text"] = data["text"]
        for k, v in data.items():
            if k == "text":
                continue
            found.update(texts(v, f"{where}.{k}" if where else k))
    elif isinstance(data, list):
        for i, v in enumerate(data):
            name = next((str(v[k]) for k in ("id", "key", "type", "hazard") if isinstance(v, dict) and k in v), str(i))
            found.update(texts(v, f"{where}.{name}"))
    return found


# Changes on every run; not a reason to publish.
IGNORED_FIELDS = {"generatedAt"}


def fields(data, where: str = "") -> dict[str, str]:
    """Every value in a content file except the line text, keyed like texts(): names, ids, effects, placeholders."""
    found: dict[str, str] = {}
    if isinstance(data, dict):
        for k, v in data.items():
            if k in IGNORED_FIELDS or (k == "text" and isinstance(v, str)):
                continue
            found.update(fields(v, f"{where}.{k}" if where else k))
    elif isinstance(data, list):
        for i, v in enumerate(data):
            name = next((str(v[k]) for k in ("id", "key", "type", "hazard") if isinstance(v, dict) and k in v), str(i))
            found.update(fields(v, f"{where}.{name}"))
    else:
        found[where] = json.dumps(data, ensure_ascii=False)
    return found


def changes(srcs: list[Source], game_content: Path) -> list[Change]:
    """What would change in the game, file by file: every line of text, then any other field (a hazard's name, an
    event's effects), since the game reads those too."""
    out = []
    for s in srcs:
        new_data = json.loads(s.path.read_text(encoding="utf-8"))
        current = game_content / s.name
        old_data = json.loads(current.read_text(encoding="utf-8")) if current.exists() else {}
        new, old = texts(new_data), texts(old_data)
        out += [Change(s.name, k, old.get(k), v) for k, v in new.items() if old.get(k) != v]
        new_f, old_f = fields(new_data), fields(old_data)
        out += [Change(s.name, f"{k} (field)", old_f.get(k), new_f.get(k, "(removed)"))
                for k in sorted(new_f.keys() | old_f.keys()) if old_f.get(k) != new_f.get(k)]
    return out


def publish(srcs: list[Source], game_content: Path, run_tests: Callable[[], tuple[bool, str]],
            confirm: Callable[[list[Change]], bool], log: Path) -> PublishResult:
    """Validate, show the changes, and on confirmation copy the files in and run the game's content tests.
    The game's files are only replaced for good once the tests pass."""
    if not srcs:
        return PublishResult(False, "Nothing to publish: output/ has no memory lines or audited files.")
    if problems := validate(srcs):
        return PublishResult(False, "Not published; nothing was copied:\n  " + "\n  ".join(problems))
    todo = changes(srcs, game_content)
    if not todo:
        return PublishResult(True, "The game already has these lines; nothing to publish.")
    if not confirm(todo):
        return PublishResult(False, "Not published: not confirmed. Nothing was copied.", todo)

    changed_files = sorted({c.file for c in todo})
    game_content.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as kept:
        for name in changed_files:                      # keep the game's current files until the tests pass
            if (game_content / name).exists():
                shutil.copy2(game_content / name, Path(kept) / name)
        for s in srcs:
            if s.name in changed_files:
                shutil.copy2(s.path, game_content / s.name)
        passed, output = run_tests()
        if not passed:
            for name in changed_files:
                if (Path(kept) / name).exists():
                    shutil.copy2(Path(kept) / name, game_content / name)
                else:
                    (game_content / name).unlink()
            tail = "\n".join(output.strip().splitlines()[-25:])
            return PublishResult(False, "The game's content tests failed, so the game's files were put back.\n"
                                        + tail, todo)

    _log(log, todo)
    return PublishResult(True, f"Published {len(todo)} changed line(s) in {', '.join(changed_files)}; "
                               "the game's content tests pass.", todo, changed_files)


def _log(log: Path, todo: list[Change]) -> None:
    stamp = datetime.now().strftime("%Y-%m-%d %H:%M")
    lines = [f"\n## {stamp}: {len(todo)} line(s)\n"]
    for c in todo:
        lines.append(f"- `{c.file}` {c.where}: “{c.old}” → “{c.new}”" if c.old is not None
                     else f"- `{c.file}` {c.where} (new): “{c.new}”")
    if not log.exists():
        lines.insert(0, "# Published to the game\n\nEach entry: the lines `--publish-to-game` copied into the game's "
                        "content/ after review, old → new.\n")
    with log.open("a", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def gradle(game_dir: Path, *tasks: str) -> tuple[bool, str]:
    """Run Gradle in the game's folder. Returns whether it passed, and its output."""
    p = subprocess.run(["./gradlew", *tasks, "-q"], cwd=game_dir, capture_output=True, text=True)
    return p.returncode == 0, p.stdout + p.stderr


def content_tests(game_dir: Path) -> tuple[bool, str]:
    """The game's checks of content/: every file loads and covers what the game asks of it."""
    return gradle(game_dir, ":core:domain:desktopTest", "--tests", "*.content.Published*")


def build_web(game_dir: Path, release_zip: Path) -> tuple[bool, str]:
    """Build the web game and zip it for itch.io (index.html at the top; source maps left out). The old zip is
    replaced only once the new one is complete."""
    passed, output = gradle(game_dir, ":composeApp:wasmJsBrowserDistribution")
    if not passed:
        return False, output
    dist = game_dir / "composeApp" / "build" / "dist" / "wasmJs" / "productionExecutable"
    release_zip.parent.mkdir(parents=True, exist_ok=True)
    tmp = release_zip.with_suffix(".tmp")
    shutil.make_archive(str(tmp), "zip", dist)
    _drop_maps(Path(str(tmp) + ".zip"))
    Path(str(tmp) + ".zip").replace(release_zip)
    return True, f"Web game zipped to {release_zip}"


def _drop_maps(zip_path: Path) -> None:
    import zipfile
    kept = zip_path.with_suffix(".kept.zip")
    with zipfile.ZipFile(zip_path) as src, zipfile.ZipFile(kept, "w", zipfile.ZIP_DEFLATED) as dst:
        for item in src.infolist():
            if not item.filename.endswith(".map"):
                dst.writestr(item, src.read(item.filename))
    kept.replace(zip_path)
