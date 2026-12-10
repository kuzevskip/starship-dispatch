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
