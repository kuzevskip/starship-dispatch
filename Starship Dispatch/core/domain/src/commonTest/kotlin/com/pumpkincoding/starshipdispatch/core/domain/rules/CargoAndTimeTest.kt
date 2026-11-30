package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GDD A.8 Cargo and Mission Return Time; 2.6 Engineer; 2.12 Fuel Refinery. */
class CargoAndTimeTest {
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val cache = Hazard("Derelict cache", HazardCategory.OPPORTUNITY)

    private val push = Action.PUSH_DEEPER
    private val proceed = Action.PROCEED
    private val abort = Action.ABORT

    private val noEngineer = listOf(okafor, reyes)
    private val withEngineer = listOf(okafor, vasquez)

    private fun step(hazard: Hazard, action: Action, passed: Boolean) = HazardStep(hazard, action, passed)

    // --- A.8 worked examples ---

    @Test
    fun fourStarFuelAbortedAtTheFirstHazardTakesFifteenMinutesAndKeepsThePlanet() {
        val outcome = CargoAndTime.resolve(Planet(Resource.FUEL, 4), listOf(step(acidStorm, abort, false)), noEngineer, false)
        assertEquals(0, outcome.cargo)
        assertEquals(15 * 60L, outcome.returnSeconds)
        assertEquals(15, outcome.minutesAway)
        assertTrue(outcome.planetStillAvailable)
    }

    @Test
    fun threeStarOrePushedAndFailedAtTheFirstHazardTakesTwentyFiveMinutes() {
        val outcome = CargoAndTime.resolve(Planet(Resource.ORE, 3), listOf(step(caveIn, push, false)), noEngineer, false)
        assertEquals(0, outcome.cargo)
        assertEquals(25 * 60L, outcome.returnSeconds)
        assertFalse(outcome.planetStillAvailable)
    }

    @Test
    fun threeStarFuelProceededPastBothHazardsBringsNinety() {
        val steps = listOf(step(acidStorm, proceed, true), step(caveIn, proceed, true))
        val outcome = CargoAndTime.resolve(Planet(Resource.FUEL, 3), steps, noEngineer, false)
        assertEquals(90, outcome.cargo)
        assertEquals(40, outcome.minutesAway)
    }

    @Test
    fun threeStarFuelPushedPastBothHazardsBrings134InFiftyMinutes() {
        val planet = Planet(Resource.FUEL, 3)
        assertEquals(67, CargoAndTime.hazardCargo(planet, acidStorm, push, noEngineer, false))
        val steps = listOf(step(acidStorm, push, true), step(caveIn, push, true))
        val outcome = CargoAndTime.resolve(planet, steps, noEngineer, false)
        assertEquals(134, outcome.cargo)
        assertEquals(50 * 60L, outcome.returnSeconds)
    }

    @Test
    fun twoStarOrePushedAtAnOpportunityHazardBrings120InTwentyFiveMinutes() {
        val outcome = CargoAndTime.resolve(Planet(Resource.ORE, 2), listOf(step(cache, push, true)), noEngineer, false)
        assertEquals(120, outcome.cargo)
        assertEquals(25, outcome.minutesAway)
    }

    @Test
    fun fiveStarPushedAtBothHazardsTakes112AndAHalfMinutesShownAs113() {
        val steps = listOf(step(acidStorm, push, true), step(caveIn, push, true))
        val seconds = CargoAndTime.returnSeconds(Planet(Resource.FUEL, 5), steps)
        assertEquals(6750L, seconds)
        assertEquals(113, CargoAndTime.minutesAway(seconds))
        assertEquals(6750L, CargoAndTime.longestReturnSeconds(Planet(Resource.ORE, 5)))
    }

    // --- Share and rounding ---

    @Test
    fun shareIsTheRewardDividedByHazardsRoundedDown() {
        assertEquals(67, CargoAndTime.share(Planet(Resource.ORE, 3)))
        assertEquals(45, CargoAndTime.share(Planet(Resource.FUEL, 3)))
        assertEquals(60, CargoAndTime.share(Planet(Resource.ORE, 2)))
        assertEquals(180, CargoAndTime.share(Planet(Resource.ORE, 5)))
    }

    @Test
    fun timePerHazardIsThePlannedDurationDividedByHazards() {
        assertEquals(30 * 60L, CargoAndTime.secondsPerHazard(Planet(Resource.FUEL, 4)))
        assertEquals(20 * 60L, CargoAndTime.secondsPerHazard(Planet(Resource.ORE, 2)))
        assertEquals(45 * 60L, CargoAndTime.secondsPerHazard(Planet(Resource.ORE, 5)))
    }

    @Test
    fun proceedingAtAnOpportunityHazardHasNoMultiplier() {
        assertEquals(60, CargoAndTime.hazardCargo(Planet(Resource.ORE, 2), cache, proceed, noEngineer, false))
    }

