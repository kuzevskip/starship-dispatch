package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * The hazards that have appeared in a sector's current cycle (GDD A.6 rule 1: no hazard repeats in a sector until
 * all 12 have appeared there). Once all 12 have appeared the cycle starts over, so a full cycle is stored empty.
 */
@Serializable
data class HazardCycle(
    val appeared: Set<Hazard> = emptySet(),
) {
    init {
        require(appeared.all { it in Hazards.all }) { "Only the game's 12 hazards can appear, had $appeared" }
        require(appeared.size < Hazards.COUNT) { "Once all ${Hazards.COUNT} hazards have appeared the cycle starts over" }
    }
}

/** A planet offered in a sector and its hazards, in the order the crew meet them (GDD 2.5, A.6). */
@Serializable
data class GeneratedPlanet(
    val planet: Planet,
    val hazards: List<Hazard>,
) {
    init {
        require(hazards.size == PlanetTable.hazardCount(planet)) {
            "A ${planet.danger}-star planet has ${PlanetTable.hazardCount(planet)} hazards, had ${hazards.size}"
        }
    }

    /** The hazard whose category the planet card shows (2.5). */
    val firstHazard: Hazard get() = hazards.first()
}

/** Planets generated for a sector or a Deep Scan, and the sector's hazard cycle afterwards (A.6). */
data class GeneratedPlanets(
    val planets: List<GeneratedPlanet>,
    val hazardCycle: HazardCycle,
)

/**
 * The crew aboard Wayfarer when hazards are chosen (A.6 rules 2 and 3).
 *
 * @param crew the living crew members and their memories.
 * @param injured the names of the crew members currently injured.
 * @param relationships the applied relationships, which decide who is in a Distrust pair (A.4).
 */
data class HazardSelectionCrew(
    val crew: List<CrewRecord>,
    val injured: Set<String> = emptySet(),
    val relationships: Relationships = Relationships(),
) {
    init {
        val names = crew.map { it.member.name }
        require(names.toSet().size == names.size) { "A crew member is listed once" }
        injured.forEach { require(it in names) { "Injured crew member $it isn't among the living crew" } }
    }
}

/**
 * Sector generation: planets, the fuel guarantee, and hazard selection. GDD A.6 (with 2.5, 2.7, 2.10).
 *
 * - Danger by sector: Sector 1: 1-3 stars, Sector 2: 2-4, Sectors 3-4: 3-5 ([PlanetTable.dangerRange]).
 * - Fuel guarantee: each sector's first 4 planets include at least 2 fuel planets whose combined listed fuel is at
 *   least 1.5x the next jump cost. Each Deep Scan reveals 2 planets, at least one of them fuel.
 * - Hazards, for a sector or a Deep Scan, rules in priority order:
 *   1. no hazard repeats in a sector until all 12 have appeared there;
 *   2. for each strong memory a living crew member holds, at least one planet has a hazard of its category;
 *   3. if a crew member is injured or in a Distrust pair, at least one planet's first hazard is countered by their
 *      class;
 *   4. all other hazards are random.
 *   A lower rule is met only as far as the higher ones allow.
 *
 * A sector offers 4 planets (2.1, 2.4); Deep Scans add 2 at a time. Danger and resource are drawn uniformly
 * within the sector's range; when the first 4 planets fall short of the fuel guarantee, ore planets among them
 * become fuel planets (keeping their danger), then the lowest-danger fuel planet's danger is raised, until it is met
 * (GDD v1.5 A.6; Sector 1 always ends up with at least 3 fuel planets). No hazard appears twice in one batch, so a
 * planet's two hazards always differ (v1.5 A.6).
 */
object SectorGenerator {
    /** A sector offers 4 planets (2.1, 2.4). */
    const val SECTOR_PLANETS = 4

    /** The fuel guarantee covers each sector's first 4 planets (A.6). */
    const val GUARANTEED_PLANETS = 4

    /** At least 2 fuel planets among them (A.6). */
    const val MIN_FUEL_PLANETS = 2

    /** Their combined listed fuel is at least 1.5x (150%) the next jump cost (A.6). */
    const val FUEL_GUARANTEE_PERCENT = 150

