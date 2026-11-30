# F05, attempt 1: reply

## Summary

Added `CargoAndTime` (rules) with `HazardReached` and `MissionCargoAndTime`. It implements GDD A.8: the share per hazard, the push multipliers (×1.5, ×2 at Opportunity), the Engineer's +20% ore (2.6) and the Fuel Refinery bonus, all kept as exact fractions and rounded down once. It also computes return time from the time per hazard (×1.25 pushed, ×0.5 aborted) in exact seconds, and whether the planet stays available after an abort at the first hazard. `CargoAndTimeTest` covers all five A.8 worked examples with the GDD's numbers, plus the bonuses, early endings and invalid missions.

## Questions for the developer

- A.8: return times can fall between whole minutes (a 5★ mission pushed at both hazards takes 2 × 45 × 1.25 = 112.5 min; a 1★ pushed hazard takes 12.5 min), but B.5's `minutesAway` is an integer. How should it be rounded (down, up, nearest)? The code keeps exact seconds for now.
- A.8: the Fuel Refinery (×1.2 fuel) isn't defined in the sections cited for F05 (how it's obtained, whether it can be lost). The code takes it as a Boolean parameter.
- A.8/A.9: what cargo and return time does a recalled mission get when the shuttle turns back between hazards? A.8 covers only missions that end after an Abort, a failed check, or the last hazard. The calculator rejects a mission that ends on a passed hazard before the last one.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTime.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle

/**
 * One hazard the shuttle reached, the crew's decision there and whether it was passed. GDD A.8.
 *
 * An Abort turns back, so an aborted hazard is never passed. A failure needs a safety check, so proceeding at an
 * Opportunity hazard (no check, A.1) always passes.
 */
data class HazardReached(
    val hazard: Hazard,
    val action: Action,
    val passed: Boolean,
) {
    init {
        require(action != Action.ABORT || !passed) { "An Abort turns back, so the hazard isn't passed" }
        require(passed || action == Action.ABORT || SafetyCheck.needsCheck(hazard, action)) {
            "Only a hazard with a safety check can be failed, not $action at ${hazard.category}"
        }
    }

    companion object {
        fun passed(hazard: Hazard, action: Action): HazardReached = HazardReached(hazard, action, passed = true)
        fun failed(hazard: Hazard, action: Action): HazardReached = HazardReached(hazard, action, passed = false)
        fun aborted(hazard: Hazard): HazardReached = HazardReached(hazard, Action.ABORT, passed = false)
    }
}

/**
 * What a finished mission brings back and how long it was away. GDD A.8, 2.5.
 *
 * @param cargo the cargo of the planet's resource, summed over the hazards passed.
 * @param returnSeconds the exact return time in seconds (A.8 can give fractions of a minute, e.g. 56.25 min).
 * @param planetStillAvailable whether the mission was aborted at its first hazard, so the planet stays available.
 */
data class MissionCargoAndTime(
    val resource: Resource,
    val cargo: Int,
    val returnSeconds: Int,
    val planetStillAvailable: Boolean,
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(returnSeconds >= 0) { "Return time can't be negative, was $returnSeconds" }
    }

    /** The return time in minutes, unrounded. */
    val returnMinutes: Double get() = returnSeconds.toDouble() / CargoAndTime.SECONDS_PER_MINUTE
}

/**
 * GDD A.8 Cargo and Mission Return Time, with the Engineer's +20% ore (2.6).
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
 * The mission ends after an Abort, a failed check, or the last hazard. Multipliers are kept as exact fractions
 * and rounded down once, so 45 × 1.5 is 67 and 67 × 1.5 × 1.2 is 120. Times are in seconds, which is exact for
 * every row of the 2.5 table.
 */
object CargoAndTime {
    const val SECONDS_PER_MINUTE = 60

    /** An exact multiplier [numerator] / [denominator]. */
    data class Ratio(val numerator: Int, val denominator: Int) {
        init {
            require(numerator >= 0 && denominator > 0) { "A multiplier is a non-negative fraction, was $numerator/$denominator" }
        }

        operator fun times(other: Ratio): Ratio = Ratio(numerator * other.numerator, denominator * other.denominator)

        /** [value] times this multiplier, rounded down. */
        fun of(value: Int): Int = value * numerator / denominator
    }

    val ONE = Ratio(1, 1)

    /** ×1.5 when pushed (A.8). */
    val PUSH_CARGO = Ratio(3, 2)

    /** ×2 when pushed at an Opportunity hazard (A.8). */
    val PUSH_OPPORTUNITY_CARGO = Ratio(2, 1)

    /** ×1.2 on an ore planet with an Engineer aboard (A.8, 2.6: +20% ore on each hazard's share). */
    val ENGINEER_ORE = Ratio(6, 5)

