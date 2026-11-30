"""The style guide comes from the GDD, and the code layer catches what it should (and nothing else)."""
import pytest

from styleguide.checks import check, filled_length
from styleguide.guide import dimension_of
from styleguide.items import MEMORY_PLACEHOLDERS, Line, audit_items, memory_items
from conftest import ROOT


def test_every_world_and_tone_item_is_a_rule_with_its_gdd_text(guide):
    ids = [r for r in guide.rules if r.startswith("2.14")]
    assert len(ids) == 25                      # W1–W10, C1–C5, T1–T4, G1–G6
    assert "never “the Wayfarer”" in guide.rules["2.14 W6"].text
    assert guide.rules["2.14 T1"].text == "Tense, not frantic. Humane, not sentimental. Bleak, not hopeless."
    assert {"4.9", "2.13", "A.7"} <= set(guide.rules)


def test_rules_land_in_the_right_dimension():
    assert dimension_of("2.14 W8") == "world"
    assert dimension_of("2.14 C4") == "world"
    assert dimension_of("2.14 C1") == "voice"
    assert dimension_of("2.14 T3") == "voice"
    assert dimension_of("2.14 G3") == "form"
    assert dimension_of("4.9") == "fit"


def test_limits_and_voice_references_come_from_the_gdd(guide):
    assert guide.kinds["memory_line"].limit == 120
    assert guide.kinds["crew_quote"].limit == 80
    assert guide.kinds["event_intro"].limit == 240
    assert [v["verdict"] for v in guide.voice_references] == ["Right"] * 4 + ["Wrong"] * 3
    # GDD v1.5 added a failed Opportunity hazard reference (after assignment 6's feedback), right and wrong.
    lines = {v["line"]: v["verdict"] for v in guide.voice_references}
    assert lines["The cargo pod stayed out of reach. Reyes was hurt in the attempt, and the shuttle left with "
                 "what it already carried."] == "Right"
    assert lines["The pod's hatch jammed and crushed Reyes's hand."] == "Wrong"
    assert "The cargo pod stayed out of reach." in guide.prompt_text()
    # The Crew Log limit is in G3 since GDD v1.4, and the guide reads it from there.
    assert guide.facts.limits["crew_log_line"] == 120
    assert guide.kinds["crew_log_line"].limit == 120 and guide.kinds["crew_log_line"].limit_source.startswith("2.14 G3")


def test_style_guide_json_names_the_game(guide):
    data = guide.to_json()
    text = str(data)
    for specific in ("Wayfarer", "Haven", "Tomas", "Okafor", "void storm", "Shuttle Bay"):
        assert specific in text


def _memory(guide, mtype="CREWMATE_DIED_AFTER_MY_DECISION", view="crewScreen") -> Line:
    return next(x for x in memory_items(guide.gdd) if x.id == f"{mtype}.{view}")


def rules(guide, line, text):
    return sorted(v.rule for v in check(line, text, guide))


def test_a_clean_memory_line_passes_the_code_layer(guide):
    assert rules(guide, _memory(guide), "{crewmate} died at the {hazard}. I pushed us deeper.") == []
    assert rules(guide, _memory(guide, view="crewLog"), "pushed deeper at the {hazard}, and {crewmate} died.") == []


@pytest.mark.parametrize("text, rule", [
    ("I pushed us deeper at the {hazard}.", "4.9"),                          # {crewmate} missing
    ("{crewmate} died at the {hazard} and {crewmate} too. I pushed.", "4.9"),  # twice
    ("{crewmate} died at the {hazard}, Tomas too. I pushed.", "4.9"),          # a literal name
    ("{crewmate} died at the {hazard}. She trusted me.", "2.14 C1"),           # a pronoun for a placeholder
    ("{crewmate} died at the {hazard}. The push was the call.", "2.14 G2"),    # not first person
    ("{crewmate} died at the {hazard}. I pushed us deeper for the loot.", "2.14 G4"),
    ("{crewmate} died at the {hazard} on the Wayfarer's watch; the Wayfarer... I pushed.", None),
    ("{crewmate} died at the {hazard}. I pushed the Wayfarer's luck.", "2.14 W6"),
    ("{crewmate} died at the {hazard}. I pushed; the void took them.", "2.14 W9"),
    ("{crewmate} died at the {hazard}. Damn me, I pushed.", "2.14 T2"),
    ("{crewmate} died at the {hazard}, two hours in. I pushed.", "2.14 W8"),
    ("{crewmate} died at the {hazard}. The Medbay was full. I pushed.", "2.14 W10"),
    ("{crewmate} died at the {hazard}.\nI pushed.", "2.14 G1"),
    ("“{crewmate} died at the {hazard}. I pushed.”", "2.14 G2"),
    ("{crewmate} died at the {hazard}. " + "I pushed us deeper and kept pushing. " * 4, "2.14 G3"),
])
def test_each_code_check_fires_with_its_rule(guide, text, rule):
    found = rules(guide, _memory(guide), text)
    if rule is None:
        assert "2.14 W6" in found          # "the Wayfarer" is caught once even when repeated
    else:
        assert rule in found, found


