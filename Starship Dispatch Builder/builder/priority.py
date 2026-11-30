"""Priority scoring: which missing feature the Builder proposes next, and why.

priority_score() adds up four things (the weights are in WEIGHTS so the developer can tune them):
  - Project priority: the feature's tier in GDD Appendix F (Never cut highest, Cut 1 lowest).
  - Blockers: how many unfinished features depend on it, directly or indirectly.
  - Current state: partly built work scores higher, so finishing beats starting.
  - History: each failed attempt recorded in BUILDER_STATE.md lowers the score, so a feature
    that keeps failing doesn't block the rest.
Dependency order is a gate, not a weight: a feature whose dependencies aren't done (or whose
module doesn't exist yet) isn't eligible at all, and scores 0.
"""
from dataclasses import dataclass, field

from .checklist import Checklist, Feature
from .gaps import Status

WEIGHTS = {
    "tier": {"Never cut": 50, "Minimum": 40, "Full": 20,
             "Cut 5": 15, "Cut 4": 12, "Cut 3": 9, "Cut 2": 6, "Cut 1": 3},
    "per_blocked_feature": 5,
    "partly_built": 10,
    "per_failed_attempt": -15,
}


@dataclass
class Score:
    feature: str
    total: int
    eligible: bool
    parts: list[tuple[str, int]] = field(default_factory=list)   # (reason, points)
    reason: str = ""                                              # why it isn't eligible

    def explain(self) -> str:
        if not self.eligible:
            return self.reason
        return " · ".join(f"{label} {points:+d}" for label, points in self.parts)


def priority_score(feature: Feature, statuses: dict[str, Status], checklist: Checklist,
                   failed_attempts: int = 0, weights: dict = WEIGHTS) -> Score:
    status = statuses[feature.id]
    if status.kind == "done":
        return Score(feature.id, 0, False, reason="done")
    if status.kind == "manual":
        return Score(feature.id, 0, False, reason="needs the developer's check")
    if status.kind == "blocked":
        return Score(feature.id, 0, False, reason="blocked: " + "; ".join(status.reasons))

    parts = [(f"tier {feature.tier}", weights["tier"][feature.tier])]
    unfinished = [d for d in checklist.dependents(feature.id) if statuses[d].kind != "done"]
    if unfinished:
        parts.append((f"holds up {len(unfinished)}", weights["per_blocked_feature"] * len(unfinished)))
    if status.kind == "partial":
        parts.append(("partly built", weights["partly_built"]))
    if failed_attempts:
        parts.append((f"failed {failed_attempts}×", weights["per_failed_attempt"] * failed_attempts))
    return Score(feature.id, sum(p for _, p in parts), True, parts)


def rank(checklist: Checklist, statuses: dict[str, Status], failures: dict[str, int],
         weights: dict = WEIGHTS) -> list[Score]:
    """Eligible features first, highest score first; ties go to the lower feature ID."""
    scores = [priority_score(f, statuses, checklist, failures.get(f.id, 0), weights) for f in checklist]
    return sorted(scores, key=lambda s: (not s.eligible, -s.total, s.feature))
