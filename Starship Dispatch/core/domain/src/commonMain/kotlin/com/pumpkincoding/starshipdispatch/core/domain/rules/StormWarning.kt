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
