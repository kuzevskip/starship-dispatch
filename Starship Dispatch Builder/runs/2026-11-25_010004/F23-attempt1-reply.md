# F23, attempt 1: reply

## Summary

Added ContentLoader (content/ContentLoader.kt), which parses and checks the content pipeline's three files: crew-lines.json, hazard-text.json and sector-events.json (GDD 4.9). It checks crew and hazard names, A.10 event numbers 1–6, banned words, placeholders and the 80-character quote limit, and returns CrewLines, HazardText and SectorEvents lookups that give `null` for missing text. CrewLines.asFallbackQuotes plugs the quotes into RulesCrewDecider (3.5): the most recent applying memory is recalled through {crewmate}/{hazard}, and a missing or over-long quote falls back to a caller-supplied plain default.

## Questions for the developer

- 4.9: the JSON schemas of crew-lines.json, hazard-text.json and sector-events.json aren't defined (field names, header, contentType values). The loader assumes the memory-lines.json header (game, contentType 'crewLines'/'hazardText'/'sectorEvents', schemaVersion 1) and items {crew, action, memoryType?, text}, {hazard, slot, text} and {number, title, text, choices[{label, text, effect}]}. Is that the pipeline's format?
- 4.9 / 2.14 G3: what are the character limits for hazard setup/outcome lines and sector event text? They are parameters (unchecked by default); crew quotes use the 80-character limit from 4.6 stage 7.
- 4.9: what are the 'plain default' texts that replace a missing crew quote, hazard line or event text? The loader returns null and the caller supplies the default.
- 4.9: is a hazard's outcome line one line per hazard or one per result (passed, failed, aborted)? The loader assumes setup plus one line per result.
- 4.9: may hazard lines or event text use placeholders (for example the injured crew member's name in a failed outcome)? The loader currently rejects any placeholder there.
- 3.5: may a memory-driven quote omit the remembered crewmate/hazard, or must it name the crewmate? The loader allows {crewmate} and {hazard} at most once each and requires neither.
- 3.5: when a strong memory drives the vote but that crew member has no quote for the memory type, should the quote fall back to their plain action quote before the plain default?
- 4.9 / A.10: must sector-events.json contain all 6 events, and how should the loader verify the copied titles, choice labels and effects against A.10 (A.10 isn't in this feature's sections)?
- 4.9: should crew quotes exist only for actions a crew member's trait can actually take (A.5), or is any action accepted?

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/ContentLoader.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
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
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.Hazards
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement

/** The three files the content pipeline writes (GDD 4.9). */
enum class ContentFile(val fileName: String, val contentType: String) {
    CREW_LINES("crew-lines.json", "crewLines"),
    HAZARD_TEXT("hazard-text.json", "hazardText"),
    SECTOR_EVENTS("sector-events.json", "sectorEvents"),
}

/**
 * One fixed crew quote (GDD 3.5, 4.9): what [crew] says when voting [action]. With [memoryType], it is the quote
 * for the strong memory of that type driving the vote (A.5) and may recall it with `{crewmate}` and `{hazard}`.
 */
@Serializable
data class CrewLineEntry(
    val crew: String,
    val action: Action,
    val memoryType: MemoryType? = null,
    val text: String,
)

/** The `crew-lines.json` file (GDD 4.9). */
@Serializable
data class CrewLinesFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String? = null,
    val generatedAt: String? = null,
    val generator: String? = null,
    val lines: List<CrewLineEntry>,
)

/** Which line of a hazard: its setup, or the outcome after it was passed, failed or aborted (GDD 4.9, B.5). */
@Serializable
enum class HazardLineSlot {
    @SerialName("setup") SETUP,
    @SerialName("passed") PASSED,
    @SerialName("failed") FAILED,
    @SerialName("aborted") ABORTED,
    ;