def test_crew_log_lines_are_third_person_and_lowercase(guide):
    line = _memory(guide, view="crewLog")
    assert "2.13" in rules(guide, line, "Pushed deeper at the {hazard}, and {crewmate} died.")
    assert "2.14 G2" in rules(guide, line, "pushed deeper at the {hazard}; I watched {crewmate} die.")


def test_length_counts_the_longest_name_and_hazard(guide):
    longest_hazard = max(len(h.name) for h in guide.facts.hazards)
    assert filled_length("{hazard}", guide) == longest_hazard
    assert filled_length("{crewmate}", guide) == len("Vasquez")


def test_hazard_text_bans_weapons_and_events_ban_numbers(guide):
    audit = {x.id: x for x in audit_items(ROOT / "audit-input", guide.facts)}
    setup = audit["hazard:territorial_beast.setup"]
    assert "2.14 G5" in rules(guide, setup, "A beast circles the drill site. The crew ready their rifles.")
    result = next(x for x in audit.values() if x.kind == "event_result")
    assert "2.14 G6" in rules(guide, result, "The crew took 80 ore from the rig.")
    assert "2.14 G6" in rules(guide, result, "The storm arrived as the crew finished.")


def test_memory_items_cover_every_a7_type_in_both_views(guide):
    items = memory_items(guide.gdd)
    assert len(items) == 14
    assert {x.spec["memoryType"] for x in items} == set(MEMORY_PLACEHOLDERS)
    big = next(x for x in items if x.id == "BIG_HAUL.crewScreen")
    assert big.required == []
    overruled = next(x for x in items if x.id == "OVERRULED_BY.crewLog")
    assert overruled.required == ["{leader}", "{hazard}"]


def test_the_audit_reads_all_99_shipped_lines_and_only_the_mission_enders_fail_the_code_layer(guide):
    items = audit_items(ROOT / "audit-input", guide.facts)
    assert len(items) == 99
    # Assignment 4 ran similar code checks, so its shipped lines pass this layer, except the 2.9 check added
    # after run 2. Everything else is left for the Evaluator.
    assert {v.rule for x in items for v in check(x, x.text, guide)} == {"2.9"}


def test_a_passed_hazard_line_cannot_end_the_mission(guide):
    audit = {x.id: x for x in audit_items(ROOT / "audit-input", guide.facts)}
    passed, failed = audit["hazard:acid_storm.passed"], audit["hazard:acid_storm.failed"]
    for text in ("The crew crossed the rain and got the cargo aboard.", "They loaded the cargo and walked back.",
                 "The crew got past it and returned to the shuttle."):
        assert "2.9" in rules(guide, passed, text), text
    assert "2.9" not in rules(guide, passed, "The crew crossed between the heaviest bands of rain.")
    # After "failed" the shuttle does come home (2.9), so the same words are fine there.
    assert "2.9" not in rules(guide, failed, "Acid rain hit {crewmate}, who was hurt, and the crew returned to the shuttle.")
    assert guide.rules["2.9"].text.startswith("If a hazard goes badly, its share is lost")


def test_the_shipped_lines_that_end_the_mission_are_exactly_the_ones_code_flags(guide):
    items = audit_items(ROOT / "audit-input", guide.facts)
    flagged = sorted(x.id for x in items if any(v.rule == "2.9" for v in check(x, x.text, guide)))
    assert flagged == ["hazard:acid_storm.passed", "hazard:derelict_cargo_pod.passed",
                       "hazard:rich_deep_vein.passed", "hazard:storm_tracking_beacon.passed"]


