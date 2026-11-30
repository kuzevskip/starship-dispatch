# F23, attempt 1: reply

## Summary

Added ContentLoader (content package), which loads and checks the content pipeline's crew-lines.json, hazard-text.json and sector-events.json (GDD 4.9). Each file's game, content type and schema version are identified before strict decoding, so a file of the wrong type is reported as WrongFile rather than Malformed; this fixes the earlier failing test. The loader then checks crew names, hazards, event IDs, duplicates, placeholders, the 80-character quote limit and banned words. The loaded CrewLines implements FallbackQuotes for the rules version (3.5): memory-driven quotes recall the memory's crewmate and hazard, and a missing quote falls back to a plain default.

## Questions for the developer

- 4.9: the JSON shapes of crew-lines.json, hazard-text.json and sector-events.json aren't defined. The loader assumes the same header as memory-lines.json (game, contentType 'crewLines'/'hazardText'/'sectorEvents', schemaVersion 1, gddVersion, generatedAt, generator). Lines are {crew, action, memoryType?, text}, {hazard, slot: setup|passed|failed|aborted, text} and {id, text}. Is this the content pipeline's format?
- 3.5/4.9: what is a crew quote's 'plain default'? The loader uses the A.2 action name ('Push deeper', 'Proceed', 'Abort') and takes the default as a parameter.
- 3.5: when a strong memory drives the vote and there is no quote for that memory type, should the crew member's trait quote for the action be used before the plain default? The loader currently goes straight to the plain default.
- 2.14 G3: what are the length limits for hazard setup/outcome lines and sector event text? Only the 80-character crew quote limit (4.6) is enforced. Hazard and event text is checked only for blanks, placeholders and banned words.
- 4.9: may hazard text or sector event text use placeholders (such as {crewmate} or {leader}), and which ones? The loader currently rejects any placeholder in them.
- 4.9/A.10: how are sector events identified in sector-events.json (E1..E6 strings or numbers)? Must all 6 be present? The loader accepts the IDs E1..E6 (overridable) and doesn't require every event.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/ContentLoader.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewVoteCheck
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.ProfanityFilter
import com.pumpkincoding.starshipdispatch.core.domain.crew.WordListProfanityFilter
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Recruits
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.Hazards
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

// --- crew-lines.json ----------------------------------------------------------------------------------------

/**
 * One fixed crew quote from `crew-lines.json` (GDD 4.9, 3.5): what [crew] says voting [action]. With a
 * [memoryType], it is the quote used when a strong memory of that type drives the vote; it may recall the memory
 * with `{crewmate}` and `{hazard}`.
 */
@Serializable
data class CrewLine(
    val crew: String,
    val action: Action,
    val memoryType: MemoryType? = null,
    val text: String,
)

/** The `crew-lines.json` file written by the content pipeline (4.9). */
@Serializable
data class CrewLinesFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String,
    val generatedAt: String,
    val generator: String,
    val lines: List<CrewLine>,
)

/**
 * The plain default quote (3.5, 4.9): the action's name from A.2, used whenever a fixed quote is missing.
 */
object PlainQuotes : FallbackQuotes {
    override fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String = when (action) {
        Action.PUSH_DEEPER -> "Push deeper"
        Action.PROCEED -> "Proceed"
        Action.ABORT -> "Abort"
    }
}

/**
 * The fixed quotes of the version without AI (GDD 3.5): one for each crew member's actions and memory types.
 *
 * When a strong memory drives the vote, its quote recalls that memory (the rules decider passes the most recent one
 * of its type, 3.5). A missing quote, or one that can't be filled in within the quote limit, is replaced by
 * [plainDefault] (3.5, 4.9).
 */
