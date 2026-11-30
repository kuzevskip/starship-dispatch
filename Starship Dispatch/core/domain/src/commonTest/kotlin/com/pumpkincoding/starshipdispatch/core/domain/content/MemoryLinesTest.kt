package com.pumpkincoding.starshipdispatch.core.domain.content

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.fail

/*
 * Break vectors for MemoryLines (parse + fill):
 *  parse
 *   - not JSON at all; JSON with a field the contract doesn't have; a memory type the game doesn't know
 *   - the wrong kind of content file; a future schemaVersion
 *   - two lines for the same type and view
 *   - a placeholder the type doesn't use; a placeholder in the wrong case ({Crewmate})
 *   - a required placeholder missing, written twice, or left unclosed ("{crewmate")
 *   - an empty `lines` list (every line escalated) is valid
 *  fill
 *   - a type with no line in the file -> null, not a crash
 *   - a memory missing the value its line needs (no crewmate, no hazard) -> null
 *   - the hazard name is lowercased ("Cave-in" -> "cave-in", "Collapsing shaft" -> "collapsing shaft")
 *   - a name that itself looks like a placeholder or a regex group ("{hazard}", "$1") is inserted literally
 *   - a type with no placeholders fills with nothing else on the memory
 *   - the Crew Log adds "<Name>: " in front; the Crew screen doesn't
 */
