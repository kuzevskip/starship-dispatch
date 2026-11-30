"""Codebase perception: what the Builder sees in the game project before deciding anything.

Reads the project the way a new developer would:
  1. Directory structure: which Gradle modules exist (settings.gradle.kts), which Kotlin files.
  2. Existing code: which classes, objects and interfaces are declared, and where.
  3. Stubs: files that still contain TODO() (partly built).
  4. Tests: runs each module's tests with Gradle and reads the JUnit XML per test class.

Appendix F names three *logical* modules (GDD 4.5): `shared` (rules and contracts), `server` and `app`. The
game splits them into Gradle modules (kmp-module-structure): `shared` is `:core:domain`; `app` is every other
module of the client (`:composeApp`, `:androidApp`, `:core:data`, `:core:presentation`, `:core:designsystem`,
`:feature:*`). `logical_module()` holds that mapping, and each Gradle module's test task comes from the plugin
its build file applies.
"""
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from dataclasses import dataclass, field
from pathlib import Path

TEST_TIMEOUT_S = 900

# Gradle modules that belong to no logical module: developer tools, not GDD features.
NOT_IN_CHECKLIST = {"demo"}

# Which test task a module has, from what its build file applies; first match wins. Every KMP library in the
# game has a desktop JVM target (build-logic: kmp.library), so its unit tests run without a device.
_TEST_TASK_BY_BUILD_FILE = [
    ("convention.cmp.application", "testAndroidHostTest"),   # :composeApp has no desktop target
    ("convention.android.application", None),               # :androidApp: no unit tests
    ("convention.kmp.library", "desktopTest"),
    ("convention.cmp.library", "desktopTest"),
    ("convention.cmp.feature", "desktopTest"),
    ('jvm("desktop")', "desktopTest"),
    ("jvm()", "jvmTest"),
    ("kotlin.jvm", "test"),
    ("kotlinJvm", "test"),
]

_DECL = re.compile(
    r"^[ \t]*(?:@\w+(?:\([^)]*\))?\s+)*"
    r"(?:(?:public|internal|private|protected|data|sealed|enum|abstract|open|inner|value|annotation|"
    r"fun|expect|actual|companion)\s+)*"
    r"(class|object|interface|typealias)\s+([A-Z]\w*)",
    re.M,
)
_INCLUDE = re.compile(r"""include\(\s*([^)]*)\)""")
# A function with a capitalized name: in Kotlin that's a composable (CrewScreen, OnboardingRoot), which Appendix F
# names as the "type" of a screen feature. Kotlin's naming conventions keep other functions lowercase.
_COMPOSABLE = re.compile(r"^[ \t]*(?:(?:public|internal|private)\s+)?fun\s+([A-Z]\w*)\s*\(", re.M)


def logical_module(gradle_path: str) -> str | None:
    """Gradle module folder ("core/domain") -> the Appendix F module it belongs to, or None."""
    if gradle_path in NOT_IN_CHECKLIST:
        return None
    if gradle_path in ("core/domain", "shared"):     # "shared": the game's first, single-module layout
        return "shared"
    if gradle_path == "server" or gradle_path.startswith("server/"):
        return "server"
    return "app"


@dataclass(frozen=True)
class GradleModule:
    path: str                 # folder relative to the game root, e.g. "core/domain"
    logical: str | None       # "shared", "server", "app", or None (not in the checklist)
    test_task: str | None     # e.g. "desktopTest"; None if the module has no unit tests

    @property
    def gradle_path(self) -> str:
        return ":" + self.path.replace("/", ":")

    @property
    def results_dir(self) -> str:
        return f"{self.path}/build/test-results/{self.test_task}"


@dataclass
class KotlinFile:
    path: str            # relative to the game root, e.g. "core/domain/src/commonMain/kotlin/.../SafetyCheck.kt"
    module: str          # the logical module: "shared", "server" or "app"
    is_test: bool
    types: list[str]
    has_todo: bool
    gradle_module: str = ""   # the Gradle module folder, e.g. "core/domain"


