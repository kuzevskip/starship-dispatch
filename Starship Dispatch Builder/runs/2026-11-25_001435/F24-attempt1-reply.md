# F24, attempt 1: reply

## Summary

Added RunEnd (Won with ship time, crew alive and lost, and the Crew Log; Lost with its cause, storm or crew lost, and the Crew Log) and CrewLog, which picks each living crew member's strongest memory and fills its Crew Log line from MemoryLines, per GDD 2.13. RunEndTest covers the 2.13 example line, win at Sector 5, both loss causes, and the strongest-memory choice.

## Questions for the developer

- 2.13: Which memory is a crew member's 'strongest'? Implemented: a memory strong in the current sector beats a normal one (a faded strong memory counts as normal, as in A.7 Limit), and among equals the most recent wins. Should a faded strong memory (e.g. Okafor's Tomas) rank above normal memories, or should memory type order matter?
- 2.13: What exactly is the 'crew lost' loss? Implemented as no living crew member left. Is the run also lost earlier, e.g. when the remaining crew can't fly a mission or fuel can no longer be gathered?
- 2.13: Does the Crew Log include crew members who died (their memories are dropped at death by F15), and what does it show for a crew member with no memories? Implemented: living crew only, with an entry without a memory or line.
- 2.13: Are 'crew alive' and 'crew lost' shown as names or counts, and do recruits who never joined count? Implemented: names of living crew and of those who died, with counts available.
- 2.13/2.10: If the storm reaches the ship and the last crew member dies at the same time, which cause is shown? Implemented: storm first.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RunEnd.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog

/**
 * One crew member's line in the Crew Log: their strongest memory and its Crew Log line, shown as
 * "<Name>: <line>" (GDD 2.13, 4.9).
 *
 * @param memory the crew member's strongest memory, or `null` when they remember nothing.
 * @param line the filled-in Crew Log line, e.g. "Lin: hurt at the acid storm because Okafor pushed deeper.";
 *   `null` when there is no memory or no Crew Log template for its type (the screen then shows its plain line, 4.9).
 */
data class CrewLogEntry(
    val crew: String,
    val memory: CrewMemory?,
    val line: String?,
) {
    init {
        require(crew.isNotBlank()) { "A Crew Log entry names a crew member" }
        require(memory != null || line == null) { "Only a memory has a line" }
    }
}

/**
 * The Crew Log shown at the end of a run, win or loss: each crew member's strongest memory. GDD 2.13.
 *
 * Entries follow the order of the crew they were built from.
 */
data class CrewLog(
    val entries: List<CrewLogEntry>,
) {
    init {
        require(entries.map { it.crew }.toSet().size == entries.size) { "Each crew member appears once in the Crew Log" }
    }

    /** The entry for [name], or `null` if they aren't in the log. */
    fun entryFor(name: String): CrewLogEntry? = entries.firstOrNull { it.crew == name }

    companion object {
        /**
         * A crew member's strongest memory in [sector] (2.13): a memory strong in [sector] comes before a normal one
         * (A.7: a strong memory that has faded counts as normal); among equals, the most recent. `null` when the
         * crew member remembers nothing.
         */
        fun strongestMemory(memories: CrewMemoryLog, sector: Int): CrewMemory? {
            require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
            val list = memories.memories
            return list.lastOrNull { it.isStrong(sector) } ?: list.lastOrNull()
        }

        /** The Crew Log of [crew] in [sector], with lines from [memoryLines] when given (2.13, 4.9). */
        fun of(crew: List<CrewRecord>, sector: Int, memoryLines: MemoryLines? = null): CrewLog = CrewLog(
            crew.map { record ->
                val name = record.member.name
                val memory = strongestMemory(record.memories, sector)
                CrewLogEntry(
                    crew = name,
                    memory = memory,
                    line = memory?.let { memoryLines?.crewLog(name, it) },
                )
            },
        )

        /** The Crew Log of [roster]'s crew in the roster's sector (2.13). */
        fun of(roster: CrewRoster, memoryLines: MemoryLines? = null): CrewLog =
            of(roster.crew, roster.sector, memoryLines)
    }
}

/** Why a run was lost (GDD 2.13): the storm reached the ship (2.10, A.9), or the crew were lost. */
enum class LossCause {
    STORM,
    CREW_LOST,
}

/**
 * How a run ended. GDD 2.13.
 *
 * - [Won]: ship time taken, crew alive, crew lost, and the Crew Log.
 * - [Lost]: the cause (storm or crew lost) and the Crew Log; the app adds the New Run button.
 */
sealed interface RunEnd {
    val crewLog: CrewLog

