# F21, attempt 1: reply

## Summary

Added StormWarning (rules), the A.9/2.4 confirmation check: a launch asks "This ends the run." when its longest possible return (every hazard pushed) is later than the storm's arrival, a Rest or Deep Scan when it would pass the arrival (exactly at arrival is safe), never during the tutorial, and a launch is refused outright once the storm has reached the ship. Each check exists on the ShipClock and on the exact seconds left before arrival; tests cover the A.8 112.5-minute 5★ example and the Sector 4 18-hour boundary.

## Questions for the developer

- A.9: can the player launch non-tutorial missions before both tutorial missions are collected, and if a shuttle is still out when the tutorial completes, does its launch need the storm warning for the part of its trip after the storm starts moving? (Implemented: no warning for any launch made before the tutorial is complete.)
- A.9: should the launch warning count a storm-tracking beacon on the planet (which would delay the storm at return), or always use the arrival as it stands at launch? (Implemented: the arrival at launch, ignoring any possible beacon delay.)

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/StormWarning.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.util.Error

/** The actions that can ask for the storm warning's confirmation. GDD 2.4, A.9. */
enum class StormWarningAction {
    LAUNCH,
    REST,
    DEEP_SCAN,
}

/** Why an action can't go ahead yet because of the storm. GDD 2.4, A.9. */
sealed interface StormWarningError : Error {
    /** The storm has reached the ship: the run is over, so there is no launch, Rest or Deep Scan (A.9). */
    data object RunLost : StormWarningError

    /** The action would (or, for a launch, could) let the storm reach the ship: "This ends the run." (2.4, A.9). */
    data class NeedsConfirmation(val action: StormWarningAction) : StormWarningError
}

/**
 * The storm warning: confirmation before a launch, Rest or Deep Scan that could end the run. GDD 2.4, A.9.
 *
 * - The storm reaches the ship only once ship time passes its arrival: at exactly the arrival the ship is still
 *   safe (A.9).
 * - A Rest or Deep Scan that would let the storm reach the ship asks for confirmation first (A.9).
 * - A launch whose longest possible return time (every hazard pushed, [CargoAndTime.longestReturnSeconds]) is later
 *   than the storm's arrival asks for confirmation first (A.9).
 * - During the tutorial the storm doesn't move, so no launch can let it reach the ship (A.9).
 * - Once the storm has reached the ship the run is over: no launch, Rest or Deep Scan (A.9).
 *
 * Each check comes in two forms: one on the [ShipClock], and one on the time left before the storm's arrival in
 * exact seconds (`secondsUntilArrival`), which states the rule itself.
 */
object StormWarning {
    /** The confirmation's text (2.4). */
    const val MESSAGE = "This ends the run."

    private const val SECONDS_PER_MINUTE = 60L

    /**
     * Whether moving ship time forward by [advanceSeconds] lets the storm reach the ship, when its arrival is
     * [secondsUntilArrival] away. Reaching exactly the arrival is still safe (A.9).
     */
    fun stormReachesShip(secondsUntilArrival: Long, advanceSeconds: Long): Boolean {
        require(secondsUntilArrival >= 0) { "The storm has already reached the ship, was $secondsUntilArrival" }
        require(advanceSeconds >= 0) { "Ship time can't run backwards, was $advanceSeconds" }
        return advanceSeconds > secondsUntilArrival
    }

    /** The longest possible return time of a launch to [planet], every hazard pushed (A.9, A.8). */
    fun longestReturnSeconds(planet: Planet): Long = CargoAndTime.longestReturnSeconds(planet)

    // --- On the time left before the storm's arrival ---

    /**
     * Whether a launch to [planet] asks for confirmation: its longest possible return time is later than the
     * storm's arrival (A.9). Never during the tutorial, while the storm holds.
     *
     * @param tutorialComplete whether both tutorial missions have been collected (A.9).
     */
    fun launchNeedsConfirmation(secondsUntilArrival: Long, planet: Planet, tutorialComplete: Boolean): Boolean {
        require(secondsUntilArrival >= 0) { "The storm has already reached the ship, was $secondsUntilArrival" }
        if (!tutorialComplete) return false
        return stormReachesShip(secondsUntilArrival, longestReturnSeconds(planet))
    }

