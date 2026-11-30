# F03, attempt 1: reply

## Summary

Added the `Hazards` object (rules package) listing the 12 hazards of GDD 2.7 with their categories, lookups by category and name, the counter class per category, and the storm-tracking beacon's storm delay (half the planet's planned duration when passed with any action but Abort). HazardsTest checks the table, the Opportunity rules already in SafetyCheck and CargoAndTime (no check when proceeding, normal check and doubled share when pushing), and the beacon delay for every danger level.

## Questions for the developer

- 2.7/A.9: How is the storm-tracking beacon's delay applied to the storm clock: subtracted from the storm's elapsed time when the hazard is passed or when the shuttle returns, and can it push the storm further back than its 1.5-sector starting distance (or below zero storm time, e.g. during the tutorial when the storm hasn't moved)?
- 2.7: 'Getting past the storm-tracking beacon (any action but Abort)': does a push deeper that fails its safety check still delay the storm? The code assumes it doesn't (the crew didn't get past it).
- 2.7/B.5: Should the mission report show the storm delay from the beacon (e.g. a field with the minutes gained)? B.5 has no field for it.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Hazards.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet

/**
 * The 12 hazards and their categories. GDD 2.7.
 *
 * | Category | Hazards | Countered by |
 * |---|---|---|
 * | Structural | Cave-in, collapsing shaft, drill failure | Engineer |
 * | Fauna | Burrowing predators, swarm nest, territorial beast | Soldier |
 * | Environmental | Radiation spike, acid storm, fuel vent eruption | Pilot |
 * | Opportunity | Rich deep vein, derelict cargo pod, storm-tracking beacon | No one |
 *
 * Opportunity hazards test greed: proceeding passes without a safety check ([SafetyCheck.needsCheck]); pushing
 * deeper triggers a normal safety check and doubles the share if passed ([CargoAndTime.pushCargoPercent]).
 * Getting past the storm-tracking beacon (any action but Abort) also delays the storm by half the planet's
 * planned duration ([stormDelayMinutes]).
 */
object Hazards {
    // Structural
    val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    val collapsingShaft = Hazard("Collapsing shaft", HazardCategory.STRUCTURAL)
    val drillFailure = Hazard("Drill failure", HazardCategory.STRUCTURAL)

