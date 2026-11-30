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
