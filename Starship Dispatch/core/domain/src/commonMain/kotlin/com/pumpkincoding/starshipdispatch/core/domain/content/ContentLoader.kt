package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Why a content file was rejected (GDD v1.5 4.9). */
sealed interface ContentError : Error {
    data class Malformed(val message: String) : ContentError
    data class WrongFile(val expected: String, val game: String, val contentType: String) : ContentError
    data class UnsupportedSchemaVersion(val version: Int) : ContentError
    data class TextTooLong(val item: String, val length: Int, val limit: Int) : ContentError
    data class PlaceholderNotAllowed(val item: String, val placeholder: String) : ContentError
    data class Duplicate(val item: String) : ContentError
}

/**
 * The crew's fixed quotes from `crew-lines.json` (GDD v1.5 4.9, 3.5). As the rules version's [FallbackQuotes], a
 * vote's quote is the crew member's memory line when a strong memory drove it (Okafor's backstory uses his backstory
 * line), otherwise their action line, otherwise the action's name as a sentence. `{crewmate}` is filled from the
 * memory; a filled line longer than 80 characters (4.6 stage 7) falls through to the next choice.
 */
class CrewLines internal constructor(
    private val actions: Map<Pair<String, Action>, String>,
    private val memories: Map<Pair<String, MemoryType>, String>,
    private val backstories: Map<String, String>,
    private val refusals: Map<String, String>,
) : FallbackQuotes {

    override fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String {
        val speaker = crewMember.name.lowercase()
        if (memory != null) {
            val line = if (memory in Backstory.forCrew(crewMember)) {
                backstories[speaker]
            } else {
                memories[speaker to memory.type]?.let { fillOrNull(it, memory.crewmate) }
            }
            line?.takeIf { it.length <= ContentLoader.QUOTE_LIMIT }?.let { return it }
        }
        actions[speaker to action]?.let { return it }
        return plainDefault(action)
    }

    /** [crewMember]'s refusal to fly with [crewmate] (Distrust, 2.3 Dispatch), or `null` if they have none. */
    fun refusal(crewMember: CrewMember, crewmate: String): String? =
        refusals[crewMember.name.lowercase()]?.let { fillOrNull(it, crewmate) }

    companion object {
        /** The action's name as a sentence, the last fallback (GDD v1.5 4.9). */
        fun plainDefault(action: Action): String = when (action) {
            Action.PUSH_DEEPER -> "Push deeper."
            Action.PROCEED -> "Proceed."
            Action.ABORT -> "Abort."
        }
    }
}

/** One hazard's setup and outcome lines from `hazard-text.json` (GDD v1.5 4.9). */
data class HazardLines(
    val setup: String,
    val passed: String,
    val failed: String,
    val aborted: String,
) {
    /** The outcome line for [result]; `{crewmate}` in a failed outcome is the crew member hurt. */
    fun outcome(result: HazardResult, injured: String? = null): String = when (result) {
        HazardResult.PASSED -> passed
        HazardResult.ABORTED -> aborted
        HazardResult.FAILED -> fill(failed, injured)
    }
}

/** The 12 hazards' lines, by hazard name (GDD 2.7, v1.5 4.9). */
class HazardText internal constructor(private val byName: Map<String, HazardLines>) {
    fun forHazard(name: String): HazardLines? = byName[name]
    val names: Set<String> get() = byName.keys
}

/** One choice of a sector event (GDD 2.11, A.10, v1.5 4.9). */
data class EventChoiceText(val key: String, val label: String, val effectText: String, val result: String)

/** One sector event's text (GDD 2.11, A.10, v1.5 4.9). */
data class SectorEventText(val id: String, val title: String, val intro: String, val choices: List<EventChoiceText>)

/** The sector events' text, by ID (E1-E6). */
class SectorEventsText internal constructor(private val byId: Map<String, SectorEventText>) {
    fun event(id: String): SectorEventText? = byId[id]
    val ids: Set<String> get() = byId.keys
}

