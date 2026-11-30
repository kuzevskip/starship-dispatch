# F16, attempt 1: reply

## Summary

Added `ShipClock` (rules package): ship time in minutes that runs only while a shuttle is out and is shared across shuttles. It also covers the storm (starts 1.5 sectors behind, 1 sector per 4 hours, frozen during the tutorial), Deep Scan and Rest with their locks, the A.9 confirmation checks, and jumping with the 2.10 fuel table. Covers GDD 2.10 and A.9 except Recall, which needs per-hazard mission state from the mission features; tests include the 18-hour Sector 4 deadline and the 650-fuel run total.

## Questions for the developer

- 2.10/A.9: Is ship time in minutes one-for-one with real time while a shuttle is out (a 60-minute mission = 1 ship hour)? Implemented that way.
- A.9: During the tutorial the storm doesn't move, but does ship time (and so injury timers) still run? Implemented: ship time runs, only the storm holds.
- 2.10/A.9: Is the ship caught when the storm arrives at exactly its arrival time (e.g. exactly 18 hours in Sector 4), or only after it? Implemented: caught only after, to match A.9's 'later than the storm's arrival' launch warning.
- A.9: Rest advances 'to the next recovery', but the recovery durations aren't in 2.10/A.9; ShipClock takes the time to the next recovery as a parameter.
- 2.10: Does reaching Sector 5 end the run (so the storm no longer matters there), and does the storm reaching the ship end the run immediately?

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClock.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.Serializable

/** Why a Deep Scan, Rest or jump was refused. GDD 2.10, A.9. */
sealed interface ShipClockError : Error {
    /** Deep Scan, Rest and jumping need every shuttle home (2.10, A.9). */
    data object ShuttlesOut : ShipClockError

    /** Deep Scan and Rest are locked until both tutorial missions are collected (A.9). */
    data object TutorialNotFinished : ShipClockError

    /** Rest is available only when someone is injured (A.9). */
    data object NobodyInjured : ShipClockError

    /** A jump needs enough fuel (2.10, A.9). */
    data class NotEnoughFuel(val needed: Int, val have: Int) : ShipClockError

    /** The jump table (2.10) has no jump out of this sector. */
    data class NoJumpFromSector(val sector: Int) : ShipClockError
}

/** The result of a jump: the clock in the new sector and the fuel that carries over (A.9). */
data class Jumped(val clock: ShipClock, val fuelLeft: Int)

/**
 * Ship time and the void storm. GDD 2.10, A.9.
 *
 * Ship time is counted in minutes and runs one-for-one with real time, but only while at least one shuttle
 * is out; several shuttles out at once share the same ship time. Deep Scan (+1 hour) and Rest (to the next
 * recovery) advance it instantly, only with every shuttle home.
 *
 * The storm starts 1.5 sectors behind the ship and advances 1 sector for every 4 hours of ship time. It
 * doesn't move during the 2-mission tutorial, so [stormMinutes] counts only the ship time since the tutorial
 * was finished, while [shipMinutes] counts all of it.
 *
 * @param sector the sector the ship is in.
 * @param shipMinutes all ship time so far.
 * @param stormMinutes the ship time that has moved the storm (none during the tutorial).
 * @param tutorialComplete whether both tutorial missions have been collected (A.9).
 */
