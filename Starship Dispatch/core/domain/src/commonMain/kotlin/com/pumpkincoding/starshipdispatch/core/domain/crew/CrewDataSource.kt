package com.pumpkincoding.starshipdispatch.core.domain.crew

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The run's crew and their memories, as they change during the run. */
interface CrewDataSource {
    fun observeRoster(): Flow<CrewRoster>

    /** Who is injured or out on a shuttle right now (GDD v1.5 2.3), by name; crew who are free aren't listed. */
    fun observeStatus(): Flow<Map<String, CrewStatus>> = flowOf(emptyMap())
}

/** Why a crew member isn't free right now (GDD v1.5 2.3 Crew). */
sealed interface CrewStatus {
    /**
     * Injured; recovers after [minutesLeft] more minutes of ship time (A.3). [inMedbay] when the ship has the Medbay
     * (2.12): the screens then say so, so the player sees the upgrade at work.
     */
    data class Injured(val minutesLeft: Long, val inMedbay: Boolean = false) : CrewStatus

    /** Flying in the shuttle shown as Shuttle [number] on the Bridge. */
    data class OnShuttle(val number: Int) : CrewStatus
}
