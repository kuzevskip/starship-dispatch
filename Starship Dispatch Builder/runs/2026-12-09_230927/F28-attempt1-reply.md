# F28, attempt 1: reply

## Summary

Added `Upgrades` (with the `Upgrade` enum, `UpgradeError` and `UpgradePurchase`) in the rules package. It covers GDD 2.12's three modules and ore costs: Shuttle Bay gives 3 shuttle slots, Fuel Refinery provides the flag `CargoAndTime` already uses for +20% fuel (A.8), and Medbay shortens injuries to 60 ship minutes via `HazardResolver.injuryShipMinutes`. Purchases are locked until the tutorial is complete (A.9), and each module can be bought only once. The tests cover 2.12's numbers and the A.8 fuel examples with and without the Refinery. The upgrades are not yet wired into `GameSession` or `RunState`, because `MissionLaunch` and `MissionReturn` weren't visible here.

## Questions for the developer

- 2.12: Can an upgrade be bought while shuttles are out, and if the Shuttle Bay is bought with 2 shuttles out, can a third launch at once?
- 2.12 / A.3: Does buying the Medbay shorten injuries already healing (e.g. halve the remaining time), or only injuries that occur after the purchase?
- 2.12 / A.3 / B.5: Is the Medbay judged at the shuttle's launch (like the Fuel Refinery, A.8) or at its return, when `recoversInShipMinutes` is set?
- 2.12: Is each module a one-time purchase (no repeat or higher levels)? The code assumes once only.
- A.9: Are upgrades available once the storm has reached the ship? A.9's list of blocked actions doesn't mention upgrades.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Upgrades.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.Serializable

/**
 * The ship's upgrade modules and their ore costs. GDD 2.12.
 *
 * | Module | Effect | Cost |
 * |---|---|---|
 * | Shuttle Bay | 3 shuttles at once (start: 2) | 100 ore |
 * | Fuel Refinery | +20% fuel on each hazard's share (A.8) | 80 ore |
 * | Medbay | Injuries heal in 1 hour instead of 2 | 80 ore |
 */
@Serializable
enum class Upgrade(val oreCost: Int) {
    SHUTTLE_BAY(Upgrades.SHUTTLE_BAY_COST),
    FUEL_REFINERY(Upgrades.FUEL_REFINERY_COST),
    MEDBAY(Upgrades.MEDBAY_COST),
}

/** Why an upgrade can't be bought. GDD 2.12, A.9. */
sealed interface UpgradeError : Error {
    /** Upgrades are locked until both tutorial missions are collected (A.9). */
    data object TutorialNotComplete : UpgradeError

    /** The ship already has this module. */
    data class AlreadyOwned(val upgrade: Upgrade) : UpgradeError

    /** The module costs [cost] ore and the ship has only [ore]. */
    data class NotEnoughOre(val upgrade: Upgrade, val cost: Int, val ore: Int) : UpgradeError
}

/** A bought upgrade: the ship's modules afterwards and the ore left. GDD 2.12. */
data class UpgradePurchase(
    val upgrades: Upgrades,
    val oreLeft: Int,
) {
    init {
        require(oreLeft >= 0) { "Ore can't be negative, was $oreLeft" }
    }
}

/**
 * The upgrade modules the ship has bought, and what they change. GDD 2.12, A.8, A.3.
 *
 * The player starts with none (and with no fuel or ore), so the decision is which to buy first (2.12). Upgrades are
 * locked during the tutorial (A.9).
 *
 * - Shuttle Bay: [shuttleSlots] becomes 3 (start: 2).
 * - Fuel Refinery: [fuelRefinery] is passed to [CargoAndTime] for +20% fuel on each hazard's share (A.8). It counts
 *   only for shuttles launched after it was bought (A.8), so the caller fixes it at launch.
 * - Medbay: [injuryShipMinutes] becomes 60 instead of 120 (A.3).
 */
@Serializable
data class Upgrades(
    val owned: Set<Upgrade> = emptySet(),
) {
    fun has(upgrade: Upgrade): Boolean = upgrade in owned

    /** Shuttles that can be out at once: 2 at the start, 3 with the Shuttle Bay (2.12). */
    val shuttleSlots: Int
        get() = if (has(Upgrade.SHUTTLE_BAY)) SHUTTLES_WITH_SHUTTLE_BAY else STARTING_SHUTTLES

    /** Whether the Fuel Refinery adds +20% fuel on each hazard's share (2.12, A.8). */
    val fuelRefinery: Boolean get() = has(Upgrade.FUEL_REFINERY)

    /** Whether the Medbay shortens injuries (2.12). */
    val medbay: Boolean get() = has(Upgrade.MEDBAY)

    /** How long a new injury takes to heal in ship minutes: 120, or 60 with the Medbay (2.12, A.3). */
    val injuryShipMinutes: Long get() = HazardResolver.injuryShipMinutes(medbay)

    /** Why [upgrade] can't be bought with [ore] now, or `null` when it can (2.12, A.9). */
    fun blockedBy(upgrade: Upgrade, ore: Int, tutorialComplete: Boolean): UpgradeError? {
        require(ore >= 0) { "Ore can't be negative, was $ore" }
        return when {
            !tutorialComplete -> UpgradeError.TutorialNotComplete
            has(upgrade) -> UpgradeError.AlreadyOwned(upgrade)
            ore < upgrade.oreCost -> UpgradeError.NotEnoughOre(upgrade, upgrade.oreCost, ore)
            else -> null
        }
    }

    /** The modules not yet bought that [ore] pays for now, in the 2.12 table's order. */
    fun affordable(ore: Int, tutorialComplete: Boolean): List<Upgrade> =
        Upgrade.entries.filter { blockedBy(it, ore, tutorialComplete) == null }

    /** Buys [upgrade] with the ship's [ore] (2.12). */
    fun buy(upgrade: Upgrade, ore: Int, tutorialComplete: Boolean): Result<UpgradePurchase, UpgradeError> {
        blockedBy(upgrade, ore, tutorialComplete)?.let { return Result.Error(it) }
        return Result.Success(UpgradePurchase(Upgrades(owned + upgrade), ore - upgrade.oreCost))
    }

    companion object {
        /** Shuttles at once at the start (2.12). */
        const val STARTING_SHUTTLES = 2

        /** Shuttles at once with the Shuttle Bay (2.12). */
        const val SHUTTLES_WITH_SHUTTLE_BAY = 3

        const val SHUTTLE_BAY_COST = 100
        const val FUEL_REFINERY_COST = 80
        const val MEDBAY_COST = 80
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/UpgradesTest.kt

```kotlin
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
```