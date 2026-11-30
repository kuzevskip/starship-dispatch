"""Retrieval: which GDD sections each job reads before it writes or checks anything.

At this size the whole GDD would fit in a prompt, so retrieval here is about focus and cost,
not space: each job gets the sections that define its content, plus the premise and the
World and Tone rules. A fixed map is used instead of a vector search because it is exact,
repeatable and easy to test (README, "Retrieval").
"""
from .gdd import GDD

ALWAYS = ["1.1", "1.2", "1.3", "1.4", "2.14"]   # the premise, and World and Tone

SECTIONS_BY_JOB = {
    "crew": ["2.2", "2.3", "2.6", "2.8", "2.9", "3.2", "3.5", "A.2", "A.5", "A.7"],
    "hazards": ["2.3", "2.5", "2.7", "2.9", "2.12", "A.1", "A.3"],
    "events": ["2.6", "2.10", "2.11", "2.12", "A.3", "A.4", "A.10"],
}

# The Blind Reader stands in for a player, so it only gets what a player would know.
PLAYER_VIEW = ["1.1", "1.3"]


def sections_for(job: str) -> list[str]:
    if job == "blind":
        return list(PLAYER_VIEW)
    return ALWAYS + SECTIONS_BY_JOB[job]


def context_for(gdd: GDD, job: str) -> str:
    """The retrieved sections as one text block, in GDD order, labeled so agents can cite them."""
    ids = sections_for(job)
    order = list(gdd.sections)
    ids = sorted(ids, key=order.index)
    header = (f"STARSHIP DISPATCH — GAME DESIGN DOCUMENT v{gdd.version}\n"
              f"Sections retrieved for this job: {', '.join(ids)}.\n"
              "These sections are your only source of facts about the game. Cite them by number "
              "(for example 2.7, A.10, or 2.14 W5 for a World and Tone item).\n")
    return header + "\n\n".join(f"=== GDD §{sid} ===\n{gdd.section(sid).text}" for sid in ids)


def word_counts(gdd: GDD) -> dict[str, int]:
    return {job: len(context_for(gdd, job).split()) for job in [*SECTIONS_BY_JOB, "blind"]}