@Serializable
data class ShipClock(
    val sector: Int = 1,
    val shipMinutes: Long = 0,
    val stormMinutes: Long = 0,
    val tutorialComplete: Boolean = false,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher, was $sector" }
        require(shipMinutes >= 0) { "Ship time can't be negative, was $shipMinutes" }
        require(stormMinutes in 0..shipMinutes) { "Storm time must be 0 to ship time ($shipMinutes), was $stormMinutes" }
    }

    /** The storm time at which the storm reaches the ship in its current sector. */
    val stormArrivalMinutes: Long
        get() = STORM_START_BEHIND_MINUTES + (sector - 1) * MINUTES_PER_STORM_SECTOR

    /** Ship time left before the storm reaches the ship, in minutes; negative once it has. */
    val stormMinutesLeft: Long get() = stormArrivalMinutes - stormMinutes

    /** Storm distance in ship hours, the `stormShipHours` the Crew Agent receives (B.1). */
    val stormShipHours: Double get() = stormMinutesLeft.toDouble() / MINUTES_PER_HOUR

    /** How many sectors behind the ship the storm is. */
    val stormSectorsBehind: Double get() = stormMinutesLeft.toDouble() / MINUTES_PER_STORM_SECTOR

    /**
     * Whether the storm has reached the ship: ship time has passed its arrival. Reaching the arrival exactly
     * is not yet caught, matching A.9's launch warning ("later than the storm's arrival").
     */
    val stormHasReachedShip: Boolean get() = stormMinutes > stormArrivalMinutes

    /**
     * Real time passes. Ship time runs only while at least one shuttle is out ([shuttlesOut] > 0); several
     * shuttles share the same ship time, so pass the real time once, not once per shuttle. The storm
     * doesn't move during the tutorial.
     */
    fun advance(realMinutes: Long, shuttlesOut: Int): ShipClock {
        require(realMinutes >= 0) { "Time can't run backwards, was $realMinutes" }
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        if (shuttlesOut == 0 || realMinutes == 0L) return this
        return copy(
            shipMinutes = shipMinutes + realMinutes,
            stormMinutes = stormMinutes + if (tutorialComplete) realMinutes else 0,
        )
    }

    /** Both tutorial missions were collected: the storm starts moving and Deep Scan and Rest unlock (A.9). */
    fun tutorialCompleted(): ShipClock = copy(tutorialComplete = true)

    /** Deep Scan: +1 hour of ship time at once. Needs every shuttle home and the tutorial done. 2.10, A.9. */
    fun deepScan(shuttlesOut: Int): Result<ShipClock, ShipClockError> {
        lockedReason(shuttlesOut)?.let { return Result.Error(it) }
        return Result.Success(skip(DEEP_SCAN_MINUTES))
    }

    /**
     * Rest: ship time jumps to the next recovery. Needs every shuttle home, someone injured and the tutorial
     * done. 2.10, A.9.
     *
     * @param minutesToNextRecovery ship time until the next injured crew member recovers (set by the injury rules).
     */
    fun rest(shuttlesOut: Int, anyoneInjured: Boolean, minutesToNextRecovery: Long): Result<ShipClock, ShipClockError> {
        require(minutesToNextRecovery > 0) { "The next recovery must be in the future, was $minutesToNextRecovery" }
        lockedReason(shuttlesOut)?.let { return Result.Error(it) }
        if (!anyoneInjured) return Result.Error(ShipClockError.NobodyInjured)
        return Result.Success(skip(minutesToNextRecovery))
    }

    /** Whether [minutes] more ship time would let the storm reach the ship. Events don't offer such options (A.9). */
    fun wouldLetStormReachShip(minutes: Long): Boolean {
        require(minutes >= 0) { "Time can't run backwards, was $minutes" }
        return tutorialComplete && stormMinutes + minutes > stormArrivalMinutes
    }

    /** A Deep Scan that would let the storm reach the ship asks for confirmation first (A.9). */
    fun deepScanNeedsConfirmation(): Boolean = wouldLetStormReachShip(DEEP_SCAN_MINUTES)

    /** A Rest that would let the storm reach the ship asks for confirmation first (A.9). */
    fun restNeedsConfirmation(minutesToNextRecovery: Long): Boolean = wouldLetStormReachShip(minutesToNextRecovery)

    /**
     * A launch whose longest possible return time (every hazard pushed) is later than the storm's arrival asks
     * for confirmation first (A.9). This is the only way the game can be lost while the player is away (2.10).
     *
     * @param longestReturnMinutes ship time from now until the shuttle is back if every hazard is pushed.
     */
    fun launchNeedsConfirmation(longestReturnMinutes: Long): Boolean = wouldLetStormReachShip(longestReturnMinutes)

    /**
     * Jumps to the next sector. Needs every shuttle home and enough fuel; leftover fuel carries over (A.9).
     * The storm keeps its position, so the ship gains one sector of distance.
     */
    fun jump(shuttlesOut: Int, fuel: Int): Result<Jumped, ShipClockError> {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
        val cost = JUMP_FUEL_COST[sector] ?: return Result.Error(ShipClockError.NoJumpFromSector(sector))
        if (shuttlesOut > 0) return Result.Error(ShipClockError.ShuttlesOut)
        if (fuel < cost) return Result.Error(ShipClockError.NotEnoughFuel(needed = cost, have = fuel))
        return Result.Success(Jumped(copy(sector = sector + 1), fuelLeft = fuel - cost))
    }

    /** Fuel needed for the next jump, the `fuelNeededToJump` the Crew Agent receives (B.1); null with no jump left. */
    val fuelNeededToJump: Int? get() = JUMP_FUEL_COST[sector]

    private fun lockedReason(shuttlesOut: Int): ShipClockError? = when {
        !tutorialComplete -> ShipClockError.TutorialNotFinished
        shuttlesOut > 0 -> ShipClockError.ShuttlesOut
        else -> null
    }

    /** Instant ship time from Deep Scan or Rest: the storm moves by the same amount (2.10). */
    private fun skip(minutes: Long): ShipClock =
        copy(shipMinutes = shipMinutes + minutes, stormMinutes = stormMinutes + minutes)

    companion object {
        const val MINUTES_PER_HOUR = 60L

        /** The storm advances 1 sector for every 4 hours of ship time (2.10). */
        const val STORM_HOURS_PER_SECTOR = 4L
        const val MINUTES_PER_STORM_SECTOR = STORM_HOURS_PER_SECTOR * MINUTES_PER_HOUR

        /** The storm starts 1.5 sectors behind the ship (2.10): 6 hours. */
        const val STORM_START_SECTORS_BEHIND = 1.5
        val STORM_START_BEHIND_MINUTES: Long = (STORM_START_SECTORS_BEHIND * MINUTES_PER_STORM_SECTOR).toLong()

        /** Deep Scan advances ship time by 1 hour (2.10, A.9). */
        const val DEEP_SCAN_MINUTES = 1L * MINUTES_PER_HOUR

        /** Fuel cost of the jump out of each sector (2.10). */
        val JUMP_FUEL_COST: Map<Int, Int> = mapOf(1 to 125, 2 to 150, 3 to 175, 4 to 200)

        /** The full run needs 650 fuel (2.10). */
        val FULL_RUN_FUEL: Int = JUMP_FUEL_COST.values.sum()
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClockTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** GDD 2.10 Void Storm, Ship Time and Jumping; A.9. */
class ShipClockTest {

    private val started = ShipClock().tutorialCompleted()

    private fun <T> Result<T, ShipClockError>.ok(): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("expected success, got $error")
    }

    private fun <T> Result<T, ShipClockError>.err(): ShipClockError = when (this) {
        is Result.Success -> fail("expected an error, got $data")
        is Result.Error -> error
    }

    @Test
    fun shipTimeHoldsWithNoShuttlesOut() {
        assertEquals(started, started.advance(500, shuttlesOut = 0))
    }

    @Test
    fun shipTimeRunsWhileAShuttleIsOut() {
        val clock = started.advance(90, shuttlesOut = 1)
        assertEquals(90, clock.shipMinutes)
        assertEquals(90, clock.stormMinutes)
    }

    @Test
    fun severalShuttlesOutShareTheSameShipTime() {
        assertEquals(started.advance(60, 1), started.advance(60, 3))
    }

    @Test
    fun stormStartsOneAndAHalfSectorsBehind() {
        assertEquals(1.5, started.stormSectorsBehind)
        assertEquals(6.0, started.stormShipHours)
    }

    @Test
    fun stormAdvancesOneSectorEveryFourHours() {
        val clock = started.advance(4 * 60, 1)
        assertEquals(0.5, clock.stormSectorsBehind)
        assertEquals(2.0, clock.stormShipHours)
    }

    @Test
    fun shipMustLeaveSector4Within18HoursOfShipTime() {
        val inSector4 = ShipClock(sector = 4, tutorialComplete = true)
        assertEquals(18.0, inSector4.stormShipHours)
        val at18 = inSector4.advance(18 * 60, 1)
        assertFalse(at18.stormHasReachedShip)
        assertTrue(at18.advance(1, 1).stormHasReachedShip)
    }

    @Test
    fun stormDistanceMatchesTheB2Example() {
        assertEquals(2.5, started.advance(210, 1).stormShipHours)
    }

    @Test
    fun stormDoesNotMoveDuringTheTutorial() {
        val tutorial = ShipClock().advance(2, 1).advance(2, 1)
        assertEquals(4, tutorial.shipMinutes)
        assertEquals(0, tutorial.stormMinutes)
        assertEquals(6.0, tutorial.stormShipHours)
        assertFalse(tutorial.launchNeedsConfirmation(10_000))
        val after = tutorial.tutorialCompleted().advance(60, 1)
        assertEquals(60, after.stormMinutes)
        assertEquals(5.0, after.stormShipHours)
    }

    @Test
    fun deepScanAndRestAreLockedDuringTheTutorial() {
        assertEquals(ShipClockError.TutorialNotFinished, ShipClock().deepScan(0).err())
        assertEquals(ShipClockError.TutorialNotFinished, ShipClock().rest(0, anyoneInjured = true, minutesToNextRecovery = 30).err())
    }

    @Test
    fun deepScanAddsOneHourAndMovesTheStormTheSame() {
        val clock = started.deepScan(0).ok()
        assertEquals(60, clock.shipMinutes)
        assertEquals(60, clock.stormMinutes)
        assertEquals(5.0, clock.stormShipHours)
    }

    @Test
    fun deepScanNeedsEveryShuttleHome() {
        assertEquals(ShipClockError.ShuttlesOut, started.deepScan(1).err())
    }

    @Test
    fun restJumpsToTheNextRecoveryAndMovesTheStormTheSame() {
        val clock = started.rest(0, anyoneInjured = true, minutesToNextRecovery = 150).ok()
        assertEquals(150, clock.shipMinutes)
        assertEquals(150, clock.stormMinutes)
    }

    @Test
    fun restNeedsSomeoneInjuredAndEveryShuttleHome() {
        assertEquals(ShipClockError.NobodyInjured, started.rest(0, anyoneInjured = false, minutesToNextRecovery = 30).err())
        assertEquals(ShipClockError.ShuttlesOut, started.rest(2, anyoneInjured = true, minutesToNextRecovery = 30).err())
    }

    @Test
    fun deepScanThatWouldLetTheStormReachTheShipAsksForConfirmation() {
        val oneHourLeft = started.advance(5 * 60, 1)
        assertFalse(oneHourLeft.deepScanNeedsConfirmation())
        val lessThanAnHour = started.advance(5 * 60 + 1, 1)
        assertTrue(lessThanAnHour.deepScanNeedsConfirmation())
    }

    @Test
    fun restThatWouldLetTheStormReachTheShipAsksForConfirmation() {
        assertFalse(started.restNeedsConfirmation(6 * 60))
        assertTrue(started.restNeedsConfirmation(6 * 60 + 1))
    }

    @Test
    fun launchReturningLaterThanTheStormAsksForConfirmation() {
        assertFalse(started.launchNeedsConfirmation(6 * 60))
        assertTrue(started.launchNeedsConfirmation(6 * 60 + 1))
    }

    @Test
    fun aLaunchWithoutAWarningCannotLoseTheGameWhileAway() {
        val longestReturn = 6L * 60
        assertFalse(started.launchNeedsConfirmation(longestReturn))
        assertFalse(started.advance(longestReturn, 1).stormHasReachedShip)
    }

    @Test
    fun jumpFuelCostsMatchTheTableAndTheFullRunNeeds650() {
        assertEquals(mapOf(1 to 125, 2 to 150, 3 to 175, 4 to 200), ShipClock.JUMP_FUEL_COST)
        assertEquals(650, ShipClock.FULL_RUN_FUEL)
        assertEquals(125, started.fuelNeededToJump)
    }

    @Test
    fun jumpCarriesLeftoverFuelAndKeepsTheStormWhereItIs() {
        val before = started.advance(5 * 60, 1)
        val jumped = before.jump(shuttlesOut = 0, fuel = 140).ok()
        assertEquals(2, jumped.clock.sector)
        assertEquals(15, jumped.fuelLeft)
        assertEquals(before.stormMinutes, jumped.clock.stormMinutes)
        assertEquals(before.stormShipHours + 4.0, jumped.clock.stormShipHours)
    }

    @Test
    fun jumpNeedsEveryShuttleHomeAndEnoughFuel() {
        assertEquals(ShipClockError.ShuttlesOut, started.jump(shuttlesOut = 1, fuel = 500).err())
        assertEquals(ShipClockError.NotEnoughFuel(needed = 125, have = 124), started.jump(0, 124).err())
    }

    @Test
    fun thereIsNoJumpOutOfSector5() {
        val sector5 = ShipClock(sector = 5, tutorialComplete = true)
        assertNull(sector5.fuelNeededToJump)
        assertEquals(ShipClockError.NoJumpFromSector(5), sector5.jump(0, 1000).err())
    }

    @Test
    fun fullRunOfJumpsUsesExactly650Fuel() {
        var clock = started
        var fuel = 650
        repeat(4) {
            val jumped = clock.jump(0, fuel).ok()
            clock = jumped.clock
            fuel = jumped.fuelLeft
        }
        assertEquals(5, clock.sector)
        assertEquals(0, fuel)
    }
}
```