    /**
     * The ship left Sector 4 (the 4->5 jump, 2.10).
     *
     * @param shipMinutes the ship time the run took, in minutes (2.10, A.9).
     * @param crewAlive the crew members alive at the end.
     * @param crewLost the crew members who died during the run.
     */
    data class Won(
        val shipMinutes: Long,
        val crewAlive: List<String>,
        val crewLost: List<String>,
        override val crewLog: CrewLog,
    ) : RunEnd {
        init {
            require(shipMinutes >= 0) { "Ship time can't be negative, was $shipMinutes" }
            require(crewAlive.toSet().size == crewAlive.size) { "A crew member is listed once" }
            require(crewLost.toSet().size == crewLost.size) { "A crew member is listed once" }
            require(crewAlive.none { it in crewLost }) { "A crew member is either alive or lost" }
        }

        val crewAliveCount: Int get() = crewAlive.size
        val crewLostCount: Int get() = crewLost.size
    }

    /** The run was lost because of [cause] (2.13). */
    data class Lost(
        val cause: LossCause,
        override val crewLog: CrewLog,
    ) : RunEnd

    companion object {
        /** The run is won on reaching the sector after Sector 4 (2.10: leave Sector 4; the last jump is 4->5). */
        const val WIN_SECTOR: Int = Jump.DESTINATION_SECTOR

        /**
         * How the run stands, or `null` while it goes on (2.13).
         *
         * Checked in this order: the storm has reached the ship (A.9: then the run is lost), no crew member is alive
         * (crew lost), the ship has reached Sector [WIN_SECTOR] (won).
         *
         * @param roster the living crew and the current sector.
         * @param shipMinutes all ship time so far, in minutes.
         * @param stormReachedShip whether ship time has passed the storm's arrival (A.9).
         * @param crewLost the crew members who died during the run.
         * @param memoryLines the Crew Log templates (4.9); without them entries have no line.
         */
        fun evaluate(
            roster: CrewRoster,
            shipMinutes: Long,
            stormReachedShip: Boolean,
            crewLost: List<String>,
            memoryLines: MemoryLines? = null,
        ): RunEnd? {
            require(shipMinutes >= 0) { "Ship time can't be negative, was $shipMinutes" }
            val log = CrewLog.of(roster, memoryLines)
            return when {
                stormReachedShip -> Lost(LossCause.STORM, log)
                roster.crew.isEmpty() -> Lost(LossCause.CREW_LOST, log)
                roster.sector >= WIN_SECTOR -> Won(
                    shipMinutes = shipMinutes,
                    crewAlive = roster.crew.map { it.member.name },
                    crewLost = crewLost,
                    crewLog = log,
                )
                else -> null
            }
        }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RunEndTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class RunEndTest {

    private val linesJson = """
        {
          "game": "Starship Dispatch",
          "contentType": "memoryLines",
          "schemaVersion": 1,
          "gddVersion": "1.5",
          "generatedAt": "2025-01-01T00:00:00Z",
          "generator": "test",
          "placeholders": {},
          "views": {},
          "lines": [
            {
              "memoryType": "HURT_BY_CREWMATE_PUSH",
              "view": "crewLog",
              "text": "hurt at the {hazard} because {leader} pushed deeper.",
              "score": 10,
              "provenance": "test",
              "sources": []
            },
            {
              "memoryType": "CREWMATE_DIED_AFTER_MY_DECISION",
              "view": "crewLog",
              "text": "lost {crewmate} at the {hazard} after pushing deeper.",
              "score": 10,
              "provenance": "test",
              "sources": []
            }
          ]
        }
    """.trimIndent()

    private val lines: MemoryLines = when (val r = MemoryLines.parse(linesJson)) {
        is Result.Success -> r.data
        is Result.Error -> error("Test memory lines rejected: ${r.error}")
    }

    private val linHurt = CrewMemory.formed(MemoryType.HURT_BY_CREWMATE_PUSH, 3, Hazards.acidStorm, "Okafor")
    private val linOverruled = CrewMemory.formed(MemoryType.OVERRULED_BY, 3, Hazards.acidStorm, "Okafor")

    private fun lin(vararg memories: CrewMemory) = CrewRecord(StartingCrew.lin, CrewMemoryLog(memories.toList()))

    @Test
    fun crewLogShowsTheGddExampleLine() {
        val log = CrewLog.of(listOf(lin(linOverruled, linHurt)), sector = 4, memoryLines = lines)
        val entry = log.entryFor("Lin")!!
        assertEquals(linHurt, entry.memory)
        assertEquals("Lin: hurt at the acid storm because Okafor pushed deeper.", entry.line)
    }

    @Test
    fun strongMemoryBeatsAMoreRecentNormalMemory() {
        val died = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, Hazards.swarmNest, "Reyes")
        val bigHaul = CrewMemory.formed(MemoryType.BIG_HAUL, 4)
        val okafor = CrewRecord(StartingCrew.okafor, CrewMemoryLog(listOf(died, bigHaul)))
        val entry = CrewLog.of(listOf(okafor), sector = 4, memoryLines = lines).entryFor("Okafor")!!
        assertEquals(died, entry.memory)
        assertEquals("Okafor: lost Reyes at the swarm nest after pushing deeper.", entry.line)
    }

    @Test
    fun fadedStrongMemoryCountsAsNormal() {
        val bigHaul = CrewMemory.formed(MemoryType.BIG_HAUL, 1)
        val okafor = CrewMemoryLog(listOf(Backstory.okaforTomas, bigHaul))
        assertEquals(Backstory.okaforTomas, CrewLog.strongestMemory(okafor, sector = 2))
        assertEquals(bigHaul, CrewLog.strongestMemory(okafor, sector = 3))
    }

    @Test
    fun mostRecentOfEqualStrengthIsStrongest() {
        assertEquals(linHurt, CrewLog.strongestMemory(CrewMemoryLog(listOf(linOverruled, linHurt)), 3))
        assertEquals(linOverruled, CrewLog.strongestMemory(CrewMemoryLog(listOf(linHurt, linOverruled)), 3))
    }

    @Test
    fun crewMemberWithoutMemoriesHasNoLine() {
        val entry = CrewLog.of(listOf(lin()), sector = 2, memoryLines = lines).entryFor("Lin")!!
        assertNull(entry.memory)
        assertNull(entry.line)
    }

    @Test
    fun memoryWithoutTemplateHasNoLine() {
        val entry = CrewLog.of(listOf(lin(linOverruled)), sector = 3, memoryLines = lines).entryFor("Lin")!!
        assertEquals(linOverruled, entry.memory)
        assertNull(entry.line)
    }

    @Test
    fun winOnReachingSector5WithShipTimeAndCrew() {
        val roster = CrewRoster(
            sector = 5,
            crew = listOf(lin(linHurt), CrewRecord(StartingCrew.okafor, CrewMemoryLog.starting(StartingCrew.okafor))),
        )
        val end = RunEnd.evaluate(roster, shipMinutes = 1000, stormReachedShip = false, crewLost = listOf("Reyes"), memoryLines = lines)
        val won = assertIs<RunEnd.Won>(end)
        assertEquals(1000L, won.shipMinutes)
        assertEquals(listOf("Lin", "Okafor"), won.crewAlive)
        assertEquals(listOf("Reyes"), won.crewLost)
        assertEquals(2, won.crewAliveCount)
        assertEquals(1, won.crewLostCount)
        assertEquals("Lin: hurt at the acid storm because Okafor pushed deeper.", won.crewLog.entryFor("Lin")!!.line)
        // Okafor's backstory faded after Sector 2, but it is still his only memory.
        assertEquals(Backstory.okaforTomas, won.crewLog.entryFor("Okafor")!!.memory)
    }

    @Test
    fun lossWhenStormReachesTheShip() {
        val roster = CrewRoster(sector = 3, crew = listOf(lin(linHurt)))
        val end = RunEnd.evaluate(roster, shipMinutes = 600, stormReachedShip = true, crewLost = emptyList(), memoryLines = lines)
        val lost = assertIs<RunEnd.Lost>(end)
        assertEquals(LossCause.STORM, lost.cause)
        assertEquals(listOf("Lin"), lost.crewLog.entries.map { it.crew })
    }

    @Test
    fun lossWhenNoCrewIsLeft() {
        val roster = CrewRoster(sector = 3, crew = emptyList())
        val end = RunEnd.evaluate(roster, shipMinutes = 600, stormReachedShip = false, crewLost = StartingCrew.all.map { it.name })
        val lost = assertIs<RunEnd.Lost>(end)
        assertEquals(LossCause.CREW_LOST, lost.cause)
        assertEquals(emptyList(), lost.crewLog.entries)
    }

    @Test
    fun runGoesOnBeforeSector5() {
        val roster = CrewRoster(sector = 4, crew = listOf(lin()))
        assertNull(RunEnd.evaluate(roster, shipMinutes = 900, stormReachedShip = false, crewLost = emptyList()))
    }

    @Test
    fun winSectorIsTheLastJumpsDestination() {
        assertEquals(5, RunEnd.WIN_SECTOR)
    }
}
```