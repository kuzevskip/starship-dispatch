"""The GDD reader: retrieval, World and Tone items, and the facts read from the GDD's tables."""
import pytest

from pipeline.gdd import GDD, GDDError, parse_effects
from pipeline.retrieval import SECTIONS_BY_JOB, context_for, sections_for


def test_reads_sections_and_world_and_tone_items(gdd):
    assert gdd.version == "1.2"
    for sid in ("1.1", "2.7", "2.14", "3.5", "A.5", "A.10"):
        assert gdd.section(sid).text.startswith(("## ", "### "))
    assert len([i for i in gdd.items if i.startswith("2.14 W")]) == 10
    assert "Wayfarer" in gdd.item("2.14 W6")
    assert gdd.item("2.14 T4").count("| Right |") == 3


def test_citations_are_normalized_and_unknown_ones_rejected(gdd):
    assert gdd.normalize_ref("§2.7") == "2.7"
    assert gdd.normalize_ref("W8") == "2.14 W8"
    assert gdd.normalize_ref("2.14-T2") == "2.14 T2"
    assert gdd.normalize_ref("Appendix A") == "A"
    assert gdd.normalize_ref("9.9") is None
    assert gdd.normalize_ref("2.14 W99") is None
    assert gdd.refs_in("2.14 W8, C5") == ["2.14 W8", "2.14 C5"]
    assert gdd.refs_in("A.10 (E5)") == ["A.10"]
    assert gdd.refs_in("Section 9.9") == [None]


def test_crew_traits_and_pronouns_come_from_the_gdd(facts):
    crew = facts.crew_by_id()
    assert list(crew) == ["reyes", "okafor", "lin", "vasquez", "kade", "mira"]
    assert (crew["okafor"].trait, crew["okafor"].rank, crew["okafor"].pronouns) == ("Reckless", 3, "he/him")
    assert crew["kade"].joins == "sector event" and crew["kade"].pronouns == "they/them"
    assert facts.traits["Cautious"]["allowed_actions"] == ["proceed", "abort"]
    assert facts.traits["Loyal"]["allowed_actions"] == ["push_deeper", "proceed", "abort"]


def test_which_strong_memories_each_trait_can_form(facts):
    died, disobeyed = "CREWMATE_DIED_AFTER_MY_DECISION", "MY_DISOBEDIENCE_HURT_CREWMATE"
    assert facts.traits["Reckless"]["memories"] == [died, disobeyed]
    assert facts.traits["Greedy"]["memories"] == [died, disobeyed]
    assert facts.traits["Loyal"]["memories"] == [died]       # can't push under "Nobody gets hurt"
    assert facts.traits["Cautious"]["memories"] == []        # can't push; a disobedient abort hurts no one
    assert facts.traits["Loyal"]["allowed_by_order"]["Nobody gets hurt"] == ["proceed", "abort"]


def test_hazards_events_and_limits(facts):
    assert len(facts.hazards) == 12
    assert facts.hazard_by_id()["fuel_vent_eruption"].countered_by == "Pilot"
    events = facts.event_by_id()
    assert events["E1"].recruit == "kade" and events["E6"].pair_event
    e1a = events["E1"].choices[0]
    assert e1a.effects == {"recruit": "kade", "stormDelayHours": -2}
    assert e1a.effect_text == "Kade joins the crew · The storm arrives 2h sooner"
    assert events["E5"].choices[1].effects == {"fuel": -40, "ore": 80}
    assert facts.limits == {"crew_quote": 80, "memory_line": 120, "hazard_text": 160,
                            "event_intro": 240, "choice_label": 60, "event_result": 160}
    assert facts.tones == ["blunt", "wry", "anxious", "warm", "haunted"]


def test_banned_phrases_and_fixed_lines(facts):
    assert facts.banned_phrases == ["credits", "dropship", "loot", "mana", "the Wayfarer", "to the void"]
    assert facts.backstory_line == {"speaker_id": "okafor", "text": "Not again. Not like Tomas.", "tone": "haunted",
                                    "memory_type": "CREWMATE_DIED_AFTER_MY_DECISION"}


def test_rules_from_v1_2_are_switched_on_by_their_items(facts):
    assert facts.rules == {"upgrades_not_assumed": "2.14 W10", "no_weapons_in_hazards": "2.14 G5",
                           "event_results_without_numbers": "2.14 G6", "storm_never_arrives": "2.14 G6"}
    assert facts.upgrades == ["Shuttle Bay", "Fuel Refinery", "Medbay"]


def test_unknown_event_effect_is_an_error(facts):
    with pytest.raises(GDDError, match="doesn't understand"):
        parse_effects("the crew throw a party", facts.crew)


def test_a_gdd_without_world_and_tone_is_refused(tmp_path, gdd):
    text = gdd.text.replace("### 2.14 World and Tone", "### World and Tone (draft)")
    path = tmp_path / "gdd.md"
    path.write_text(text, encoding="utf-8")
    with pytest.raises(GDDError, match="2.14"):
        GDD(path)


def test_retrieval_loads_only_each_jobs_sections(gdd):
    for job, ids in SECTIONS_BY_JOB.items():
        context = context_for(gdd, job)
        for sid in sections_for(job):
            assert f"=== GDD §{sid} ===" in context
        assert "=== GDD §4.3 ===" not in context  # cost tables are never sent
    blind = context_for(gdd, "blind")
    assert "§2.14" not in blind and "§A.10" not in blind  # the Blind Reader only knows the premise
