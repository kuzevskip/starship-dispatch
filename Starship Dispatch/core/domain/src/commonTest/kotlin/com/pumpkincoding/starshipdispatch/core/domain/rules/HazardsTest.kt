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