@dataclass
class Snapshot:
    root: Path
    modules: list[str]                     # logical modules that exist, e.g. ["shared", "app"]
    files: list[KotlinFile] = field(default_factory=list)
    gradle: list[GradleModule] = field(default_factory=list)

    def gradle_modules_of(self, module: str) -> list[GradleModule]:
        return [g for g in self.gradle if g.logical == module]

    def source_dirs(self, module: str) -> list[str]:
        """Where the Builder may write for a logical module: <gradle module>/src/ of each of its Gradle modules."""
        return [g.path for g in self.gradle_modules_of(module)]

    def testable(self, module: str) -> bool:
        return any(g.test_task for g in self.gradle_modules_of(module))

    def declared(self, module: str, include_tests: bool = False) -> dict[str, str]:
        """Type name -> file path, for one module."""
        out = {}
        for f in self.files:
            if f.module == module and (include_tests or not f.is_test):
                for t in f.types:
                    out.setdefault(t, f.path)
        return out

    def file_of(self, type_name: str, module: str) -> KotlinFile | None:
        for f in self.files:
            if f.module == module and type_name in f.types:
                return f
        return None


@dataclass
class TestRun:
    """Results of one Gradle test run for a module."""
    __test__ = False   # not a pytest test class, despite the name
    module: str
    build_ok: bool
    classes: dict[str, tuple[int, int]] = field(default_factory=dict)  # class -> (tests, failed)
    output: str = ""   # Gradle output, trimmed to the useful part when the build failed
    failures: list[str] = field(default_factory=list)  # "Class.test: message", one per failed test

    def passed(self, test_class: str) -> bool:
        tests, failed = self.classes.get(test_class, (0, 0))
        return self.build_ok and tests > 0 and failed == 0

    def passing_classes(self) -> set[str]:
        return {c for c in self.classes if self.passed(c)}


def gradle_modules(root: Path) -> list[str]:
    """The folders of the Gradle modules in settings.gradle.kts that exist: ":core:domain" -> "core/domain"."""
    settings = Path(root) / "settings.gradle.kts"
    if not settings.exists():
        return []
    names = []
    for args in _INCLUDE.findall(settings.read_text(encoding="utf-8")):
        names += [n.strip().strip("\"'").lstrip(":").replace(":", "/") for n in args.split(",") if n.strip()]
    return [n for n in names if (Path(root) / n).is_dir()]


def test_task(root: Path, gradle_path: str) -> str | None:
    build = Path(root) / gradle_path / "build.gradle.kts"
    text = _strip_comments(build.read_text(encoding="utf-8")) if build.exists() else ""
    for marker, task in _TEST_TASK_BY_BUILD_FILE:
        if marker in text:
            return task
    return None


def discover(root: Path) -> list[GradleModule]:
    return [GradleModule(p, logical_module(p), test_task(root, p)) for p in gradle_modules(root)]


def scan(root: Path) -> Snapshot:
    root = Path(root)
    gradle = discover(root)
    logical = list(dict.fromkeys(g.logical for g in gradle if g.logical))
    snap = Snapshot(root, logical, gradle=gradle)
    for g in gradle:
        if not g.logical:
            continue
        src = root / g.path / "src"
        if not src.is_dir():
            continue
        for path in sorted(src.rglob("*.kt")):
            text = path.read_text(encoding="utf-8")
            source_set = path.relative_to(src).parts[0]       # commonMain, commonTest, desktopTest...
            snap.files.append(KotlinFile(
                path=path.relative_to(root).as_posix(),
                module=g.logical,
                is_test=source_set.endswith("Test"),
                types=[m.group(2) for m in _DECL.finditer(_strip_comments(text))]
                      + [m.group(1) for m in _COMPOSABLE.finditer(_strip_comments(text))],
                has_todo="TODO(" in _strip_comments(text),
                gradle_module=g.path,
            ))
    return snap


def _strip_comments(text: str) -> str:
    text = re.sub(r"/\*.*?\*/", "", text, flags=re.S)
    return re.sub(r"//[^\n]*", "", text)


# Kotlin's incremental compiler can crash on a stale build cache; those runs are repeated without it.
INCREMENTAL_CRASH = ("Incremental compilation failed", "can't be derived from DirtyData")
NON_INCREMENTAL = ["-Pkotlin.incremental=false", "-Pkotlin.incremental.multiplatform=false",
                   "-Pkotlin.incremental.native=false"]