class CrewLines internal constructor(
    private val lines: Map<CrewLineKey, String>,
    private val plainDefault: FallbackQuotes,
) : FallbackQuotes {

    internal data class CrewLineKey(val crew: String, val action: Action, val memoryType: MemoryType?)

    /** How many quotes were loaded. */
    val size: Int get() = lines.size

    fun has(crew: String, action: Action, memoryType: MemoryType? = null): Boolean =
        CrewLineKey(crew, action, memoryType) in lines

    override fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String {
        val template = lines[CrewLineKey(crewMember.name, action, memory?.type)]
            ?: return plainDefault.quote(crewMember, action, memory)
        val filled = if (memory == null) template else fill(template, memory)
        if (filled == null || CrewVoteCheck.characterCount(filled) > CrewVoteCheck.MAX_QUOTE_CHARACTERS) {
            return plainDefault.quote(crewMember, action, memory)
        }
        return filled
    }

    private fun fill(template: String, memory: CrewMemory): String? {
        val found = ContentLoader.PLACEHOLDER.findAll(template).map { it.value }.toSet()
        val values = found.associateWith { valueFor(it, memory) ?: return null }
        // One pass, so a filled-in name is never read as a placeholder itself.
        return ContentLoader.PLACEHOLDER.replace(template) { values.getValue(it.value) }
    }

    /** Names come from the memory's crewmate; the hazard's name is lowercased, as in the memory lines. */
    private fun valueFor(placeholder: String, memory: CrewMemory): String? = when (placeholder) {
        ContentLoader.CREWMATE -> memory.crewmate
        ContentLoader.HAZARD -> memory.hazard?.name?.lowercase()
        else -> null
    }
}

// --- hazard-text.json ---------------------------------------------------------------------------------------

/** Which line of a hazard's text (4.9): its setup, or its outcome for each result (B.5). */
@Serializable
enum class HazardTextSlot {
    @SerialName("setup") SETUP,
    @SerialName("passed") PASSED,
    @SerialName("failed") FAILED,
    @SerialName("aborted") ABORTED,
    ;

    companion object {
        fun outcome(result: HazardResult): HazardTextSlot = when (result) {
            HazardResult.PASSED -> PASSED
            HazardResult.FAILED -> FAILED
            HazardResult.ABORTED -> ABORTED
        }
    }
}

/** One hazard line from `hazard-text.json` (4.9). [hazard] is the hazard's name as in 2.7. */
@Serializable
data class HazardLine(
    val hazard: String,
    val slot: HazardTextSlot,
    val text: String,
)

/** The `hazard-text.json` file written by the content pipeline (4.9). */
@Serializable
data class HazardTextFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String,
    val generatedAt: String,
    val generator: String,
    val lines: List<HazardLine>,
)

/** The setup and outcome lines of each hazard (4.9). A missing line returns `null`. */
class HazardText internal constructor(private val lines: Map<Pair<String, HazardTextSlot>, String>) {
    val size: Int get() = lines.size

    fun line(hazard: Hazard, slot: HazardTextSlot): String? = lines[hazard.name to slot]

    fun setup(hazard: Hazard): String? = line(hazard, HazardTextSlot.SETUP)

    fun outcome(hazard: Hazard, result: HazardResult): String? = line(hazard, HazardTextSlot.outcome(result))
}

// --- sector-events.json -------------------------------------------------------------------------------------

/**
 * One sector event's text from `sector-events.json` (4.9). Titles, choice labels and effects are copied from A.10 by
 * code, so only the written text is loaded here.
 */
@Serializable
data class SectorEventLine(
    val id: String,
    val text: String,
)

/** The `sector-events.json` file written by the content pipeline (4.9). */
@Serializable
data class SectorEventsFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String,
    val generatedAt: String,
    val generator: String,
    val events: List<SectorEventLine>,
)

/** The text of the sector events, by event ID (4.9, A.10). A missing event returns `null`. */
class SectorEventTexts internal constructor(private val texts: Map<String, String>) {
    val ids: Set<String> get() = texts.keys

    fun text(id: String): String? = texts[id]
}

// --- Errors and the loader ----------------------------------------------------------------------------------

/** Why a content file was rejected. The first problem found is reported. */
sealed interface ContentError : Error {
    /** Not JSON, or JSON that doesn't match the file contract (unknown field, unknown action...). */
    data class Malformed(val detail: String) : ContentError

