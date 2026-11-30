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
         * A crew member's strongest memory (GDD v1.5 2.13): a memory that formed strong comes before a normal one,
         * even after it has faded, because the Crew Log tells the run's story; among equals, the most recent. `null`
         * when the crew member remembers nothing. ([sector] is checked only; fading doesn't change the ranking.)
         */
        fun strongestMemory(memories: CrewMemoryLog, sector: Int): CrewMemory? {
            require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
            val list = memories.memories
            return list.lastOrNull { it.type.formsStrong } ?: list.lastOrNull()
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
