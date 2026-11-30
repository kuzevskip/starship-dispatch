package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SectorEventsTest {
    private val four = listOf("Reyes", "Okafor", "Lin", "Vasquez")
    private val three = listOf("Reyes", "Okafor", "Lin")
    private val far = 10L * 60L

    private fun drawMany(
        crew: List<String> = four,
        joined: Set<String> = emptySet(),
        storm: Long = far,
        relationships: Relationships = Relationships(),
        drawn: Set<SectorEvent> = emptySet(),
        sector: Int = 2,
    ): Set<SectorEvent> = (0 until 300).map {
        SectorEvents.draw(sector, crew, joined, storm, relationships, drawn, Random(it))
    }.toSet()

    @Test
    fun eventsAreDrawnOnArrivalInSectors2To4Only() {
        assertFalse(SectorEvents.drawsOnArrival(1))
        assertTrue(SectorEvents.drawsOnArrival(2))
        assertTrue(SectorEvents.drawsOnArrival(3))
        assertTrue(SectorEvents.drawsOnArrival(4))
        assertFalse(SectorEvents.drawsOnArrival(5))
        assertFailsWith<IllegalArgumentException> {
            SectorEvents.draw(1, four, emptySet(), far, Relationships(), emptySet(), Random(0))
        }
    }

    @Test
    fun threeEventsPerRun() {
        val drawn = setOf(SectorEvent.DERELICT_REFINERY, SectorEvent.PASSING_FREIGHTER, SectorEvent.ION_CURRENT)
        assertFailsWith<IllegalArgumentException> {
            SectorEvents.draw(4, four, emptySet(), far, Relationships(), drawn, Random(0))
        }
    }

    @Test
    fun recruitEventDrawnWhenCrewDownToThree() {
        assertEquals(setOf(SectorEvent.DISTRESS_BEACON, SectorEvent.MEDICAL_FRIGATE_WRECK), drawMany(crew = three))
    }

    @Test
    fun recruitWhoJoinedHasNoEvent() {
        assertEquals(
            setOf(SectorEvent.MEDICAL_FRIGATE_WRECK),
            drawMany(crew = listOf("Reyes", "Okafor", "Kade"), joined = setOf("Kade")),
        )
        assertFalse(SectorEvents.isEligible(SectorEvent.DISTRESS_BEACON, four, setOf("Kade"), Relationships()))
        assertTrue(SectorEvents.isEligible(SectorEvent.MEDICAL_FRIGATE_WRECK, four, setOf("Kade"), Relationships()))
    }

    @Test
    fun ignoredRecruitEventIsNotRepeated() {
        assertEquals(
            setOf(SectorEvent.MEDICAL_FRIGATE_WRECK),
            drawMany(crew = three, drawn = setOf(SectorEvent.DISTRESS_BEACON), sector = 3),
        )
    }

    @Test
    fun recruitPriorityComesBeforeStorm() {
        assertEquals(
            setOf(SectorEvent.DISTRESS_BEACON, SectorEvent.MEDICAL_FRIGATE_WRECK),
            drawMany(crew = three, storm = 60),
        )
    }

    @Test
    fun ionCurrentDrawnWhenStormOneSectorAwayOrCloser() {
        assertEquals(setOf(SectorEvent.ION_CURRENT), drawMany(storm = 240))
        assertEquals(setOf(SectorEvent.ION_CURRENT), drawMany(storm = 0))
        assertTrue(drawMany(storm = 241).size > 1)
    }

    @Test
    fun stormPriorityAppliesWhenNoRecruitIsAvailable() {
        assertEquals(
            setOf(SectorEvent.ION_CURRENT),
            drawMany(crew = listOf("Reyes", "Kade", "Mira"), joined = setOf("Kade", "Mira"), storm = 120),
        )
    }

    @Test
    fun ionCurrentAlreadyDrawnFallsBackToRandom() {
        val result = drawMany(storm = 100, drawn = setOf(SectorEvent.ION_CURRENT), sector = 3)
        assertFalse(SectorEvent.ION_CURRENT in result)
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun noEventRepeats() {
        val drawn = setOf(SectorEvent.DERELICT_REFINERY, SectorEvent.DISTRESS_BEACON)
        val result = drawMany(drawn = drawn, sector = 4)
        assertTrue(result.none { it in drawn })
    }

    @Test
    fun oldGrudgeNeedsAScoreOfMinusOneOrLower() {
        assertFalse(SectorEvent.OLD_GRUDGE in drawMany())
        val strained = Relationships(mapOf("Okafor" to mapOf("Lin" to -1)))
        assertTrue(SectorEvents.isEligible(SectorEvent.OLD_GRUDGE, four, emptySet(), strained))
        assertTrue(SectorEvent.OLD_GRUDGE in drawMany(relationships = strained))
        val dead = listOf("Reyes", "Okafor", "Vasquez", "Kade")
        assertFalse(SectorEvents.isEligible(SectorEvent.OLD_GRUDGE, dead, setOf("Kade"), strained))
    }

    @Test
    fun randomDrawCoversEveryEligibleEvent() {
        assertEquals(
            setOf(
                SectorEvent.DISTRESS_BEACON,
                SectorEvent.MEDICAL_FRIGATE_WRECK,
                SectorEvent.ION_CURRENT,
                SectorEvent.DERELICT_REFINERY,
                SectorEvent.PASSING_FREIGHTER,
            ),
            drawMany(),
        )
    }

    @Test
    fun rideTheCurrentDelaysStormTwoHoursForFortyFuel() {
        assertEquals(120L, SectorEvents.rideTheCurrent.stormMinutes)
        assertEquals(-40, SectorEvents.rideTheCurrent.fuel)
        val outcome = SectorEvents.choose(SectorEvents.rideTheCurrent, fuel = 100, ore = 30, stormMinutesLeft = 200)
        assertEquals(60, outcome.fuel)
        assertEquals(30, outcome.ore)
        assertEquals(120L, outcome.stormMinutes)
    }

    @Test
    fun rideTheCurrentOfferedOnlyWithFortyFuel() {
        assertEquals(SectorEvents.ionCurrentOptions, SectorEvents.ionCurrentOffered(fuel = 40, ore = 0, stormMinutesLeft = 100))
        assertEquals(listOf(SectorEvents.stayOnCourse), SectorEvents.ionCurrentOffered(fuel = 39, ore = 0, stormMinutesLeft = 100))
        assertFailsWith<IllegalArgumentException> {
            SectorEvents.choose(SectorEvents.rideTheCurrent, fuel = 39, ore = 0, stormMinutesLeft = 100)
        }
    }

    @Test
    fun stayOnCourseChangesNothing() {
        val outcome = SectorEvents.choose(SectorEvents.stayOnCourse, fuel = 0, ore = 0, stormMinutesLeft = 0)
        assertEquals(0, outcome.fuel)
        assertEquals(0L, outcome.stormMinutes)
    }

    @Test
    fun optionThatLetsStormReachShipIsNotOffered() {
        val sooner = SectorEventOption(SectorEvent.DISTRESS_BEACON, "A", "Rescue them", stormMinutes = -120)
        val ignore = SectorEventOption(SectorEvent.DISTRESS_BEACON, "C", "Ignore it")
        assertEquals(listOf(ignore), SectorEvents.offered(listOf(sooner, ignore), 0, 0, stormMinutesLeft = 119))
        assertEquals(listOf(sooner, ignore), SectorEvents.offered(listOf(sooner, ignore), 0, 0, stormMinutesLeft = 120))
    }

    @Test
    fun optionThePlayerCantAffordIsNotOffered() {
        val trade = SectorEventOption(SectorEvent.PASSING_FREIGHTER, "A", "Trade", ore = -60, fuel = 40)
        val decline = SectorEventOption(SectorEvent.PASSING_FREIGHTER, "C", "Decline")
        assertEquals(listOf(decline), SectorEvents.offered(listOf(trade, decline), 0, 59, far))
        assertEquals(listOf(trade, decline), SectorEvents.offered(listOf(trade, decline), 0, 60, far))
    }
}