def run_tests(root: Path, module: str) -> TestRun:
    """Run a logical module's tests: every one of its Gradle modules that has a test task, in one Gradle call.
    Old results are deleted first, so only this run's results count."""
    root = Path(root)
    snap = scan(root)
    targets = [g for g in snap.gradle_modules_of(module) if g.test_task]
    if not targets:
        return TestRun(module, build_ok=False, output=f"The Builder found no tests to run for module '{module}'.")
    for g in targets:
        shutil.rmtree(root / g.results_dir, ignore_errors=True)
    tasks = [f"{g.gradle_path}:{g.test_task}" for g in targets]
    # --continue: a failing module mustn't stop the others, or their results would look missing.
    command = [str(root / "gradlew"), *tasks, "--rerun", "--continue", "--console=plain", "--quiet"]
    try:
        proc = subprocess.run(command, cwd=root, capture_output=True, text=True, timeout=TEST_TIMEOUT_S)
        output = (proc.stdout + "\n" + proc.stderr).strip()
        if proc.returncode and any(marker in output for marker in INCREMENTAL_CRASH):
            # Kotlin's incremental compiler crashed on a stale cache (files changed outside the IDE).
            # That isn't the model's code: build again from scratch before judging the attempt.
            for g in targets:
                shutil.rmtree(root / g.results_dir, ignore_errors=True)
            proc = subprocess.run([*command, *NON_INCREMENTAL], cwd=root, capture_output=True, text=True,
                                  timeout=TEST_TIMEOUT_S)
            output = (proc.stdout + "\n" + proc.stderr).strip()
    except subprocess.TimeoutExpired:
        return TestRun(module, build_ok=False, output=f"Gradle took longer than {TEST_TIMEOUT_S} s and was stopped.")
    except OSError as e:
        return TestRun(module, build_ok=False, output=f"Couldn't start Gradle: {e}")
    classes: dict[str, tuple[int, int]] = {}
    failures: list[str] = []
    compiled = True
    for g in targets:
        got, msgs = read_results(root / g.results_dir)
        has_tests = any(f.gradle_module == g.path and f.is_test for f in snap.files)
        # Compiled = Gradle produced results for every module that has tests. A failing test makes Gradle
        # exit non-zero too, so the exit code alone can't tell a compile error from a failed test.
        if has_tests and not got:
            compiled = False
        for name, (n, bad) in got.items():
            prev = classes.get(name, (0, 0))
            classes[name] = (prev[0] + n, prev[1] + bad)
        failures += msgs
    return TestRun(module, build_ok=compiled and bool(classes), classes=classes,
                   output=_useful(output) if proc.returncode else "", failures=failures)


def read_results(results_dir: Path) -> tuple[dict[str, tuple[int, int]], list[str]]:
    """JUnit XML -> ({test class: (tests, failed)}, failure messages); errors count as failures."""
    out: dict[str, tuple[int, int]] = {}
    messages: list[str] = []
    if not results_dir.is_dir():
        return out, messages
    for xml in results_dir.glob("TEST-*.xml"):
        suite = ET.parse(xml).getroot()
        name = xml.stem.removeprefix("TEST-").rsplit(".", 1)[-1]
        tests = int(suite.get("tests", 0))
        failed = int(suite.get("failures", 0)) + int(suite.get("errors", 0))
        prev = out.get(name, (0, 0))
        out[name] = (prev[0] + tests, prev[1] + failed)
        for case in suite.iter("testcase"):
            for bad in list(case.iter("failure")) + list(case.iter("error")):
                test = re.sub(r"\[\w+\]$", "", case.get("name", ""))   # "[jvm]", "[desktop]"
                message = (bad.get("message") or (bad.text or "").strip().split("\n")[0])[:300]
                messages.append(f"{name}.{test}: {message}")
    return out, messages


def _useful(output: str, limit: int = 6000) -> str:
    """Keep compiler errors and failed-test lines; drop Gradle's boilerplate."""
    keep = [line for line in output.splitlines()
            if line.startswith(("e: ", "w: "))
            or "FAILED" in line or "Exception" in line or "Error" in line
            or line.strip().startswith(("at ", "expected", "Expected"))
            or "AssertionError" in line or "assert" in line.lower()]
    text = "\n".join(line for line in keep if not line.startswith("w: ")) or output
    return text[:limit]