    /** Each Deep Scan reveals 2 planets (A.6). */
    const val DEEP_SCAN_PLANETS = 2

    /** At least one of them fuel (A.6). */
    const val DEEP_SCAN_MIN_FUEL_PLANETS = 1

    private const val PERCENT = 100

    /** The least combined listed fuel the first 4 planets of [sector] offer: 1.5x the next jump cost, rounded up. */
    fun fuelGuaranteeMinimum(sector: Int): Int {
        val cost = Jump.fuelCost(sector)
            ?: throw IllegalArgumentException("There is no jump out of Sector $sector, so no fuel guarantee")
        return (cost * FUEL_GUARANTEE_PERCENT + PERCENT - 1) / PERCENT
    }

    /** Whether [planets] (in offer order) meet [sector]'s fuel guarantee (A.6). */
    fun meetsFuelGuarantee(sector: Int, planets: List<Planet>): Boolean {
        val fuel = planets.take(GUARANTEED_PLANETS).filter { it.resource == Resource.FUEL }
        return fuel.size >= MIN_FUEL_PLANETS && fuel.sumOf { PlanetTable.reward(it) } >= fuelGuaranteeMinimum(sector)
    }

    /** The planets of [sector], [count] of them (at least 4), meeting the fuel guarantee (A.6). */
    fun generatePlanets(sector: Int, count: Int, random: Random): List<Planet> {
        val range = dangerRangeOf(sector)
        require(count >= GUARANTEED_PLANETS) { "A sector offers at least $GUARANTEED_PLANETS planets, asked for $count" }
        val planets = MutableList(count) { randomPlanet(range, random) }
        val first = 0 until GUARANTEED_PLANETS
        while (!meetsFuelGuarantee(sector, planets)) {
            val ore = first.filter { planets[it].resource == Resource.ORE }
            if (ore.isNotEmpty()) {
                val i = ore.random(random)
                planets[i] = planets[i].copy(resource = Resource.FUEL)
                continue
            }
            val raisable = first.filter { planets[it].danger < range.last }
            check(raisable.isNotEmpty()) { "Sector $sector can't meet its fuel guarantee" }
            val lowest = raisable.minOf { planets[it].danger }
            val i = raisable.filter { planets[it].danger == lowest }.random(random)
            planets[i] = planets[i].copy(danger = planets[i].danger + 1)
        }
        return planets
    }

    /** The 2 planets a Deep Scan reveals in [sector], at least one of them fuel (A.6). */
    fun deepScanPlanets(sector: Int, random: Random): List<Planet> {
        val range = dangerRangeOf(sector)
        val planets = MutableList(DEEP_SCAN_PLANETS) { randomPlanet(range, random) }
        if (planets.count { it.resource == Resource.FUEL } < DEEP_SCAN_MIN_FUEL_PLANETS) {
            val i = planets.indices.random(random)
            planets[i] = planets[i].copy(resource = Resource.FUEL)
        }
        return planets
    }

    /** A new sector: its 4 planets with their hazards; the sector's hazard cycle starts empty (2.1, A.6). */
    fun generateSector(sector: Int, crew: HazardSelectionCrew, random: Random): GeneratedPlanets =
        withHazards(sector, generatePlanets(sector, SECTOR_PLANETS, random), HazardCycle(), crew, random)

    /** A Deep Scan in [sector]: 2 planets with their hazards, continuing the sector's hazard [cycle] (A.6). */
    fun deepScan(sector: Int, cycle: HazardCycle, crew: HazardSelectionCrew, random: Random): GeneratedPlanets =
        withHazards(sector, deepScanPlanets(sector, random), cycle, crew, random)

    /** The categories rule 2 asks for: one per strong memory (in [sector]) held by a living crew member (A.6, A.7). */
    fun memoryCategories(sector: Int, crew: HazardSelectionCrew): List<HazardCategory> =
        crew.crew.flatMap { it.memories.memories }
            .filter { it.isStrong(sector) }
            .mapNotNull { it.hazard?.category }
            .distinct()

