package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource

/**
 * One row of the planet table: what a planet of [danger] stars takes and gives. GDD 2.5.
 *
 * @param plannedMinutes the mission's planned duration (`plannedMinutes` in the Crew Agent input, B.1).
 * @param fuel the fuel a fuel planet of this danger offers.
 * @param ore the ore an ore planet of this danger offers.
 * @param hazards how many hazards the mission meets (the second one on 3-5 stars is revealed in the report).
 */
data class PlanetStats(
    val danger: Int,
    val plannedMinutes: Int,
    val fuel: Int,
    val ore: Int,
    val hazards: Int,
) {
    init {
        require(danger in PlanetTable.MIN_DANGER..PlanetTable.MAX_DANGER) { "Danger must be 1 to 5 stars, was $danger" }
        require(plannedMinutes > 0) { "Planned duration must be positive, was $plannedMinutes" }
        require(hazards >= 1) { "A mission meets at least one hazard, had $hazards" }
    }

    /** The listed amount of [resource]; each planet offers fuel or ore (2.5). */
    fun reward(resource: Resource): Int = when (resource) {
        Resource.FUEL -> fuel
        Resource.ORE -> ore
    }
}

/**
 * The planet table and the danger range of each sector. GDD 2.5, A.6.
 *
 * | Danger | Planned duration | Fuel | Ore | Hazards |
 * |---|---|---|---|---|
 * | 1 | 10 min | 20 | 30 | 1 |
 * | 2 | 20 min | 40 | 60 | 1 |
 * | 3 | 40 min | 90 | 135 | 2 |
 * | 4 | 60 min | 150 | 225 | 2 |
 * | 5 | 90 min | 240 | 360 | 2 |
 *
 * Danger by sector: Sector 1: 1-3 (no deaths possible), Sector 2: 2-4, Sectors 3-4: 3-5.
 */
object PlanetTable {
    const val MIN_DANGER = 1
    const val MAX_DANGER = 5

    /** The rows of the 2.5 table, by danger from 1 to 5 stars. */
    val rows: List<PlanetStats> = listOf(
        PlanetStats(danger = 1, plannedMinutes = 10, fuel = 20, ore = 30, hazards = 1),
        PlanetStats(danger = 2, plannedMinutes = 20, fuel = 40, ore = 60, hazards = 1),
        PlanetStats(danger = 3, plannedMinutes = 40, fuel = 90, ore = 135, hazards = 2),
        PlanetStats(danger = 4, plannedMinutes = 60, fuel = 150, ore = 225, hazards = 2),
        PlanetStats(danger = 5, plannedMinutes = 90, fuel = 240, ore = 360, hazards = 2),
    )

    /** Danger range of each sector that has one (2.5, A.6). */
    val DANGER_BY_SECTOR: Map<Int, IntRange> = mapOf(
        1 to 1..3,
        2 to 2..4,
        3 to 3..5,
        4 to 3..5,
    )

    /** The row for [danger] stars. */
    fun stats(danger: Int): PlanetStats {
        require(danger in MIN_DANGER..MAX_DANGER) { "Danger must be 1 to 5 stars, was $danger" }
        return rows[danger - MIN_DANGER]
    }

    fun stats(planet: Planet): PlanetStats = stats(planet.danger)

    /** The planned duration of a mission to [planet], in minutes. */
    fun plannedMinutes(planet: Planet): Int = stats(planet).plannedMinutes

    /** The listed amount of the planet's resource (fuel or ore). */
    fun reward(planet: Planet): Int = stats(planet).reward(planet.resource)

    /** How many hazards a mission to [planet] meets. */
    fun hazardCount(planet: Planet): Int = stats(planet).hazards

    /**
     * The danger range of planets offered in [sector], or `null` for a sector the GDD gives no range for
     * (Sector 5 and beyond).
     */
    fun dangerRange(sector: Int): IntRange? {
        require(sector >= 1) { "Sector must be 1 or higher, was $sector" }
        return DANGER_BY_SECTOR[sector]
    }

    /** Whether a planet of [danger] stars can be offered in [sector]. */
    fun isDangerAllowed(sector: Int, danger: Int): Boolean = dangerRange(sector)?.let { danger in it } ?: false
}
