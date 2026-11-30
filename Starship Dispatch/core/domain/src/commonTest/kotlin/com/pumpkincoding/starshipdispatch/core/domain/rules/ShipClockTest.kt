package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    @Test
    fun theBeaconDelayMovesTheStormBackButNeverPastWhereItStarted() {
        // GDD v1.5 2.7: applied at return, never below storm time 0; ship time is unchanged.
        val clock = ShipClock(sector = 2, shipMinutes = 300, stormMinutes = 100, tutorialComplete = true)
        val delayed = clock.delayStorm(45)
        assertEquals(55L, delayed.stormMinutes)
        assertEquals(300L, delayed.shipMinutes)
        assertEquals(clock.stormMinutesLeft + 45, delayed.stormMinutesLeft)
        assertEquals(0L, clock.delayStorm(500).stormMinutes)
        assertEquals(0L, ShipClock(shipMinutes = 30).delayStorm(20).stormMinutes)   // tutorial: the delay is lost
        assertEquals(clock, clock.delayStorm(0))
        assertFailsWith<IllegalArgumentException> { clock.delayStorm(-1) }
    }
}
