package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.domain.util.map
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeepScanAndRestTest {
    private val ready = ShipClock(sector = 1, tutorialComplete = true)
    private val twoPlanets: () -> List<Planet> = { listOf(Planet(Resource.FUEL, 2), Planet(Resource.ORE, 1)) }

    private fun <T> Result<T, TimeSkipError>.value(): T {
        var v: T? = null
        map { v = it }
        return assertNotNull(v)
    }

    private fun <T> Result<T, TimeSkipError>.errorOrNull(): TimeSkipError? = when (this) {
        is Result.Error -> error
        is Result.Success -> null
    }

    // Deep Scan

    @Test
    fun deepScanAddsOneHourAndMovesTheStorm() {
        val outcome = DeepScan.scan(ready, shuttlesOut = 0, revealPlanets = twoPlanets).value()
        assertEquals(60L, outcome.clock.shipMinutes)
        assertEquals(60L, outcome.clock.stormMinutes)
        assertEquals(1, outcome.clock.sector)
    }

    @Test
    fun deepScanRevealsTwoPlanets() {
        val outcome = DeepScan.scan(ready, shuttlesOut = 0, revealPlanets = twoPlanets).value()
        assertEquals(twoPlanets(), outcome.planets)
        assertEquals(2, DeepScan.PLANETS_REVEALED)
    }

    @Test
    fun deepScanMustRevealExactlyTwoPlanets() {
        assertFailsWith<IllegalArgumentException> {
            DeepScan.scan(ready, shuttlesOut = 0) { listOf(Planet(Resource.FUEL, 1)) }
        }
    }

    @Test
    fun deepScanIsLockedDuringTheTutorial() {
        var called = false
        val result = DeepScan.scan(ShipClock(), shuttlesOut = 0) {
            called = true
            twoPlanets()
        }
        assertEquals(TimeSkipError.Blocked(ShipClockError.TutorialNotFinished), result.errorOrNull())
        assertFalse(called)
        assertEquals(ShipClockError.TutorialNotFinished, DeepScan.blockedBy(ShipClock(), 0))
    }

    @Test
    fun deepScanNeedsEveryShuttleHome() {
        val result = DeepScan.scan(ready, shuttlesOut = 1, revealPlanets = twoPlanets)
        assertEquals(TimeSkipError.Blocked(ShipClockError.ShuttlesOut), result.errorOrNull())
        assertFalse(DeepScan.isAvailable(ready, 1))
        assertTrue(DeepScan.isAvailable(ready, 0))
    }

    @Test
    fun deepScanIsRefusedOnceTheStormHasReachedTheShip() {
        val lost = ShipClock(sector = 1, shipMinutes = 400, stormMinutes = 361, tutorialComplete = true)
        val result = DeepScan.scan(lost, shuttlesOut = 0, confirmed = true, revealPlanets = twoPlanets)
        assertEquals(TimeSkipError.Blocked(ShipClockError.StormReachedShip), result.errorOrNull())
    }

    @Test
    fun deepScanReachingTheArrivalExactlyNeedsNoConfirmation() {
        // Sector 1: the storm arrives at 6 hours (360 minutes) of storm time.
        val clock = ShipClock(sector = 1, shipMinutes = 300, stormMinutes = 300, tutorialComplete = true)
        assertFalse(DeepScan.needsConfirmation(clock))
        val outcome = DeepScan.scan(clock, shuttlesOut = 0, revealPlanets = twoPlanets).value()
        assertEquals(360L, outcome.clock.stormMinutes)
        assertFalse(outcome.clock.stormHasReachedShip)
    }

    @Test
    fun exactlyEighteenHoursInSectorFourIsStillSafe() {
        val clock = ShipClock(sector = 4, shipMinutes = 1020, stormMinutes = 1020, tutorialComplete = true)
        assertEquals(18L * 60, clock.stormArrivalMinutes)
        assertFalse(DeepScan.needsConfirmation(clock))
        val outcome = DeepScan.scan(clock, shuttlesOut = 0, revealPlanets = twoPlanets).value()
        assertEquals(1080L, outcome.clock.stormMinutes)
        assertFalse(outcome.clock.stormHasReachedShip)
    }

    @Test
    fun deepScanThatLetsTheStormReachTheShipAsksForConfirmation() {
        val clock = ShipClock(sector = 1, shipMinutes = 301, stormMinutes = 301, tutorialComplete = true)
        assertTrue(DeepScan.needsConfirmation(clock))
        var called = false
        val refused = DeepScan.scan(clock, shuttlesOut = 0) {
            called = true
            twoPlanets()
        }
        assertEquals(TimeSkipError.NeedsConfirmation, refused.errorOrNull())
        assertFalse(called)

        val confirmed = DeepScan.scan(clock, shuttlesOut = 0, confirmed = true, revealPlanets = twoPlanets).value()
        assertTrue(confirmed.clock.stormHasReachedShip)
        assertEquals(ShipClockError.StormReachedShip, DeepScan.blockedBy(confirmed.clock, 0))
    }

    @Test
    fun deepScanRunsInjuryTimersDown() {
        val outcome = DeepScan.scan(
            ready,
            shuttlesOut = 0,
            injuries = mapOf("Lin" to 100L, "Okafor" to 60L),
            revealPlanets = twoPlanets,
        ).value()
        assertEquals(mapOf("Lin" to 40L), outcome.injuries)
        assertEquals(listOf("Okafor"), outcome.recovered)
    }

    @Test
    fun deepScanEasesNegativeScoresAtAThreeHourMark() {
        val clock = ShipClock(sector = 1, shipMinutes = 150, stormMinutes = 150, tutorialComplete = true)
        val relationships = Relationships(mapOf("Lin" to mapOf("Okafor" to -2), "Okafor" to mapOf("Lin" to 2)))
        val outcome = DeepScan.scan(clock, 0, relationships = relationships, revealPlanets = twoPlanets).value()
        assertEquals(-1, outcome.relationships.score("Lin", "Okafor"))
        assertEquals(2, outcome.relationships.score("Okafor", "Lin"))
    }

    // Rest

    @Test
    fun restJumpsToTheNextRecovery() {
        val outcome = Rest.rest(ready, shuttlesOut = 0, injuries = mapOf("Lin" to 120L, "Okafor" to 45L)).value()
        assertEquals(45L, outcome.restedMinutes)
        assertEquals(45L, outcome.clock.shipMinutes)
        assertEquals(45L, outcome.clock.stormMinutes)
        assertEquals(listOf("Okafor"), outcome.recovered)
        assertEquals(mapOf("Lin" to 75L), outcome.injuries)
    }

    @Test
    fun restRecoversEveryoneWhoseRecoveryComesTogether() {
        val outcome = Rest.rest(ready, shuttlesOut = 0, injuries = mapOf("Lin" to 60L, "Reyes" to 60L)).value()
        assertEquals(listOf("Lin", "Reyes"), outcome.recovered)
        assertTrue(outcome.injuries.isEmpty())
    }

    @Test
    fun restNeedsSomeoneInjured() {
        val result = Rest.rest(ready, shuttlesOut = 0, injuries = emptyMap())
        assertEquals(TimeSkipError.Blocked(ShipClockError.NobodyInjured), result.errorOrNull())
        assertNull(Rest.minutesToNextRecovery(emptyMap()))
    }

    @Test
    fun restIsLockedDuringTheTutorial() {
        val tutorial = ShipClock()
        assertEquals(
            TimeSkipError.Blocked(ShipClockError.TutorialNotFinished),
            Rest.rest(tutorial, 0, mapOf("Lin" to 120L)).errorOrNull(),
        )
        assertEquals(ShipClockError.TutorialNotFinished, Rest.blockedBy(tutorial, 0, emptyMap()))
    }

    @Test
    fun restNeedsEveryShuttleHome() {
        assertEquals(
            TimeSkipError.Blocked(ShipClockError.ShuttlesOut),
            Rest.rest(ready, 2, mapOf("Lin" to 120L)).errorOrNull(),
        )
        assertTrue(Rest.isAvailable(ready, 0, mapOf("Lin" to 120L)))
    }

    @Test
    fun restIsRefusedOnceTheStormHasReachedTheShip() {
        val lost = ShipClock(sector = 1, shipMinutes = 400, stormMinutes = 361, tutorialComplete = true)
        assertEquals(
            TimeSkipError.Blocked(ShipClockError.StormReachedShip),
            Rest.rest(lost, 0, mapOf("Lin" to 60L), confirmed = true).errorOrNull(),
        )
    }

    @Test
    fun restThatLetsTheStormReachTheShipAsksForConfirmation() {
        val clock = ShipClock(sector = 1, shipMinutes = 300, stormMinutes = 300, tutorialComplete = true)
        assertFalse(Rest.needsConfirmation(clock, mapOf("Lin" to 60L)))
        assertTrue(Rest.needsConfirmation(clock, mapOf("Lin" to 61L)))
        assertEquals(TimeSkipError.NeedsConfirmation, Rest.rest(clock, 0, mapOf("Lin" to 61L)).errorOrNull())
        val confirmed = Rest.rest(clock, 0, mapOf("Lin" to 61L), confirmed = true).value()
        assertTrue(confirmed.clock.stormHasReachedShip)
    }

    @Test
    fun restToExactlyEighteenHoursInSectorFourIsStillSafe() {
        val clock = ShipClock(sector = 4, shipMinutes = 1020, stormMinutes = 1020, tutorialComplete = true)
        assertFalse(Rest.needsConfirmation(clock, mapOf("Lin" to 60L)))
        val outcome = Rest.rest(clock, 0, mapOf("Lin" to 60L)).value()
        assertEquals(1080L, outcome.clock.stormMinutes)
        assertFalse(outcome.clock.stormHasReachedShip)
    }

    @Test
    fun restEasesNegativeScoresAtThreeHourMarks() {
        val relationships = Relationships(mapOf("Lin" to mapOf("Okafor" to -3)))
        val outcome = Rest.rest(ready, 0, mapOf("Lin" to 120L), relationships = relationships).value()
        // 0 to 120 ship minutes passes no 3-hour mark.
        assertEquals(-3, outcome.relationships.score("Lin", "Okafor"))
        val later = ShipClock(sector = 1, shipMinutes = 100, stormMinutes = 100, tutorialComplete = true)
        val eased = Rest.rest(later, 0, mapOf("Lin" to 120L), relationships = relationships).value()
        assertEquals(-2, eased.relationships.score("Lin", "Okafor"))
    }
}
