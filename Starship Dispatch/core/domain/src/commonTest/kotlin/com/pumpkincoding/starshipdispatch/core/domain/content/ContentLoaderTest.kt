package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.fail

/** GDD v1.5 4.9: the content files' formats, limits, placeholders and the crew-quote fallback (F23). */
class ContentLoaderTest {
    private fun header(type: String, version: Int = 1) =
        """"game": "Starship Dispatch", "contentType": "$type", "schemaVersion": $version, "gddVersion": "1.4",
           "generatedAt": "2026-11-23T00:00:00+00:00", "generator": "test", "placeholders": {}"""

    private fun line(id: String, speaker: String, kind: String, text: String, action: String? = null, memory: String? = null) =
        """{"id": "$id", "speakerId": "$speaker", "kind": "$kind", "action": ${action?.let { "\"$it\"" } ?: "null"},
            "memoryType": ${memory?.let { "\"$it\"" } ?: "null"}, "tone": "dry", "text": "$text",
            "provenance": "ai-generated", "loreVerified": true, "sources": ["4.9"]}"""

    private val crewFile = """{${header("crewLines")}, "lines": [
        ${line("okafor.action.push_deeper", "okafor", "action", "Push through. Keep moving.", action = "push_deeper")},
        ${line("okafor.memory.died", "okafor", "memory", "I won't lose anyone else the way I lost {crewmate}.", memory = "CREWMATE_DIED_AFTER_MY_DECISION")},
        ${line("okafor.backstory", "okafor", "backstory", "Not again. Not like Tomas.", action = "abort", memory = "CREWMATE_DIED_AFTER_MY_DECISION")},
        ${line("okafor.refusal", "okafor", "refusal", "{crewmate} stays off my shuttle.")},
        ${line("lin.action.abort", "lin", "action", "Turn back. Now.", action = "abort")}
    ]}"""