    companion object {
        /** The outcome slot for a hazard's [result] (B.5). */
        fun outcome(result: HazardResult): HazardLineSlot = when (result) {
            HazardResult.PASSED -> PASSED
            HazardResult.FAILED -> FAILED
            HazardResult.ABORTED -> ABORTED
        }
    }
}

/** One hazard line (GDD 4.9). [hazard] is the hazard's name as in 2.7. */
@Serializable
data class HazardLineEntry(
    val hazard: String,
    val slot: HazardLineSlot,
    val text: String,
)

/** The `hazard-text.json` file (GDD 4.9). */
@Serializable
data class HazardTextFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String? = null,
    val generatedAt: String? = null,
    val generator: String? = null,
    val lines: List<HazardLineEntry>,
)

/**
 * One choice of a sector event (GDD 4.9): its [label] and [effect] are copied from A.10 by code; [text] is written.
 * The effect's shape is A.10's, so it is kept as raw JSON here.
 */
@Serializable
data class SectorEventChoiceEntry(
    val label: String,
    val text: String,
    val effect: JsonElement? = null,
)

/** One sector event (GDD 4.9): [number] and [title] match A.10; [text] is written by the content pipeline. */
@Serializable
data class SectorEventEntry(
    val number: Int,
    val title: String,
    val text: String,
    val choices: List<SectorEventChoiceEntry> = emptyList(),
)

/** The `sector-events.json` file (GDD 4.9). */
@Serializable
data class SectorEventsFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String? = null,
    val generatedAt: String? = null,
    val generator: String? = null,
    val events: List<SectorEventEntry>,
)

/** Why a content file was rejected. The first problem found is reported. GDD 4.9. */
sealed interface ContentError : Error {
    val file: ContentFile

    /** Not JSON, or JSON that doesn't match the file contract (unknown field, unknown action...). */
    data class Malformed(override val file: ContentFile, val detail: String) : ContentError
    data class WrongFile(override val file: ContentFile, val game: String, val contentType: String) : ContentError
    data class UnsupportedSchemaVersion(override val file: ContentFile, val version: Int) : ContentError
    data class UnknownCrew(val name: String) : ContentError {
        override val file: ContentFile get() = ContentFile.CREW_LINES
    }
    data class UnknownHazard(val name: String) : ContentError {
        override val file: ContentFile get() = ContentFile.HAZARD_TEXT
    }
    /** The event number isn't one of A.10's 6 events. */
    data class UnknownEvent(val number: Int) : ContentError {
        override val file: ContentFile get() = ContentFile.SECTOR_EVENTS
    }
    /** A memory quote for a memory type or action the rules version never votes for that memory (3.5, A.5). */
    data class NotAReaction(val crew: String, val action: Action, val memoryType: MemoryType) : ContentError {
        override val file: ContentFile get() = ContentFile.CREW_LINES
    }
    data class Duplicate(override val file: ContentFile, val item: String) : ContentError
    data class BlankText(override val file: ContentFile, val item: String) : ContentError
    data class TooLong(override val file: ContentFile, val item: String, val length: Int, val limit: Int) : ContentError
    data class BannedWord(override val file: ContentFile, val item: String, val word: String) : ContentError
    data class PlaceholderNotAllowed(override val file: ContentFile, val item: String, val placeholder: String) :
        ContentError
    data class PlaceholderRepeated(override val file: ContentFile, val item: String, val placeholder: String, val count: Int) :
        ContentError
}

/**
 * Character limits for the fixed text. [quote] is the 80-character quote limit (4.6 stage 7). The hazard and event
 * limits are 2.14 G3's, not in the sections this loader cites, so they are parameters; `null` checks none.
 */
data class ContentLimits(
    val quote: Int = CrewVoteCheck.MAX_QUOTE_CHARACTERS,
    val hazardLine: Int? = null,
    val eventText: Int? = null,
) {
    init {
        require(quote > 0) { "The quote limit must be positive, was $quote" }
        require(hazardLine == null || hazardLine > 0) { "The hazard line limit must be positive, was $hazardLine" }
        require(eventText == null || eventText > 0) { "The event text limit must be positive, was $eventText" }
    }
}

