package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class UpgradesTest {

    private val radiation = Hazard("Radiation spike", HazardCategory.ENVIRONMENTAL)
    private val acid = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val crew = listOf(StartingCrew.reyes)

    private fun bought(upgrade: Upgrade, ore: Int, from: Upgrades = Upgrades()): UpgradePurchase {
        val result = from.buy(upgrade, ore, tutorialComplete = true)
        assertIs<Result.Success<UpgradePurchase>>(result)
        return result.data
    }

    @Test
    fun shipStartsWithNoUpgrades() {
        val start = Upgrades()
        assertTrue(start.owned.isEmpty())
        assertEquals(2, start.shuttleSlots)
        assertFalse(start.fuelRefinery)
        assertFalse(start.medbay)
        assertEquals(120L, start.injuryShipMinutes)
    }

    @Test
    fun costsMatchTheTable() {
        assertEquals(100, Upgrade.SHUTTLE_BAY.oreCost)
        assertEquals(80, Upgrade.FUEL_REFINERY.oreCost)
        assertEquals(80, Upgrade.MEDBAY.oreCost)
    }

    @Test
    fun shuttleBayAllowsThreeShuttlesAtOnce() {
        val purchase = bought(Upgrade.SHUTTLE_BAY, ore = 100)
        assertEquals(3, purchase.upgrades.shuttleSlots)
        assertEquals(0, purchase.oreLeft)
    }

    @Test
    fun medbayHealsInjuriesInOneHour() {
        val purchase = bought(Upgrade.MEDBAY, ore = 85)
        assertTrue(purchase.upgrades.medbay)
        assertEquals(60L, purchase.upgrades.injuryShipMinutes)
        assertEquals(5, purchase.oreLeft)
    }

    @Test
    fun fuelRefineryAddsTwentyPercentFuelOnEachShare() {
        val upgrades = bought(Upgrade.FUEL_REFINERY, ore = 80).upgrades
        assertTrue(upgrades.fuelRefinery)
        val planet = Planet(Resource.FUEL, 3)
        val proceeded = listOf(HazardStep(radiation, Action.PROCEED, true), HazardStep(acid, Action.PROCEED, true))
        val pushed = listOf(HazardStep(radiation, Action.PUSH_DEEPER, true), HazardStep(acid, Action.PUSH_DEEPER, true))
        // 3-star fuel (90): share 45; without the refinery 45 + 45 = 90 and 67 + 67 = 134 (A.8).
        assertEquals(90, CargoAndTime.cargo(planet, proceeded, crew, Upgrades().fuelRefinery))
        assertEquals(134, CargoAndTime.cargo(planet, pushed, crew, Upgrades().fuelRefinery))
        // With it: 45 x 1.2 = 54 each, 45 x 1.5 x 1.2 = 81 each.
        assertEquals(108, CargoAndTime.cargo(planet, proceeded, crew, upgrades.fuelRefinery))
        assertEquals(162, CargoAndTime.cargo(planet, pushed, crew, upgrades.fuelRefinery))
    }

    @Test
    fun fuelRefineryDoesNotChangeOre() {
        val upgrades = bought(Upgrade.FUEL_REFINERY, ore = 80).upgrades
        val planet = Planet(Resource.ORE, 3)
        assertEquals(67, CargoAndTime.hazardCargo(planet, radiation, Action.PROCEED, crew, upgrades.fuelRefinery))
    }

    @Test
    fun notEnoughOreIsRefused() {
        val result = Upgrades().buy(Upgrade.SHUTTLE_BAY, ore = 99, tutorialComplete = true)
        assertIs<Result.Error<UpgradeError>>(result)
        assertEquals(UpgradeError.NotEnoughOre(Upgrade.SHUTTLE_BAY, 100, 99), result.error)
    }

    @Test
    fun aModuleIsBoughtOnce() {
        val upgrades = bought(Upgrade.MEDBAY, ore = 80).upgrades
        val result = upgrades.buy(Upgrade.MEDBAY, ore = 200, tutorialComplete = true)
        assertIs<Result.Error<UpgradeError>>(result)
        assertEquals(UpgradeError.AlreadyOwned(Upgrade.MEDBAY), result.error)
    }

    @Test
    fun upgradesAreLockedDuringTheTutorial() {
        val result = Upgrades().buy(Upgrade.FUEL_REFINERY, ore = 500, tutorialComplete = false)
        assertIs<Result.Error<UpgradeError>>(result)
        assertEquals(UpgradeError.TutorialNotComplete, result.error)
        assertTrue(Upgrades().affordable(500, tutorialComplete = false).isEmpty())
    }

    @Test
    fun firstUpgradeIsAChoice() {
        assertEquals(listOf(Upgrade.FUEL_REFINERY, Upgrade.MEDBAY), Upgrades().affordable(80, tutorialComplete = true))
        assertEquals(Upgrade.entries.toList(), Upgrades().affordable(100, tutorialComplete = true))
        val afterRefinery = bought(Upgrade.FUEL_REFINERY, ore = 100)
        assertEquals(20, afterRefinery.oreLeft)
        assertTrue(afterRefinery.upgrades.affordable(afterRefinery.oreLeft, tutorialComplete = true).isEmpty())
    }

    @Test
    fun allThreeCanBeOwned() {
        var upgrades = Upgrades()
        var ore = 260
        for (u in Upgrade.entries) {
            val p = bought(u, ore, upgrades)
            upgrades = p.upgrades
            ore = p.oreLeft
        }
        assertEquals(0, ore)
        assertEquals(3, upgrades.shuttleSlots)
        assertTrue(upgrades.fuelRefinery)
        assertEquals(60L, upgrades.injuryShipMinutes)
    }
}
