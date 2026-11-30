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

    @Test
    fun noJumpOnceTheStormHasReachedTheShip() {
        // GDD v1.5 A.9: the run is lost the moment ship time passes the storm's arrival.
        val caught = clock(sector = 4, ship = 1081, storm = 1081)
        assertEquals(ShipClockError.StormReachedShip, error(Jump.jump(caught, shuttlesOut = 0, fuel = 999, ore = 0)))
        assertFalse(Jump.canJump(caught, shuttlesOut = 0, fuel = 999))
    }

    @Test
    fun noJumpDuringTheTutorial() {
        // GDD v1.5 A.9: locked like Deep Scan, Rest, Recall and upgrades until both tutorial missions are collected.
        val tutorial = ShipClock(sector = 1)
        assertEquals(ShipClockError.TutorialNotFinished, Jump.blockedBy(tutorial, shuttlesOut = 0, fuel = 999))
        assertEquals(null, Jump.blockedBy(tutorial.tutorialCompleted(), shuttlesOut = 0, fuel = 999))
    }
}