    // Fauna
    val burrowingPredators = Hazard("Burrowing predators", HazardCategory.FAUNA)
    val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)

    // Environmental
    val radiationSpike = Hazard("Radiation spike", HazardCategory.ENVIRONMENTAL)
    val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    val fuelVentEruption = Hazard("Fuel vent eruption", HazardCategory.ENVIRONMENTAL)

    // Opportunity
    val richDeepVein = Hazard("Rich deep vein", HazardCategory.OPPORTUNITY)
    val derelictCargoPod = Hazard("Derelict cargo pod", HazardCategory.OPPORTUNITY)
    val stormTrackingBeacon = Hazard("Storm-tracking beacon", HazardCategory.OPPORTUNITY)

    /** Every hazard, in the order of the 2.7 table. */
    val all: List<Hazard> = listOf(
        caveIn, collapsingShaft, drillFailure,
        burrowingPredators, swarmNest, territorialBeast,
        radiationSpike, acidStorm, fuelVentEruption,
        richDeepVein, derelictCargoPod, stormTrackingBeacon,
    )

    /** 12 hazards (2.7). */
    const val COUNT = 12

    /** Three hazards in each category (2.7). */
    const val PER_CATEGORY = 3

    /** The storm-tracking beacon delays the storm by half (50%) of the planet's planned duration (2.7). */
    const val BEACON_STORM_DELAY_PERCENT = 50

    private const val PERCENT = 100

    /** The hazards of [category], in table order. */
    fun inCategory(category: HazardCategory): List<Hazard> = all.filter { it.category == category }

    /** The hazard named [name] exactly, or `null` if the game has none. */
    fun byName(name: String): Hazard? = all.firstOrNull { it.name == name }

    /** The class that counters [category], or `null` for Opportunity hazards, countered by no one (2.7, 2.6). */
    fun counteredBy(category: HazardCategory): CrewClass? = CrewClass.entries.firstOrNull { it.counters == category }

    /**
     * How many ship minutes the storm is delayed by [step] on [planet] (2.7): half the planet's planned
     * duration when the crew got past the storm-tracking beacon, otherwise 0. Getting past it means any action but
     * Abort that passed: proceeding always passes (no check), a push deeper must pass its check.
     */
    fun stormDelayMinutes(planet: Planet, step: HazardStep): Long {
        if (step.hazard != stormTrackingBeacon || !step.passed || step.action == Action.ABORT) return 0L
        return PlanetTable.plannedMinutes(planet).toLong() * BEACON_STORM_DELAY_PERCENT / PERCENT
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardsTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 2.7 Hazards. */
class HazardsTest {

    @Test
    fun thereAreTwelveHazardsWithDistinctNames() {
        assertEquals(Hazards.COUNT, Hazards.all.size)
        assertEquals(12, Hazards.all.map { it.name }.toSet().size)
    }

    @Test
    fun eachCategoryHasThreeHazards() {
        HazardCategory.entries.forEach { category ->
            assertEquals(Hazards.PER_CATEGORY, Hazards.inCategory(category).size, "$category")
        }
    }

    @Test
    fun hazardsBelongToTheCategoriesOfTheTable() {
        assertEquals(
            listOf("Cave-in", "Collapsing shaft", "Drill failure"),
            Hazards.inCategory(HazardCategory.STRUCTURAL).map { it.name },
        )
        assertEquals(
            listOf("Burrowing predators", "Swarm nest", "Territorial beast"),
            Hazards.inCategory(HazardCategory.FAUNA).map { it.name },
        )
        assertEquals(
            listOf("Radiation spike", "Acid storm", "Fuel vent eruption"),
            Hazards.inCategory(HazardCategory.ENVIRONMENTAL).map { it.name },
        )
        assertEquals(
            listOf("Rich deep vein", "Derelict cargo pod", "Storm-tracking beacon"),
            Hazards.inCategory(HazardCategory.OPPORTUNITY).map { it.name },
        )
    }

    @Test
    fun eachCategoryIsCounteredByTheClassOfTheTable() {
        assertEquals(CrewClass.ENGINEER, Hazards.counteredBy(HazardCategory.STRUCTURAL))
        assertEquals(CrewClass.SOLDIER, Hazards.counteredBy(HazardCategory.FAUNA))
        assertEquals(CrewClass.PILOT, Hazards.counteredBy(HazardCategory.ENVIRONMENTAL))
        assertNull(Hazards.counteredBy(HazardCategory.OPPORTUNITY))
    }

    @Test
    fun byNameFindsExactNamesOnly() {
        assertEquals(Hazards.stormTrackingBeacon, Hazards.byName("Storm-tracking beacon"))
        assertEquals(Hazards.caveIn, Hazards.byName("Cave-in"))
        assertNull(Hazards.byName("cave-in"))
        assertNull(Hazards.byName("Meteor shower"))
    }

    @Test
    fun okaforsBackstoryCaveInIsTheGamesCaveIn() {
        assertEquals(Hazards.caveIn, Backstory.okaforTomas.hazard)
    }

    @Test
    fun proceedingAtAnOpportunityHazardHasNoSafetyCheck() {
        Hazards.inCategory(HazardCategory.OPPORTUNITY).forEach {
            assertFalse(SafetyCheck.needsCheck(it, Action.PROCEED), it.name)
        }
        Hazards.all.filter { it.category != HazardCategory.OPPORTUNITY }.forEach {
            assertTrue(SafetyCheck.needsCheck(it, Action.PROCEED), it.name)
        }
    }

    @Test
    fun pushingDeeperAtAnOpportunityHazardTriggersANormalSafetyCheck() {
        val shuttle = Shuttle(listOf(StartingCrew.okafor, StartingCrew.reyes), StartingCrew.okafor)
        val planet = Planet(Resource.FUEL, 4)
        val chance = SafetyCheck.chance(shuttle, planet, Hazards.richDeepVein, Action.PUSH_DEEPER)
        assertNotNull(chance)
        // 70 + 5×3 − 8×4 − 10 = 43, no counter bonus: no one counters Opportunity hazards.
        assertEquals(43, chance)
    }

    @Test
    fun pushingDeeperAtAnOpportunityHazardDoublesTheShare() {
        val planet = Planet(Resource.FUEL, 4)
        val crew = listOf(StartingCrew.okafor)
        // Share: 150 fuel ÷ 2 hazards = 75.
        assertEquals(75, CargoAndTime.hazardCargo(planet, Hazards.derelictCargoPod, Action.PROCEED, crew, false))
        assertEquals(150, CargoAndTime.hazardCargo(planet, Hazards.derelictCargoPod, Action.PUSH_DEEPER, crew, false))
        assertEquals(112, CargoAndTime.hazardCargo(planet, Hazards.caveIn, Action.PUSH_DEEPER, crew, false))
    }

    @Test
    fun gettingPastTheBeaconDelaysTheStormByHalfThePlannedDuration() {
        val expected = mapOf(1 to 5L, 2 to 10L, 3 to 20L, 4 to 30L, 5 to 45L)
        expected.forEach { (danger, minutes) ->
            val planet = Planet(Resource.ORE, danger)
            val proceeded = HazardStep(Hazards.stormTrackingBeacon, Action.PROCEED, passed = true)
            val pushed = HazardStep(Hazards.stormTrackingBeacon, Action.PUSH_DEEPER, passed = true)
            assertEquals(minutes, Hazards.stormDelayMinutes(planet, proceeded), "$danger stars, proceed")
            assertEquals(minutes, Hazards.stormDelayMinutes(planet, pushed), "$danger stars, push")
        }
    }

    @Test
    fun abortingAtTheBeaconDoesNotDelayTheStorm() {
        val step = HazardStep(Hazards.stormTrackingBeacon, Action.ABORT, passed = false)
        assertEquals(0L, Hazards.stormDelayMinutes(Planet(Resource.FUEL, 5), step))
    }

    @Test
    fun aFailedPushAtTheBeaconDoesNotDelayTheStorm() {
        val step = HazardStep(Hazards.stormTrackingBeacon, Action.PUSH_DEEPER, passed = false)
        assertEquals(0L, Hazards.stormDelayMinutes(Planet(Resource.FUEL, 5), step))
    }

    @Test
    fun onlyTheBeaconDelaysTheStorm() {
        Hazards.all.filter { it != Hazards.stormTrackingBeacon }.forEach {
            val step = HazardStep(it, Action.PUSH_DEEPER, passed = true)
            assertEquals(0L, Hazards.stormDelayMinutes(Planet(Resource.FUEL, 5), step), it.name)
        }
    }

    @Test
    fun opportunityHazardsAreNeverDisobediencesByThemselves() {
        // The order still decides Disobeyed at Opportunity hazards like anywhere else (2.8).
        assertTrue(HazardResolver.disobeys(Order.BRING_IT_HOME, Action.ABORT))
        assertFalse(HazardResolver.disobeys(Order.BRING_IT_HOME, Action.PROCEED))
    }
}
```