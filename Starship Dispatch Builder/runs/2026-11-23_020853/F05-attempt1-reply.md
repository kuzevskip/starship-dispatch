# F05, attempt 1: reply

## Summary

Added CargoAndTime (rules) with HazardStep and MissionOutcome: share per hazard, hazard cargo with the push/Opportunity multipliers, the Engineer's +20% ore (2.6) and the Fuel Refinery's +20% fuel (2.12), all rounded down once, plus exact-second return times (×1.25 pushed, ×0.5 aborted), minutesAway rounded up, the longest return for A.9's launch warning, and planet availability after a first-hazard abort (A.8). CargoAndTimeTest covers every A.8 worked example with the GDD's numbers and the bonus, rounding and mission-ending rules.

## Questions for the developer

- 2.12/A.8: does the Fuel Refinery's +20% apply to a shuttle that launched before the Refinery was bought (bonus judged at launch or at return)? The code takes it as a Boolean parameter.
- 2.6/A.8: does the Engineer's +20% ore apply if the Engineer is injured or killed at an earlier hazard of the same mission? The code counts the crew passed in (everyone aboard).

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTime.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource

/**
 * One hazard a mission reached: the hazard, the crew's decision there, and whether the crew passed it. GDD A.8.
 *
 * An Abort never passes (the mission ends there, A.8). Proceeding at an Opportunity hazard has no check (A.1),
 * so it always passes.
 */
data class HazardStep(
    val hazard: Hazard,
    val action: Action,
    val passed: Boolean,
) {
    init {
        require(action != Action.ABORT || !passed) { "An Abort ends the mission without passing the hazard" }
        require(passed || action == Action.ABORT || SafetyCheck.needsCheck(hazard, action)) {
            "Proceeding at an Opportunity hazard has no check, so it can't fail"
        }
    }
}

/**
 * What a finished mission brings back and how long it took. GDD A.8.
 *
 * @param cargo the cargo of the planet's resource, summed over the hazards passed.
 * @param returnSeconds the exact return time in seconds.
 * @param planetStillAvailable whether the mission was aborted at its first hazard, so the planet stays (2.5, A.8).
 */
data class MissionOutcome(
    val resource: Resource,
    val cargo: Int,
    val returnSeconds: Long,
    val planetStillAvailable: Boolean,
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(returnSeconds >= 0) { "Return time can't be negative, was $returnSeconds" }
    }

    /** The report's `minutesAway` (B.5): whole minutes, rounded up. */
    val minutesAway: Int get() = CargoAndTime.minutesAway(returnSeconds)
}

/**
 * GDD A.8 Cargo and Mission Return Time, with the Engineer's +20% ore (2.6) and the Fuel Refinery's +20% fuel (2.12).
 *
 * ```
 * Share per hazard = listed reward ÷ number of hazards (rounded down)
 * Hazard cargo     = share × push multiplier (×1.5 when pushed; ×2 when pushed at an Opportunity hazard)
 *                    × 1.2 on an ore planet with an Engineer aboard
 *                    × 1.2 on a fuel planet with the Fuel Refinery
 *                    (rounded down)
 * Cargo            = sum of hazard cargo for the hazards passed
 * Time per hazard  = planned duration ÷ number of hazards
 * Return time      = sum of the time for each hazard reached (×1.25 if pushed, ×0.5 if aborted)
 * ```
 *
 * The mission ends after an Abort, a failed check, or the last hazard. Return times keep exact seconds;
 * `minutesAway` rounds up so a shuttle is never shown as home before it is. Multipliers are kept as whole
 * percents so every result is computed exactly and rounded once.
 */
object CargoAndTime {
    /** No multiplier. */
    const val BASE_PERCENT = 100

    /** ×1.5 cargo when pushed (A.8). */
    const val PUSH_CARGO_PERCENT = 150

    /** ×2 cargo when pushed at an Opportunity hazard (A.8). */
    const val OPPORTUNITY_PUSH_CARGO_PERCENT = 200

