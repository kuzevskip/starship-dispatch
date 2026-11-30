package com.pumpkincoding.starshipdispatch.core.data.crew

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDataSource
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The run's crew, held in memory. Every run starts the same way: the four starting crew in Sector 1, with
 * Okafor's backstory memory (GDD 2.6). Missions, recruits and saving the run come with later features.
 */
class InMemoryCrewDataSource : CrewDataSource {
    private val roster = MutableStateFlow(runStart())

    override fun observeRoster(): Flow<CrewRoster> = roster.asStateFlow()

    companion object {
        const val FIRST_SECTOR = 1

        fun runStart(): CrewRoster = CrewRoster(
            sector = FIRST_SECTOR,
            crew = StartingCrew.all.map { CrewRecord(it, CrewMemoryLog.starting(it)) },
        )
    }
}
