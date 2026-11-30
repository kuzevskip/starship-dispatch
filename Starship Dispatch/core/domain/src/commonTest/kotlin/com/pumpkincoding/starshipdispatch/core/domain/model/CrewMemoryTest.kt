package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD A.7 Memory Types, 3.3 Crew Memory, 2.6 Memory and Backstory. */
class CrewMemoryTest {
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)

    private fun normal(sector: Int, crewmate: String) =
        CrewMemory.formed(MemoryType.OVERRULED_BY, sector, crewmate = crewmate)

    private fun strong(sector: Int, crewmate: String) =
        CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, sector, swarmNest, crewmate)

    @Test
    fun typeStrengthsMatchA7() {
        val strongTypes = MemoryType.entries.filter { it.formsStrong }.toSet()
        assertEquals(
            setOf(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE),
            strongTypes,
        )
        assertEquals(7, MemoryType.entries.size)
    }

    @Test
    fun strongMemoryStaysStrongThroughTheNextSectorThenFades() {
        val memory = strong(sector = 3, crewmate = "Reyes")
        assertEquals(4, memory.strongThroughSector)
        assertEquals(MemoryStrength.STRONG, memory.strength(3))
        assertEquals(MemoryStrength.STRONG, memory.strength(4))
        assertEquals(MemoryStrength.NORMAL, memory.strength(5))
    }

    @Test
    fun normalMemoryIsNeverStrong() {
        val memory = normal(sector = 2, crewmate = "Okafor")
        assertNull(memory.strongThroughSector)
        assertEquals(MemoryStrength.NORMAL, memory.strength(2))
    }

    @Test
    fun crewmateDied_appliesAtSameCategoryWithCrewmateAboard() {
        val memory = strong(sector = 1, crewmate = "Reyes")
        val otherFauna = Hazard("Territorial beast", HazardCategory.FAUNA)
        assertTrue(memory.appliesTo(1, otherFauna, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(memory.appliesTo(1, acidStorm, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(memory.appliesTo(1, otherFauna, Order.YOUR_CALL, crewmateAboard = false))
    }

    @Test
    fun strongMemoryStopsApplyingOnceFaded() {
        val memory = strong(sector = 1, crewmate = "Reyes")
        assertTrue(memory.appliesTo(2, swarmNest, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(memory.appliesTo(3, swarmNest, Order.YOUR_CALL, crewmateAboard = true))
    }

    @Test
    fun disobedience_appliesOnlyUnderBringItHomeOrNobodyGetsHurt() {
        val memory = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 2, acidStorm, "Lin")
        assertTrue(memory.appliesTo(2, caveIn, Order.BRING_IT_HOME, crewmateAboard = false))
        assertTrue(memory.appliesTo(2, caveIn, Order.NOBODY_GETS_HURT, crewmateAboard = true))
        assertFalse(memory.appliesTo(2, caveIn, Order.YOUR_CALL, crewmateAboard = true))
    }

    @Test
    fun normalMemoriesNeverApply() {
        for (type in MemoryType.entries.filter { !it.formsStrong }) {
            val memory = CrewMemory.formed(type, 1, swarmNest, "Okafor")
            assertFalse(memory.appliesTo(1, swarmNest, Order.BRING_IT_HOME, crewmateAboard = true))
        }
    }

    @Test
    fun crewmateDiedRequiresHazardAndCrewmate() {
        assertFailsWith<IllegalArgumentException> {
            CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, hazard = null, crewmate = "Reyes")
        }
        assertFailsWith<IllegalArgumentException> {
            CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, hazard = caveIn, crewmate = null)
        }
    }

    @Test
    fun okaforBackstory_tomasAtCaveIn_strongThroughSector2() {
        val log = CrewMemoryLog.starting(StartingCrew.okafor)
        assertEquals(1, log.memories.size)
        val tomas = log.memories.single()
        assertEquals(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, tomas.type)
        assertEquals("Tomas", tomas.crewmate)
        assertEquals(0, tomas.sector)   // GDD B.2: formed before the run
        assertEquals(HazardCategory.STRUCTURAL, tomas.hazard?.category)
        assertEquals(MemoryStrength.STRONG, tomas.strength(1))
        assertEquals(MemoryStrength.STRONG, tomas.strength(2))
        assertEquals(MemoryStrength.NORMAL, tomas.strength(3))
    }

    @Test
    fun okaforBackstory_appliesAtStructuralWithCrewmateOnly() {
        val tomas = Backstory.okaforTomas
        val otherStructural = Hazard("Collapsing shaft", HazardCategory.STRUCTURAL)
        assertTrue(tomas.appliesTo(1, otherStructural, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(tomas.appliesTo(1, swarmNest, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(tomas.appliesTo(1, caveIn, Order.YOUR_CALL, crewmateAboard = false))
        assertFalse(tomas.appliesTo(3, caveIn, Order.YOUR_CALL, crewmateAboard = true))
    }

    @Test
    fun othersStartWithNoMemories() {
        for (member in listOf(StartingCrew.reyes, StartingCrew.lin, StartingCrew.vasquez)) {
            assertTrue(CrewMemoryLog.starting(member).memories.isEmpty())
        }
    }

    @Test
    fun addBelowLimitAppends() {
        val log = CrewMemoryLog().add(normal(1, "A"), 1).add(strong(1, "B"), 1)
        assertEquals(listOf("A", "B"), log.memories.map { it.crewmate })
    }

    @Test
    fun fullList_removesOldestNormalMemory() {
        var log = CrewMemoryLog()
        log = log.add(strong(1, "S1"), 1)
        log = log.add(normal(1, "N1"), 1)
        log = log.add(strong(1, "S2"), 1)
        log = log.add(normal(1, "N2"), 1)
        log = log.add(normal(1, "N3"), 1)
        log = log.add(normal(1, "New"), 1)
        assertEquals(CrewMemoryLog.LIMIT, log.memories.size)
        assertEquals(listOf("S1", "S2", "N2", "N3", "New"), log.memories.map { it.crewmate })
    }

    @Test
    fun fullOfStrongMemories_newNormalIsNotKept() {
        var log = CrewMemoryLog()
        for (i in 1..5) log = log.add(strong(1, "S$i"), 1)
        log = log.add(normal(1, "New"), 1)
        assertEquals(listOf("S1", "S2", "S3", "S4", "S5"), log.memories.map { it.crewmate })
    }

    @Test
    fun fullOfStrongMemories_newStrongReplacesOldestStrong() {
        var log = CrewMemoryLog()
        for (i in 1..5) log = log.add(strong(1, "S$i"), 1)
        log = log.add(strong(1, "New"), 1)
        assertEquals(listOf("S2", "S3", "S4", "S5", "New"), log.memories.map { it.crewmate })
    }

    @Test
    fun fadedStrongMemoryIsRemovedAsNormal() {
        var log = CrewMemoryLog()
        log = log.add(strong(3, "Recent"), 3)
        log = log.add(strong(1, "Faded"), 3)
        for (i in 1..3) log = log.add(strong(3, "S$i"), 3)
        log = log.add(strong(3, "New"), 3)
        assertEquals(listOf("Recent", "S1", "S2", "S3", "New"), log.memories.map { it.crewmate })
    }

    @Test
    fun okaforBackstoryIsKeptWhileStrong() {
        var log = CrewMemoryLog.starting(StartingCrew.okafor)
        for (i in 1..5) log = log.add(normal(1, "N$i"), 1)
        assertTrue(Backstory.okaforTomas in log.memories)
    }

    @Test
    fun jsonFieldNamesFollowB2() {
        val json = Json.encodeToString(CrewMemory.serializer(), strong(sector = 3, crewmate = "Reyes"))
        assertTrue("\"strongThroughSector\":4" in json, json)
        assertTrue("\"type\":\"CREWMATE_DIED_AFTER_MY_DECISION\"" in json, json)
        assertTrue("\"sector\":3" in json, json)
    }

    @Test
    fun logRejectsMoreThanFive() {
        assertFailsWith<IllegalArgumentException> {
            CrewMemoryLog(List(6) { normal(1, "N$it") })
        }
    }

    @Test
    fun applyingFiltersStrongApplicableMemories() {
        val log = CrewMemoryLog.starting(StartingCrew.okafor).add(normal(1, "Lin"), 1)
        assertEquals(listOf(Backstory.okaforTomas), log.applying(1, caveIn, Order.YOUR_CALL, crewmateAboard = true))
        assertTrue(log.applying(1, swarmNest, Order.YOUR_CALL, crewmateAboard = true).isEmpty())
    }
}
