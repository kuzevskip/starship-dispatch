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
