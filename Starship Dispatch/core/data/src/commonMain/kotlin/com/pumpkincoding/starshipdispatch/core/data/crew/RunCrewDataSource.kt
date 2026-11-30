package com.pumpkincoding.starshipdispatch.core.data.crew

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDataSource
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * The crew of the current run (GDD v1.5 F37): their memories change as missions return, and the dead leave the
 * roster. Before the first run, the starting crew (2.6).
 */
class RunCrewDataSource(
    private val repository: GameRepository,
) : CrewDataSource {
    override fun observeRoster(): Flow<CrewRoster> = flow {
        repository.refresh()
        emitAll(repository.run.map { run -> run?.let { CrewRoster(it.clock.sector, it.crew) } ?: InMemoryCrewDataSource.runStart() })
    }

    override fun observeStatus(): Flow<Map<String, CrewStatus>> = repository.run.map { it?.crewStatus ?: emptyMap() }
}