    /** ×1.2 on a fuel planet with the Fuel Refinery (A.8). */
    val FUEL_REFINERY = Ratio(6, 5)

    /** Time ×1.25 at a pushed hazard (A.8). */
    val PUSHED_TIME = Ratio(5, 4)

    /** Time ×0.5 at an aborted hazard (A.8). */
    val ABORTED_TIME = Ratio(1, 2)

    /** Listed reward ÷ number of hazards, rounded down (A.8). */
    fun share(planet: Planet): Int = PlanetTable.reward(planet) / PlanetTable.hazardCount(planet)

    /** The push multiplier for [action] at [hazard] (A.8). */
    fun pushMultiplier(hazard: Hazard, action: Action): Ratio = when {
        action != Action.PUSH_DEEPER -> ONE
        hazard.category == HazardCategory.OPPORTUNITY -> PUSH_OPPORTUNITY_CARGO
        else -> PUSH_CARGO
    }

    /**
     * The cargo a passed hazard adds (A.8). An Abort passes nothing, so it adds 0.
     *
     * @param engineerAboard whether an Engineer is on the shuttle (2.6).
     * @param fuelRefinery whether the ship has the Fuel Refinery.
     */
    fun hazardCargo(
        planet: Planet,
        hazard: Hazard,
        action: Action,
        engineerAboard: Boolean,
        fuelRefinery: Boolean,
    ): Int {
        if (action == Action.ABORT) return 0
        var multiplier = pushMultiplier(hazard, action)
        if (planet.resource == Resource.ORE && engineerAboard) multiplier *= ENGINEER_ORE
        if (planet.resource == Resource.FUEL && fuelRefinery) multiplier *= FUEL_REFINERY
        return multiplier.of(share(planet))
    }

    /** Planned duration ÷ number of hazards, in seconds (A.8). */
    fun timePerHazardSeconds(planet: Planet): Int =
        PlanetTable.plannedMinutes(planet) * SECONDS_PER_MINUTE / PlanetTable.hazardCount(planet)

    /** The time one reached hazard adds to the return time, in seconds (A.8). */
    fun hazardSeconds(planet: Planet, action: Action): Int {
        val multiplier = when (action) {
            Action.PUSH_DEEPER -> PUSHED_TIME
            Action.PROCEED -> ONE
            Action.ABORT -> ABORTED_TIME
        }
        return multiplier.of(timePerHazardSeconds(planet))
    }

    /** The planned duration in seconds (2.5). */
    fun plannedSeconds(planet: Planet): Int = PlanetTable.plannedMinutes(planet) * SECONDS_PER_MINUTE

    /** The longest possible return time: every hazard pushed (A.8; the launch warning of A.9 uses it). */
    fun longestReturnSeconds(planet: Planet): Int =
        PlanetTable.hazardCount(planet) * hazardSeconds(planet, Action.PUSH_DEEPER)

    /**
     * The cargo and return time of a finished mission (A.8).
     *
     * @param reached the hazards reached, in order. Every hazard but the last was passed; the mission ends after
     *   an Abort, a failed check, or the planet's last hazard.
     */
    fun mission(
        planet: Planet,
        reached: List<HazardReached>,
        engineerAboard: Boolean,
        fuelRefinery: Boolean,
    ): MissionCargoAndTime {
        val count = PlanetTable.hazardCount(planet)
        require(reached.isNotEmpty()) { "A mission reaches at least one hazard" }
        require(reached.size <= count) { "A ${planet.danger}-star planet has $count hazards, reached ${reached.size}" }
        require(reached.dropLast(1).all { it.passed }) {
            "The mission ends after an Abort or a failed check, so every earlier hazard was passed"
        }
        require(!reached.last().passed || reached.size == count) {
            "The mission ends only after an Abort, a failed check, or the last hazard"
        }
        val cargo = reached.filter { it.passed }.sumOf {
            hazardCargo(planet, it.hazard, it.action, engineerAboard, fuelRefinery)
        }
        val seconds = reached.sumOf { hazardSeconds(planet, it.action) }
        return MissionCargoAndTime(
            resource = planet.resource,
            cargo = cargo,
            returnSeconds = seconds,
            planetStillAvailable = reached.first().action == Action.ABORT,
        )
    }

    /** [mission] for [shuttle]: the Engineer bonus applies when an Engineer is aboard (2.6). */
    fun mission(
        planet: Planet,
        shuttle: Shuttle,
        reached: List<HazardReached>,
        fuelRefinery: Boolean,
    ): MissionCargoAndTime = mission(planet, reached, shuttle.hasClass(CrewClass.ENGINEER), fuelRefinery)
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
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GDD A.8 Cargo and Mission Return Time; 2.6 Engineer +20% ore. The first five tests are A.8's worked examples. */
class CargoAndTimeTest {
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val richVein = Hazard("Rich deep vein", HazardCategory.OPPORTUNITY)

