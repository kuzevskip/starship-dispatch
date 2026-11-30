# F19, attempt 1: reply

## Summary

Added `DeepScan` and `Rest` rule objects (GDD 2.4, A.9) on top of `ShipClock`: Deep Scan advances ship time and the storm 1 hour and reveals exactly 2 planets from a sector-generator callback. Rest jumps to the next injured crew member's recovery. Both need every shuttle home, are locked during the tutorial and refused once the storm has reached the ship. Both ask for confirmation (`TimeSkipError.NeedsConfirmation`) only when storm time would pass the arrival; reaching it exactly, e.g. 18 hours in Sector 4, is still safe. Both outcomes also run injury timers down and ease relationships for the skipped ship time (A.4). Tests cover each rule with the GDD's numbers.

## Questions for the developer

- A.4 / A.9: does the instant ship time from Deep Scan and Rest count toward the 'every 3 hours of ship time' relationship easing? Implemented as yes, since it is ship time.
- 2.10 / A.9: do injury timers run down during a Deep Scan's instant hour (and can a Deep Scan heal someone)? Implemented as yes, since injury timers follow ship time.
- A.9: when two injured crew members recover at the same moment, does one Rest recover both? Implemented as yes (Rest ends at that moment).

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/DeepScan.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.domain.util.map

/** Why a Deep Scan or Rest didn't happen. GDD 2.4, A.9. */
sealed interface TimeSkipError : Error {
    /** The action isn't available now: shuttles out, tutorial not finished, nobody injured, or the run is lost (A.9). */
    data class Blocked(val reason: ShipClockError) : TimeSkipError

    /** The action would let the storm reach the ship: "This ends the run." The player must confirm first (2.4, A.9). */
    data object NeedsConfirmation : TimeSkipError
}

/**
 * What a Deep Scan leaves the ship with. GDD 2.4, A.9, A.6.
 *
 * @param clock the ship clock 1 hour later; the storm moved by the same hour (2.10).
 * @param planets the 2 planets the scan revealed (A.6: at least one of them fuel, chosen by the sector generator).
 * @param injuries each injured crew member's ship minutes left until recovery, after the hour passed.
 * @param recovered the crew members whose injury healed during the hour, in [injuries]' input order.
 * @param relationships the relationships after the hour of ship time (A.4: negative scores ease at each 3-hour mark).
 */
data class DeepScanOutcome<P>(
    val clock: ShipClock,
    val planets: List<P>,
    val injuries: Map<String, Long>,
    val recovered: List<String>,
    val relationships: Relationships,
)

/**
 * Deep Scan. GDD 2.4, A.9, 2.10.
 *
 * Each Deep Scan reveals 2 more planets and moves ship time, and so the storm, forward 1 hour at once. It is
 * available only with every shuttle home, and is locked until both tutorial missions are collected (A.9). Once the
 * storm has reached the ship the run is lost, so no Deep Scan is possible. A Deep Scan that would let the storm reach
 * the ship asks for confirmation first (2.4, A.9).
 *
 * The planets themselves come from the sector generator (A.6), passed in as `revealPlanets`, which is only called
 * when the scan actually happens.
 */
object DeepScan {
    /** Each Deep Scan reveals 2 planets (2.4, A.6). */
    const val PLANETS_REVEALED = 2

    /** Each Deep Scan moves ship time and the storm 1 hour (2.4, A.9). */
    const val SHIP_MINUTES: Long = ShipClock.DEEP_SCAN_MINUTES

    /** Why a Deep Scan is refused now, or `null` when it is available (A.9). */
    fun blockedBy(clock: ShipClock, shuttlesOut: Int): ShipClockError? {
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        if (clock.stormHasReachedShip) return ShipClockError.StormReachedShip
        return clock.deepScan(shuttlesOut).clockErrorOrNull()
    }

    /** Whether a Deep Scan is available now (A.9). */
    fun isAvailable(clock: ShipClock, shuttlesOut: Int): Boolean = blockedBy(clock, shuttlesOut) == null

    /** Whether a Deep Scan would let the storm reach the ship, so it asks for confirmation first (2.4, A.9). */
    fun needsConfirmation(clock: ShipClock): Boolean = clock.deepScanNeedsConfirmation()

    /**
     * Performs a Deep Scan.
     *
     * @param confirmed whether the player confirmed "This ends the run."; needed only when [needsConfirmation].
     * @param injuries each injured crew member's ship minutes left until recovery; the hour runs them down too.
     * @param relationships the applied relationships, eased for the hour of ship time (A.4).
     * @param revealPlanets the sector generator's Deep Scan batch (A.6); must return exactly 2 planets.
     */
    fun <P> scan(
        clock: ShipClock,
        shuttlesOut: Int,
        confirmed: Boolean = false,
        injuries: Map<String, Long> = emptyMap(),
        relationships: Relationships = Relationships(),
        revealPlanets: () -> List<P>,
    ): Result<DeepScanOutcome<P>, TimeSkipError> {
        InjuryTimers.requireValid(injuries)
        blockedBy(clock, shuttlesOut)?.let { return Result.Error(TimeSkipError.Blocked(it)) }
        if (needsConfirmation(clock) && !confirmed) return Result.Error(TimeSkipError.NeedsConfirmation)
        val next = checkNotNull(clock.deepScan(shuttlesOut).clockOrNull()) { "Deep Scan was available" }
        val planets = revealPlanets()
        require(planets.size == PLANETS_REVEALED) {
            "A Deep Scan reveals $PLANETS_REVEALED planets, had ${planets.size}"
        }
        val (left, recovered) = InjuryTimers.advance(injuries, SHIP_MINUTES)
        return Result.Success(
            DeepScanOutcome(
                clock = next,
                planets = planets,
                injuries = left,
                recovered = recovered,
                relationships = relationships.easeForShipTime(clock.shipMinutes, next.shipMinutes),
            ),
        )
    }
}

