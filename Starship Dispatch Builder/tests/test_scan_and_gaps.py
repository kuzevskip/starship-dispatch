from pathlib import Path

from builder import gaps
from builder.scan import TestRun, discover, gradle_modules, logical_module, read_results, scan

MAIN = "core/domain/src/commonMain/kotlin/x"
TEST = "core/domain/src/commonTest/kotlin/x"


def write(root: Path, rel: str, text: str) -> None:
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text, encoding="utf-8")


def test_modules_come_from_settings_and_must_exist(tmp_path):
    write(tmp_path, "settings.gradle.kts",
          'include(":androidApp")\ninclude(":core:domain", ":feature:crew:presentation")\ninclude(":server")\n')
    for d in ("androidApp", "core/domain", "feature/crew/presentation"):
        (tmp_path / d).mkdir(parents=True)
    assert gradle_modules(tmp_path) == ["androidApp", "core/domain", "feature/crew/presentation"]


def test_gradle_modules_map_to_the_checklists_logical_modules():
    assert logical_module("core/domain") == "shared"
    assert logical_module("shared") == "shared"          # the game's first, single-module layout
    for app in ("composeApp", "androidApp", "core/data", "core/presentation", "core/designsystem",
                "feature/crew/presentation", "feature/onboarding/presentation"):
        assert logical_module(app) == "app", app
    assert logical_module("server") == "server"
    assert logical_module("demo") is None                 # a developer tool, not in Appendix F


def test_each_modules_test_task_comes_from_its_build_file(tmp_path):
    builds = {
        "core/domain": "plugins { alias(libs.plugins.convention.kmp.library) }",
        "feature/crew/presentation": "plugins { alias(libs.plugins.convention.cmp.feature) }",
        "composeApp": "plugins { alias(libs.plugins.convention.cmp.application) }",
        "androidApp": "plugins { alias(libs.plugins.convention.android.application.compose) }",
        "demo": "plugins { alias(libs.plugins.kotlin.jvm)\n application }",
    }
    write(tmp_path, "settings.gradle.kts", "\n".join(f'include(":{d.replace("/", ":")}")' for d in builds))
    for d, text in builds.items():
        write(tmp_path, f"{d}/build.gradle.kts", text)
    got = {g.path: (g.logical, g.test_task) for g in discover(tmp_path)}
    assert got == {"core/domain": ("shared", "desktopTest"), "feature/crew/presentation": ("app", "desktopTest"),
                   "composeApp": ("app", "testAndroidHostTest"), "androidApp": ("app", None),
                   "demo": (None, "test")}
    snap = scan(tmp_path)
    assert snap.modules == ["shared", "app"]
    assert snap.source_dirs("app") == ["feature/crew/presentation", "composeApp", "androidApp"]
    assert snap.testable("app") and not snap.testable("server")


def test_scan_finds_declarations_but_not_comments(tmp_path):
    write(tmp_path, "settings.gradle.kts", 'include(":core:domain")')
    write(tmp_path, f"{MAIN}/A.kt", """
        @Serializable
        data class Alpha(val x: Int)
        enum class Beta { ONE }
        sealed interface Gamma
        internal object Delta
        typealias Epsilon = Int
        @Composable
        fun ZetaScreen(state: Int) {}
        private fun helperLower() = 1
        // class NotReal
        /* object AlsoNotReal */
        fun helper() = 1
    """)
    write(tmp_path, f"{MAIN}/B.kt", "object Stubbed { fun f(): Int = TODO() }\n")
    write(tmp_path, f"{MAIN}/C.kt", "// TODO() in a comment doesn't count\nobject Fine\n")
    write(tmp_path, f"{TEST}/ATest.kt", "class AlphaTest")
    snap = scan(tmp_path)
    assert snap.declared("shared") == {t: f"{MAIN}/A.kt" for t in ("Alpha", "Beta", "Gamma", "Delta", "Epsilon", "ZetaScreen")} | {
        "Stubbed": f"{MAIN}/B.kt", "Fine": f"{MAIN}/C.kt"}
    assert "AlphaTest" in snap.declared("shared", include_tests=True)
    assert snap.file_of("Stubbed", "shared").has_todo
    assert not snap.file_of("Fine", "shared").has_todo