    /** The categories rule 3 asks for as a first hazard: those countered by injured or Distrust crew members (A.6). */
    fun counterCategories(crew: HazardSelectionCrew): List<HazardCategory> {
        val names = crew.crew.map { it.member.name }
        return crew.crew
            .filter { record ->
                val name = record.member.name
                name in crew.injured || names.any { it != name && crew.relationships.refuseToFlyTogether(name, it) }
            }
            .mapNotNull { it.member.crewClass.counters }
            .distinct()
    }

    /** Chooses the hazards of [planets] in [sector], continuing the hazard [cycle] (A.6 rules 1-4). */
    fun withHazards(
        sector: Int,
        planets: List<Planet>,
        cycle: HazardCycle,
        crew: HazardSelectionCrew,
        random: Random,
    ): GeneratedPlanets {
        val range = dangerRangeOf(sector)
        require(planets.isNotEmpty()) { "Hazards are chosen for at least one planet" }
        planets.forEach { require(it.danger in range) { "Sector $sector offers $range-star planets, not ${it.danger}" } }
        val counts = planets.map { PlanetTable.hazardCount(it) }

        // Rule 3 needs first hazards: at most one category per planet.
        val firstHazardNeeds = counterCategories(crew).shuffled(random).take(planets.size)
        val memoryNeeds = memoryCategories(sector, crew).shuffled(random)
        // Rule 2 before rule 3; categories both rules ask for come first, so one hazard can meet both.
        val required = memoryNeeds.filter { it in firstHazardNeeds } +
            memoryNeeds.filter { it !in firstHazardNeeds } +
            firstHazardNeeds.filter { it !in memoryNeeds }

        val (chosen, nextCycle) = chooseHazards(counts.sum(), cycle, required, random)

        val bag = chosen.shuffled(random).toMutableList()
        val slots = counts.map { arrayOfNulls<Hazard>(it) }
        val freeFirst = planets.indices.shuffled(random).toMutableList()
        for (category in firstHazardNeeds) {
            if (freeFirst.isEmpty()) break
            val hazard = bag.firstOrNull { it.category == category } ?: continue
            bag.remove(hazard)
            slots[freeFirst.removeAt(0)][0] = hazard
        }
        val generated = planets.mapIndexed { i, planet ->
            GeneratedPlanet(planet, slots[i].map { it ?: bag.removeAt(0) })
        }
        check(bag.isEmpty()) { "Every chosen hazard is placed" }
        return GeneratedPlanets(generated, nextCycle)
    }

    /**
     * Chooses [count] hazards: first from those not yet in [cycle] (rule 1), starting a new cycle once all 12 have
     * appeared; within a draw, one hazard of each [required] category not yet chosen, in order, when available.
     */
    private fun chooseHazards(
        count: Int,
        cycle: HazardCycle,
        required: List<HazardCategory>,
        random: Random,
    ): Pair<List<Hazard>, HazardCycle> {
        val appeared = cycle.appeared.toMutableSet()
        val chosen = mutableListOf<Hazard>()
        var remaining = count
        while (remaining > 0) {
            if (appeared.size == Hazards.COUNT) appeared.clear()
            // Never twice in one batch, even across a new cycle (GDD v1.5 A.6); a batch is at most 8 of the 12.
            val pool = Hazards.all.filter { it !in appeared && it !in chosen }
            val picked: List<Hazard> = if (remaining >= pool.size) {
                pool
            } else {
                val picks = mutableListOf<Hazard>()
                for (category in required) {
                    if (picks.size == remaining) break
                    if ((chosen + picks).any { it.category == category }) continue
                    pool.filter { it.category == category && it !in picks }.randomOrNull(random)?.let { picks += it }
                }
                picks + pool.filter { it !in picks }.shuffled(random).take(remaining - picks.size)
            }
            chosen += picked
            appeared += picked
            remaining -= picked.size
        }
        if (appeared.size == Hazards.COUNT) appeared.clear()
        return chosen to HazardCycle(appeared)
    }

    private fun randomPlanet(range: IntRange, random: Random): Planet =
        Planet(Resource.entries.random(random), range.random(random))

    private fun dangerRangeOf(sector: Int): IntRange {
        val range = PlanetTable.dangerRange(sector)
            ?: throw IllegalArgumentException("Sector $sector has no planets to generate")
        require(Jump.fuelCost(sector) != null) { "Sector $sector has no next jump" }
        return range
    }
}
