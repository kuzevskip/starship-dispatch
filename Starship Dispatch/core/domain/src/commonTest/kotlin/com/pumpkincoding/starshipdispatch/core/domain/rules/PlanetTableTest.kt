package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 2.5 Planets, A.6 Planets and Hazard Selection. */
class PlanetTableTest {

    @Test
    fun tableMatchesSection25() {
        val expected = listOf(
            listOf(1, 10, 20, 30, 1),
            listOf(2, 20, 40, 60, 1),
            listOf(3, 40, 90, 135, 2),
            listOf(4, 60, 150, 225, 2),
            listOf(5, 90, 240, 360, 2),
        )
        assertEquals(expected, PlanetTable.rows.map { listOf(it.danger, it.plannedMinutes, it.fuel, it.ore, it.hazards) })
    }

    @Test
    fun statsLookUpByDanger() {
        for (danger in 1..5) assertEquals(danger, PlanetTable.stats(danger).danger)
        assertEquals(60, PlanetTable.stats(4).plannedMinutes)
    }

    @Test
    fun dangerOutsideOneToFiveIsRejected() {
        assertFailsWith<IllegalArgumentException> { PlanetTable.stats(0) }
        assertFailsWith<IllegalArgumentException> { PlanetTable.stats(6) }
    }

    @Test
    fun planetRewardIsItsResourceAmount() {
        assertEquals(150, PlanetTable.reward(Planet(Resource.FUEL, 4)))
        assertEquals(225, PlanetTable.reward(Planet(Resource.ORE, 4)))
        assertEquals(20, PlanetTable.reward(Planet(Resource.FUEL, 1)))
        assertEquals(360, PlanetTable.reward(Planet(Resource.ORE, 5)))
    }

    @Test
    fun plannedDurationAndHazardCountComeFromTheTable() {
        assertEquals(60, PlanetTable.plannedMinutes(Planet(Resource.FUEL, 4)))
        assertEquals(1, PlanetTable.hazardCount(Planet(Resource.ORE, 2)))
        assertEquals(2, PlanetTable.hazardCount(Planet(Resource.ORE, 3)))
        assertEquals(90, PlanetTable.plannedMinutes(Planet(Resource.ORE, 5)))
    }

    @Test
    fun oneAndTwoStarPlanetsHaveOneHazardThreeToFiveHaveTwo() {
        assertEquals(listOf(1, 1, 2, 2, 2), PlanetTable.rows.map { it.hazards })
    }

    @Test
    fun rewardsPerMinuteNeverFallAsDangerRises() {
        for (resource in Resource.entries) {
            PlanetTable.rows.zipWithNext().forEach { (low, high) ->
                // low/lowMin <= high/highMin, compared without division
                assertTrue(
                    low.reward(resource) * high.plannedMinutes <= high.reward(resource) * low.plannedMinutes,
                    "$resource per minute fell from ${low.danger} to ${high.danger} stars",
                )
            }
            val one = PlanetTable.stats(1)
            val five = PlanetTable.stats(5)
            assertTrue(one.reward(resource) * five.plannedMinutes < five.reward(resource) * one.plannedMinutes)
        }
    }

    @Test
    fun dangerRangesBySectorMatchA6() {
        assertEquals(1..3, PlanetTable.dangerRange(1))
        assertEquals(2..4, PlanetTable.dangerRange(2))
        assertEquals(3..5, PlanetTable.dangerRange(3))
        assertEquals(3..5, PlanetTable.dangerRange(4))
    }

    @Test
    fun sectorOneOffersNoFourOrFiveStarPlanets() {
        assertTrue(PlanetTable.isDangerAllowed(1, 3))
        assertFalse(PlanetTable.isDangerAllowed(1, 4))
        assertFalse(PlanetTable.isDangerAllowed(1, 5))
    }

    @Test
    fun laterSectorsDropTheLowestDangers() {
        assertFalse(PlanetTable.isDangerAllowed(2, 1))
        assertTrue(PlanetTable.isDangerAllowed(2, 4))
        assertFalse(PlanetTable.isDangerAllowed(2, 5))
        assertFalse(PlanetTable.isDangerAllowed(3, 2))
        assertTrue(PlanetTable.isDangerAllowed(4, 5))
    }

    @Test
    fun aSectorWithoutAListedRangeHasNone() {
        assertNull(PlanetTable.dangerRange(5))
        assertFalse(PlanetTable.isDangerAllowed(5, 3))
        assertFailsWith<IllegalArgumentException> { PlanetTable.dangerRange(0) }
    }
}
