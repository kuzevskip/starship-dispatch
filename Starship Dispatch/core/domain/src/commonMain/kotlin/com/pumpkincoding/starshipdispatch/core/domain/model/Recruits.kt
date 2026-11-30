package com.pumpkincoding.starshipdispatch.core.domain.model

/**
 * The two recruits, each joining through one sector event. GDD 2.6 Recruits, A.10 (E1, E2).
 *
 * | Name | Class | Trait | Rank |
 * |---|---|---|---|
 * | Kade | Pilot | Reckless | 1 |
 * | Mira | Medic | Loyal | 2 |
 */
object Recruits {
    val kade = CrewMember("Kade", CrewClass.PILOT, Trait.RECKLESS, rank = 1)
    val mira = CrewMember("Mira", CrewClass.MEDIC, Trait.LOYAL, rank = 2)

    val all: List<CrewMember> = listOf(kade, mira)

    /** Maximum crew: 6 (2.6). */
    const val MAX_CREW = 6
}