    /** Whether a Deep Scan (1 hour of ship time) asks for confirmation (A.9). */
    fun deepScanNeedsConfirmation(secondsUntilArrival: Long): Boolean =
        stormReachesShip(secondsUntilArrival, DeepScan.SHIP_MINUTES * SECONDS_PER_MINUTE)

    /**
     * Whether a Rest (to the next recovery among [injuries], ship minutes left) asks for confirmation (A.9).
     * With nobody injured there is no Rest, so nothing to confirm.
     */
    fun restNeedsConfirmation(secondsUntilArrival: Long, injuries: Map<String, Long>): Boolean {
        val minutes = Rest.minutesToNextRecovery(injuries) ?: return false
        return stormReachesShip(secondsUntilArrival, minutes * SECONDS_PER_MINUTE)
    }

    /**
     * Whether a launch to [planet] can go ahead: [StormWarningError.RunLost] once the storm has reached the ship
     * ([secondsUntilArrival] below 0), [StormWarningError.NeedsConfirmation] when it could end the run and the
     * player hasn't [confirmed], otherwise `null`.
     */
    fun checkLaunch(
        secondsUntilArrival: Long,
        planet: Planet,
        tutorialComplete: Boolean,
        confirmed: Boolean,
    ): StormWarningError? = when {
        secondsUntilArrival < 0 -> StormWarningError.RunLost
        launchNeedsConfirmation(secondsUntilArrival, planet, tutorialComplete) && !confirmed ->
            StormWarningError.NeedsConfirmation(StormWarningAction.LAUNCH)
        else -> null
    }

    // --- On the ship clock ---

