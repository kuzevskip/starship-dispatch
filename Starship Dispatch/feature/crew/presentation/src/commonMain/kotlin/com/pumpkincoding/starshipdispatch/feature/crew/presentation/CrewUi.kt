package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.presentation.UiText

/** One crew member as the Crew screen shows them (GDD v1.5, 2.3). */
data class CrewMemberUi(
    val name: String,
    val initial: String,
    /** Shown as an icon; its pop-up gives the name and what the class does (2.6). */
    val crewClass: CrewClass,
    /** Shown as an icon; its pop-up gives the name and how the trait tends to act (2.6). */
    val trait: Trait,
    /** 1 to 3, shown as small ships. */
    val rank: Int,
    /** How much safer a shuttle is with this crew member leading, in percent (A.1: 5% per rank). */
    val leaderSafetyBonus: Int,
    /** Newest first. */
    val memories: List<MemoryLineUi>,
    /** Injured or out on a shuttle; `null` when they're free (GDD v1.5 2.3). */
    val status: CrewStatus? = null,
) {
    val strongMemoryCount: Int get() = memories.count { it.isStrong }
}

/** One memory line. [strongThroughSector] is set only while the memory is strong (GDD A.7 Fading). */
data class MemoryLineUi(
    val text: UiText,
    val strongThroughSector: Int?,
) {
    val isStrong: Boolean get() = strongThroughSector != null
}
