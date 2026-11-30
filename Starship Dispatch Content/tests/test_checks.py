"""Code checks: each rule from the GDD that a program can decide."""
import pytest

from pipeline.checks import check_answers, check_reviews, check_text, check_voice_sheets, shared_phrase
from pipeline.contracts import build_items


@pytest.fixture(scope="module")
def items(facts):
    return {i.id: i for job in build_items(facts).values() for i in job}


def errors(items, facts, item_id, text, tone=None):
    return check_text(text, items[item_id], facts, tone)


def test_item_counts_follow_the_gdd(facts):
    built = build_items(facts)
    assert (len(built["crew"]), len(built["hazards"]), len(built["events"])) == (28, 48, 22)
    ids = {i.id for i in built["crew"]}
    assert "okafor.action.abort" not in ids                                # Reckless can't abort (A.5)
    assert not any(i.startswith("lin.memory.") for i in ids)               # Lin can form no strong memory
    assert "mira.memory.MY_DISOBEDIENCE_HURT_CREWMATE" not in ids


def test_good_lines_pass(items, facts):
    assert errors(items, facts, "okafor.action.push_deeper", "Deeper. We need this.", "blunt") == []
    assert errors(items, facts, "reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION", "Not again. Not after {crewmate}.",
                  "haunted") == []
    assert errors(items, facts, "swarm_nest.failed", "{crewmate} was hurt pulling free of the nest.") == []
    assert errors(items, facts, "fuel_vent_eruption.setup", "A fuel vent is hissing under the rock shelf.") == []
    assert errors(items, facts, "E1.A.result", "The miners were brought aboard. Kade joined the crew.") == []
    assert errors(items, facts, "E5.A.result", "Wayfarer handed over ore and took on fuel.") == []
    assert errors(items, facts, "E5.intro", "A freighter opens its cargo bay and hails Wayfarer.") == []
    assert errors(items, facts, "E4.B.result", "The crew stripped the refinery to its frame.") == []
    assert errors(items, facts, "E6.B.result", "The two crew members went back to their stations.") == []
    assert errors(items, facts, "E3.A.result", "Wayfarer burned fuel and gained time on the storm.") == []
    assert errors(items, facts, "drill_failure.aborted", "With the drill dead, the crew turned back.") == []
    assert errors(items, facts, "swarm_nest.setup", "Winged bodies ring a papery nest.") == []


@pytest.mark.parametrize("item_id, text, expected", [
    ("okafor.action.push_deeper", "Deeper, " * 15, "Too long"),
    ("okafor.action.push_deeper", "Tell the Wayfarer crew to dig.", "the Wayfarer"),
    ("okafor.action.push_deeper", "We push on for the loot.", "'loot'"),
    ("okafor.action.push_deeper", "Deeper, for Tomas.", "Tomas"),
    ("okafor.action.push_deeper", "Lin can wait. Deeper.", "Lin"),
    ("okafor.action.push_deeper", "More fuel past this. Deeper.", "fuel"),
    ("okafor.action.push_deeper", "Deeper. Two more turns.", "counts"),
    ("okafor.action.push_deeper", "Deeper, damn it.", "profanity"),
    ("okafor.action.push_deeper", "\"Deeper.\"", "quotation"),
    ("okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION", "Not again.", "{crewmate}"),
    ("okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION", "I lost {crewmate}. Not him again.", "he/she"),
    ("okafor.action.proceed", "We carry on, {crewmate}.", "Placeholder not allowed"),
    ("lin.refusal", "Not with {crewmate}, not after {crew}.", "Placeholder not allowed"),
    ("swarm_nest.failed", "{crewmate} was killed by the swarm.", "No deaths"),
    ("swarm_nest.setup", "Something like an acid storm rises.", "another hazard"),
    ("swarm_nest.setup", "The swarm took one crewmate to the void.", "void"),
    ("E1.A.result", "The miners came aboard.", "Must name Kade"),
    ("E1.A.result", "Kade joined; the storm will come later now.", "sooner"),
    ("E3.A.result", "Kade rode the current and the storm drew closer.", "Kade"),
    ("E3.A.result", "Wayfarer rode the current; the storm came closer.", "later"),
    ("E3.intro", "An ion current, 12 hours wide.", "Numbers"),
    ("E5.A.result", "Wayfarer handed over 60 ore and took on 40 fuel.", "Numbers"),
    ("E1.B.result", "The crew stripped the rig. The storm arrived sooner.", "never that the storm arrived"),
    ("E2.B.result", "The supplies went straight to the Medbay.", "Medbay"),
    ("territorial_beast.passed", "The crew fired warning shots and the beast backed off.", "No weapons"),
    ("territorial_beast.passed", "A rifle kept the beast back while the crew worked.", "No weapons"),
])
def test_rule_breaking_lines_are_rejected(items, facts, item_id, text, expected):
    found = errors(items, facts, item_id, text)
    assert any(expected.lower() in e.lower() for e in found), found


def test_shared_phrase_finds_templated_lines():
    assert shared_phrase("I ignored the order and {crewmate} got hurt. Not twice.",
                         "I ignored the order, and {crewmate} got hurt. Never again.") == "i ignored the order"
    assert shared_phrase("Not flying with {crewmate}. Choose someone else.",
                         "I'm not flying with {crewmate}. Find someone else.") == "not flying with {crewmate}"
    assert shared_phrase("Deeper. We need this.", "We go deeper, Captain.") is None


def test_haunted_is_only_for_memory_quotes(items, facts):
    found = errors(items, facts, "okafor.action.push_deeper", "Deeper.", "haunted")
    assert any("haunted" in e for e in found)


def test_voice_sheets_checks(facts):
    good = [{"speakerId": m.id, "defaultTone": "blunt", "speechStyle": "Short and direct.",
             "neverSays": ["a", "b"]} for m in facts.crew]
    assert check_voice_sheets(good, facts) == []
    bad = [dict(s) for s in good[1:]]
    bad[0] = {**bad[0], "defaultTone": "haunted", "speechStyle": "She talks fast."}  # okafor is he/him
    found = check_voice_sheets(bad, facts)
    assert any("No voice sheet for reyes" in e for e in found)
    assert any("haunted" in e for e in found)
    assert any("2.14 C1" in e for e in found)


def test_critic_reviews_must_cite_real_sections(gdd):
    reviews = [
        {"candidateId": "a", "verdict": "pass", "failedCheck": "none", "gddRefs": ["2.7"], "quality": 4, "reason": "ok"},
        {"candidateId": "b", "verdict": "fail", "failedCheck": "invented_fact", "gddRefs": ["9.9"], "quality": 1,
         "reason": "x"},
        {"candidateId": "c", "verdict": "pass", "failedCheck": "off_voice", "gddRefs": ["W8"], "quality": 3,
         "reason": "x"},
    ]
    valid, problems = check_reviews(reviews, {"a", "b", "c", "d"}, gdd)
    assert list(valid) == ["a"]
    assert any("9.9" in p for p in problems)
    assert any("failedCheck" in p for p in problems)
    assert any("No review for: d" in p for p in problems)


def test_blind_answers_must_be_options():
    questions = {"q1": {"options": ["Push deeper", "Proceed", "Abort"]}, "q2": {"options": ["A", "B"]}}
    valid, problems = check_answers([{"questionId": "q1", "answer": "proceed."},
                                     {"questionId": "q2", "answer": "C"}], questions)
    assert valid == {"q1": "Proceed"}
    assert problems