    /** A file of another game or another content type. */
    data class WrongFile(val expectedContentType: String, val game: String, val contentType: String) : ContentError
    data class UnsupportedSchemaVersion(val version: Int) : ContentError
    data class UnknownCrew(val name: String) : ContentError
    data class UnknownHazard(val name: String) : ContentError
    data class UnknownEvent(val id: String) : ContentError

    /** Only strong memory types drive a vote (A.5, 3.5), so a quote for another type would never be used. */
    data class MemoryNeverDrivesVote(val crew: String, val type: MemoryType) : ContentError
    data class DuplicateLine(val item: String) : ContentError
    data class BlankText(val item: String) : ContentError
    data class PlaceholderNotAllowed(val item: String, val placeholder: String) : ContentError

    /** A placeholder appears more than once. */
    data class PlaceholderCount(val item: String, val placeholder: String, val count: Int) : ContentError
    data class TextTooLong(val item: String, val length: Int, val limit: Int) : ContentError
    data class Profanity(val item: String, val word: String) : ContentError
}

/** The three content files (4.9). */
enum class ContentFile(val fileName: String) {
    CREW_LINES("crew-lines.json"),
    HAZARD_TEXT("hazard-text.json"),
    SECTOR_EVENTS("sector-events.json"),
}

/** Which file [ContentLoader.load] rejected, and why. */
data class ContentLoadError(val file: ContentFile, val error: ContentError) : Error

/** Everything the content pipeline writes, loaded (4.9). */
data class GameContent(
    val crewLines: CrewLines,
    val hazardText: HazardText,
    val sectorEvents: SectorEventTexts,
)

/**
 * Loads the content pipeline's three files: `crew-lines.json`, `hazard-text.json` and `sector-events.json`.
 * GDD 4.9, 3.5. A content run is complete only when this loader accepts all three ([load]).
 *
 * Each file is identified first (game, content type, schema version), then decoded strictly, then checked: known
 * crew names, hazards and event IDs, no duplicates, no blank text, only the allowed placeholders, the quote limit
 * and the game's banned words.
 */
object ContentLoader {
    const val GAME = "Starship Dispatch"
    const val SCHEMA_VERSION = 1
    const val CREW_LINES = "crewLines"
    const val HAZARD_TEXT = "hazardText"
    const val SECTOR_EVENTS = "sectorEvents"

    const val CREWMATE = "{crewmate}"
    const val HAZARD = "{hazard}"

    /** The placeholders a memory-driven quote may use to recall its memory (3.5). Trait quotes use none. */
    val MEMORY_QUOTE_PLACEHOLDERS: Set<String> = setOf(CREWMATE, HAZARD)

    /** The 6 sector events (4.9, A.10: E1, E2...). */
    val EVENT_IDS: List<String> = (1..6).map { "E$it" }

    /** Every crew member who can be in a run: the starting crew and the recruits (2.6). */
    val CREW_NAMES: Set<String> = (StartingCrew.all + Recruits.all).map { it.name }.toSet()

    // Both braces escaped: Android's ICU regex engine rejects an unescaped "}".
    internal val PLACEHOLDER = Regex("""\{[^{}]*\}""")
    private val json = Json { ignoreUnknownKeys = false }

    /** Loads all three files; the first rejected file is reported with its error. */
    fun load(
        crewLines: String,
        hazardText: String,
        sectorEvents: String,
        plainDefault: FallbackQuotes = PlainQuotes,
        profanity: ProfanityFilter = WordListProfanityFilter.forGame(),
    ): Result<GameContent, ContentLoadError> {
        val crew = when (val r = parseCrewLines(crewLines, plainDefault, profanity)) {
            is Result.Error -> return Result.Error(ContentLoadError(ContentFile.CREW_LINES, r.error))
            is Result.Success -> r.data
        }
        val hazards = when (val r = parseHazardText(hazardText, profanity)) {
            is Result.Error -> return Result.Error(ContentLoadError(ContentFile.HAZARD_TEXT, r.error))
            is Result.Success -> r.data
        }
        val events = when (val r = parseSectorEvents(sectorEvents, profanity = profanity)) {
            is Result.Error -> return Result.Error(ContentLoadError(ContentFile.SECTOR_EVENTS, r.error))
            is Result.Success -> r.data
        }
        return Result.Success(GameContent(crew, hazards, events))
    }