    // --- 2.6 Engineer, 2.12 Fuel Refinery ---

    @Test
    fun anEngineerAddsTwentyPercentOreRoundedDownOnce() {
        val planet = Planet(Resource.ORE, 3)
        assertEquals(80, CargoAndTime.hazardCargo(planet, caveIn, proceed, withEngineer, false))
        assertEquals(120, CargoAndTime.hazardCargo(planet, caveIn, push, withEngineer, false))
        assertEquals(144, CargoAndTime.hazardCargo(Planet(Resource.ORE, 2), cache, push, withEngineer, false))
    }

    @Test
    fun anEngineerAddsNothingOnAFuelPlanet() {
        assertEquals(45, CargoAndTime.hazardCargo(Planet(Resource.FUEL, 3), caveIn, proceed, withEngineer, false))
    }

    @Test
    fun theFuelRefineryAddsTwentyPercentFuel() {
        assertEquals(135, CargoAndTime.hazardCargo(Planet(Resource.FUEL, 4), acidStorm, push, noEngineer, true))
        assertEquals(54, CargoAndTime.hazardCargo(Planet(Resource.FUEL, 3), acidStorm, proceed, noEngineer, true))
    }

    @Test
    fun theFuelRefineryAddsNothingOnAnOrePlanet() {
        assertEquals(67, CargoAndTime.hazardCargo(Planet(Resource.ORE, 3), caveIn, proceed, noEngineer, true))
        assertEquals(80, CargoAndTime.hazardCargo(Planet(Resource.ORE, 3), caveIn, proceed, withEngineer, true))
    }

    @Test
    fun aMedicOrPilotDoesNotCountAsAnEngineer() {
        assertFalse(CargoAndTime.engineerAboard(listOf(lin, reyes)))
        assertTrue(CargoAndTime.engineerAboard(listOf(lin, vasquez)))
    }

    // --- Mission endings ---

    @Test
    fun aFailedSecondHazardKeepsTheFirstHazardsCargo() {
        val steps = listOf(step(acidStorm, proceed, true), step(caveIn, proceed, false))
        val outcome = CargoAndTime.resolve(Planet(Resource.FUEL, 3), steps, noEngineer, false)
        assertEquals(45, outcome.cargo)
        assertEquals(40, outcome.minutesAway)
    }

    @Test
    fun abortingAtTheSecondHazardHalvesItsTimeAndLosesThePlanet() {
        val steps = listOf(step(acidStorm, push, true), step(caveIn, abort, false))
        val outcome = CargoAndTime.resolve(Planet(Resource.FUEL, 4), steps, noEngineer, false)
        assertEquals(112, outcome.cargo)
        assertEquals(3150L, outcome.returnSeconds)
        assertEquals(53, outcome.minutesAway)
        assertFalse(outcome.planetStillAvailable)
    }

    @Test
    fun minutesAwayRoundsUp() {
        assertEquals(0, CargoAndTime.minutesAway(0L))
        assertEquals(1, CargoAndTime.minutesAway(1L))
        assertEquals(1, CargoAndTime.minutesAway(60L))
        assertEquals(2, CargoAndTime.minutesAway(61L))
    }

    // --- Invalid missions ---

    @Test
    fun impossibleStepsAreRejected() {
        assertFailsWith<IllegalArgumentException> { step(caveIn, abort, true) }
        assertFailsWith<IllegalArgumentException> { step(cache, proceed, false) }
        step(cache, push, false)
    }

    @Test
    fun aMissionEndsAfterAFailureOrAnAbortAndHasNoExtraHazards() {
        val planet = Planet(Resource.FUEL, 3)
        assertFailsWith<IllegalArgumentException> {
            CargoAndTime.returnSeconds(planet, listOf(step(acidStorm, proceed, false), step(caveIn, proceed, true)))
        }
        assertFailsWith<IllegalArgumentException> {
            CargoAndTime.returnSeconds(planet, listOf(step(acidStorm, abort, false), step(caveIn, proceed, true)))
        }
        assertFailsWith<IllegalArgumentException> {
            CargoAndTime.returnSeconds(Planet(Resource.ORE, 2), listOf(step(acidStorm, proceed, true), step(caveIn, proceed, true)))
        }
    }

    @Test
    fun aMissionStillUnderwayCannotBeResolved() {
        assertFailsWith<IllegalArgumentException> {
            CargoAndTime.resolve(Planet(Resource.FUEL, 3), listOf(step(acidStorm, proceed, true)), noEngineer, false)
        }
        assertEquals(45, CargoAndTime.cargo(Planet(Resource.FUEL, 3), listOf(step(acidStorm, proceed, true)), noEngineer, false))
    }
}