/** The key of one crew quote. */
data class CrewLineKey(val crew: String, val action: Action, val memoryType: MemoryType?)

/**
 * The fixed crew quotes of the version without AI (GDD 3.5, 4.9). A missing quote returns `null`, and the caller
 * shows its plain default instead.
 */
class CrewLines internal constructor(
    private val quotes: Map<CrewLineKey, String>,
    private val limit: Int,
) {
    fun has(crew: String, action: Action, memoryType: MemoryType? = null): Boolean =
        CrewLineKey(crew, action, memoryType) in quotes

    /**
     * [crew]'s quote for voting [action]; with [memory], the quote for that strong memory driving the vote, filled
     * in from it (3.5: the quote recalls the memory). `null` when there is no quote, a placeholder has no value, or
     * the filled quote is longer than the quote limit.
     */
    fun quote(crew: String, action: Action, memory: CrewMemory? = null): String? {
        val template = quotes[CrewLineKey(crew, action, memory?.type)] ?: return null
        val found = ContentLoader.PLACEHOLDER.findAll(template).map { it.value }.toSet()
        val values = found.associateWith { valueFor(it, memory) ?: return null }
        val filled = ContentLoader.PLACEHOLDER.replace(template) { values.getValue(it.value) }
        return filled.takeIf { CrewVoteCheck.characterCount(it) <= limit }
    }

    /** These quotes as the rules version's [FallbackQuotes], with [plainDefault] for any missing quote (3.5, 4.9). */
    fun asFallbackQuotes(plainDefault: FallbackQuotes): FallbackQuotes =
        FallbackQuotes { member: CrewMember, action: Action, memory: CrewMemory? ->
            quote(member.name, action, memory) ?: plainDefault.quote(member, action, memory)
        }

    private fun valueFor(placeholder: String, memory: CrewMemory?): String? = when (placeholder) {
        "{crewmate}", "{leader}" -> memory?.crewmate
        "{hazard}" -> memory?.hazard?.name?.lowercase()
        else -> null
    }
}

/** Each hazard's setup and outcome lines (GDD 4.9). A missing line returns `null`. */
class HazardText internal constructor(private val lines: Map<Pair<String, HazardLineSlot>, String>) {
    fun line(hazard: Hazard, slot: HazardLineSlot): String? = lines[hazard.name to slot]

    fun setup(hazard: Hazard): String? = line(hazard, HazardLineSlot.SETUP)

    fun outcome(hazard: Hazard, result: HazardResult): String? = line(hazard, HazardLineSlot.outcome(result))
}

/** The text of the sector events, by A.10 number (GDD 4.9). A missing event returns `null`. */
class SectorEvents internal constructor(private val events: Map<Int, SectorEventEntry>) {
    fun event(number: Int): SectorEventEntry? = events[number]

    val numbers: Set<Int> get() = events.keys
}

/** All three content files, accepted (GDD 4.9: a content run is complete only when the loader accepts all three). */
data class GameContent(
    val crewLines: CrewLines,
    val hazardText: HazardText,
    val sectorEvents: SectorEvents,
)

/**
 * Loads and checks the content pipeline's files: `crew-lines.json`, `hazard-text.json`, `sector-events.json`.
 * GDD 4.9, 3.5.
 *
 * It repeats the checks code can decide: names, placeholders, banned words, character limits, and that event
 * numbers are A.10's. Crew quotes are limited to 80 characters (4.6 stage 7); a memory quote may only use its
 * memory type's placeholders (A.7, as in [MemoryLines.PLACEHOLDERS]), each at most once; every other text uses none.
 */