    /**
     * Whether moving the [clock] forward by [advanceSeconds] lets the storm reach the ship (A.9). The clock is asked
     * in whole minutes, rounded up: with the storm's arrival and position in whole ship minutes this is exactly the
     * seconds rule ([stormReachesShip]).
     */
    fun stormReachesShip(clock: ShipClock, advanceSeconds: Long): Boolean {
        require(advanceSeconds >= 0) { "Ship time can't run backwards, was $advanceSeconds" }
        if (clock.stormHasReachedShip) return true
        if (advanceSeconds == 0L) return false
        val minutes = (advanceSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
        return clock.restNeedsConfirmation(minutes)
    }

    /**
     * Whether a launch to [planet] asks for confirmation (A.9): its longest possible return time is later than the
     * storm's arrival. Never during the tutorial, nor once the run is lost (then there is no launch at all).
     */
    fun launchNeedsConfirmation(clock: ShipClock, planet: Planet, tutorialComplete: Boolean): Boolean {
        if (!tutorialComplete || clock.stormHasReachedShip) return false
        return stormReachesShip(clock, longestReturnSeconds(planet))
    }

    /** Whether a Deep Scan asks for confirmation (A.9); the same rule as [DeepScan.needsConfirmation]. */
    fun deepScanNeedsConfirmation(clock: ShipClock): Boolean = DeepScan.needsConfirmation(clock)

    /** Whether a Rest asks for confirmation (A.9); the same rule as [Rest.needsConfirmation]. */
    fun restNeedsConfirmation(clock: ShipClock, injuries: Map<String, Long>): Boolean =
        Rest.needsConfirmation(clock, injuries)

    /** Whether a launch to [planet] can go ahead now (see the seconds form of [checkLaunch]). */
    fun checkLaunch(
        clock: ShipClock,
        planet: Planet,
        tutorialComplete: Boolean,
        confirmed: Boolean,
    ): StormWarningError? = when {
        clock.stormHasReachedShip -> StormWarningError.RunLost
        launchNeedsConfirmation(clock, planet, tutorialComplete) && !confirmed ->
            StormWarningError.NeedsConfirmation(StormWarningAction.LAUNCH)
        else -> null
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/StormWarningTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StormWarningTest {
    private val fiveStar = Planet(Resource.FUEL, 5)
    private val fourStar = Planet(Resource.FUEL, 4)
    private val oneStar = Planet(Resource.ORE, 1)

    @Test
    fun confirmationTextIsThisEndsTheRun() {
        assertEquals("This ends the run.", StormWarning.MESSAGE)
    }

    @Test
    fun reachingExactlyTheArrivalIsStillSafe() {
        assertFalse(StormWarning.stormReachesShip(3600, 3600))
        assertTrue(StormWarning.stormReachesShip(3599, 3600))
        assertFalse(StormWarning.stormReachesShip(0, 0))
    }

    @Test
    fun longestReturnIsEveryHazardPushed() {
        // A.8: a 5-star mission pushed at both hazards takes 112.5 minutes.
        assertEquals(6750L, StormWarning.longestReturnSeconds(fiveStar))
        // 4 stars: 60 min, 2 hazards, 30 x 1.25 each = 75 minutes.
        assertEquals(4500L, StormWarning.longestReturnSeconds(fourStar))
        // 1 star: 10 min x 1.25 = 12.5 minutes.
        assertEquals(750L, StormWarning.longestReturnSeconds(oneStar))
    }

    @Test
    fun launchAsksWhenLongestReturnIsLaterThanArrival() {
        assertTrue(StormWarning.launchNeedsConfirmation(6749, fiveStar, tutorialComplete = true))
        assertFalse(StormWarning.launchNeedsConfirmation(6750, fiveStar, tutorialComplete = true))
        assertTrue(StormWarning.launchNeedsConfirmation(4499, fourStar, tutorialComplete = true))
        assertFalse(StormWarning.launchNeedsConfirmation(4500, fourStar, tutorialComplete = true))
    }

    @Test
    fun launchInSectorFourNearTheEighteenHourMark() {
        // Sector 4: the ship must leave within 18 hours. At 16.5 hours a 5-star launch could return at 18h22.5.
        val arrival = 18L * 3600
        val now = 16L * 3600 + 30 * 60
        assertTrue(StormWarning.launchNeedsConfirmation(arrival - now, fiveStar, tutorialComplete = true))
        // A 4-star launch returns by 17h45 at the latest: safe.
        assertFalse(StormWarning.launchNeedsConfirmation(arrival - now, fourStar, tutorialComplete = true))
    }

    @Test
    fun launchDuringTheTutorialNeverAsksBecauseTheStormHolds() {
        assertFalse(StormWarning.launchNeedsConfirmation(0, fiveStar, tutorialComplete = false))
    }

    @Test
    fun deepScanAsksOnlyWhenTheHourPassesTheArrival() {
        // Sector 4 at 17 hours: a Deep Scan to exactly 18 hours is safe.
        assertFalse(StormWarning.deepScanNeedsConfirmation(3600))
        assertTrue(StormWarning.deepScanNeedsConfirmation(3599))
    }

    @Test
    fun restAsksOnlyWhenTheNextRecoveryPassesTheArrival() {
        val injuries = mapOf("Lin" to 120L, "Reyes" to 60L)
        assertFalse(StormWarning.restNeedsConfirmation(3600, injuries))
        assertTrue(StormWarning.restNeedsConfirmation(3599, injuries))
        assertFalse(StormWarning.restNeedsConfirmation(0, emptyMap()))
    }

    @Test
    fun launchCheckNeedsConfirmationUntilConfirmed() {
        assertEquals(
            StormWarningError.NeedsConfirmation(StormWarningAction.LAUNCH),
            StormWarning.checkLaunch(100, fiveStar, tutorialComplete = true, confirmed = false),
        )
        assertNull(StormWarning.checkLaunch(100, fiveStar, tutorialComplete = true, confirmed = true))
        assertNull(StormWarning.checkLaunch(6750, fiveStar, tutorialComplete = true, confirmed = false))
    }

    @Test
    fun noLaunchOnceTheStormHasReachedTheShip() {
        assertEquals(
            StormWarningError.RunLost,
            StormWarning.checkLaunch(-1, oneStar, tutorialComplete = true, confirmed = true),
        )
        assertFailsWith<IllegalArgumentException> {
            StormWarning.launchNeedsConfirmation(-1, oneStar, tutorialComplete = true)
        }
    }
}
```