    /** Parses and checks `crew-lines.json` (4.9, 3.5). */
    fun parseCrewLines(
        text: String,
        plainDefault: FallbackQuotes = PlainQuotes,
        profanity: ProfanityFilter = WordListProfanityFilter.forGame(),
        crewNames: Set<String> = CREW_NAMES,
    ): Result<CrewLines, ContentError> {
        val file = when (val r = decode(text, CREW_LINES, CrewLinesFile.serializer())) {
            is Result.Error -> return r
            is Result.Success -> r.data
        }
        val lines = mutableMapOf<CrewLines.CrewLineKey, String>()
        for (line in file.lines) {
            val item = listOfNotNull(line.crew, line.action.name, line.memoryType?.name).joinToString("/")
            if (line.crew !in crewNames) return Result.Error(ContentError.UnknownCrew(line.crew))
            val type = line.memoryType
            if (type != null && !type.formsStrong) {
                return Result.Error(ContentError.MemoryNeverDrivesVote(line.crew, type))
            }
            val key = CrewLines.CrewLineKey(line.crew, line.action, type)
            if (key in lines) return Result.Error(ContentError.DuplicateLine(item))
            val allowed = if (type != null) MEMORY_QUOTE_PLACEHOLDERS else emptySet()
            checkText(item, line.text, allowed, CrewVoteCheck.MAX_QUOTE_CHARACTERS, profanity)
                ?.let { return Result.Error(it) }
            lines[key] = line.text
        }
        return Result.Success(CrewLines(lines, plainDefault))
    }

    /** Parses and checks `hazard-text.json` (4.9). */
    fun parseHazardText(
        text: String,
        profanity: ProfanityFilter = WordListProfanityFilter.forGame(),
    ): Result<HazardText, ContentError> {
        val file = when (val r = decode(text, HAZARD_TEXT, HazardTextFile.serializer())) {
            is Result.Error -> return r
            is Result.Success -> r.data
        }
        val lines = mutableMapOf<Pair<String, HazardTextSlot>, String>()
        for (line in file.lines) {
            val item = "${line.hazard}/${line.slot.name}"
            if (Hazards.byName(line.hazard) == null) return Result.Error(ContentError.UnknownHazard(line.hazard))
            val key = line.hazard to line.slot
            if (key in lines) return Result.Error(ContentError.DuplicateLine(item))
            checkText(item, line.text, emptySet(), null, profanity)?.let { return Result.Error(it) }
            lines[key] = line.text
        }
        return Result.Success(HazardText(lines))
    }

    /** Parses and checks `sector-events.json` (4.9): every event ID must be one of [eventIds] (A.10). */
    fun parseSectorEvents(
        text: String,
        eventIds: Collection<String> = EVENT_IDS,
        profanity: ProfanityFilter = WordListProfanityFilter.forGame(),
    ): Result<SectorEventTexts, ContentError> {
        val file = when (val r = decode(text, SECTOR_EVENTS, SectorEventsFile.serializer())) {
            is Result.Error -> return r
            is Result.Success -> r.data
        }
        val texts = mutableMapOf<String, String>()
        for (event in file.events) {
            if (event.id !in eventIds) return Result.Error(ContentError.UnknownEvent(event.id))
            if (event.id in texts) return Result.Error(ContentError.DuplicateLine(event.id))
            checkText(event.id, event.text, emptySet(), null, profanity)?.let { return Result.Error(it) }
            texts[event.id] = event.text
        }
        return Result.Success(SectorEventTexts(texts))
    }

