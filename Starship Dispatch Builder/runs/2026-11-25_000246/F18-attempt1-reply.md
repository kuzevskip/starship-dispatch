# F18, attempt 1: reply

## Summary

Added SectorGenerator (GDD A.6): planets drawn within each sector's danger range, the fuel guarantee for the first 4 planets (at least 2 fuel planets totalling 1.5x the next jump, e.g. 188 in Sector 1), Deep Scans of 2 planets with at least one fuel, and hazard selection following rules 1-4 in priority order, with a per-sector HazardCycle so no hazard repeats until all 12 have appeared. Supporting types HazardCycle, GeneratedPlanet, GeneratedPlanets and HazardSelectionCrew carry the inputs and results. SectorGeneratorTest covers the worked fuel numbers, the danger ranges, the hazard cycle, the strong-memory and injured/Distrust rules, and which rule wins when they conflict.

## Questions for the developer

- A.6/2.5: how many planets does a sector offer at the start? The generator takes the count as a parameter and requires at least 4.
- A.6/2.5: how are a planet's danger and resource chosen within the sector's range? The generator draws both uniformly at random.
- A.6 fuel guarantee: in Sector 1, two fuel planets can give at most 90+90 = 180 < 187.5, so a third fuel planet is always needed. When the random draw falls short, the generator turns ore planets among the first 4 into fuel planets first, then raises the lowest-danger fuel planet's danger. Is that the intended way to meet the guarantee?
- A.6 hazards: when the rules conflict (a Deep Scan's few hazard slots, or a required category whose hazards have all appeared in this cycle), is the numbered order a priority (rule 1 over 2 over 3), as implemented?
- A.6 rule 3: a Medic counters no hazard category. Should an injured Medic, or one in a Distrust pair, ask for nothing (as implemented), or for something else?
- A.6 rule 1: when all 12 hazards have appeared partway through choosing a batch, the new cycle can repeat a hazard, possibly on the same planet. Should a planet's two hazards always differ?
- A.6 rule 2: when there are fewer hazard slots than required categories, which crew member's memories should win? The generator picks at random.
- A.6: does Sector 1's generation include or replace the 2 tutorial missions (A.9)? The generator doesn't treat them specially.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorGenerator.kt

```kotlin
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
 * The GDD doesn't say how many planets a sector offers, so the caller passes the count. Danger and resource are
 * drawn uniformly; when the first 4 planets fall short of the fuel guarantee, ore planets among them become fuel
 * planets (keeping their danger), then the lowest-danger fuel planet's danger is raised, until it is met.
 */
object SectorGenerator {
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

    /** A new sector: [planetCount] planets with their hazards; the sector's hazard cycle starts empty (A.6). */
    fun generateSector(sector: Int, planetCount: Int, crew: HazardSelectionCrew, random: Random): GeneratedPlanets =
        withHazards(sector, generatePlanets(sector, planetCount, random), HazardCycle(), crew, random)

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
            val pool = Hazards.all.filter { it !in appeared }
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
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorGeneratorTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SectorGeneratorTest {

    private val seeds = 0 until 200
    private val noCrew = HazardSelectionCrew(emptyList())

    private fun record(member: CrewMember, log: CrewMemoryLog = CrewMemoryLog()) = CrewRecord(member, log)

    private val okafor = record(StartingCrew.okafor, CrewMemoryLog.starting(StartingCrew.okafor))

    @Test
    fun fuelGuaranteeMinimumIsOneAndAHalfTimesTheNextJump() {
        assertEquals(188, SectorGenerator.fuelGuaranteeMinimum(1)) // 1.5 x 125 = 187.5
        assertEquals(225, SectorGenerator.fuelGuaranteeMinimum(2)) // 1.5 x 150
        assertEquals(263, SectorGenerator.fuelGuaranteeMinimum(3)) // 1.5 x 175 = 262.5
        assertEquals(300, SectorGenerator.fuelGuaranteeMinimum(4)) // 1.5 x 200
    }

    @Test
    fun twoThreeStarFuelPlanetsFallShortInSectorOne() {
        val two = listOf(Planet(Resource.FUEL, 3), Planet(Resource.FUEL, 3), Planet(Resource.ORE, 3), Planet(Resource.ORE, 3))
        assertFalse(SectorGenerator.meetsFuelGuarantee(1, two)) // 180 < 187.5
        val three = listOf(Planet(Resource.FUEL, 3), Planet(Resource.FUEL, 3), Planet(Resource.FUEL, 1), Planet(Resource.ORE, 3))
        assertTrue(SectorGenerator.meetsFuelGuarantee(1, three)) // 200
    }

    @Test
    fun fuelGuaranteeNeedsTwoFuelPlanetsAmongTheFirstFour() {
        val sector2 = listOf(Planet(Resource.FUEL, 4), Planet(Resource.FUEL, 3), Planet(Resource.ORE, 2), Planet(Resource.ORE, 2))
        assertTrue(SectorGenerator.meetsFuelGuarantee(2, sector2)) // 240 >= 225
        val short = listOf(Planet(Resource.FUEL, 4), Planet(Resource.FUEL, 2), Planet(Resource.ORE, 2), Planet(Resource.ORE, 2))
        assertFalse(SectorGenerator.meetsFuelGuarantee(2, short)) // 190
        val oneFuel = listOf(Planet(Resource.FUEL, 5), Planet(Resource.ORE, 5), Planet(Resource.ORE, 5), Planet(Resource.ORE, 5))
        assertFalse(SectorGenerator.meetsFuelGuarantee(3, oneFuel)) // 240 is enough fuel, but only one planet
        val fifth = listOf(
            Planet(Resource.FUEL, 5), Planet(Resource.ORE, 5), Planet(Resource.ORE, 5), Planet(Resource.ORE, 5),
            Planet(Resource.FUEL, 5),
        )
        assertFalse(SectorGenerator.meetsFuelGuarantee(3, fifth))
    }

    @Test
    fun generatedSectorsMeetTheFuelGuaranteeAndDangerRange() {
        for (sector in 1..4) for (seed in seeds) {
            val planets = SectorGenerator.generatePlanets(sector, 5, Random(seed))
            assertEquals(5, planets.size)
            assertTrue(SectorGenerator.meetsFuelGuarantee(sector, planets), "sector $sector seed $seed: $planets")
            planets.forEach { assertTrue(PlanetTable.isDangerAllowed(sector, it.danger)) }
        }
    }

    @Test
    fun aSectorOffersAtLeastFourPlanets() {
        assertFailsWith<IllegalArgumentException> { SectorGenerator.generatePlanets(1, 3, Random(1)) }
    }

    @Test
    fun sectorFiveHasNoPlanetsToGenerate() {
        assertFailsWith<IllegalArgumentException> { SectorGenerator.generateSector(5, 4, noCrew, Random(1)) }
    }

    @Test
    fun deepScanRevealsTwoPlanetsWithAtLeastOneFuel() {
        for (sector in 1..4) for (seed in seeds) {
            val result = SectorGenerator.deepScan(sector, HazardCycle(), noCrew, Random(seed))
            assertEquals(2, result.planets.size)
            assertTrue(result.planets.any { it.planet.resource == Resource.FUEL })
            result.planets.forEach { assertTrue(PlanetTable.isDangerAllowed(sector, it.planet.danger)) }
        }
    }

    @Test
    fun eachPlanetHasItsTableHazardCount() {
        for (seed in seeds) {
            SectorGenerator.generateSector(2, 6, noCrew, Random(seed)).planets.forEach {
                assertEquals(PlanetTable.hazardCount(it.planet), it.hazards.size)
            }
        }
    }

    @Test
    fun twelveHazardSlotsUseAllTwelveHazardsOnce() {
        for (seed in seeds) {
            val result = SectorGenerator.generateSector(3, 6, noCrew, Random(seed))
            val hazards = result.planets.flatMap { it.hazards }
            assertEquals(12, hazards.size)
            assertEquals(Hazards.all.toSet(), hazards.toSet())
            assertEquals(HazardCycle(), result.hazardCycle)
        }
    }

    @Test
    fun deepScanContinuesTheSectorsHazardCycle() {
        for (seed in seeds) {
            val random = Random(seed)
            val sector = SectorGenerator.generateSector(3, 4, noCrew, random)
            val first = sector.planets.flatMap { it.hazards }
            assertEquals(8, first.toSet().size)
            assertEquals(first.toSet(), sector.hazardCycle.appeared)
            val scan = SectorGenerator.deepScan(3, sector.hazardCycle, noCrew, random)
            val second = scan.planets.flatMap { it.hazards }
            assertEquals(Hazards.all.toSet() - first.toSet(), second.toSet())
            assertEquals(HazardCycle(), scan.hazardCycle)
        }
    }

    @Test
    fun aNewCycleStartsOnceAllTwelveHaveAppeared() {
        val cycle = HazardCycle((Hazards.all - Hazards.richDeepVein - Hazards.caveIn).toSet())
        for (seed in seeds) {
            val scan = SectorGenerator.deepScan(3, cycle, noCrew, Random(seed))
            val hazards = scan.planets.flatMap { it.hazards }
            assertEquals(4, hazards.size)
            val rest = hazards.toMutableList()
            assertTrue(rest.remove(Hazards.richDeepVein))
            assertTrue(rest.remove(Hazards.caveIn))
            assertEquals(2, rest.toSet().size)
            assertEquals(rest.toSet(), scan.hazardCycle.appeared)
        }
    }

    @Test
    fun okaforsBackstoryAsksForAStructuralHazardThroughSectorTwo() {
        val crew = HazardSelectionCrew(listOf(okafor))
        assertEquals(listOf(HazardCategory.STRUCTURAL), SectorGenerator.memoryCategories(1, crew))
        assertEquals(listOf(HazardCategory.STRUCTURAL), SectorGenerator.memoryCategories(2, crew))
        assertEquals(emptyList(), SectorGenerator.memoryCategories(3, crew))
        for (seed in seeds) {
            val planets = SectorGenerator.generateSector(1, 4, crew, Random(seed)).planets
            assertTrue(planets.any { p -> p.hazards.any { it.category == HazardCategory.STRUCTURAL } }, "seed $seed")
        }
    }

    @Test
    fun injuredEngineerGetsAStructuralFirstHazard() {
        val crew = HazardSelectionCrew(
            listOf(record(StartingCrew.vasquez), record(StartingCrew.lin)),
            injured = setOf("Vasquez"),
        )
        assertEquals(listOf(HazardCategory.STRUCTURAL), SectorGenerator.counterCategories(crew))
        for (seed in seeds) {
            val planets = SectorGenerator.generateSector(2, 5, crew, Random(seed)).planets
            assertTrue(planets.any { it.firstHazard.category == HazardCategory.STRUCTURAL }, "seed $seed")
        }
    }

    @Test
    fun distrustPairGetsFirstHazardsTheirClassesCounter() {
        val crew = HazardSelectionCrew(
            listOf(okafor, record(StartingCrew.reyes), record(StartingCrew.lin)),
            relationships = Relationships(mapOf("Okafor" to mapOf("Reyes" to -2))),
        )
        assertEquals(
            setOf(HazardCategory.FAUNA, HazardCategory.ENVIRONMENTAL),
            SectorGenerator.counterCategories(crew).toSet(),
        )
        for (seed in seeds) {
            val firsts = SectorGenerator.generateSector(3, 4, crew, Random(seed)).planets.map { it.firstHazard.category }
            assertTrue(HazardCategory.FAUNA in firsts, "seed $seed")
            assertTrue(HazardCategory.ENVIRONMENTAL in firsts, "seed $seed")
        }
    }

    @Test
    fun strainedPairAsksForNothing() {
        val crew = HazardSelectionCrew(
            listOf(record(StartingCrew.reyes), record(StartingCrew.vasquez)),
            relationships = Relationships(mapOf("Vasquez" to mapOf("Reyes" to -1))),
        )
        assertEquals(emptyList(), SectorGenerator.counterCategories(crew))
    }

    @Test
    fun injuredMedicHasNoCounterCategory() {
        val crew = HazardSelectionCrew(listOf(record(StartingCrew.lin)), injured = setOf("Lin"))
        assertEquals(emptyList(), SectorGenerator.counterCategories(crew))
    }

    @Test
    fun noRepeatComesBeforeAMemorysCategory() {
        val crew = HazardSelectionCrew(listOf(okafor))
        val cycle = HazardCycle(Hazards.inCategory(HazardCategory.STRUCTURAL).toSet())
        for (seed in seeds) {
            val hazards = SectorGenerator.deepScan(1, cycle, crew, Random(seed)).planets.flatMap { it.hazards }
            assertTrue(hazards.none { it.category == HazardCategory.STRUCTURAL }, "seed $seed")
            assertEquals(hazards.size, hazards.toSet().size)
        }
    }

    @Test
    fun memoriesComeBeforeCountersWhenHazardsAreScarce() {
        val linMemory = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, Hazards.swarmNest, "Vasquez")
        val crew = HazardSelectionCrew(
            listOf(okafor, record(StartingCrew.lin, CrewMemoryLog(listOf(linMemory))), record(StartingCrew.reyes)),
            injured = setOf("Reyes"),
        )
        val planets = listOf(Planet(Resource.FUEL, 1), Planet(Resource.ORE, 1))
        for (seed in seeds) {
            val result = SectorGenerator.withHazards(1, planets, HazardCycle(), crew, Random(seed))
            assertEquals(
                setOf(HazardCategory.STRUCTURAL, HazardCategory.FAUNA),
                result.planets.map { it.firstHazard.category }.toSet(),
            )
        }
    }
}
```