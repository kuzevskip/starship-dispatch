from builder import gaps
from builder.priority import WEIGHTS, priority_score, rank
from builder.scan import TestRun, scan


def seed_statuses(checklist, game):
    return gaps.classify(checklist, scan(game), {"shared": TestRun("shared", True, {"SafetyCheckTest": (8, 0)})})


def test_seed_ranking_puts_memories_first(checklist, game):
    ranked = [s for s in rank(checklist, seed_statuses(checklist, game), {}) if s.eligible]
    assert [s.feature for s in ranked] == ["F08", "F16", "F04", "F06", "F03", "F23"]
    assert [s.total for s in ranked] == [155, 110, 105, 90, 65, 40]   # F37, then F38, each add one held-up feature


def test_score_is_explained_part_by_part(checklist, game):
    s = priority_score(checklist["F08"], seed_statuses(checklist, game), checklist)
    assert s.parts == [("tier Never cut", 50), ("holds up 21", 105)]
    assert s.explain() == "tier Never cut +50 · holds up 21 +105"


def test_blocked_and_done_features_score_zero(checklist, game):
    st = seed_statuses(checklist, game)
    for fid, reason in (("F02", "done"), ("F09", "blocked: waiting for F08"), ("F34", "blocked")):
        s = priority_score(checklist[fid], st, checklist)
        assert not s.eligible and s.total == 0 and s.reason.startswith(reason)


def test_partly_built_and_failures_change_the_score(checklist, game):
    st = seed_statuses(checklist, game)
    st["F03"].kind = "partial"
    s = priority_score(checklist["F03"], st, checklist, failed_attempts=2)
    assert s.total == 40 + 5 * 5 + WEIGHTS["partly_built"] + 2 * WEIGHTS["per_failed_attempt"]


def test_done_dependents_dont_count_as_held_up(checklist, game):
    st = seed_statuses(checklist, game)
    st["F23"].kind = "missing"
    st["F09"].kind = "done"   # pretend it's built: F08 now holds up one fewer unfinished feature
    assert priority_score(checklist["F08"], st, checklist).parts[1] == ("holds up 20", 100)


def test_failures_can_reorder_and_ties_go_to_lower_id(checklist, game):
    st = seed_statuses(checklist, game)
    ranked = [s.feature for s in rank(checklist, st, {"F08": 5}) if s.eligible]   # 155 − 75 = 80 < F06's 90
    assert ranked[0] == "F16" and ranked.index("F08") > ranked.index("F06")
    weights = {**WEIGHTS, "tier": {k: 0 for k in WEIGHTS["tier"]}, "per_blocked_feature": 0}
    flat = [s.feature for s in rank(checklist, st, {}, weights) if s.eligible]
    assert flat == sorted(flat)
