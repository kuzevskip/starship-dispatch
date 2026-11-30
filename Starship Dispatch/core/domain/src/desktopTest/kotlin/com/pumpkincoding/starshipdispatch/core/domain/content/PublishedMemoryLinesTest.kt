package com.pumpkincoding.starshipdispatch.core.domain.content

import assertk.assertThat
import assertk.assertions.doesNotContain
import assertk.assertions.isLessThanOrEqualTo
import assertk.assertions.isNotNull
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import java.io.File
import kotlin.test.Test
import kotlin.test.fail

/**
 * A content check, not a unit test: it reads `content/memory-lines.json`, the file the style-guide loop
 * publishes into the game (`run_style_guide.py --publish-to-game`). Desktop (JVM) only, since it reads a file.
 * If the file hasn't been published yet, there is nothing to check.
 */
class PublishedMemoryLinesTest {

    private val file = System.getProperty("starship.content.dir")?.let { File(it, "memory-lines.json") }

    // GDD 2.6 (crew, plus Tomas from the backstory) and 2.7 (hazards). The rules module has no hazard table yet (F03).
    private val names = listOf("Reyes", "Okafor", "Lin", "Vasquez", "Kade", "Mira", "Tomas")
    private val hazards = listOf("Cave-in", "Collapsing shaft", "Drill failure", "Burrowing predators", "Swarm nest",
        "Territorial beast", "Radiation spike", "Acid storm", "Fuel vent eruption", "Rich deep vein",
        "Derelict cargo pod", "Storm-tracking beacon").map { Hazard(it, HazardCategory.STRUCTURAL) }

    @Test
    fun `every published line fills in for every crew member and hazard within the limit`() {
        if (file == null || !file.exists()) {
            println("No published memory-lines.json at $file; nothing to check.")
            return
        }
        val lines = when (val r = MemoryLines.parse(file.readText())) {
            is Result.Success -> r.data
            is Result.Error -> fail("The published memory-lines.json is rejected: ${r.error}")
        }
        for (type in MemoryType.entries) {
            for (name in names) for (hazard in hazards) {
                val memory = CrewMemory(type, sector = 1, hazard = hazard, crewmate = name,
                    strongThroughSector = if (type.formsStrong) 2 else null)
                lines.crewScreen(memory)?.let { check(it, type, MEMORY_LINE_LIMIT) }
                lines.crewLog("Vasquez", memory)?.let { check(it.removePrefix("Vasquez: "), type, MEMORY_LINE_LIMIT) }
            }
        }
        // The backstory memory every run starts with must have its Crew screen line.
        assertThat(lines.crewScreen(com.pumpkincoding.starshipdispatch.core.domain.model.Backstory.okaforTomas)).isNotNull()
    }

    private fun check(text: String, type: MemoryType, limit: Int) {
        assertThat(text.length, name = "$type: $text").isLessThanOrEqualTo(limit)
        assertThat(text, name = "$type").doesNotContain("{")
    }

    private companion object {
        /** GDD 2.14 G3 (v1.4): Crew screen memory lines and Crew Log lines (without the name and colon), 120. */
        const val MEMORY_LINE_LIMIT = 120
    }
}