class ContentLoader(
    private val profanity: ProfanityFilter = WordListProfanityFilter.forGame(),
    private val limits: ContentLimits = ContentLimits(),
    private val crewNames: Set<String> = CREW_NAMES,
) {

    fun parseCrewLines(text: String): Result<CrewLines, ContentError> {
        val file = when (val r = decode(ContentFile.CREW_LINES, CrewLinesFile.serializer(), text)) {
            is Result.Error -> return Result.Error(r.error)
            is Result.Success -> r.data
        }
        header(ContentFile.CREW_LINES, file.game, file.contentType, file.schemaVersion)?.let { return Result.Error(it) }
        val quotes = linkedMapOf<CrewLineKey, String>()
        for (line in file.lines) {
            val item = crewItem(line)
            if (line.crew !in crewNames) return Result.Error(ContentError.UnknownCrew(line.crew))
            val type = line.memoryType
            if (type != null && line.action !in reactionActions(type)) {
                return Result.Error(ContentError.NotAReaction(line.crew, line.action, type))
            }
            val key = CrewLineKey(line.crew, line.action, type)
            if (key in quotes) return Result.Error(ContentError.Duplicate(ContentFile.CREW_LINES, item))
            val allowed = type?.let { MemoryLines.PLACEHOLDERS.getValue(it) } ?: emptyList()
            checkText(ContentFile.CREW_LINES, item, line.text, limits.quote, allowed)?.let { return Result.Error(it) }
            quotes[key] = line.text
        }
        return Result.Success(CrewLines(quotes, limits.quote))
    }

    fun parseHazardText(text: String): Result<HazardText, ContentError> {
        val file = when (val r = decode(ContentFile.HAZARD_TEXT, HazardTextFile.serializer(), text)) {
            is Result.Error -> return Result.Error(r.error)
            is Result.Success -> r.data
        }
        header(ContentFile.HAZARD_TEXT, file.game, file.contentType, file.schemaVersion)?.let { return Result.Error(it) }
        val lines = linkedMapOf<Pair<String, HazardLineSlot>, String>()
        for (line in file.lines) {
            val item = "${line.hazard}/${line.slot.name.lowercase()}"
            if (Hazards.byName(line.hazard) == null) return Result.Error(ContentError.UnknownHazard(line.hazard))
            val key = line.hazard to line.slot
            if (key in lines) return Result.Error(ContentError.Duplicate(ContentFile.HAZARD_TEXT, item))
            checkText(ContentFile.HAZARD_TEXT, item, line.text, limits.hazardLine, emptyList())?.let { return Result.Error(it) }
            lines[key] = line.text
        }
        return Result.Success(HazardText(lines))
    }

    fun parseSectorEvents(text: String): Result<SectorEvents, ContentError> {
        val f = ContentFile.SECTOR_EVENTS
        val file = when (val r = decode(f, SectorEventsFile.serializer(), text)) {
            is Result.Error -> return Result.Error(r.error)
            is Result.Success -> r.data
        }
        header(f, file.game, file.contentType, file.schemaVersion)?.let { return Result.Error(it) }
        val events = linkedMapOf<Int, SectorEventEntry>()
        for (event in file.events) {
            val item = "event ${event.number}"
            if (event.number !in 1..EVENT_COUNT) return Result.Error(ContentError.UnknownEvent(event.number))
            if (event.number in events) return Result.Error(ContentError.Duplicate(f, item))
            checkText(f, "$item title", event.title, null, emptyList())?.let { return Result.Error(it) }
            checkText(f, item, event.text, limits.eventText, emptyList())?.let { return Result.Error(it) }
            event.choices.forEachIndexed { i, choice ->
                val choiceItem = "$item choice ${i + 1}"
                checkText(f, "$choiceItem label", choice.label, null, emptyList())?.let { return Result.Error(it) }
                checkText(f, choiceItem, choice.text, limits.eventText, emptyList())?.let { return Result.Error(it) }
            }
            events[event.number] = event
        }
        return Result.Success(SectorEvents(events))
    }

    /** Loads all three files; the first problem found is reported (4.9). */
    fun load(crewLines: String, hazardText: String, sectorEvents: String): Result<GameContent, ContentError> {
        val crew = when (val r = parseCrewLines(crewLines)) {
            is Result.Error -> return Result.Error(r.error)
            is Result.Success -> r.data
        }
        val hazards = when (val r = parseHazardText(hazardText)) {
            is Result.Error -> return Result.Error(r.error)
            is Result.Success -> r.data
        }
        val events = when (val r = parseSectorEvents(sectorEvents)) {
            is Result.Error -> return Result.Error(r.error)
            is Result.Success -> r.data
        }
        return Result.Success(GameContent(crew, hazards, events))
    }

    private fun <T> decode(file: ContentFile, strategy: DeserializationStrategy<T>, text: String): Result<T, ContentError> =
        try {
            Result.Success(ContractJson.json.decodeFromString(strategy, text))
        } catch (e: SerializationException) {
            Result.Error(ContentError.Malformed(file, e.message ?: "invalid JSON"))
        } catch (e: IllegalArgumentException) {
            Result.Error(ContentError.Malformed(file, e.message ?: "invalid JSON"))
        }

    private fun header(file: ContentFile, game: String, contentType: String, version: Int): ContentError? = when {
        game != GAME || contentType != file.contentType -> ContentError.WrongFile(file, game, contentType)
        version != SCHEMA_VERSION -> ContentError.UnsupportedSchemaVersion(file, version)
        else -> null
    }

    private fun checkText(file: ContentFile, item: String, text: String, limit: Int?, allowed: List<String>): ContentError? {
        if (text.isBlank()) return ContentError.BlankText(file, item)
        if (limit != null) {
            val length = CrewVoteCheck.characterCount(text)
            if (length > limit) return ContentError.TooLong(file, item, length, limit)
        }
        profanity.firstProfanity(text)?.let { return ContentError.BannedWord(file, item, it) }
        val found = PLACEHOLDER.findAll(text).map { it.value }.toList()
        found.firstOrNull { it !in allowed }?.let { return ContentError.PlaceholderNotAllowed(file, item, it) }
        for (placeholder in allowed) {
            val count = found.count { it == placeholder }
            if (count > 1) return ContentError.PlaceholderRepeated(file, item, placeholder, count)
        }
        return null
    }

    private fun crewItem(line: CrewLineEntry): String =
        listOfNotNull(line.crew, line.action.name.lowercase(), line.memoryType?.name).joinToString("/")

    companion object {
        const val GAME = "Starship Dispatch"
        const val SCHEMA_VERSION = 1

        /** The 6 sector events (4.9, A.10). */
        const val EVENT_COUNT = 6

        /** The recruits, one sector event each (2.6). */
        val RECRUIT_NAMES: List<String> = listOf("Kade", "Mira")

        /** Every crew member who can have quotes: the starting crew and the recruits (2.6). */
        val CREW_NAMES: Set<String> = (StartingCrew.all.map { it.name } + RECRUIT_NAMES).toSet()

        // Both braces escaped: Android's ICU regex engine rejects an unescaped "}".
        internal val PLACEHOLDER = Regex("""\{[^{}]*\}""")

        /**
         * The actions the rules version votes when a strong memory of [type] drives the vote (A.5, via
         * [CrewRules]): Abort for a crewmate's death; the order's action for a disobedience that hurt a crewmate.
         * Other types never drive a vote, so they have no memory quotes.
         */
        fun reactionActions(type: MemoryType): Set<Action> = when (type) {
            MemoryType.CREWMATE_DIED_AFTER_MY_DECISION -> setOf(Action.ABORT)
            MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE -> Order.entries.mapNotNull { CrewRules.orderAction(it) }.toSet()
            else -> emptySet()
        }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/ContentLoaderTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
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
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.fail

class ContentLoaderTest {

    private val loader = ContentLoader()
    private val died = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION

    private fun crewFile(vararg lines: CrewLineEntry, contentType: String = "crewLines", version: Int = 1): String =
        ContractJson.json.encodeToString(
            CrewLinesFile.serializer(),
            CrewLinesFile(game = "Starship Dispatch", contentType = contentType, schemaVersion = version, lines = lines.toList()),
        )

    private fun hazardFile(vararg lines: HazardLineEntry): String = ContractJson.json.encodeToString(
        HazardTextFile.serializer(),
        HazardTextFile(game = "Starship Dispatch", contentType = "hazardText", schemaVersion = 1, lines = lines.toList()),
    )

    private fun eventFile(vararg events: SectorEventEntry): String = ContractJson.json.encodeToString(
        SectorEventsFile.serializer(),
        SectorEventsFile(game = "Starship Dispatch", contentType = "sectorEvents", schemaVersion = 1, events = events.toList()),
    )

    private fun <T> Result<T, ContentError>.ok(): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("Expected success, was $error")
    }

    private fun <T> Result<T, ContentError>.err(): ContentError = when (this) {
        is Result.Success -> fail("Expected an error, was $data")
        is Result.Error -> error
    }

    private val okaforReyes = CrewLineEntry("Okafor", Action.ABORT, died, "Not losing another one. Not like {crewmate}.")
    private val vasquezPush = CrewLineEntry("Vasquez", Action.PUSH_DEEPER, null, "We need every drop.")

    @Test
    fun loadsAllThreeFiles() {
        val content = loader.load(
            crewFile(okaforReyes, vasquezPush),
            hazardFile(HazardLineEntry("Cave-in", HazardLineSlot.SETUP, "The tunnel roof groans.")),
            eventFile(SectorEventEntry(1, "Distress call", "A signal from a drifting hull.", listOf(SectorEventChoiceEntry("Answer", "We go.")))),
        ).ok()
        assertEquals("We need every drop.", content.crewLines.quote("Vasquez", Action.PUSH_DEEPER))
        assertEquals("The tunnel roof groans.", content.hazardText.setup(Hazards.caveIn))
        assertEquals("A signal from a drifting hull.", content.sectorEvents.event(1)?.text)
    }

    @Test
    fun memoryQuoteRecallsTheCrewmateAsInTheKeyMoment() {
        val lines = loader.parseCrewLines(crewFile(okaforReyes)).ok()
        val memory = CrewMemory.formed(died, 3, Hazards.swarmNest, "Reyes")
        assertEquals("Not losing another one. Not like Reyes.", lines.quote("Okafor", Action.ABORT, memory))
        assertEquals("Not losing another one. Not like Tomas.", lines.quote("Okafor", Action.ABORT, Backstory.okaforTomas))
    }

    @Test
    fun rulesVersionQuotesTheMostRecentApplyingMemory() {
        val quotes = loader.parseCrewLines(crewFile(okaforReyes)).ok()
            .asFallbackQuotes { _, _, _ -> "default" }
        val reyes = CrewMemory.formed(died, 3, Hazards.swarmNest, "Reyes")
        val lin = CrewMemory.formed(died, 3, Hazards.burrowingPredators, "Lin")
        val request = CrewDecisionRequest(
            crewMember = StartingCrew.okafor,
            isLeader = true,
            memories = CrewMemoryLog(listOf(reyes, lin)),
            sector = 3,
            aboard = listOf(CrewmateAboard(StartingCrew.vasquez, 1)),
            planet = Planet(Resource.FUEL, 4),
            hazard = Hazards.territorialBeast,
            hazardNumber = 1,
            missionSoFar = MissionSoFar(),
            order = Order.BRING_IT_HOME,
            ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5),
        )
        val decision = RulesCrewDecider(quotes).vote(request)
        assertEquals(Action.ABORT, decision.action)
        assertEquals("Vasquez", decision.protect)
        assertEquals("Not losing another one. Not like Lin.", decision.reason)
    }

    @Test
    fun missingQuoteUsesThePlainDefault() {
        val plain = FallbackQuotes { member, action, _ -> "${member.name}: ${action.name}" }
        val quotes = loader.parseCrewLines(crewFile(vasquezPush)).ok().asFallbackQuotes(plain)
        assertEquals("We need every drop.", quotes.quote(StartingCrew.vasquez, Action.PUSH_DEEPER, null))
        assertEquals("Lin: PROCEED", quotes.quote(StartingCrew.lin, Action.PROCEED, null))
    }

    @Test
    fun filledQuoteOverTheLimitIsReplacedByTheDefault() {
        val template = "A".repeat(70) + " {hazard}"
        val lines = loader.parseCrewLines(crewFile(CrewLineEntry("Okafor", Action.ABORT, died, template))).ok()
        val memory = CrewMemory.formed(died, 3, Hazards.stormTrackingBeacon, "Reyes")
        assertNull(lines.quote("Okafor", Action.ABORT, memory))
    }

    @Test
    fun traitQuoteCannotUsePlaceholders() {
        val error = loader.parseCrewLines(crewFile(CrewLineEntry("Lin", Action.PROCEED, null, "For {crewmate}."))).err()
        assertIs<ContentError.PlaceholderNotAllowed>(error)
        assertEquals("{crewmate}", error.placeholder)
    }

    @Test
    fun memoryQuoteCannotRepeatAPlaceholder() {
        val error = loader.parseCrewLines(crewFile(CrewLineEntry("Okafor", Action.ABORT, died, "{crewmate}, {crewmate}."))).err()
        assertIs<ContentError.PlaceholderRepeated>(error)
    }

    @Test
    fun quoteLongerThanEightyCharactersIsRejected() {
        val error = loader.parseCrewLines(crewFile(CrewLineEntry("Lin", Action.ABORT, null, "a".repeat(81)))).err()
        assertIs<ContentError.TooLong>(error)
        assertEquals(81, error.length)
        assertEquals(80, error.limit)
    }

    @Test
    fun bannedWordIsRejected() {
        val error = loader.parseCrewLines(crewFile(CrewLineEntry("Okafor", Action.PUSH_DEEPER, null, "Hell no, we go on."))).err()
        assertIs<ContentError.BannedWord>(error)
        assertEquals("Hell", error.word)
    }

    @Test
    fun unknownCrewIsRejectedAndRecruitsAreKnown() {
        assertIs<ContentError.UnknownCrew>(loader.parseCrewLines(crewFile(CrewLineEntry("Tomas", Action.ABORT, null, "No."))).err())
        loader.parseCrewLines(crewFile(CrewLineEntry("Kade", Action.PUSH_DEEPER, null, "Faster."))).ok()
        loader.parseCrewLines(crewFile(CrewLineEntry("Mira", Action.PROCEED, null, "Steady."))).ok()
    }

    @Test
    fun memoryQuoteMustBeTheMemorysReaction() {
        assertIs<ContentError.NotAReaction>(
            loader.parseCrewLines(crewFile(CrewLineEntry("Okafor", Action.PUSH_DEEPER, died, "Go."))).err(),
        )
        assertIs<ContentError.NotAReaction>(
            loader.parseCrewLines(crewFile(CrewLineEntry("Lin", Action.ABORT, MemoryType.OVERRULED_BY, "No."))).err(),
        )
        loader.parseCrewLines(
            crewFile(
                CrewLineEntry("Reyes", Action.PUSH_DEEPER, MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, "Orders are orders."),
                CrewLineEntry("Reyes", Action.ABORT, MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, "Not again."),
            ),
        ).ok()
    }

    @Test
    fun duplicateQuoteIsRejected() {
        assertIs<ContentError.Duplicate>(loader.parseCrewLines(crewFile(vasquezPush, vasquezPush)).err())
    }

    @Test
    fun wrongFileAndVersionAreRejected() {
        assertIs<ContentError.WrongFile>(loader.parseHazardText(crewFile(vasquezPush)).err())
        assertIs<ContentError.UnsupportedSchemaVersion>(loader.parseCrewLines(crewFile(vasquezPush, version = 2)).err())
    }

    @Test
    fun unknownFieldIsMalformed() {
        val text = """{"game":"Starship Dispatch","contentType":"crewLines","schemaVersion":1,"lines":[],"extra":1}"""
        assertIs<ContentError.Malformed>(loader.parseCrewLines(text).err())
        assertIs<ContentError.Malformed>(loader.parseCrewLines("not json").err())
    }

    @Test
    fun hazardLinesAreFoundBySlotAndResult() {
        val text = loader.parseHazardText(
            hazardFile(
                HazardLineEntry("Acid storm", HazardLineSlot.SETUP, "The sky turns green."),
                HazardLineEntry("Acid storm", HazardLineSlot.FAILED, "The suits blister."),
            ),
        ).ok()
        assertEquals("The sky turns green.", text.setup(Hazards.acidStorm))
        assertEquals("The suits blister.", text.outcome(Hazards.acidStorm, HazardResult.FAILED))
        assertNull(text.outcome(Hazards.acidStorm, HazardResult.PASSED))
    }

    @Test
    fun hazardTextRejectsUnknownHazardDuplicatesAndPlaceholders() {
        assertIs<ContentError.UnknownHazard>(
            loader.parseHazardText(hazardFile(HazardLineEntry("Lava lake", HazardLineSlot.SETUP, "Hot."))).err(),
        )
        val line = HazardLineEntry("Cave-in", HazardLineSlot.PASSED, "Through.")
        assertIs<ContentError.Duplicate>(loader.parseHazardText(hazardFile(line, line)).err())
        assertIs<ContentError.PlaceholderNotAllowed>(
            loader.parseHazardText(hazardFile(HazardLineEntry("Cave-in", HazardLineSlot.FAILED, "{crewmate} is hit."))).err(),
        )
    }

    @Test
    fun hazardLineLimitIsAParameter() {
        val strict = ContentLoader(limits = ContentLimits(hazardLine = 10))
        val file = hazardFile(HazardLineEntry("Cave-in", HazardLineSlot.SETUP, "The tunnel roof groans."))
        assertIs<ContentError.TooLong>(strict.parseHazardText(file).err())
        loader.parseHazardText(file).ok()
    }

    @Test
    fun eventNumbersMustBeOneToSix() {
        val events = loader.parseSectorEvents(
            eventFile(*(1..6).map { SectorEventEntry(it, "Event $it", "Text $it.") }.toTypedArray()),
        ).ok()
        assertEquals((1..6).toSet(), events.numbers)
        val seven = loader.parseSectorEvents(eventFile(SectorEventEntry(7, "Seven", "Text."))).err()
        assertIs<ContentError.UnknownEvent>(seven)
        assertEquals(7, seven.number)
        assertIs<ContentError.UnknownEvent>(loader.parseSectorEvents(eventFile(SectorEventEntry(0, "Zero", "Text."))).err())
    }

    @Test
    fun eventsRejectDuplicatesAndBlankText() {
        val event = SectorEventEntry(2, "Title", "Text.")
        assertIs<ContentError.Duplicate>(loader.parseSectorEvents(eventFile(event, event)).err())
        assertIs<ContentError.BlankText>(loader.parseSectorEvents(eventFile(SectorEventEntry(3, " ", "Text."))).err())
        assertIs<ContentError.BlankText>(
            loader.parseSectorEvents(eventFile(SectorEventEntry(3, "Title", "Text.", listOf(SectorEventChoiceEntry("Go", ""))))).err(),
        )
    }

    @Test
    fun loadReportsTheFirstFileThatFails() {
        val error = loader.load(
            crewFile(vasquezPush),
            hazardFile(HazardLineEntry("Lava lake", HazardLineSlot.SETUP, "Hot.")),
            eventFile(SectorEventEntry(9, "Nine", "Text.")),
        ).err()
        assertEquals(ContentFile.HAZARD_TEXT, error.file)
    }
}
```