def test_read_results_counts_failures_and_errors(tmp_path):
    (tmp_path / "TEST-x.ATest.xml").write_text(
        '<testsuite name="ATest[jvm]" tests="3" failures="1" errors="1">'
        '<testcase name="one[jvm]"/><testcase name="two[jvm]"><failure message="expected:&lt;53&gt; but was:&lt;50&gt;"/>'
        '</testcase><testcase name="three[jvm]"><error message="boom"/></testcase></testsuite>')
    classes, messages = read_results(tmp_path)
    assert classes == {"ATest": (3, 2)}
    assert messages == ["ATest.two: expected:<53> but was:<50>", "ATest.three: boom"]
    assert read_results(tmp_path / "missing") == ({}, [])


def statuses_for(checklist, game, classes, build_ok=True):
    snap = scan(game)
    return gaps.classify(checklist, snap, {"shared": TestRun("shared", build_ok, classes)})


def test_seed_codebase_status(checklist, game):
    st = statuses_for(checklist, game, {"SafetyCheckTest": (8, 0)})
    assert st["F01"].kind == "done"          # types exist
    assert st["F02"].kind == "done"          # SafetyCheck + passing SafetyCheckTest
    assert st["F08"].kind == "missing"
    assert st["F09"].kind == "blocked" and "F08" in st["F09"].reasons[0]
    assert st["F30"].kind == "blocked" and any("module 'server'" in r for r in st["F30"].reasons)
    assert st["F34"].kind == "blocked"   # its module (app) comes first; it would be "manual" after that


def test_failing_test_makes_a_feature_partial(checklist, game):
    st = statuses_for(checklist, game, {"SafetyCheckTest": (8, 2)})
    assert st["F02"].kind == "partial"
    assert "2 of 8 tests fail" in st["F02"].reasons[-1]


def test_broken_build_means_nothing_is_tested(checklist, game):
    st = statuses_for(checklist, game, {}, build_ok=False)
    assert st["F02"].kind == "partial"
    assert st["F01"].kind == "done"   # types-only features don't need the tests


def test_todo_stub_keeps_a_feature_partial(checklist, game):
    write(game, f"{MAIN}/CrewMemory.kt", "object CrewMemory { fun fade(): Int = TODO() }")
    write(game, f"{TEST}/CrewMemoryTest.kt", "class CrewMemoryTest")
    st = statuses_for(checklist, game, {"SafetyCheckTest": (8, 0), "CrewMemoryTest": (1, 0)})
    assert st["F08"].kind == "partial"
    assert "TODO()" in " ".join(st["F08"].reasons)


def test_test_without_code_is_partial(checklist, game):
    write(game, f"{TEST}/HazardsTest.kt", "class HazardsTest")
    st = statuses_for(checklist, game, {"SafetyCheckTest": (8, 0)})
    assert st["F03"].kind == "partial"


# --- A crash of Kotlin's incremental compiler isn't charged to the model ----------------------------------

def test_an_incremental_compiler_crash_is_built_again_without_incremental(game, monkeypatch):
    import subprocess
    from builder import scan as scan_module
    calls = []

    def fake_run(command, cwd, **kwargs):
        calls.append(command)
        if len(calls) == 1:
            return subprocess.CompletedProcess(command, 1, "", "e: Incremental compilation failed: The following "
                                               "FqNames can't be derived from DirtyData.dirtyLookupSymbols")
        results = Path(cwd) / "core/domain/build/test-results/desktopTest"
        results.mkdir(parents=True, exist_ok=True)
        (results / "TEST-x.CrewMemoryTest.xml").write_text(
            '<testsuite name="x.CrewMemoryTest" tests="1" failures="0" errors="0"><testcase name="a"/></testsuite>')
        return subprocess.CompletedProcess(command, 0, "", "")

    monkeypatch.setattr(scan_module.subprocess, "run", fake_run)
    run = scan_module.run_tests(game, "shared")
    assert len(calls) == 2
    assert "-Pkotlin.incremental=false" in calls[1] and "-Pkotlin.incremental=false" not in calls[0]
    assert run.build_ok and run.classes == {"CrewMemoryTest": (1, 0)}