    private val push = Action.PUSH_DEEPER
    private val proceed = Action.PROCEED

    private fun mission(planet: Planet, vararg reached: HazardReached, engineer: Boolean = false, refinery: Boolean = false) =
        CargoAndTime.mission(planet, reached.toList(), engineer, refinery)

    @Test
    fun a8Example1AbortedAtTheFirstHazardOfAFourStarFuelPlanet() {
        val result = mission(Planet(Resource.FUEL, 4), HazardReached.aborted(territorialBeast))
        assertEquals(0, result.cargo)
        assertEquals(15 * 60, result.returnSeconds)
        assertEquals(15.0, result.returnMinutes)
        assertTrue(result.planetStillAvailable)
    }

    @Test
    fun a8Example2PushedAndFailedAtTheFirstHazardOfAThreeStarOrePlanet() {
        val result = mission(Planet(Resource.ORE, 3), HazardReached.failed(caveIn, push))
        assertEquals(0, result.cargo)
        assertEquals(25 * 60, result.returnSeconds)
        assertFalse(result.planetStillAvailable)
    }

    @Test
    fun a8Example3ProceededPastBothHazardsOfAThreeStarFuelPlanet() {
        val result = mission(Planet(Resource.FUEL, 3), HazardReached.passed(caveIn, proceed), HazardReached.passed(acidStorm, proceed))
        assertEquals(90, result.cargo)
        assertEquals(40 * 60, result.returnSeconds)
        assertEquals(Resource.FUEL, result.resource)
    }

    @Test
    fun a8Example4PushedPastBothHazardsOfAThreeStarFuelPlanet() {
        val planet = Planet(Resource.FUEL, 3)
        assertEquals(67, CargoAndTime.hazardCargo(planet, caveIn, push, engineerAboard = false, fuelRefinery = false))
        val result = mission(planet, HazardReached.passed(caveIn, push), HazardReached.passed(acidStorm, push))
        assertEquals(134, result.cargo)
        assertEquals(50 * 60, result.returnSeconds)
    }

    @Test
    fun a8Example5PushedAndPassedAnOpportunityHazardOnATwoStarOrePlanet() {
        val result = mission(Planet(Resource.ORE, 2), HazardReached.passed(richVein, push))
        assertEquals(120, result.cargo)
        assertEquals(25 * 60, result.returnSeconds)
    }

    @Test
    fun shareIsTheListedRewardDividedByTheHazardsRoundedDown() {
        assertEquals(112, CargoAndTime.share(Planet(Resource.ORE, 4)))
        assertEquals(45, CargoAndTime.share(Planet(Resource.FUEL, 3)))
        assertEquals(60, CargoAndTime.share(Planet(Resource.ORE, 2)))
        assertEquals(20, CargoAndTime.share(Planet(Resource.FUEL, 1)))
    }

    @Test
    fun proceedingAtAnOpportunityHazardEarnsTheShare() {
        val result = mission(Planet(Resource.ORE, 2), HazardReached.passed(richVein, proceed))
        assertEquals(60, result.cargo)
        assertEquals(20 * 60, result.returnSeconds)
    }

    @Test
    fun anEngineerAddsTwentyPercentOreRoundedDownOnce() {
        val ore3 = Planet(Resource.ORE, 3)
        // 67 × 1.5 × 1.2 = 120.6 -> 120
        assertEquals(120, CargoAndTime.hazardCargo(ore3, caveIn, push, engineerAboard = true, fuelRefinery = false))
        // 112 × 1.2 = 134.4 -> 134
        assertEquals(134, CargoAndTime.hazardCargo(Planet(Resource.ORE, 4), caveIn, proceed, engineerAboard = true, fuelRefinery = false))
        // 60 × 2 × 1.2 = 144
        assertEquals(144, CargoAndTime.hazardCargo(Planet(Resource.ORE, 2), richVein, push, engineerAboard = true, fuelRefinery = false))
    }

    @Test
    fun anEngineerAddsNothingOnAFuelPlanet() {
        assertEquals(45, CargoAndTime.hazardCargo(Planet(Resource.FUEL, 3), caveIn, proceed, engineerAboard = true, fuelRefinery = false))
    }

    @Test
    fun theFuelRefineryAddsTwentyPercentFuelOnlyOnFuelPlanets() {
        assertEquals(54, CargoAndTime.hazardCargo(Planet(Resource.FUEL, 3), caveIn, proceed, engineerAboard = false, fuelRefinery = true))
        // 67 × 1.5 × 1.2 on fuel = 81 (45 × 1.5 × 1.2 = 81)
        assertEquals(81, CargoAndTime.hazardCargo(Planet(Resource.FUEL, 3), caveIn, push, engineerAboard = false, fuelRefinery = true))
        assertEquals(67, CargoAndTime.hazardCargo(Planet(Resource.ORE, 3), caveIn, proceed, engineerAboard = false, fuelRefinery = true))
    }

