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