/**
 * Loads the content tools' JSON (GDD v1.5 4.9): `crew-lines.json`, `hazard-text.json` and `sector-events.json`.
 * Checks the header, the placeholders each text may use, and the character limits (2.14 G3, 4.6 stage 7).
 */
object ContentLoader {
    const val GAME = "Starship Dispatch"
    const val SCHEMA_VERSION = 1

    /** Crew quotes: 80 characters (4.6 stage 7, G3). */
    const val QUOTE_LIMIT = 80

    /** Hazard setup and outcome lines, and an event's result line: 160 (G3). */
    const val LINE_LIMIT = 160

    /** Event introduction: 240 (G3). */
    const val EVENT_INTRO_LIMIT = 240

    /** Choice label: 60 (G3). */
    const val CHOICE_LABEL_LIMIT = 60

    private val json = Json { ignoreUnknownKeys = true }

    fun crewLines(text: String): Result<CrewLines, ContentError> {
        val file = decode<CrewLinesFile>(text) ?: return decodeError(text)
        header(file.header(), "crewLines")?.let { return Result.Error(it) }
        val actions = mutableMapOf<Pair<String, Action>, String>()
        val memories = mutableMapOf<Pair<String, MemoryType>, String>()
        val backstories = mutableMapOf<String, String>()
        val refusals = mutableMapOf<String, String>()
        for (line in file.lines) {
            checkText(line.id, line.text, QUOTE_LIMIT, allowed = setOf("{crewmate}"))?.let { return Result.Error(it) }
            val speaker = line.speakerId.lowercase()
            val fresh = when (line.kind) {
                "action" -> line.action?.let { actions.put(speaker to it, line.text) == null }
                "memory" -> line.memoryType?.let { memories.put(speaker to it, line.text) == null }
                "backstory" -> backstories.put(speaker, line.text) == null
                "refusal" -> refusals.put(speaker, line.text) == null
                else -> return Result.Error(ContentError.Malformed("${line.id}: unknown kind ${line.kind}"))
            } ?: return Result.Error(ContentError.Malformed("${line.id}: a ${line.kind} line needs its action or memory type"))
            if (!fresh) return Result.Error(ContentError.Duplicate(line.id))
        }
        return Result.Success(CrewLines(actions, memories, backstories, refusals))
    }

    fun hazardText(text: String): Result<HazardText, ContentError> {
        val file = decode<HazardTextFile>(text) ?: return decodeError(text)
        header(file.header(), "hazardText")?.let { return Result.Error(it) }
        val byName = mutableMapOf<String, HazardLines>()
        for (h in file.hazards) {
            val parts = listOf("setup" to h.setup, "passed" to h.passed, "failed" to h.failed, "aborted" to h.aborted)
            for ((slot, t) in parts) {
                val allowed = if (slot == "failed") setOf("{crewmate}") else emptySet()
                checkText("${h.id}.$slot", t.text, LINE_LIMIT, allowed)?.let { return Result.Error(it) }
            }
            if (byName.put(h.name, HazardLines(h.setup.text, h.passed.text, h.failed.text, h.aborted.text)) != null) {
                return Result.Error(ContentError.Duplicate(h.id))
            }
        }
        return Result.Success(HazardText(byName))
    }

    fun sectorEvents(text: String): Result<SectorEventsText, ContentError> {
        val file = decode<SectorEventsFile>(text) ?: return decodeError(text)
        header(file.header(), "sectorEvents")?.let { return Result.Error(it) }
        val allowed = setOf("{crewmate}", "{crewmateA}", "{crewmateB}")
        val byId = mutableMapOf<String, SectorEventText>()
        for (e in file.events) {
            checkText("${e.id}.intro", e.intro.text, EVENT_INTRO_LIMIT, allowed)?.let { return Result.Error(it) }
            val choices = e.choices.map { c ->
                checkText("${e.id}.${c.key}.label", c.label, CHOICE_LABEL_LIMIT, allowed)?.let { return Result.Error(it) }
                checkText("${e.id}.${c.key}.result", c.result.text, LINE_LIMIT, allowed)?.let { return Result.Error(it) }
                EventChoiceText(c.key, c.label, c.effectText, c.result.text)
            }
            if (byId.put(e.id, SectorEventText(e.id, e.title, e.intro.text, choices)) != null) {
                return Result.Error(ContentError.Duplicate(e.id))
            }
        }
        return Result.Success(SectorEventsText(byId))
    }

