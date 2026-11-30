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
        assertFailsWith<IllegalArgumentException> { SectorGenerator.generateSector(5, noCrew, Random(1)) }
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
            SectorGenerator.generateSector(2, noCrew, Random(seed)).planets.forEach {
                assertEquals(PlanetTable.hazardCount(it.planet), it.hazards.size)
            }
        }
    }

    @Test
    fun twelveHazardSlotsUseAllTwelveHazardsOnce() {
        for (seed in seeds) {
            val random = Random(seed)
            val result = SectorGenerator.withHazards(3, SectorGenerator.generatePlanets(3, 6, random), HazardCycle(), noCrew, random)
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
            val sector = SectorGenerator.generateSector(3, noCrew, random)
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
            val planets = SectorGenerator.generateSector(1, crew, Random(seed)).planets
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
            val planets = SectorGenerator.generateSector(2, crew, Random(seed)).planets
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
            val firsts = SectorGenerator.generateSector(3, crew, Random(seed)).planets.map { it.firstHazard.category }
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

    @Test
    fun aSectorShowsFourPlanets() {
        // GDD 2.1, 2.4: 4 planets per sector; Deep Scans add 2 at a time.
        for (sector in 1..4) for (seed in seeds) {
            assertEquals(4, SectorGenerator.generateSector(sector, noCrew, Random(seed)).planets.size)
        }
    }

    @Test
    fun sectorOneAlwaysOffersAtLeastThreeFuelPlanets() {
        // GDD v1.5 A.6: two 3-star fuel planets give 180, short of 1.5 x 125.
        for (seed in seeds) {
            val planets = SectorGenerator.generatePlanets(1, 4, Random(seed))
            assertTrue(planets.count { it.resource == Resource.FUEL } >= 3, "seed $seed: $planets")
        }
    }

    @Test
    fun noHazardAppearsTwiceInABatchEvenWhenANewCycleStarts() {
        // GDD v1.5 A.6: 10 of 12 have appeared, and a 3-star Deep Scan needs 4 hazards: the cycle restarts mid-batch.
        val nearlyFull = HazardCycle(Hazards.all.take(10).toSet())
        for (seed in seeds) {
            val scan = SectorGenerator.deepScan(3, nearlyFull, noCrew, Random(seed))
            val hazards = scan.planets.flatMap { it.hazards }
            assertEquals(hazards.size, hazards.toSet().size, "seed $seed: $hazards")
            scan.planets.forEach { assertEquals(2, it.hazards.toSet().size, "seed $seed: ${it.hazards}") }
        }
    }
}
