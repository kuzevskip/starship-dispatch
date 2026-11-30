"""--publish-to-game, the Import step (styleguide/publish.py). Every test works on copies: a temp output/ and a temp
game content/ folder, made from the real ones. Gradle is replaced by a fake that passes or fails.

Break vectors:
 - the game already has the lines: nothing to do, nothing copied
 - a changed line is listed with its old and new text, under a key built from ids
 - not confirmed: nothing copied
 - confirmed and the content tests pass: copied and logged
 - confirmed and the content tests fail: the game's files are put back exactly
 - a file that doesn't match its schema, or isn't JSON: nothing copied, the file is named
 - the command line: --yes publishes without asking
"""
import json
import shutil
from pathlib import Path

import pytest

import run_style_guide
from styleguide import publish

ROOT = Path(__file__).resolve().parent.parent
MEMORY_SCHEMA = ROOT / "schemas" / "memory-lines.schema.json"
AUDIT_SCHEMAS = ROOT / "audit-input" / "schemas"
E1A = "events.E1.choices.A.result"


@pytest.fixture
def dirs(tmp_path):
    out, game = tmp_path / "output", tmp_path / "game" / "content"
    shutil.copytree(ROOT / "output" / "audit", out / "audit")
    shutil.copy2(ROOT / "output" / "memory-lines.json", out / "memory-lines.json")
    game.mkdir(parents=True)                       # the game starts with exactly what output/ has
    for f in [out / "memory-lines.json", *(out / "audit").glob("*.json")]:
        shutil.copy2(f, game / f.name)
    return out, game


def _srcs(out):
    return publish.sources(out, MEMORY_SCHEMA, AUDIT_SCHEMAS)


def _edit_e1a(out, text):
    p = out / "audit" / "sector-events.json"
    data = json.loads(p.read_text(encoding="utf-8"))
    choice = next(c for e in data["events"] if e["id"] == "E1" for c in e["choices"] if c["key"] == "A")
    choice["result"]["text"] = text
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")


def _snapshot(folder):
    return {p.name: p.read_bytes() for p in folder.glob("*.json")}


def test_the_game_already_has_the_lines(dirs, tmp_path):
    out, game = dirs
    result = publish.publish(_srcs(out), game, lambda: pytest.fail("no tests needed"), lambda _: True,
                             tmp_path / "log.md")
    assert result.ok and not result.changes and "nothing to publish" in result.message
    assert not (tmp_path / "log.md").exists()


def test_a_changed_line_is_listed_with_its_old_and_new_text(dirs):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")
    todo = publish.changes(_srcs(out), game)
    assert [(c.file, c.where, c.new) for c in todo] == [("sector-events.json", E1A, "Kade came aboard.")]
    assert todo[0].old == "Kade joined the crew, and the storm's arrival moved sooner."


def test_not_confirmed_copies_nothing(dirs, tmp_path):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")
    before = _snapshot(game)
    result = publish.publish(_srcs(out), game, lambda: pytest.fail("no tests"), lambda _: False, tmp_path / "log.md")
    assert not result.ok and _snapshot(game) == before


def test_confirmed_and_the_tests_pass_copies_and_logs(dirs, tmp_path):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")
    result = publish.publish(_srcs(out), game, lambda: (True, ""), lambda _: True, tmp_path / "log.md")
    assert result.ok and result.published == ["sector-events.json"]
    assert (game / "sector-events.json").read_bytes() == (out / "audit" / "sector-events.json").read_bytes()
    log = (tmp_path / "log.md").read_text(encoding="utf-8")
    assert "Kade came aboard." in log and E1A in log


def test_confirmed_and_the_tests_fail_puts_the_game_files_back(dirs, tmp_path):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")
    before = _snapshot(game)
    seen = {}

    def failing_tests():
        seen["during"] = (game / "sector-events.json").read_bytes()    # the new file was in place for the tests
        return False, "PublishedContentTest > the sector events load FAILED"
    result = publish.publish(_srcs(out), game, failing_tests, lambda _: True, tmp_path / "log.md")
    assert not result.ok and "FAILED" in result.message
    assert seen["during"] == (out / "audit" / "sector-events.json").read_bytes()
    assert _snapshot(game) == before
    assert not (tmp_path / "log.md").exists()


def test_a_change_outside_the_line_text_is_listed_too(dirs):
    """The game reads names and effects as well as text: a renamed hazard must be reviewed and published."""
    out, game = dirs
    p = out / "audit" / "hazard-text.json"
    data = json.loads(p.read_text(encoding="utf-8"))
    data["hazards"][0]["name"] = "Cave-out"
    data["generatedAt"] = "2099-01-01T00:00:00+00:00"        # changes every run; not a change to publish
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    todo = publish.changes(_srcs(out), game)
    assert [(c.where, c.old, c.new) for c in todo] == [("hazards.cave_in.name (field)", '"Cave-in"', '"Cave-out"')]


@pytest.mark.parametrize("breakage, expected", [
    (lambda p: p.write_text("{ not json", encoding="utf-8"), "not valid JSON"),
    (lambda p: p.write_text(json.dumps({"sectorEvents": "wrong"}), encoding="utf-8"), "doesn't match its schema"),
])
def test_a_broken_file_stops_everything(dirs, tmp_path, breakage, expected):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")                 # a real change elsewhere must not be copied either
    breakage(out / "audit" / "hazard-text.json")
    before = _snapshot(game)
    result = publish.publish(_srcs(out), game, lambda: pytest.fail("no tests"), lambda _: True, tmp_path / "log.md")
    assert not result.ok and expected in result.message and "hazard-text.json" in result.message
    assert _snapshot(game) == before


def test_the_command_line_publishes_with_yes(dirs, monkeypatch, capsys):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")
    monkeypatch.setattr(publish, "content_tests", lambda _game: (True, ""))
    monkeypatch.setattr("builtins.input", lambda *_: pytest.fail("--yes must not ask"))
    assert run_style_guide.main(["--publish-to-game", "--yes", "--out", str(out), "--game", str(game.parent)]) == 0
    assert "Kade came aboard." in (game / "sector-events.json").read_text(encoding="utf-8")
    assert "Published 1 changed line" in capsys.readouterr().out


def test_the_command_line_asks_and_a_no_copies_nothing(dirs, monkeypatch):
    out, game = dirs
    _edit_e1a(out, "Kade came aboard.")
    before = _snapshot(game)
    monkeypatch.setattr(publish, "content_tests", lambda _game: pytest.fail("no tests"))
    monkeypatch.setattr("builtins.input", lambda *_: "n")
    assert run_style_guide.main(["--publish-to-game", "--out", str(out), "--game", str(game.parent)]) == 1
    assert _snapshot(game) == before
