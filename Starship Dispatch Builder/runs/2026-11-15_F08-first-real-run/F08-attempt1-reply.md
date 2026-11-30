# F08, attempt 1: reply

> **Reconstructed** from the Builder's commit 2d0fcb1, which holds the model's files exactly as it wrote them, its summary (commit message) and its questions (BUILDER_STATE.md as the run wrote it, commit dcf772c).

## Summary

Added CrewMemory (structured memory with type, sector, hazard, crewmate and fading sector), MemoryType/MemoryStrength enums, CrewMemoryLog (5-memory limit with oldest-normal-first eviction) and Okafor's Tomas backstory. These cover A.7 types, strengths, applies-when and fading, the 3.3/2.6 limit and the 2.6 backstory. Recording memories after a shuttle returns (A.7 'Recorded for', the 3.3 table) and Crew-screen text lines are not built here.

## Questions for the developer

- A.7/2.6: Okafor's backstory forms before the run. Which sector should its structured 'sector' field hold? It is stored as null for now, with strong-through fixed at Sector 2.
- A.7 'with a crewmate aboard': does this mean any other crew member on the shuttle, or a particular one? It is implemented as any other crew member aboard.
- A.7 Limit: when all 5 memories are strong and the new memory is normal, should the oldest strong memory still be removed, or should the new normal memory be dropped? It is implemented literally: the oldest strong memory is removed.
- 3.3 / Appendix B: what are the JSON field names for a memory in the Crew Agent input? Placeholders are used: type, sector, hazard, crewmate, strong_through_sector. Is strength sent as its own field?
- 3.3: the Crew screen line text is given only by examples ('Reyes died at the swarm nest. I pushed us deeper.', 'Overruled by [leader]', 'Hurt by [leader]'s push', 'Protected by [name]'). What are the exact templates for every type, including INJURED_AT_HAZARD and BIG_HAUL?

## shared/src/commonMain/kotlin/com/starshipdispatch/shared/model/CrewMemory.kt

```kotlin
package com.starshipdispatch.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How strongly a memory drives behavior. Only strong memories can override a trait. GDD 2.6, A.7. */
@Serializable
enum class MemoryStrength {
    @SerialName("strong") STRONG,
    @SerialName("normal") NORMAL,
}

/**
 * The memory types and the strength each one forms with. GDD A.7.
 * Strong memories fade to normal over time (see [CrewMemory.strength]).
 */
@Serializable
enum class MemoryType(val formsStrong: Boolean) {
    CREWMATE_DIED_AFTER_MY_DECISION(formsStrong = true),
    MY_DISOBEDIENCE_HURT_CREWMATE(formsStrong = true),
    HURT_BY_CREWMATE_PUSH(formsStrong = false),
    OVERRULED_BY(formsStrong = false),
    INJURED_AT_HAZARD(formsStrong = false),
    PROTECTED_BY(formsStrong = false),
    BIG_HAUL(formsStrong = false),
}

/**
 * One structured memory (type, strength, sector, hazard and category, crewmate). GDD 3.3, A.7.
 *
 * @param sector the sector where the memory formed; `null` for a backstory memory formed before the run.
 * @param hazard the hazard (name and category) the memory is about, if any.
 * @param crewmate the other crew member the memory is about (the dead crewmate, the leader who overruled,
 *   the protector), if any.
 * @param strongThroughSector the last sector in which the memory is strong; `null` for normal memories.
 */
@Serializable
data class CrewMemory(
    val type: MemoryType,
    val sector: Int?,
    val hazard: Hazard? = null,
    val crewmate: String? = null,
    @SerialName("strong_through_sector") val strongThroughSector: Int? = null,
) {
    init {
        require(sector == null || sector >= 1) { "Sector must be 1 or higher, was $sector" }
        if (type.formsStrong) {
            require(strongThroughSector != null) { "$type is a strong memory and needs a fading sector" }
        } else {
            require(strongThroughSector == null) { "$type is a normal memory and never strong" }
        }
        if (type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION) {
            require(hazard != null) { "$type needs the hazard where the crewmate died" }
            require(crewmate != null) { "$type needs the crewmate who died" }
        }
    }

    /** Strong through the end of [strongThroughSector], normal afterwards. GDD A.7 Fading. */
    fun strength(currentSector: Int): MemoryStrength =
        if (strongThroughSector != null && currentSector <= strongThroughSector) MemoryStrength.STRONG
        else MemoryStrength.NORMAL

    fun isStrong(currentSector: Int): Boolean = strength(currentSector) == MemoryStrength.STRONG

    /**
     * Whether this memory, while strong, applies to the current situation and can make its owner act
     * against their trait. Normal memories never apply. GDD A.7 "Applies when", 2.6 Memory.
     *
     * @param crewmateAboard whether at least one other crew member is aboard with the memory's owner.
     */
    fun appliesTo(currentSector: Int, hazard: Hazard, order: Order, crewmateAboard: Boolean): Boolean {
        if (!isStrong(currentSector)) return false
        return when (type) {
            MemoryType.CREWMATE_DIED_AFTER_MY_DECISION ->
                crewmateAboard && this.hazard?.category == hazard.category
            MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE ->
                order == Order.BRING_IT_HOME || order == Order.NOBODY_GETS_HURT
            else -> false
        }
    }

    companion object {
        /** A strong memory stays strong through the end of the sector after the one where it formed. GDD A.7. */
        const val STRONG_FOR_SECTORS_AFTER_FORMING = 1

        /** Creates a memory formed in [sector], with its fading sector set by the GDD A.7 rule. */
        fun formed(type: MemoryType, sector: Int, hazard: Hazard? = null, crewmate: String? = null): CrewMemory =
            CrewMemory(
                type = type,
                sector = sector,
                hazard = hazard,
                crewmate = crewmate,
                strongThroughSector = if (type.formsStrong) sector + STRONG_FOR_SECTORS_AFTER_FORMING else null,
            )
    }
}

/**
 * A crew member's memories, oldest first, at most [LIMIT]. GDD A.7 Limit, 3.3, 2.6.
 */
@Serializable
data class CrewMemoryLog(
    val memories: List<CrewMemory> = emptyList(),
) {
    init {
        require(memories.size <= LIMIT) { "A crew member keeps at most $LIMIT memories, had ${memories.size}" }
    }

    /**
     * Adds [memory]. When the list is full, the oldest normal memory is removed; if all are strong,
     * the oldest strong one is. Strength is judged in [currentSector]. GDD A.7 Limit.
     */
    fun add(memory: CrewMemory, currentSector: Int): CrewMemoryLog {
        if (memories.size < LIMIT) return CrewMemoryLog(memories + memory)
        val oldestNormal = memories.indexOfFirst { !it.isStrong(currentSector) }
        val removeAt = if (oldestNormal >= 0) oldestNormal else 0
        return CrewMemoryLog(memories.filterIndexed { i, _ -> i != removeAt } + memory)
    }

    /** The strong memories that apply to this situation. GDD A.7. */
    fun applying(currentSector: Int, hazard: Hazard, order: Order, crewmateAboard: Boolean): List<CrewMemory> =
        memories.filter { it.appliesTo(currentSector, hazard, order, crewmateAboard) }

    companion object {
        const val LIMIT = 5

        /** The log a crew member starts the run with (Okafor's backstory). GDD 2.6 Backstory. */
        fun starting(member: CrewMember): CrewMemoryLog = CrewMemoryLog(Backstory.forCrew(member))
    }
}

/** Backstory memories present at the start of every run. GDD 2.6 Backstory, A.7. */
object Backstory {
    /** Okafor's backstory is strong through Sector 2. GDD A.7 Fading. */
    const val OKAFOR_STRONG_THROUGH_SECTOR = 2

    /** "Tomas died at a cave-in. I pushed us deeper." Applies at Structural hazards. */
    val okaforTomas: CrewMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = null,
        hazard = Hazard("Cave-in", HazardCategory.STRUCTURAL),
        crewmate = "Tomas",
        strongThroughSector = OKAFOR_STRONG_THROUGH_SECTOR,
    )

    fun forCrew(member: CrewMember): List<CrewMemory> =
        if (member.name == StartingCrew.okafor.name) listOf(okaforTomas) else emptyList()
}
```

## shared/src/commonTest/kotlin/com/starshipdispatch/shared/model/CrewMemoryTest.kt

```kotlin
package com.starshipdispatch.shared.model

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
        assertEquals(HazardCategory.STRUCTURAL, tomas.hazard?.category)
        assertEquals(MemoryStrength.STRONG, tomas.strength(1))
        assertEquals(MemoryStrength.STRONG, tomas.strength(2))
        assertEquals(MemoryStrength.NORMAL, tomas.strength(3))
    }

    @Test
    fun okaforBackstory_appliesAtStructuralWithCrewmateOnly() {
        val tomas = Backstory.okaforTomas
        val otherStructural = Hazard("Collapsing ruins", HazardCategory.STRUCTURAL)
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
    fun fullOfStrongMemories_removesOldestStrong() {
        var log = CrewMemoryLog()
        for (i in 1..5) log = log.add(strong(1, "S$i"), 1)
        log = log.add(normal(1, "New"), 1)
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
```