    private fun <T> Result<T, ContentError>.ok(): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("expected success, got $error")
    }

    private fun <T> Result<T, ContentError>.err(): ContentError = when (this) {
        is Result.Success -> fail("expected a rejection")
        is Result.Error -> error
    }

    private val reyesDied = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, sector = 3,
        hazard = Hazard("Swarm nest", HazardCategory.FAUNA), crewmate = "Reyes", strongThroughSector = 4,
    )

    @Test
    fun aMemoryDrivenVoteUsesTheMemoryLineWithTheCrewmateFilledIn() {
        val lines = ContentLoader.crewLines(crewFile).ok()
        assertEquals("I won't lose anyone else the way I lost Reyes.", lines.quote(StartingCrew.okafor, Action.ABORT, reyesDied))
    }

    @Test
    fun okaforsBackstoryAbortUsesHisBackstoryLine() {
        val lines = ContentLoader.crewLines(crewFile).ok()
        assertEquals("Not again. Not like Tomas.", lines.quote(StartingCrew.okafor, Action.ABORT, Backstory.okaforTomas))
    }

    @Test
    fun withoutAMemoryLineTheActionLineIsUsedThenTheActionsName() {
        val lines = ContentLoader.crewLines(crewFile).ok()
        // Lin has no memory lines: her abort line.
        assertEquals("Turn back. Now.", lines.quote(StartingCrew.lin, Action.ABORT, reyesDied))
        // Okafor has no proceed line, and Vasquez no lines at all: the action's name (GDD v1.5 4.9).
        assertEquals("Proceed.", lines.quote(StartingCrew.okafor, Action.PROCEED, null))
        assertEquals("Push deeper.", lines.quote(StartingCrew.vasquez, Action.PUSH_DEEPER, null))
        assertEquals("Abort.", CrewLines.plainDefault(Action.ABORT))
    }

    @Test
    fun aMemoryLineThatNeedsANameItDoesntHaveFallsThrough() {
        // A disobedience memory recorded without a crewmate can't fill {crewmate}: Okafor's push line instead.
        val withDisobedience = crewFile.trimEnd().removeSuffix("]}") + ", " +
            line("okafor.memory.disobedience", "okafor", "memory", "{crewmate} got hurt on my call.", memory = "MY_DISOBEDIENCE_HURT_CREWMATE") + "]}"
        val lines = ContentLoader.crewLines(withDisobedience).ok()
        val unnamed = CrewMemory(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, sector = 2, hazard = null, crewmate = null, strongThroughSector = 3)
        assertEquals("Push through. Keep moving.", lines.quote(StartingCrew.okafor, Action.PUSH_DEEPER, unnamed))
        assertEquals("Lin got hurt on my call.", lines.quote(StartingCrew.okafor, Action.PUSH_DEEPER, unnamed.copy(crewmate = "Lin")))
    }

    @Test
    fun aRefusalNamesTheCrewmate() {
        val lines = ContentLoader.crewLines(crewFile).ok()
        assertEquals("Lin stays off my shuttle.", lines.refusal(StartingCrew.okafor, "Lin"))
        assertNull(lines.refusal(StartingCrew.lin, "Okafor"))
    }

    @Test
    fun aQuoteOverEightyCharactersWithANameIsRejected() {
        val long = "x".repeat(70) + " {crewmate}."   // 70 + 1 + 7 (longest name) + 1 = 79: fits
        assertIs<CrewLines>(ContentLoader.crewLines("""{${header("crewLines")}, "lines": [${line("a", "lin", "refusal", long)}]}""").ok())
        val tooLong = "x".repeat(72) + " {crewmate}."  // 81
        assertIs<ContentError.TextTooLong>(
            ContentLoader.crewLines("""{${header("crewLines")}, "lines": [${line("a", "lin", "refusal", tooLong)}]}""").err(),
        )
    }

    @Test
    fun wrongFilesVersionsPlaceholdersAndDuplicatesAreRejected() {
        assertIs<ContentError.WrongFile>(ContentLoader.crewLines("""{${header("hazardText")}, "lines": []}""").err())
        assertIs<ContentError.UnsupportedSchemaVersion>(ContentLoader.crewLines("""{${header("crewLines", 2)}, "lines": []}""").err())
        assertIs<ContentError.Malformed>(ContentLoader.crewLines("not json").err())
        assertIs<ContentError.PlaceholderNotAllowed>(
            ContentLoader.crewLines("""{${header("crewLines")}, "lines": [${line("a", "lin", "refusal", "Not {leader}.")}]}""").err(),
        )
        val twice = line("a", "lin", "refusal", "No.")
        assertIs<ContentError.Duplicate>(ContentLoader.crewLines("""{${header("crewLines")}, "lines": [$twice, $twice]}""").err())
    }

    private fun hazard(name: String, failed: String = "{crewmate} was hurt.") =
        """{"id": "${name.lowercase()}", "name": "$name", "category": "Structural", "counteredBy": "Engineer",
            "setup": {"text": "Rubble ahead."}, "passed": {"text": "They got through."},
            "failed": {"text": "$failed"}, "aborted": {"text": "They turned back."}}"""

    @Test
    fun hazardTextGivesTheOutcomeForEachResultWithTheInjuredNamed() {
        val text = ContentLoader.hazardText("""{${header("hazardText")}, "hazards": [${hazard("Cave-in")}]}""").ok()
        val lines = text.forHazard("Cave-in")!!
        assertEquals("Rubble ahead.", lines.setup)
        assertEquals("They got through.", lines.outcome(HazardResult.PASSED))
        assertEquals("Lin was hurt.", lines.outcome(HazardResult.FAILED, injured = "Lin"))
        assertEquals("They turned back.", lines.outcome(HazardResult.ABORTED))
        assertNull(text.forHazard("Acid storm"))
    }

    @Test
    fun aHazardLineMayNameTheInjuredOnlyInItsFailedOutcome() {
        val bad = hazard("Cave-in").replace("They got through.", "{crewmate} got through.")
        assertIs<ContentError.PlaceholderNotAllowed>(ContentLoader.hazardText("""{${header("hazardText")}, "hazards": [$bad]}""").err())
        val long = hazard("Cave-in", failed = "x".repeat(161))
        assertIs<ContentError.TextTooLong>(ContentLoader.hazardText("""{${header("hazardText")}, "hazards": [$long]}""").err())
    }

    @Test
    fun sectorEventsGiveTheIntroChoicesAndResultLines() {
        val event = """{"id": "E3", "title": "Ion current", "drawnWhen": "storm close",
            "intro": {"text": "An ion current crosses the path."},
            "choices": [{"key": "A", "label": "Ride the current", "effects": {"fuel": -40}, "effectText": "-40 fuel",
                         "result": {"text": "It cost fuel."}},
                        {"key": "B", "label": "Stay on course", "effects": {}, "effectText": "No effect",
                         "result": {"text": "The current passed by."}}]}"""
        val events = ContentLoader.sectorEvents("""{${header("sectorEvents")}, "events": [$event]}""").ok()
        val e3 = events.event("E3")!!
        assertEquals("Ion current", e3.title)
        assertEquals(listOf("A", "B"), e3.choices.map { it.key })
        assertEquals("It cost fuel.", e3.choices.first().result)
        val longLabel = event.replace("Ride the current", "x".repeat(61))
        assertIs<ContentError.TextTooLong>(ContentLoader.sectorEvents("""{${header("sectorEvents")}, "events": [$longLabel]}""").err())
    }
}
