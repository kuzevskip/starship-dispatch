package com.pumpkincoding.starshipdispatch.core.data.content

import com.pumpkincoding.starshipdispatch.core.domain.content.ContentError
import com.pumpkincoding.starshipdispatch.core.domain.content.ContentLoader
import com.pumpkincoding.starshipdispatch.core.domain.content.CrewLines
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.HazardText
import com.pumpkincoding.starshipdispatch.core.domain.content.SectorEventsText
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** The content built into the app from the JSON files in content/ (GDD v1.5 4.9). Each file is parsed once, on first use. */
class BundledGameContentDataSource(
    private val crewLinesJson: String = BundledContent.CREW_LINES_JSON,
    private val hazardTextJson: String = BundledContent.HAZARD_TEXT_JSON,
    private val sectorEventsJson: String = BundledContent.SECTOR_EVENTS_JSON,
) : GameContentDataSource {
    private val crew by lazy { ContentLoader.crewLines(crewLinesJson) }
    private val hazards by lazy { ContentLoader.hazardText(hazardTextJson) }
    private val events by lazy { ContentLoader.sectorEvents(sectorEventsJson) }

    override suspend fun crewLines(): Result<CrewLines, ContentError> = crew
    override suspend fun hazardText(): Result<HazardText, ContentError> = hazards
    override suspend fun sectorEvents(): Result<SectorEventsText, ContentError> = events
}