def test_a_crew_quote_cannot_copy_another_speakers_words(guide):
    audit = {x.id: x for x in audit_items(ROOT / "audit-input", guide.facts)}
    kade = audit["crew:kade.memory.CREWMATE_DIED_AFTER_MY_DECISION"]
    vasquez = ("Vasquez", "{crewmate} died on a push I voted for. The math changed.")
    found = [v for v in check(kade, "{crewmate} died on a push I voted for. Abort, Captain.", guide, [vasquez])]
    assert [(v.rule, v.quote) for v in found] == [("1.4", "{crewmate} died on a")]
    # Three shared words, or the same words from the same speaker, are fine.
    assert check(kade, "{crewmate} died on my push. Abort, Captain.", guide, [vasquez]) == []
    assert check(kade, "{crewmate} died on a push I voted for.", guide, [("Kade", vasquez[1])]) == []
    # The rule's text is the GDD's own (1.4).
    assert guide.rules["1.4"].text.endswith("explains it in their own voice.")


def test_the_shipped_crew_quotes_share_no_phrase_across_speakers(guide):
    quotes = [x for x in audit_items(ROOT / "audit-input", guide.facts) if x.kind == "crew_quote"]
    for q in quotes:
        others = [(o.spec["speaker"], o.text) for o in quotes if o.group == q.group and o.id != q.id]
        assert not [v for v in check(q, q.text, guide, others) if v.rule == "1.4"], q.id


def test_the_ship_name_comes_from_w6(guide):
    assert guide.facts.ship == "Wayfarer"


@pytest.mark.parametrize("original, refined, flagged", [
    # Run 2's E2 leave line: the name was dropped with no violation asking for it.
    ("The crew left the frigate where it lay. Wayfarer turned away.",
     "The crew left the frigate where it lay. The ship turned away.", True),
    ("Wayfarer held its course.", "The crew held course.", False),                   # no ship at all: allowed
    ("The crew left the beacon. Wayfarer held course.",
     "The beacon's pulse faded behind the ship.", True),                             # rerun 2026-11-29, E1.C
    ("Wayfarer held its course.", "The vessel held its course.", True),
    ("The rescue went through. Kade boarded Wayfarer.", "Kade came aboard the Wayfarer.", True),  # only the banned form
    ("Wayfarer held its course.", "Wayfarer's helm held its course.", False),        # possessive is the name
    ("Wayfarer held its course.", "Back on Wayfarer, the crew held course.", False),
    ("The ship held its course.", "The crew held course.", False),                   # never named: nothing to keep
    ("Wayfarer held its course.", "Wayfarer held its course.", False),               # unrefined: nothing to check
])
def test_a_refine_keeps_the_ship_name(guide, original, refined, flagged):
    event = next(x for x in audit_items(ROOT / "audit-input", guide.facts) if x.kind == "event_result")
    found = [v for v in check(event, refined, guide, original=original)
             if v.rule == "2.14 W6" and "before it was refined" in v.problem]
    assert bool(found) == flagged, found
    # The Refiner needs the words to replace: a quote-less message was read as "W6 holds" (rerun 2026-11-29).
    assert all(v.quote and v.quote.lower() in refined.lower() for v in found)


@pytest.mark.parametrize("hazard_id, text, flagged", [
    ("hazard:derelict_cargo_pod.failed",
     "The cargo pod went wrong. {crewmate} was hurt, and the crew left with what they already had.", True),
    ("hazard:derelict_cargo_pod.failed",
     "The cargo pod stayed out of reach. {crewmate} was hurt in the attempt, and the shuttle left with what it "
     "already carried.", False),
    ("hazard:rock_slide.failed", "The slide went wrong. {crewmate} was hurt.", False),   # not an Opportunity hazard
])
def test_a_failed_opportunity_line_never_says_went_wrong(guide, hazard_id, text, flagged):
    items = {x.id: x for x in audit_items(ROOT / "audit-input", guide.facts)}
    line = items.get(hazard_id) or next(x for x in items.values()
                                        if x.kind == "hazard_text" and x.spec.get("outcome") == "failed"
                                        and x.spec.get("category") != "Opportunity")
    found = [v for v in check(line, text, guide) if v.rule == "2.14 W8" and "went wrong" in v.problem]
    assert bool(found) == flagged, found