class MemoryLinesTest {

    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)

    private fun line(type: String, view: String, text: String) =
        """{"memoryType":"$type","view":"$view","text":"$text","score":94,"provenance":"ai-generated","sources":["4.9"]}"""

    private fun file(vararg lines: String, contentType: String = "memoryLines", schemaVersion: Int = 1, extra: String = "") =
        """{"game":"Starship Dispatch","contentType":"$contentType","schemaVersion":$schemaVersion,"gddVersion":"1.3",
           "generatedAt":"2026-11-23T00:00:00+00:00","generator":"test","placeholders":{},"views":{}$extra,
           "lines":[${lines.joinToString(",")}]}"""

    private val died = "CREWMATE_DIED_AFTER_MY_DECISION"
    private val full = file(
        line(died, "crewScreen", "{crewmate} died at the {hazard}. I pushed us deeper."),
        line(died, "crewLog", "pushed deeper at the {hazard}, and {crewmate} died."),
        line("OVERRULED_BY", "crewScreen", "{leader} overruled my call at the {hazard}."),
        line("BIG_HAUL", "crewScreen", "We came back heavy."),
    )

    private fun parsed(json: String = full): MemoryLines = when (val r = MemoryLines.parse(json)) {
        is Result.Success -> r.data
        is Result.Error -> fail("expected the file to parse, got ${r.error}")
    }

    private fun errorOf(json: String): MemoryLinesError = when (val r = MemoryLines.parse(json)) {
        is Result.Success -> fail("expected the file to be rejected")
        is Result.Error -> r.error
    }

    @Test
    fun okaforSBackstoryReadsAsTheGDDDescribesIt() {
        assertThat(parsed().crewScreen(Backstory.okaforTomas)).isEqualTo("Tomas died at the cave-in. I pushed us deeper.")
    }

    @Test
    fun theCrewLogPutsTheOwnerSNameAndAColonInFront() {
        assertThat(parsed().crewLog("Okafor", Backstory.okaforTomas))
            .isEqualTo("Okafor: pushed deeper at the cave-in, and Tomas died.")
    }

    @Test
    fun multiWordHazardNamesAreLowercasedWhole() {
        val memory = CrewMemory.formed(MemoryType.OVERRULED_BY, 1, Hazard("Collapsing shaft", HazardCategory.STRUCTURAL), "Lin")
        assertThat(parsed().crewScreen(memory)).isEqualTo("Lin overruled my call at the collapsing shaft.")
    }

    @Test
    fun aNameThatLooksLikeAPlaceholderOrARegexGroupIsInsertedLiterally() {
        listOf("{hazard}", "$1", "\\0").forEach { name ->
            val memory = CrewMemory.formed(MemoryType.OVERRULED_BY, 1, caveIn, name)
            assertThat(parsed().crewScreen(memory), name = "name=$name").isEqualTo("$name overruled my call at the cave-in.")
        }
    }

    @Test
    fun aTypeWithNoPlaceholdersNeedsNothingOnTheMemory() {
        assertThat(parsed().crewScreen(CrewMemory.formed(MemoryType.BIG_HAUL, 2))).isEqualTo("We came back heavy.")
    }

    @Test
    fun aTypeTheLoopEscalatedHasNoLineSoTheScreenFallsBack() {
        val memory = CrewMemory.formed(MemoryType.PROTECTED_BY, 1, caveIn, "Reyes")
        assertThat(parsed().crewScreen(memory)).isNull()
        assertThat(parsed().has(MemoryType.PROTECTED_BY, MemoryLineView.CREW_SCREEN)).isFalse()
        assertThat(parsed().has(MemoryType.BIG_HAUL, MemoryLineView.CREW_SCREEN)).isTrue()
    }

    @Test
    fun aMemoryMissingTheNameItsLineNeedsGivesNoLineRatherThanABrokenOne() {
        val noLeader = CrewMemory.formed(MemoryType.OVERRULED_BY, 1, caveIn, crewmate = null)
        assertThat(parsed().crewScreen(noLeader)).isNull()
    }

    @Test
    fun aMemoryMissingItsHazardGivesNoLine() {
        val noHazard = CrewMemory.formed(MemoryType.OVERRULED_BY, 1, hazard = null, crewmate = "Lin")
        assertThat(parsed().crewScreen(noHazard)).isNull()
    }

    @Test
    fun anEmptyFileIsValidWhenEveryLineWasEscalated() {
        assertThat(parsed(file()).crewScreen(Backstory.okaforTomas)).isNull()
    }

    @Test
    fun textThatIsnTJsonIsMalformed() {
        listOf("", "not json", "{", "[]").forEach {
            assertThat(errorOf(it), name = "input=\"$it\"").isInstanceOf(MemoryLinesError.Malformed::class)
        }
    }

    @Test
    fun aFieldOutsideTheContractIsRejected() {
        assertThat(errorOf(file(extra = ""","surprise":true"""))).isInstanceOf(MemoryLinesError.Malformed::class)
    }

    @Test
    fun aMemoryTypeTheGameDoesnTKnowIsRejected() {
        assertThat(errorOf(file(line("CREWMATE_WAS_RUDE", "crewScreen", "Rude."))))
            .isInstanceOf(MemoryLinesError.Malformed::class)
    }

    @Test
    fun anotherContentFileIsNotMistakenForMemoryLines() {
        assertThat(errorOf(file(contentType = "hazardText")))
            .isEqualTo(MemoryLinesError.NotMemoryLines("Starship Dispatch", "hazardText"))
    }

    @Test
    fun aFutureSchemaVersionIsRefused() {
        assertThat(errorOf(file(schemaVersion = 2))).isEqualTo(MemoryLinesError.UnsupportedSchemaVersion(2))
    }

    @Test
    fun twoLinesForTheSameTypeAndViewAreRejected() {
        val twice = file(line("BIG_HAUL", "crewLog", "brought back a haul."), line("BIG_HAUL", "crewLog", "came back heavy."))
        assertThat(errorOf(twice)).isEqualTo(MemoryLinesError.DuplicateLine(MemoryType.BIG_HAUL, MemoryLineView.CREW_LOG))
    }

    @Test
    fun aPlaceholderTheTypeDoesnTUseIsRejected() {
        val wrong = file(line("BIG_HAUL", "crewScreen", "{leader} called it. We came back heavy."))
        assertThat(errorOf(wrong))
            .isEqualTo(MemoryLinesError.PlaceholderNotAllowed(MemoryType.BIG_HAUL, MemoryLineView.CREW_SCREEN, "{leader}"))
    }

    @Test
    fun placeholdersAreCaseSensitive() {
        val wrong = file(line(died, "crewScreen", "{Crewmate} died at the {hazard}. I pushed us deeper."))
        assertThat(errorOf(wrong)).isEqualTo(
            MemoryLinesError.PlaceholderNotAllowed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, MemoryLineView.CREW_SCREEN, "{Crewmate}"))
    }

    @Test
    fun aRequiredPlaceholderMustAppearAnUnclosedBraceDoesnTCount() {
        listOf("I pushed us deeper at the {hazard}." to 0, "{crewmate died at the {hazard}. I pushed." to 0).forEach { (text, n) ->
            assertThat(errorOf(file(line(died, "crewScreen", text))), name = text).isEqualTo(
                MemoryLinesError.PlaceholderCount(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, MemoryLineView.CREW_SCREEN, "{crewmate}", n))
        }
    }

    @Test
    fun aRequiredPlaceholderMustAppearOnlyOnce() {
        val twice = file(line(died, "crewScreen", "{crewmate} died at the {hazard}. {crewmate}. I pushed."))
        assertThat(errorOf(twice)).isEqualTo(
            MemoryLinesError.PlaceholderCount(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, MemoryLineView.CREW_SCREEN, "{crewmate}", 2))
    }
}