    /** Identifies the file before decoding it, so a file of another type is reported as such. */
    private fun <T> decode(text: String, contentType: String, serializer: KSerializer<T>): Result<T, ContentError> {
        val element: JsonElement = try {
            json.parseToJsonElement(text)
        } catch (e: SerializationException) {
            return Result.Error(ContentError.Malformed(e.message ?: "invalid JSON"))
        } catch (e: IllegalArgumentException) {
            return Result.Error(ContentError.Malformed(e.message ?: "invalid JSON"))
        }
        val obj = element as? JsonObject ?: return Result.Error(ContentError.Malformed("not a JSON object"))
        val game = stringField(obj, "game")
        val type = stringField(obj, "contentType")
        if (game == null || type == null) return Result.Error(ContentError.Malformed("missing game or contentType"))
        if (game != GAME || type != contentType) return Result.Error(ContentError.WrongFile(contentType, game, type))
        val version = (obj["schemaVersion"] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
            ?: return Result.Error(ContentError.Malformed("missing schemaVersion"))
        if (version != SCHEMA_VERSION) return Result.Error(ContentError.UnsupportedSchemaVersion(version))
        return try {
            Result.Success(json.decodeFromJsonElement(serializer, obj))
        } catch (e: SerializationException) {
            Result.Error(ContentError.Malformed(e.message ?: "invalid content"))
        } catch (e: IllegalArgumentException) {
            Result.Error(ContentError.Malformed(e.message ?: "invalid content"))
        }
    }

    private fun stringField(obj: JsonObject, name: String): String? =
        (obj[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun checkText(
        item: String,
        text: String,
        allowed: Set<String>,
        limit: Int?,
        profanity: ProfanityFilter,
    ): ContentError? {
        if (text.isBlank()) return ContentError.BlankText(item)
        val found = PLACEHOLDER.findAll(text).map { it.value }.toList()
        found.firstOrNull { it !in allowed }?.let { return ContentError.PlaceholderNotAllowed(item, it) }
        for (placeholder in allowed) {
            val count = found.count { it == placeholder }
            if (count > 1) return ContentError.PlaceholderCount(item, placeholder, count)
        }
        if (limit != null) {
            val length = CrewVoteCheck.characterCount(text)
            if (length > limit) return ContentError.TextTooLong(item, length, limit)
        }
        profanity.firstProfanity(text)?.let { return ContentError.Profanity(item, it) }
        return null
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/ContentLoaderTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.RulesCrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.Hazards
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class ContentLoaderTest {

    private fun header(contentType: String, game: String, version: Int): String =
        "\"game\":\"$game\",\"contentType\":\"$contentType\",\"schemaVersion\":$version," +
            "\"gddVersion\":\"1.5\",\"generatedAt\":\"2025-01-01T00:00:00Z\",\"generator\":\"content-pipeline\""

    private fun crewFile(
        vararg lines: String,
        contentType: String = "crewLines",
        game: String = "Starship Dispatch",
        version: Int = 1,
    ): String = "{" + header(contentType, game, version) + ",\"lines\":[" + lines.joinToString(",") + "]}"

    private fun crewLine(crew: String, action: String, text: String, memoryType: String? = null): String {
        val memory = if (memoryType == null) "" else ",\"memoryType\":\"$memoryType\""
        return "{\"crew\":\"$crew\",\"action\":\"$action\",\"text\":\"$text\"$memory}"
    }

    private fun hazardFile(vararg lines: String): String =
        "{" + header("hazardText", "Starship Dispatch", 1) + ",\"lines\":[" + lines.joinToString(",") + "]}"

    private fun hazardLine(hazard: String, slot: String, text: String): String =
        "{\"hazard\":\"$hazard\",\"slot\":\"$slot\",\"text\":\"$text\"}"

    private fun eventsFile(vararg events: String): String =
        "{" + header("sectorEvents", "Starship Dispatch", 1) + ",\"events\":[" + events.joinToString(",") + "]}"

    private fun event(id: String, text: String): String = "{\"id\":\"$id\",\"text\":\"$text\"}"

    private fun <T, E : Error> Result<T, E>.ok(): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("Expected success, was $error")
    }

    private fun <T, E : Error> Result<T, E>.err(): E = when (this) {
        is Result.Success -> fail("Expected an error, was $data")
        is Result.Error -> error
    }

    private val reyesLine = crewLine("Okafor", "abort", "Not losing another one. Not like {crewmate}.", "CREWMATE_DIED_AFTER_MY_DECISION")

    @Test
    fun traitQuoteIsReturnedAsWritten() {
        val lines = ContentLoader.parseCrewLines(crewFile(crewLine("Vasquez", "push_deeper", "We need every drop."))).ok()
        assertEquals("We need every drop.", lines.quote(StartingCrew.vasquez, Action.PUSH_DEEPER, null))
        assertEquals(1, lines.size)
        assertTrue(lines.has("Vasquez", Action.PUSH_DEEPER))
    }

    @Test
    fun memoryQuoteRecallsTheCrewmate() {
        val lines = ContentLoader.parseCrewLines(crewFile(reyesLine)).ok()
        val memory = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, Hazards.swarmNest, "Reyes")
        assertEquals("Not losing another one. Not like Reyes.", lines.quote(StartingCrew.okafor, Action.ABORT, memory))
    }

    @Test
    fun memoryQuoteFillsTheHazardLowercased() {
        val lines = ContentLoader.parseCrewLines(
            crewFile(crewLine("Okafor", "abort", "{crewmate} died at the {hazard}.", "CREWMATE_DIED_AFTER_MY_DECISION")),
        ).ok()
        assertEquals("Tomas died at the cave-in.", lines.quote(StartingCrew.okafor, Action.ABORT, Backstory.okaforTomas))
    }

    @Test
    fun missingQuoteUsesThePlainDefault() {
        val lines = ContentLoader.parseCrewLines(crewFile(crewLine("Okafor", "push_deeper", "Deeper."))).ok()
        assertEquals("Proceed", lines.quote(StartingCrew.lin, Action.PROCEED, null))
        assertEquals("Abort", lines.quote(StartingCrew.okafor, Action.ABORT, Backstory.okaforTomas))
    }

    @Test
    fun customPlainDefaultIsUsed() {
        val plain = FallbackQuotes { member, action, _ -> "${member.name} votes ${action.name}" }
        val lines = ContentLoader.parseCrewLines(crewFile(), plainDefault = plain).ok()
        assertEquals("Lin votes ABORT", lines.quote(StartingCrew.lin, Action.ABORT, null))
    }

    @Test
    fun filledQuoteOverTheLimitUsesThePlainDefault() {
        val text = "a".repeat(70) + " {crewmate}"
        val lines = ContentLoader.parseCrewLines(crewFile(crewLine("Okafor", "abort", text, "CREWMATE_DIED_AFTER_MY_DECISION"))).ok()
        val memory = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, Hazards.swarmNest, "Vasquez-Reyes")
        assertEquals("Abort", lines.quote(StartingCrew.okafor, Action.ABORT, memory))
    }

    @Test
    fun wrongFileAndVersionAreRejected() {
        val hazardAsCrew = ContentLoader.parseCrewLines(hazardFile(hazardLine("Cave-in", "setup", "Rock groans."))).err()
        val wrong = assertIs<ContentError.WrongFile>(hazardAsCrew)
        assertEquals("hazardText", wrong.contentType)
        assertEquals("crewLines", wrong.expectedContentType)

        assertIs<ContentError.WrongFile>(ContentLoader.parseCrewLines(crewFile(game = "Other Game")).err())
        assertEquals(
            ContentError.UnsupportedSchemaVersion(2),
            ContentLoader.parseCrewLines(crewFile(version = 2)).err(),
        )
    }

    @Test
    fun malformedFilesAreRejected() {
        assertIs<ContentError.Malformed>(ContentLoader.parseCrewLines("not json").err())
        assertIs<ContentError.Malformed>(ContentLoader.parseCrewLines("{\"lines\":[]}").err())
        val unknownField = "{\"crew\":\"Lin\",\"action\":\"abort\",\"text\":\"No.\",\"mood\":\"grim\"}"
        assertIs<ContentError.Malformed>(ContentLoader.parseCrewLines(crewFile(unknownField)).err())
        assertIs<ContentError.Malformed>(ContentLoader.parseCrewLines(crewFile(crewLine("Lin", "flee", "Run."))).err())
    }

    @Test
    fun unknownCrewIsRejected() {
        assertEquals(
            ContentError.UnknownCrew("Tomas"),
            ContentLoader.parseCrewLines(crewFile(crewLine("Tomas", "proceed", "Go."))).err(),
        )
        ContentLoader.parseCrewLines(crewFile(crewLine("Kade", "push_deeper", "Faster."))).ok()
    }

    @Test
    fun duplicateCrewLineIsRejected() {
        val error = ContentLoader.parseCrewLines(
            crewFile(crewLine("Lin", "abort", "Back."), crewLine("Lin", "abort", "Turn back.")),
        ).err()
        assertIs<ContentError.DuplicateLine>(error)
    }

    @Test
    fun normalMemoryTypeIsRejected() {
        assertEquals(
            ContentError.MemoryNeverDrivesVote("Lin", MemoryType.OVERRULED_BY),
            ContentLoader.parseCrewLines(crewFile(crewLine("Lin", "abort", "Again.", "OVERRULED_BY"))).err(),
        )
    }

    @Test
    fun placeholdersAreCheckedPerLine() {
        assertIs<ContentError.PlaceholderNotAllowed>(
            ContentLoader.parseCrewLines(crewFile(crewLine("Okafor", "push_deeper", "For {crewmate}."))).err(),
        )
        assertIs<ContentError.PlaceholderNotAllowed>(
            ContentLoader.parseCrewLines(
                crewFile(crewLine("Okafor", "abort", "Not {leader}.", "CREWMATE_DIED_AFTER_MY_DECISION")),
            ).err(),
        )
        assertIs<ContentError.PlaceholderCount>(
            ContentLoader.parseCrewLines(
                crewFile(crewLine("Okafor", "abort", "{crewmate}, {crewmate}.", "CREWMATE_DIED_AFTER_MY_DECISION")),
            ).err(),
        )
    }

    @Test
    fun quotesAreAtMostEightyCharacters() {
        ContentLoader.parseCrewLines(crewFile(crewLine("Lin", "proceed", "a".repeat(80)))).ok()
        assertEquals(
            ContentError.TextTooLong("Lin/PROCEED", 81, 80),
            ContentLoader.parseCrewLines(crewFile(crewLine("Lin", "proceed", "a".repeat(81)))).err(),
        )
    }

    @Test
    fun blankAndBannedWordsAreRejected() {
        assertIs<ContentError.BlankText>(ContentLoader.parseCrewLines(crewFile(crewLine("Lin", "proceed", "  "))).err())
        val error = ContentLoader.parseCrewLines(crewFile(crewLine("Okafor", "push_deeper", "Damn the rocks."))).err()
        assertEquals("Damn", assertIs<ContentError.Profanity>(error).word)
    }

    @Test
    fun hazardTextGivesSetupAndOutcomes() {
        val text = ContentLoader.parseHazardText(
            hazardFile(
                hazardLine("Cave-in", "setup", "The ceiling groans."),
                hazardLine("Cave-in", "passed", "The crew slip under the falling rock."),
                hazardLine("Cave-in", "aborted", "The crew back out of the tunnel."),
            ),
        ).ok()
        assertEquals("The ceiling groans.", text.setup(Hazards.caveIn))
        assertEquals("The crew slip under the falling rock.", text.outcome(Hazards.caveIn, HazardResult.PASSED))
        assertEquals("The crew back out of the tunnel.", text.outcome(Hazards.caveIn, HazardResult.ABORTED))
        assertNull(text.outcome(Hazards.caveIn, HazardResult.FAILED))
        assertNull(text.setup(Hazards.acidStorm))
    }

    @Test
    fun hazardTextRejectsUnknownHazardsDuplicatesAndPlaceholders() {
        assertEquals(
            ContentError.UnknownHazard("Lava lake"),
            ContentLoader.parseHazardText(hazardFile(hazardLine("Lava lake", "setup", "Hot."))).err(),
        )
        assertIs<ContentError.DuplicateLine>(
            ContentLoader.parseHazardText(
                hazardFile(hazardLine("Acid storm", "setup", "Rain hisses."), hazardLine("Acid storm", "setup", "Again.")),
            ).err(),
        )
        assertIs<ContentError.PlaceholderNotAllowed>(
            ContentLoader.parseHazardText(hazardFile(hazardLine("Acid storm", "failed", "{crewmate} is hit."))).err(),
        )
    }

    @Test
    fun sectorEventsLoadByIdAndRejectUnknownIds() {
        val events = ContentLoader.parseSectorEvents(eventsFile(event("E1", "A distress call."), event("E6", "A quiet drift."))).ok()
        assertEquals("A distress call.", events.text("E1"))
        assertNull(events.text("E2"))
        assertEquals(setOf("E1", "E6"), events.ids)
        assertEquals(ContentError.UnknownEvent("E7"), ContentLoader.parseSectorEvents(eventsFile(event("E7", "No."))).err())
        assertIs<ContentError.DuplicateLine>(
            ContentLoader.parseSectorEvents(eventsFile(event("E1", "One."), event("E1", "Two."))).err(),
        )
    }

    @Test
    fun loadAcceptsAllThreeFilesAndNamesTheRejectedOne() {
        val crew = crewFile(reyesLine)
        val hazards = hazardFile(hazardLine("Swarm nest", "setup", "The walls hum."))
        val events = eventsFile(event("E1", "A distress call."))
        val content = ContentLoader.load(crew, hazards, events).ok()
        assertEquals("The walls hum.", content.hazardText.setup(Hazards.swarmNest))
        assertEquals("A distress call.", content.sectorEvents.text("E1"))

        val error = ContentLoader.load(crew, hazardFile(hazardLine("Lava lake", "setup", "Hot.")), events).err()
        assertEquals(ContentFile.HAZARD_TEXT, error.file)
        assertEquals(ContentError.UnknownHazard("Lava lake"), error.error)
        assertEquals(ContentFile.CREW_LINES, ContentLoader.load("nope", hazards, events).err().file)
    }

    private fun okaforRequest(memories: List<CrewMemory>): CrewDecisionRequest = CrewDecisionRequest(
        crewMember = StartingCrew.okafor,
        isLeader = true,
        memories = CrewMemoryLog(memories),
        sector = 3,
        aboard = listOf(CrewmateAboard(StartingCrew.vasquez, 1)),
        planet = Planet(Resource.FUEL, 4),
        hazard = Hazards.territorialBeast,
        hazardNumber = 1,
        missionSoFar = MissionSoFar(),
        order = Order.BRING_IT_HOME,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5),
    )

    @Test
    fun rulesVersionQuotesTheKeyMoment() {
        val lines = ContentLoader.parseCrewLines(crewFile(reyesLine)).ok()
        val reyes = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, Hazards.swarmNest, "Reyes")
        val decision = RulesCrewDecider(lines).vote(okaforRequest(listOf(reyes)))
        assertEquals(Action.ABORT, decision.action)
        assertEquals("Vasquez", decision.protect)
        assertEquals("Not losing another one. Not like Reyes.", decision.reason)
    }

    @Test
    fun rulesVersionRecallsTheMostRecentMemoryOfItsType() {
        val lines = ContentLoader.parseCrewLines(crewFile(reyesLine)).ok()
        val reyes = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 2, Hazards.swarmNest, "Reyes")
        val lin = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, Hazards.burrowingPredators, "Lin")
        val decision = RulesCrewDecider(lines).vote(okaforRequest(listOf(reyes, lin)))
        assertEquals("Not losing another one. Not like Lin.", decision.reason)
        assertFalse(lines.has("Okafor", Action.PUSH_DEEPER))
    }
}
```