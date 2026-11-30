import pytest

from builder.checklist import ChecklistError, load_checklist
from builder.gdd import GDD, GDDError

HEADER = "| ID | Feature | GDD | Module | Code | Depends on | Tier | Test |\n|---|---|---|---|---|---|---|---|\n"


def tiny_gdd(tmp_path, rows: str, f3_rows: str = "") -> GDD:
    f3 = f3_rows or "| F99 | App thing | 1.1 | app | `Screen` | — | Minimum | *Developer check* |"
    text = ("# T\n\n**Version 9.9**\n\n## 1. One\n\n### 1.1 A\n\ntext\n\n### 1.2 B\n\ntext\n\n### 1.3 C\n\ntext\n\n"
            "## Appendix F — Feature Checklist\n\n### F.1 How\n\nx\n\n### F.2 Shared\n\n" + HEADER + rows +
            "\n\n### F.3 Other\n\n" + HEADER + f3 + "\n")
    path = tmp_path / "gdd.md"
    path.write_text(text, encoding="utf-8")
    return GDD(path)


def test_real_appendix_f_reads_all_38_features(checklist):
    assert len(checklist.features) == 38   # v1.5 added F37, the game session (changelog row 27), and F38, Settings (row 33)
    assert list(checklist.features)[:2] == ["F01", "F02"]
    f36 = checklist["F36"]      # GDD v1.5: splash and onboarding, an app feature with a real test
    assert (f36.module, f36.tier, f36.test, f36.check) == ("app", "Full", "OnboardingViewModelTest", "test")


def test_row_fields(checklist):
    f08 = checklist["F08"]
    assert f08.module == "shared"
    assert f08.code_types == ("CrewMemory",)
    assert f08.deps == ("F01",)
    assert f08.tier == "Never cut"
    assert (f08.test, f08.check) == ("CrewMemoryTest", "test")
    assert f08.gdd_refs == ("A.7", "3.3", "2.6", "B.1", "B.2")


def test_special_test_cells(checklist):
    assert checklist["F01"].check == "types" and checklist["F01"].test is None
    assert checklist["F34"].check == "manual"
    # "`CrewAgentContractTest` (recorded replies)" keeps only the class name
    assert checklist["F31"].test == "CrewAgentContractTest"


def test_citation_ranges_expand(gdd, checklist):
    assert checklist["F01"].gdd_refs == ("2.5", "2.6", "2.7", "2.8", "A.2")
    assert checklist["F11"].gdd_refs == ("4.6", "B.1", "B.2", "B.3", "B.4", "B.5")
    assert gdd.cited_sections("4.6 (stage 7)") == ["4.6"]


def test_dependents_are_transitive(checklist):
    assert {"F09", "F10", "F13", "F14"} <= checklist.dependents("F08")
    assert checklist.dependents("F35") == set()


def test_citing_a_missing_section_is_an_error(gdd):
    with pytest.raises(GDDError):
        gdd.cited_sections("2.99")


@pytest.mark.parametrize("rows, message", [
    ("| F01 | A | 1.1 | shared | `A` | — | Minimum | `ATest` |\n| F01 | B | 1.1 | shared | `B` | — | Minimum | `BTest` |",
     "appears twice"),
    ("| F01 | A | 1.1 | shared | `A` | F05 | Minimum | `ATest` |", "depends on F05"),
    ("| F01 | A | 1.1 | shared | `A` | F02 | Minimum | `ATest` |\n| F02 | B | 1.2 | shared | `B` | F01 | Minimum | `BTest` |",
     "cycle"),
    ("| F01 | A | 1.1 | shared | `A` | — | Sometimes | `ATest` |", "tier"),
    ("| F01 | A | 7.7 | shared | `A` | — | Minimum | `ATest` |", "7.7"),
    ("| F01 | A | 1.1 | shared | A | — | Minimum | `ATest` |", "no Kotlin type"),
    ("| F01 | A | 1.1 | shared | `A` | — | Minimum | maybe |", "Test column"),
    ("| F01 | A | 1.1 | shared | `A` | — | Minimum |", "columns"),
])
def test_inconsistent_checklists_are_rejected(tmp_path, rows, message):
    with pytest.raises(ChecklistError, match=message):
        load_checklist(tiny_gdd(tmp_path, rows))


def test_range_within_one_appendix(tmp_path):
    g = tiny_gdd(tmp_path, "| F01 | A | 1.1–1.3 | shared | `A` | — | Minimum | `ATest` |")
    assert load_checklist(g)["F01"].gdd_refs == ("1.1", "1.2", "1.3")