    // --- Internals -------------------------------------------------------------------------------------------

    private inline fun <reified T> decode(text: String): T? = try {
        json.decodeFromString<T>(text)
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun <T> decodeError(text: String): Result<T, ContentError> {
        val message = try {
            json.decodeFromString<Header>(text)
            "the items don't match the format"
        } catch (e: SerializationException) {
            e.message ?: "invalid JSON"
        } catch (e: IllegalArgumentException) {
            e.message ?: "invalid JSON"
        }
        return Result.Error(ContentError.Malformed(message))
    }

    private fun header(h: Header, contentType: String): ContentError? = when {
        h.game != GAME || h.contentType != contentType -> ContentError.WrongFile(contentType, h.game, h.contentType)
        h.schemaVersion != SCHEMA_VERSION -> ContentError.UnsupportedSchemaVersion(h.schemaVersion)
        else -> null
    }

    /** Checks [text]'s placeholders and its length with placeholders filled by a name up to 10 characters long. */
    private fun checkText(item: String, text: String, limit: Int, allowed: Set<String>): ContentError? {
        val found = PLACEHOLDER.findAll(text).map { it.value }.toList()
        found.firstOrNull { it !in allowed }?.let { return ContentError.PlaceholderNotAllowed(item, it) }
        val filled = found.fold(text.length) { length, p -> length - p.length + LONGEST_NAME }
        if (text.isBlank() || filled > limit) return ContentError.TextTooLong(item, filled, limit)
        return null
    }

    /** The longest crew name (the game's crew: Reyes, Okafor, Lin, Vasquez, Kade, Mira; Okafor's Tomas). */
    private const val LONGEST_NAME = 7
}

// Both braces escaped: Android's ICU regex engine rejects an unescaped "}", though the JVM accepts it.
private val PLACEHOLDER = Regex("""\{[^{}]*\}""")

/** Replaces `{crewmate}` with [name]; `null` when the line needs a name it doesn't get. */
internal fun fillOrNull(text: String, name: String?): String? =
    if ("{crewmate}" !in text) text else name?.let { text.replace("{crewmate}", it) }

/** For a failed hazard's outcome: the crew member hurt, or "a crewmate" if the report names no one. */
internal fun fill(text: String, name: String?): String = fillOrNull(text, name) ?: text.replace("{crewmate}", "a crewmate")

// --- The files' JSON (GDD v1.5 4.9) ---------------------------------------------------------------------------

@Serializable
internal data class Header(val game: String, val contentType: String, val schemaVersion: Int)

@Serializable
internal data class TextField(val text: String)

@Serializable
internal data class CrewLineItem(
    val id: String,
    val speakerId: String,
    val kind: String,
    val action: Action? = null,
    val memoryType: MemoryType? = null,
    val text: String,
)

@Serializable
internal data class CrewLinesFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val lines: List<CrewLineItem>,
) {
    fun header() = Header(game, contentType, schemaVersion)
}

@Serializable
internal data class HazardItem(
    val id: String,
    val name: String,
    val setup: TextField,
    val passed: TextField,
    val failed: TextField,
    val aborted: TextField,
)

@Serializable
internal data class HazardTextFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val hazards: List<HazardItem>,
) {
    fun header() = Header(game, contentType, schemaVersion)
}

@Serializable
internal data class ChoiceItem(
    val key: String,
    val label: String,
    val effectText: String,
    val result: TextField,
)

@Serializable
internal data class EventItem(
    val id: String,
    val title: String,
    val intro: TextField,
    val choices: List<ChoiceItem>,
)

@Serializable
internal data class SectorEventsFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val events: List<EventItem>,
) {
    fun header() = Header(game, contentType, schemaVersion)
}
