package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** The content files the game ships with (`content/`, GDD v1.5 4.9): crew quotes, hazard text and sector events. */
interface GameContentDataSource {
    suspend fun crewLines(): Result<CrewLines, ContentError>
    suspend fun hazardText(): Result<HazardText, ContentError>
    suspend fun sectorEvents(): Result<SectorEventsText, ContentError>
}