    /** ×1.2 ore with an Engineer aboard (2.6, A.8). */
    const val ENGINEER_ORE_PERCENT = 120

    /** ×1.2 fuel with the Fuel Refinery (2.12, A.8). */
    const val FUEL_REFINERY_PERCENT = 120

    /** ×1.25 time for a pushed hazard (A.8). */
    const val PUSH_TIME_PERCENT = 125

    /** ×0.5 time for an aborted hazard (A.8). */
    const val ABORT_TIME_PERCENT = 50

    const val SECONDS_PER_MINUTE = 60L

    /** Share per hazard: listed reward ÷ number of hazards, rounded down (A.8). */
    fun share(planet: Planet): Int = PlanetTable.reward(planet) / PlanetTable.hazardCount(planet)

    /** The push multiplier on a hazard's cargo, in percent (A.8). */
    fun pushCargoPercent(hazard: Hazard, action: Action): Int = when (action) {
        Action.PUSH_DEEPER ->
            if (hazard.category == HazardCategory.OPPORTUNITY) OPPORTUNITY_PUSH_CARGO_PERCENT else PUSH_CARGO_PERCENT
        Action.PROCEED -> BASE_PERCENT
        Action.ABORT -> throw IllegalArgumentException("An aborted hazard is never passed, so it has no cargo")
    }

    /** Whether an Engineer is among [crew] (2.6). */
    fun engineerAboard(crew: List<CrewMember>): Boolean = crew.any { it.crewClass == CrewClass.ENGINEER }

    /**
     * The cargo for passing [hazard] on [planet] with [action] (A.8), rounded down once after all multipliers.
     *
     * @param crew everyone aboard the shuttle; an Engineer adds +20% ore on an ore planet (2.6).
     * @param fuelRefinery whether the ship has the Fuel Refinery; it adds +20% fuel on a fuel planet (2.12).
     */
    fun hazardCargo(
        planet: Planet,
        hazard: Hazard,
        action: Action,
        crew: List<CrewMember>,
        fuelRefinery: Boolean,
    ): Int {
        val push = pushCargoPercent(hazard, action)
        val engineer =
            if (planet.resource == Resource.ORE && engineerAboard(crew)) ENGINEER_ORE_PERCENT else BASE_PERCENT
        val refinery =
            if (planet.resource == Resource.FUEL && fuelRefinery) FUEL_REFINERY_PERCENT else BASE_PERCENT
        val numerator = share(planet).toLong() * push * engineer * refinery
        val denominator = BASE_PERCENT.toLong() * BASE_PERCENT * BASE_PERCENT
        return (numerator / denominator).toInt()
    }

    /** Cargo: the sum of hazard cargo for the hazards passed in [steps] (A.8). */
    fun cargo(planet: Planet, steps: List<HazardStep>, crew: List<CrewMember>, fuelRefinery: Boolean): Int {
        requireSteps(planet, steps)
        return steps.filter { it.passed }.sumOf { hazardCargo(planet, it.hazard, it.action, crew, fuelRefinery) }
    }

    /** The time multiplier of a hazard reached, in percent (A.8). */
    fun returnTimePercent(action: Action): Int = when (action) {
        Action.PUSH_DEEPER -> PUSH_TIME_PERCENT
        Action.PROCEED -> BASE_PERCENT
        Action.ABORT -> ABORT_TIME_PERCENT
    }

    /** Time per hazard in exact seconds: planned duration ÷ number of hazards (A.8). */
    fun secondsPerHazard(planet: Planet): Long =
        PlanetTable.plannedMinutes(planet) * SECONDS_PER_MINUTE / PlanetTable.hazardCount(planet)

    /**
     * Return time in seconds: the sum of the time for each hazard reached, ×1.25 if pushed, ×0.5 if aborted (A.8).
     * A recall (A.9) uses the abort rules at the hazard where the shuttle turns back, so pass that hazard as an
     * Abort step.
     */
    fun returnSeconds(planet: Planet, steps: List<HazardStep>): Long {
        requireSteps(planet, steps)
        val plannedSeconds = PlanetTable.plannedMinutes(planet) * SECONDS_PER_MINUTE
        val percentSum = steps.sumOf { returnTimePercent(it.action).toLong() }
        val numerator = plannedSeconds * percentSum
        val denominator = PlanetTable.hazardCount(planet).toLong() * BASE_PERCENT
        return (numerator + denominator - 1) / denominator
    }