/** The successful value of a ship clock result, or `null`. */
internal fun <T : Any> Result<T, ShipClockError>.clockOrNull(): T? {
    var value: T? = null
    map { value = it }
    return value
}

/** The error of a ship clock result, or `null` on success. */
internal fun <T> Result<T, ShipClockError>.clockErrorOrNull(): ShipClockError? = when (this) {
    is Result.Error -> error
    is Result.Success -> null
}
```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Rest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/**
 * What a Rest leaves the ship with. GDD 2.4, A.9.
 *
 * @param clock the ship clock at the next recovery; the storm moved by the same amount (2.10).
 * @param restedMinutes how much ship time the Rest skipped.
 * @param injuries the crew members still injured and their ship minutes left until recovery.
 * @param recovered the crew members who recovered (everyone whose recovery came at that moment).
 * @param relationships the relationships after the skipped ship time (A.4).
 */
data class RestOutcome(
    val clock: ShipClock,
    val restedMinutes: Long,
    val injuries: Map<String, Long>,
    val recovered: List<String>,
    val relationships: Relationships,
) {
    init {
        require(restedMinutes > 0) { "A Rest skips some ship time, was $restedMinutes" }
        require(recovered.isNotEmpty()) { "A Rest ends at a recovery" }
    }
}

/**
 * Rest. GDD 2.4, A.9, 2.10.
 *
 * Ship time, and so the storm, jumps to the next injured crew member's recovery. Available only with every shuttle
 * home and someone injured, and locked until both tutorial missions are collected (A.9). Once the storm has reached
 * the ship the run is lost, so no Rest is possible. A Rest that would let the storm reach the ship asks for
 * confirmation first (2.4, A.9).
 *
 * Injuries are given as each injured crew member's ship minutes left until recovery.
 */
object Rest {
    /** Ship minutes until the next injured crew member recovers, or `null` when nobody is injured. */
    fun minutesToNextRecovery(injuries: Map<String, Long>): Long? {
        InjuryTimers.requireValid(injuries)
        return injuries.values.minOrNull()
    }

    /** Why a Rest is refused now, or `null` when it is available (A.9). */
    fun blockedBy(clock: ShipClock, shuttlesOut: Int, injuries: Map<String, Long>): ShipClockError? {
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        if (clock.stormHasReachedShip) return ShipClockError.StormReachedShip
        val next = minutesToNextRecovery(injuries)
            ?: return clock.rest(shuttlesOut, anyoneInjured = false, minutesToNextRecovery = 1).clockErrorOrNull()
        return clock.rest(shuttlesOut, anyoneInjured = true, minutesToNextRecovery = next).clockErrorOrNull()
    }

    /** Whether a Rest is available now (A.9). */
    fun isAvailable(clock: ShipClock, shuttlesOut: Int, injuries: Map<String, Long>): Boolean =
        blockedBy(clock, shuttlesOut, injuries) == null

    /** Whether a Rest would let the storm reach the ship, so it asks for confirmation first (2.4, A.9). */
    fun needsConfirmation(clock: ShipClock, injuries: Map<String, Long>): Boolean =
        minutesToNextRecovery(injuries)?.let { clock.restNeedsConfirmation(it) } ?: false

    /**
     * Rests until the next recovery.
     *
     * @param confirmed whether the player confirmed "This ends the run."; needed only when [needsConfirmation].
     * @param relationships the applied relationships, eased for the skipped ship time (A.4).
     */
    fun rest(
        clock: ShipClock,
        shuttlesOut: Int,
        injuries: Map<String, Long>,
        confirmed: Boolean = false,
        relationships: Relationships = Relationships(),
    ): Result<RestOutcome, TimeSkipError> {
        blockedBy(clock, shuttlesOut, injuries)?.let { return Result.Error(TimeSkipError.Blocked(it)) }
        if (needsConfirmation(clock, injuries) && !confirmed) return Result.Error(TimeSkipError.NeedsConfirmation)
        val minutes = checkNotNull(minutesToNextRecovery(injuries)) { "Rest was available, so someone is injured" }
        val next = checkNotNull(clock.rest(shuttlesOut, true, minutes).clockOrNull()) { "Rest was available" }
        val (left, recovered) = InjuryTimers.advance(injuries, minutes)
        return Result.Success(
            RestOutcome(
                clock = next,
                restedMinutes = minutes,
                injuries = left,
                recovered = recovered,
                relationships = relationships.easeForShipTime(clock.shipMinutes, next.shipMinutes),
            ),
        )
    }
}

/** Injury timers run with ship time (2.10, A.9): each injured crew member's ship minutes left until recovery. */
internal object InjuryTimers {
    fun requireValid(timers: Map<String, Long>) {
        timers.forEach { (name, minutes) ->
            require(minutes > 0) { "$name's recovery must be in the future, was $minutes" }
        }
    }

    /** Runs every timer down by [minutes]: the timers still running, and who recovered. */
    fun advance(timers: Map<String, Long>, minutes: Long): Pair<Map<String, Long>, List<String>> {
        require(minutes >= 0) { "Time can't run backwards, was $minutes" }
        val left = linkedMapOf<String, Long>()
        val recovered = mutableListOf<String>()
        timers.forEach { (name, remaining) ->
            if (remaining <= minutes) recovered += name else left[name] = remaining - minutes
        }
        return left to recovered
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/DeepScanAndRestTest.kt

```kotlin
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
```