    @Test
    fun theShuttleOverloadAppliesTheBonusWhenAnEngineerIsAboard() {
        val planet = Planet(Resource.ORE, 3)
        val reached = listOf(HazardReached.passed(caveIn, push), HazardReached.passed(territorialBeast, push))
        val withVasquez = CargoAndTime.mission(planet, Shuttle(listOf(okafor, vasquez), okafor), reached, fuelRefinery = false)
        val withoutEngineer = CargoAndTime.mission(planet, Shuttle(listOf(okafor, lin), okafor), reached, fuelRefinery = false)
        assertEquals(240, withVasquez.cargo)
        assertEquals(134, withoutEngineer.cargo)
    }

    @Test
    fun abortingAtTheSecondHazardKeepsTheFirstHazardsCargoAndHalvesItsTime() {
        val result = mission(Planet(Resource.FUEL, 3), HazardReached.passed(caveIn, proceed), HazardReached.aborted(acidStorm))
        assertEquals(45, result.cargo)
        assertEquals(30 * 60, result.returnSeconds)
        assertFalse(result.planetStillAvailable)
    }

    @Test
    fun failingAtTheSecondHazardKeepsOnlyTheFirstHazardsCargo() {
        val result = mission(Planet(Resource.FUEL, 3), HazardReached.passed(caveIn, push), HazardReached.failed(acidStorm, proceed))
        assertEquals(67, result.cargo)
        assertEquals(45 * 60, result.returnSeconds)
    }

    @Test
    fun returnTimeCanBeAFractionOfAMinute() {
        val five = Planet(Resource.FUEL, 5)
        val result = mission(five, HazardReached.passed(caveIn, push), HazardReached.failed(acidStorm, push))
        assertEquals(6750, result.returnSeconds)
        assertEquals(112.5, result.returnMinutes)
        assertEquals(750, CargoAndTime.hazardSeconds(Planet(Resource.ORE, 1), push))
    }

    @Test
    fun longestReturnIsEveryHazardPushed() {
        assertEquals(6750, CargoAndTime.longestReturnSeconds(Planet(Resource.ORE, 5)))
        assertEquals(50 * 60, CargoAndTime.longestReturnSeconds(Planet(Resource.FUEL, 3)))
        assertEquals(25 * 60, CargoAndTime.longestReturnSeconds(Planet(Resource.ORE, 2)))
        assertEquals(60 * 60, CargoAndTime.plannedSeconds(Planet(Resource.FUEL, 4)))
    }

    @Test
    fun proceedingPastEveryHazardTakesThePlannedDuration() {
        for (danger in 1..5) {
            val planet = Planet(Resource.ORE, danger)
            val count = PlanetTable.hazardCount(planet)
            assertEquals(CargoAndTime.plannedSeconds(planet), count * CargoAndTime.hazardSeconds(planet, proceed))
        }
    }

    @Test
    fun secondsAreExactForEveryRowOfThePlanetTable() {
        for (row in PlanetTable.rows) {
            val perHazard = row.plannedMinutes * 60
            assertEquals(0, perHazard % row.hazards, "${row.danger} stars")
            val seconds = perHazard / row.hazards
            assertEquals(0, seconds * 5 % 4, "${row.danger} stars pushed")
            assertEquals(0, seconds % 2, "${row.danger} stars aborted")
        }
    }

    @Test
    fun impossibleMissionsAreRejected() {
        val fuel3 = Planet(Resource.FUEL, 3)
        assertFailsWith<IllegalArgumentException> { mission(fuel3) }
        assertFailsWith<IllegalArgumentException> {
            mission(Planet(Resource.ORE, 2), HazardReached.passed(caveIn, proceed), HazardReached.passed(acidStorm, proceed))
        }
        assertFailsWith<IllegalArgumentException> { mission(fuel3, HazardReached.passed(caveIn, proceed)) }
        assertFailsWith<IllegalArgumentException> {
            mission(fuel3, HazardReached.failed(caveIn, proceed), HazardReached.passed(acidStorm, proceed))
        }
        assertFailsWith<IllegalArgumentException> {
            mission(fuel3, HazardReached.aborted(caveIn), HazardReached.passed(acidStorm, proceed))
        }
    }

    @Test
    fun impossibleHazardResultsAreRejected() {
        assertFailsWith<IllegalArgumentException> { HazardReached(caveIn, Action.ABORT, passed = true) }
        assertFailsWith<IllegalArgumentException> { HazardReached.failed(richVein, proceed) }
        HazardReached.failed(richVein, push)
    }
}
```