    /** The longest possible return time, with every hazard pushed (used by A.9's launch warning). */
    fun longestReturnSeconds(planet: Planet): Long {
        val steps = List(PlanetTable.hazardCount(planet)) { HazardStep(PLACEHOLDER_HAZARD, Action.PUSH_DEEPER, true) }
        return returnSeconds(planet, steps)
    }

    /** The report's `minutesAway` (B.5): [seconds] rounded up to whole minutes. */
    fun minutesAway(seconds: Long): Int {
        require(seconds >= 0) { "Return time can't be negative, was $seconds" }
        return ((seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()
    }

    /** A planet whose mission was aborted at its first hazard stays available (2.5, A.8). */
    fun planetStillAvailable(steps: List<HazardStep>): Boolean = steps.firstOrNull()?.action == Action.ABORT

    /** The outcome of a finished mission: it ended after an Abort, a failed check, or the last hazard (A.8). */
    fun resolve(planet: Planet, steps: List<HazardStep>, crew: List<CrewMember>, fuelRefinery: Boolean): MissionOutcome {
        requireSteps(planet, steps)
        require(steps.isNotEmpty()) { "A finished mission reached at least one hazard" }
        require(!steps.last().passed || steps.size == PlanetTable.hazardCount(planet)) {
            "The mission isn't over: hazard ${steps.size} of ${PlanetTable.hazardCount(planet)} was passed"
        }
        return MissionOutcome(
            resource = planet.resource,
            cargo = cargo(planet, steps, crew, fuelRefinery),
            returnSeconds = returnSeconds(planet, steps),
            planetStillAvailable = planetStillAvailable(steps),
        )
    }

    private val PLACEHOLDER_HAZARD = Hazard("Any", HazardCategory.STRUCTURAL)

    /** At most one step per hazard; every step but the last was passed (the mission ends otherwise, A.8). */
    private fun requireSteps(planet: Planet, steps: List<HazardStep>) {
        val hazards = PlanetTable.hazardCount(planet)
        require(steps.size <= hazards) { "A ${planet.danger}-star mission meets $hazards hazards, had ${steps.size}" }
        require(steps.dropLast(1).all { it.passed }) { "The mission ends after an Abort or a failed check" }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTimeTest.kt

```kotlin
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
    fun proceedingAtAnOpportunityHazardHasNoMultiplier() {
        assertEquals(60, CargoAndTime.hazardCargo(Planet(Resource.ORE, 2), cache, proceed, noEngineer, false))
    }

    // --- 2.6 Engineer, 2.12 Fuel Refinery ---

    @Test
    fun anEngineerAddsTwentyPercentOreRoundedDownOnce() {
        val planet = Planet(Resource.ORE, 3)
        assertEquals(80, CargoAndTime.hazardCargo(planet, caveIn, proceed, withEngineer, false))   // 67 × 1.2 = 80.4
        assertEquals(120, CargoAndTime.hazardCargo(planet, caveIn, push, withEngineer, false))     // 67 × 1.5 × 1.2 = 120.6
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
        assertEquals(112, outcome.cargo)                     // 75 × 1.5 = 112.5
        assertEquals((37.5 + 15) * 60, outcome.returnSeconds.toDouble())
        assertEquals(53, outcome.minutesAway)
        assertFalse(outcome.planetStillAvailable)
    }

    @Test
    fun minutesAwayRoundsUp() {
        assertEquals(0, CargoAndTime.minutesAway(0))
        assertEquals(1, CargoAndTime.minutesAway(1))
        assertEquals(1, CargoAndTime.minutesAway(60))
        assertEquals(2, CargoAndTime.minutesAway(61))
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
```