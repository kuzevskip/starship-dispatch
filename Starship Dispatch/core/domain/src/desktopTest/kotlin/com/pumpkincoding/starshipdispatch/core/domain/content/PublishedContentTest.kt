package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.Hazards
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * A content check, not a unit test: the audited content files published into the game's `content/` folder load,
 * and cover what the game asks of them (GDD v1.5 4.9). Desktop (JVM) only, since it reads files.
 */
class PublishedContentTest {
    private val dir = System.getProperty("starship.content.dir")?.let { File(it) }

    private fun read(name: String): String? = dir?.let { File(it, name) }?.takeIf { it.exists() }?.readText()

    private fun <T> Result<T, ContentError>.ok(file: String): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("The published $file is rejected: $error")
    }

    @Test
    fun `the crew lines load and every starting crew member can speak for each action their trait allows`() {
        val text = read("crew-lines.json") ?: return println("No published crew-lines.json; nothing to check.")
        val lines = ContentLoader.crewLines(text).ok("crew-lines.json")
        for (member in StartingCrew.all) for (order in Order.entries) for (action in CrewRules.traitActions(member.trait, order)) {
            val quote = lines.quote(member, action, null)
            assertTrue(quote != CrewLines.plainDefault(action), "${member.name} has no line for $action")
            assertTrue(quote.length <= ContentLoader.QUOTE_LIMIT)
        }
        assertEquals("Not again. Not like Tomas.", lines.quote(StartingCrew.okafor, Action.ABORT, Backstory.okaforTomas))
    }

    @Test
    fun `the hazard text loads and covers all 12 hazards`() {
        val text = read("hazard-text.json") ?: return println("No published hazard-text.json; nothing to check.")
        val hazards = ContentLoader.hazardText(text).ok("hazard-text.json")
        assertEquals(Hazards.all.map { it.name }.toSet(), hazards.names)
    }

    @Test
    fun `the sector events load, E1 to E6`() {
        val text = read("sector-events.json") ?: return println("No published sector-events.json; nothing to check.")
        val events = ContentLoader.sectorEvents(text).ok("sector-events.json")
        assertEquals((1..6).map { "E$it" }.toSet(), events.ids)
    }
}
