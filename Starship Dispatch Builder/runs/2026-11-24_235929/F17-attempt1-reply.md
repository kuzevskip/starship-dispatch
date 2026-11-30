# F17, attempt 1: reply

## Summary

Added `Jump` (rules) and `JumpOutcome`: the 2.10 jump fuel table, the 650-fuel full run and the fuel still needed from any sector. Jumps go through F16's `ShipClock.jump`, so they need every shuttle home and enough fuel. Leftover fuel and ore carry over, and the storm keeps its position (A.9). `JumpTest` covers the costs, leftovers, refusals, the 18-hour Sector 4 edge and a full exact-fuel run.

## Questions for the developer

- 2.10/A.9: Once the storm has reached the ship (ship time past its arrival), is a jump still allowed, or is the run already lost? `Jump` currently doesn't check this.
- A.9/A.4: Should a jump also apply the relationship easing (`Relationships.afterJump`), or does that belong to a separate feature? F17 cites only 2.10 and A.9, so `Jump` leaves relationships alone.
- A.9: Is jumping locked during the tutorial? A.9's lock list (Deep Scan, Rest, Recall, upgrades) doesn't include jumping, so `Jump` doesn't lock it.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Jump.kt

```kotlin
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
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/JumpTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class JumpTest {

    private fun clock(sector: Int = 1, ship: Long = 0, storm: Long = 0) =
        ShipClock(sector = sector, shipMinutes = ship, stormMinutes = storm, tutorialComplete = true)

    private fun success(result: Result<JumpOutcome, ShipClockError>): JumpOutcome = when (result) {
        is Result.Success -> result.data
        is Result.Error -> fail("expected the jump to succeed, got ${result.error}")
    }

    private fun error(result: Result<JumpOutcome, ShipClockError>): ShipClockError = when (result) {
        is Result.Success -> fail("expected the jump to be refused")
        is Result.Error -> result.error
    }

    @Test
    fun fuelCostsFollowTheJumpTable() {
        assertEquals(125, Jump.fuelCost(1))
        assertEquals(150, Jump.fuelCost(2))
        assertEquals(175, Jump.fuelCost(3))
        assertEquals(200, Jump.fuelCost(4))
        assertNull(Jump.fuelCost(5))
    }

    @Test
    fun theFullRunNeeds650Fuel() {
        assertEquals(650, Jump.FULL_RUN_FUEL)
        assertEquals(650, Jump.fuelToFinish(1))
        assertEquals(525, Jump.fuelToFinish(2))
        assertEquals(375, Jump.fuelToFinish(3))
        assertEquals(200, Jump.fuelToFinish(4))
        assertEquals(0, Jump.fuelToFinish(5))
    }

    @Test
    fun leftoverFuelCarriesOver() {
        val outcome = success(Jump.jump(clock(sector = 1), shuttlesOut = 0, fuel = 140, ore = 0))
        assertEquals(2, outcome.sector)
        assertEquals(15, outcome.fuelLeft)
    }

    @Test
    fun exactlyEnoughFuelJumpsAndLeavesNone() {
        val outcome = success(Jump.jump(clock(sector = 4), shuttlesOut = 0, fuel = 200, ore = 0))
        assertEquals(5, outcome.sector)
        assertEquals(0, outcome.fuelLeft)
    }

    @Test
    fun oreCarriesOverUnchanged() {
        val outcome = success(Jump.jump(clock(sector = 2), shuttlesOut = 0, fuel = 150, ore = 270))
        assertEquals(270, outcome.oreLeft)
    }

    @Test
    fun oneFuelShortIsRefused() {
        assertEquals(
            ShipClockError.NotEnoughFuel(needed = 175, have = 174),
            error(Jump.jump(clock(sector = 3), shuttlesOut = 0, fuel = 174, ore = 50)),
        )
        assertFalse(Jump.canJump(clock(sector = 3), shuttlesOut = 0, fuel = 174))
    }

    @Test
    fun everyShuttleMustBeHomeToJump() {
        assertEquals(ShipClockError.ShuttlesOut, error(Jump.jump(clock(), shuttlesOut = 1, fuel = 500, ore = 0)))
        assertEquals(ShipClockError.ShuttlesOut, Jump.blockedBy(clock(), shuttlesOut = 2, fuel = 500))
        assertTrue(Jump.canJump(clock(), shuttlesOut = 0, fuel = 500))
    }

    @Test
    fun thereIsNoJumpOutOfSectorFive() {
        assertEquals(ShipClockError.NoJumpFromSector(5), error(Jump.jump(clock(sector = 5), 0, fuel = 999, ore = 0)))
    }

    @Test
    fun aJumpDoesNotMoveShipTimeOrTheStorm() {
        val before = clock(sector = 1, ship = 300, storm = 200)
        val after = success(Jump.jump(before, shuttlesOut = 0, fuel = 125, ore = 0)).clock
        assertEquals(300, after.shipMinutes)
        assertEquals(200, after.stormMinutes)
        // The storm keeps its place, so the ship gains one sector (4 hours) of distance.
        assertEquals(before.stormMinutesLeft + 240, after.stormMinutesLeft)
    }

    @Test
    fun theShipCanLeaveSectorFourAtExactlyEighteenHours() {
        val atArrival = clock(sector = 4, ship = 1080, storm = 1080)
        assertFalse(atArrival.stormHasReachedShip)
        val outcome = success(Jump.jump(atArrival, shuttlesOut = 0, fuel = 200, ore = 0))
        assertEquals(5, outcome.sector)
    }

    @Test
    fun fiveHundredFiftyFuelGathersExactlyEnoughForTheWholeRun() {
        var c = clock()
        var fuel = 650
        while (Jump.fuelCost(c.sector) != null) {
            val outcome = success(Jump.jump(c, shuttlesOut = 0, fuel = fuel, ore = 10))
            c = outcome.clock
            fuel = outcome.fuelLeft
            assertEquals(10, outcome.oreLeft)
        }
        assertEquals(Jump.DESTINATION_SECTOR, c.sector)
        assertEquals(0, fuel)
    }
}
```