package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.domain.util.map

/**
 * What a jump leaves the ship with. GDD 2.10, A.9.
 *
 * Leftover fuel and ore carry over. Unvisited planets are left behind: the new sector's planets replace the old
 * sector's, so nothing about the old sector's planets is carried in this result.
 *
 * @param clock the ship clock in the new sector. The storm keeps its position, so the ship gains one sector of
 *   distance.
 * @param fuelLeft the fuel left after paying the jump's cost.
 * @param oreLeft the ore, unchanged by the jump.
 */
data class JumpOutcome(
    val clock: ShipClock,
    val fuelLeft: Int,
    val oreLeft: Int,
) {
    init {
        require(fuelLeft >= 0) { "Fuel can't be negative, was $fuelLeft" }
        require(oreLeft >= 0) { "Ore can't be negative, was $oreLeft" }
    }

    /** The sector the ship jumped to. */
    val sector: Int get() = clock.sector
}

/**
 * Jumping to the next sector. GDD 2.10, A.9.
 *
 * | Jump | 1->2 | 2->3 | 3->4 | 4->5 |
 * |---|---|---|---|---|
 * | Fuel cost | 125 | 150 | 175 | 200 |
 *
 * The full run needs 650 fuel. A jump needs every shuttle home and enough fuel; any shuttle can be recalled first
 * (A.9). Leftover fuel and ore carry over; unvisited planets are left behind.
 *
 * The checks and the clock change are [ShipClock.jump]'s; this adds the ore that carries over and the fuel
 * figures the screens need.
 */
object Jump {
    /** The last jump is 4->5 (2.10). */
    const val DESTINATION_SECTOR = 5

    /** Fuel cost of the jump out of each sector (2.10). */
    val FUEL_COST: Map<Int, Int> get() = ShipClock.JUMP_FUEL_COST

    /** The full run needs 650 fuel (2.10). */
    val FULL_RUN_FUEL: Int get() = ShipClock.FULL_RUN_FUEL

    /** The fuel cost of the jump out of [fromSector], or `null` when there is no jump out of it (2.10). */
    fun fuelCost(fromSector: Int): Int? {
        require(fromSector >= 1) { "Sector must be 1 or higher, was $fromSector" }
        return FUEL_COST[fromSector]
    }

    /** The fuel every jump left from [fromSector] on costs together: 650 from Sector 1 (2.10). */
    fun fuelToFinish(fromSector: Int): Int {
        require(fromSector >= 1) { "Sector must be 1 or higher, was $fromSector" }
        return FUEL_COST.filterKeys { it >= fromSector }.values.sum()
    }

    /** Why a jump is refused now, or `null` when it is allowed (2.10, A.9). */
    fun blockedBy(clock: ShipClock, shuttlesOut: Int, fuel: Int): ShipClockError? {
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        return when (val result = clock.jump(shuttlesOut, fuel)) {
            is Result.Error -> result.error
            is Result.Success -> null
        }
    }

    /** Whether the ship can jump now: every shuttle home and enough fuel (A.9). */
    fun canJump(clock: ShipClock, shuttlesOut: Int, fuel: Int): Boolean = blockedBy(clock, shuttlesOut, fuel) == null

    /**
     * Jumps to the next sector, paying the fuel cost. Needs every shuttle home and enough fuel. Leftover fuel and
     * [ore] carry over (A.9).
     */
    fun jump(clock: ShipClock, shuttlesOut: Int, fuel: Int, ore: Int): Result<JumpOutcome, ShipClockError> {
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        require(ore >= 0) { "Ore can't be negative, was $ore" }
        return clock.jump(shuttlesOut, fuel).map { JumpOutcome(it.clock, it.fuelLeft, ore) }
    }
}
