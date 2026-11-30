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
    fun aStrongMemoryStaysStrongestAfterItFades() {
        // GDD v1.5 2.13: the Crew Log tells the run's story, so Okafor's Tomas still ranks above a later Big haul.
        val bigHaul = CrewMemory.formed(MemoryType.BIG_HAUL, 1)
        val okafor = CrewMemoryLog(listOf(Backstory.okaforTomas, bigHaul))
        assertEquals(Backstory.okaforTomas, CrewLog.strongestMemory(okafor, sector = 2))
        assertEquals(Backstory.okaforTomas, CrewLog.strongestMemory(okafor, sector = 4))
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
