# F16, attempt 1: request

## System block 1: context (cached)

# Starship Dispatch GDD v1.5: sections cited by F16


### 2.10 Void Storm, Ship Time and Jumping

**The storm homes in on energy signatures:** shuttle drives, scan pulses and Medbay cycles. A powered-down ship is hard to find. So the game measures time in **ship time**, which:
- **runs only while at least one shuttle is out.** With no shuttles out, the storm holds, and so do injury timers;
- jumps forward **1 hour per Deep Scan**, and to the next recovery when the player **Rests**. Both need every shuttle home and move the storm by the same amount.

Several shuttles out at once share the same ship time, so the Shuttle Bay upgrade gets more done before the storm arrives.

**The storm:**
- starts **1.5 sectors behind** the ship and advances **1 sector for every 4 hours** of ship time. The ship must leave Sector 4 within 18 hours of ship time.
- doesn't move during the 2-mission tutorial.
- **Away from the game:** missions finish in real time while the app is closed, and ship time only runs while they're out. The game can only be lost while the player is away if they confirmed a launch after the storm warning.

**Jumping:**

| Jump | 1→2 | 2→3 | 3→4 | 4→5 |
|---|---|---|---|---|
| Fuel cost | 125 | 150 | 175 | 200 |

The full run needs **650 fuel**. Every shuttle must be home to jump; any shuttle can be recalled (A.9).

### A.9 Ship Time, Tutorial, Recall and Jumping

- **Ship time** runs while at least one shuttle is out. Deep Scan (+1 hour) and Rest (to the next recovery) advance it instantly and are available only with every shuttle home; Rest only when someone is injured.
- **Confirmation:** Rest or Deep Scan that would let the storm reach the ship, and a launch whose longest possible return time (every hazard pushed) is later than the storm's arrival, ask for confirmation first. Event options that would let the storm reach the ship aren't offered (every event has a safe option).
- **Tutorial:** two scripted missions on two fixed 1★ planets outside Sector 1's four, 2 minutes each, with fixed outcomes (2.2). Deep Scan, Rest, Recall and upgrades are locked, and the storm doesn't move, until both missions are collected.
- **Recall:** each hazard is decided at the end of its part of the trip. A recall turns the shuttle back as if the crew had aborted at their next hazard: decided hazards keep all their results, and the rest of the sealed result is discarded.
- **Jump:** needs every shuttle home and enough fuel. Leftover fuel and ore carry over; unvisited planets are left behind.


# Contract sections (GDD Appendix B), included in every brief: JSON field names and shapes come from here


### B.1 Crew Agent Input Contract

| Field | Contents | Why the agent needs it |
|---|---|---|
| `crewMember` | Name, class, trait, rank | Who they are |
| `isLeader` | Whether their vote decides | A leader's choice carries more weight |
| `memories` | All 5: type, strength, whether it applies now, sector, hazard and category, crewmate, when a strong memory fades | Their history |
| `aboard` | Each crewmate: name, class, trait, rank, and this crew member's relationship score toward them | Who they're with; whether to protect someone |
| `planet` | Resource type, danger, planned duration | Greed and risk |
| `hazard` | Name, category, number (1 of 2), whether a counter class is aboard | The situation |
| `missionSoFar` | Cargo collected, earlier hazards and their results | What has already happened |
| `order` | The Captain's Order | Obedience |
| `ship` | Fuel, fuel needed for the next jump, storm distance in ship hours, crew injured on the ship | Urgency; a Cautious crew member's trigger |
| `allowedActions` | The actions the rules allow for this vote | Limits the choice; also builds the output schema |

### B.2 Example Input (Stage 4)

```json
{
  "crewMember": {
    "name": "Okafor",
    "class": "Soldier",
    "trait": "Reckless",
    "rank": 3
  },
  "isLeader": true,
  "memories": [
    {
      "type": "CREWMATE_DIED_AFTER_MY_DECISION",
      "strength": "strong",
      "appliesNow": true,
      "sector": 3,
      "hazard": "Swarm nest",
      "category": "Fauna",
      "crewmate": "Reyes",
      "strongThroughSector": 4
    },
    {
      "type": "CREWMATE_DIED_AFTER_MY_DECISION",
      "strength": "normal",
      "appliesNow": false,
      "sector": 0,
      "hazard": "Cave-in",
      "category": "Structural",
      "crewmate": "Tomas"
    }
  ],
  "aboard": [
    {
      "name": "Vasquez",
      "class": "Engineer",
      "trait": "Greedy",
      "rank": 2,
      "myRelationship": 1
    }
  ],
  "planet": {
    "resource": "fuel",
    "danger": 4,
    "plannedMinutes": 60
  },
  "hazard": {
    "name": "Territorial beast",
    "category": "Fauna",
    "number": 1,
    "of": 2,
    "counterAboard": true
  },
  "missionSoFar": {
    "cargo": 0,
    "earlierHazards": []
  },
  "order": "BRING_IT_HOME",
  "ship": {
    "fuel": 120,
    "fuelNeededToJump": 200,
    "stormShipHours": 2.5,
    "injuredOnShip": []
  },
  "allowedActions": ["push_deeper", "proceed", "abort"]
}
```

Okafor is Reckless, so normally only `push_deeper` and `proceed` are allowed. His memory of Reyes applies (a Fauna hazard with a crewmate aboard), so it adds `abort`. His backstory memory of Tomas has faded to normal.

### B.3 Output Schema (Stage 4)

Enforced by the API's structured output. The `action` list is built for each call from `allowedActions`.

```json
{
  "type": "object",
  "properties": {
    "action": {
      "type": "string",
      "enum": ["push_deeper", "proceed", "abort"]
    },
    "protect": {
      "type": ["string", "null"]
    },
    "reason": {
      "type": "string"
    }
  },
  "required": ["action", "protect", "reason"],
  "additionalProperties": false
}
```

### B.4 Crew Agent Reply (Stage 5)

```json
{
  "action": "abort",
  "protect": "Vasquez",
  "reason": "Not losing another one. Not like Reyes."
}
```

### B.5 Mission Report Sent to the App (Stage 11, Abbreviated)

```json
{
  "missionId": "m-0412",
  "returnedEarly": true,
  "minutesAway": 15,
  "hazards": [
    {
      "name": "Territorial beast",
      "votes": [
        {
          "crew": "Vasquez",
          "action": "push_deeper",
          "quote": "We need every drop."
        },
        {
          "crew": "Okafor",
          "action": "abort",
          "protect": "Vasquez",
          "quote": "Not losing another one. Not like Reyes."
        }
      ],
      "decision": "abort",
      "decidedBy": "Okafor",
      "tags": [
        {
          "crew": "Okafor",
          "tag": "ACTED_AGAINST_TYPE",
          "memoryOf": "Reyes"
        },
        {
          "crew": "Vasquez",
          "tag": "SHIELDED"
        }
      ]
    }
  ],
  "cargo": {
    "fuel": 0
  },
  "planetStillAvailable": true,
  "relationshipChanges": [
    {
      "from": "Vasquez",
      "to": "Okafor",
      "change": 1
    }
  ],
  "newStrongMemories": [],
  "usedFallback": false
}
```


# Checklist rows of the features this one depends on (already built)


- F01 Core data models: crew, classes, traits, hazards, planets, actions, orders, shuttle (GDD 2.5–2.8, A.2): types CrewMember, Hazard, Planet, Shuttle; test -


# Existing Kotlin files in module 'shared' (Gradle: :core:domain)


## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/MemoryLines.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Where a memory line is shown. GDD 4.9 (Crew screen), 2.13 (Crew Log). */
@Serializable
enum class MemoryLineView {
    @SerialName("crewScreen") CREW_SCREEN,
    @SerialName("crewLog") CREW_LOG,
}

/** One template from `memory-lines.json`, written by the style-guide loop (assignment 6). */
@Serializable
data class MemoryLineTemplate(
    val memoryType: MemoryType,
    val view: MemoryLineView,
    val text: String,
    val score: Int,
    val provenance: String,
    val sources: List<String>,
)

/** The `memory-lines.json` file. Its JSON Schema is `schemas/memory-lines.schema.json` in the style-guide project. */
@Serializable
data class MemoryLinesFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String,
    val generatedAt: String,
    val generator: String,
    val placeholders: Map<String, String>,
    val views: Map<String, String>,
    val lines: List<MemoryLineTemplate>,
)

/** Why `memory-lines.json` was rejected. The first problem found is reported. */
sealed interface MemoryLinesError : Error {
    /** Not JSON, or JSON that doesn't match the file contract (unknown field, unknown memory type...). */
    data class Malformed(val detail: String) : MemoryLinesError
    data class NotMemoryLines(val game: String, val contentType: String) : MemoryLinesError
    data class UnsupportedSchemaVersion(val version: Int) : MemoryLinesError
    data class DuplicateLine(val type: MemoryType, val view: MemoryLineView) : MemoryLinesError
    data class PlaceholderNotAllowed(val type: MemoryType, val view: MemoryLineView, val placeholder: String) :
        MemoryLinesError
    /** A required placeholder appears zero times or more than once. */
    data class PlaceholderCount(val type: MemoryType, val view: MemoryLineView, val placeholder: String, val count: Int) :
        MemoryLinesError
}

/**
 * Fills the memory-line templates in for one memory. GDD 4.9, 2.13, 3.3.
 *
 * Each memory type has one first-person Crew screen line and one third-person Crew Log line. A type with no
 * line in the file (the loop escalated it) returns `null`, and the screen shows its plain line instead (4.9).
 */
class MemoryLines private constructor(private val templates: Map<Pair<MemoryType, MemoryLineView>, String>) {

    /** The Crew screen line for [memory], e.g. "Tomas died at the cave-in. I pushed us deeper." */
    fun crewScreen(memory: CrewMemory): String? = fill(memory, MemoryLineView.CREW_SCREEN)

    /** The Crew Log line, shown as "<Name>: <line>" (2.13), e.g. "Lin: hurt at the acid storm because Okafor pushed deeper." */
    fun crewLog(ownerName: String, memory: CrewMemory): String? =
        fill(memory, MemoryLineView.CREW_LOG)?.let { "$ownerName: $it" }

    fun has(type: MemoryType, view: MemoryLineView): Boolean = (type to view) in templates

    private fun fill(memory: CrewMemory, view: MemoryLineView): String? {
        val template = templates[memory.type to view] ?: return null
        val values = PLACEHOLDERS.getValue(memory.type).associateWith { valueFor(it, memory) ?: return null }
        // One pass, so a filled-in name is never read as a placeholder itself.
        return PLACEHOLDER.replace(template) { values.getValue(it.value) }
    }

    companion object {
        /**
         * The placeholders each type's lines use (GDD 3.3: "Overruled by [leader]", "Hurt by [leader]'s push",
         * "Protected by [name]"; A.7). Every name comes from [CrewMemory.crewmate]. Mirrors `MEMORY_PLACEHOLDERS`
         * in the style-guide project's items.py.
         */
        val PLACEHOLDERS: Map<MemoryType, List<String>> = mapOf(
            MemoryType.CREWMATE_DIED_AFTER_MY_DECISION to listOf("{crewmate}", "{hazard}"),
            MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE to listOf("{crewmate}", "{hazard}"),
            MemoryType.HURT_BY_CREWMATE_PUSH to listOf("{leader}", "{hazard}"),
            MemoryType.OVERRULED_BY to listOf("{leader}", "{hazard}"),
            MemoryType.INJURED_AT_HAZARD to listOf("{hazard}"),
            MemoryType.PROTECTED_BY to listOf("{crewmate}", "{hazard}"),
            MemoryType.BIG_HAUL to emptyList(),
        )

        // Both braces escaped: Android's ICU regex engine rejects an unescaped "}", though the JVM accepts it.
        private val PLACEHOLDER = Regex("""\{[^{}]*\}""")
        private val json = Json { ignoreUnknownKeys = false }

        /** Names come from the memory's crewmate; the hazard's name is lowercased, as in 2.13's example. */
        private fun valueFor(placeholder: String, memory: CrewMemory): String? = when (placeholder) {
            "{crewmate}", "{leader}" -> memory.crewmate
            "{hazard}" -> memory.hazard?.name?.lowercase()
            else -> null
        }

        /** Parses and checks `memory-lines.json` against the contract the style-guide loop writes. */
        fun parse(text: String): Result<MemoryLines, MemoryLinesError> {
            val file = try {
                json.decodeFromString<MemoryLinesFile>(text)
            } catch (e: SerializationException) {
                return Result.Error(MemoryLinesError.Malformed(e.message ?: "invalid JSON"))
            } catch (e: IllegalArgumentException) {
                return Result.Error(MemoryLinesError.Malformed(e.message ?: "invalid JSON"))
            }
            if (file.game != "Starship Dispatch" || file.contentType != "memoryLines") {
                return Result.Error(MemoryLinesError.NotMemoryLines(file.game, file.contentType))
            }
            if (file.schemaVersion != 1) return Result.Error(MemoryLinesError.UnsupportedSchemaVersion(file.schemaVersion))

            val templates = mutableMapOf<Pair<MemoryType, MemoryLineView>, String>()
            for (line in file.lines) {
                val key = line.memoryType to line.view
                if (key in templates) return Result.Error(MemoryLinesError.DuplicateLine(line.memoryType, line.view))
                val expected = PLACEHOLDERS.getValue(line.memoryType)
                val found = PLACEHOLDER.findAll(line.text).map { it.value }.toList()
                found.firstOrNull { it !in expected }?.let {
                    return Result.Error(MemoryLinesError.PlaceholderNotAllowed(line.memoryType, line.view, it))
                }
                for (placeholder in expected) {
                    val count = found.count { it == placeholder }
                    if (count != 1) {
                        return Result.Error(MemoryLinesError.PlaceholderCount(line.memoryType, line.view, placeholder, count))
                    }
                }
                templates[key] = line.text
            }
            return Result.Success(MemoryLines(templates))
        }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/MemoryLinesDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** The memory lines the game ships with (`content/memory-lines.json`, GDD 4.9). */
interface MemoryLinesDataSource {
    suspend fun memoryLines(): Result<MemoryLines, MemoryLinesError>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import kotlinx.coroutines.flow.Flow

/** The run's crew and their memories, as they change during the run. */
interface CrewDataSource {
    fun observeRoster(): Flow<CrewRoster>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewRoster.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog

/** One crew member and what they remember. GDD 2.6, 3.3. */
data class CrewRecord(
    val member: CrewMember,
    val memories: CrewMemoryLog,
)

/**
 * The crew aboard Wayfarer in the current sector. [sector] decides which memories are still strong (A.7 Fading).
 */
data class CrewRoster(
    val sector: Int,
    val crew: List<CrewRecord>,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Crew.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Crew classes and the hazard category each one counters. GDD 2.6, 2.7. */
@Serializable
enum class CrewClass(val counters: HazardCategory?) {
    @SerialName("Pilot") PILOT(HazardCategory.ENVIRONMENTAL),
    @SerialName("Soldier") SOLDIER(HazardCategory.FAUNA),
    @SerialName("Engineer") ENGINEER(HazardCategory.STRUCTURAL),
    @SerialName("Medic") MEDIC(null),
}

/** Traits never change. GDD 2.6. */
@Serializable
enum class Trait {
    @SerialName("Reckless") RECKLESS,
    @SerialName("Cautious") CAUTIOUS,
    @SerialName("Greedy") GREEDY,
    @SerialName("Loyal") LOYAL,
}

/** One crew member. Field names follow the Crew Agent input contract (GDD B.1). */
@Serializable
data class CrewMember(
    val name: String,
    @SerialName("class") val crewClass: CrewClass,
    val trait: Trait,
    val rank: Int,
) {
    init {
        require(rank >= 1) { "Rank must be 1 or higher, was $rank" }
    }
}

/** The four starting crew. GDD 2.6. */
object StartingCrew {
    val reyes = CrewMember("Reyes", CrewClass.PILOT, Trait.LOYAL, rank = 2)
    val okafor = CrewMember("Okafor", CrewClass.SOLDIER, Trait.RECKLESS, rank = 3)
    val lin = CrewMember("Lin", CrewClass.MEDIC, Trait.CAUTIOUS, rank = 1)
    val vasquez = CrewMember("Vasquez", CrewClass.ENGINEER, Trait.GREEDY, rank = 2)

    val all: List<CrewMember> = listOf(reyes, okafor, lin, vasquez)
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/CrewMemory.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How strongly a memory drives behavior. Only strong memories can override a trait. GDD 2.6, A.7. */
@Serializable
enum class MemoryStrength {
    @SerialName("strong") STRONG,
    @SerialName("normal") NORMAL,
}

/**
 * The memory types and the strength each one forms with. GDD A.7.
 * Strong memories fade to normal over time (see [CrewMemory.strength]).
 */
@Serializable
enum class MemoryType(val formsStrong: Boolean) {
    CREWMATE_DIED_AFTER_MY_DECISION(formsStrong = true),
    MY_DISOBEDIENCE_HURT_CREWMATE(formsStrong = true),
    HURT_BY_CREWMATE_PUSH(formsStrong = false),
    OVERRULED_BY(formsStrong = false),
    INJURED_AT_HAZARD(formsStrong = false),
    PROTECTED_BY(formsStrong = false),
    BIG_HAUL(formsStrong = false),
}

/**
 * One structured memory (type, strength, sector, hazard and category, crewmate). GDD 3.3, A.7.
 *
 * @param sector the sector where the memory formed; 0 for a backstory memory formed before the run (GDD B.2).
 * @param hazard the hazard (name and category) the memory is about, if any.
 * @param crewmate the other crew member the memory is about (the dead crewmate, the leader who overruled,
 *   the protector), if any.
 * @param strongThroughSector the last sector in which the memory is strong; `null` for normal memories.
 */
@Serializable
data class CrewMemory(
    val type: MemoryType,
    val sector: Int,
    val hazard: Hazard? = null,
    val crewmate: String? = null,
    val strongThroughSector: Int? = null,
) {
    init {
        require(sector >= 0) { "Sector must be 0 (before the run) or higher, was $sector" }
        if (type.formsStrong) {
            require(strongThroughSector != null) { "$type is a strong memory and needs a fading sector" }
        } else {
            require(strongThroughSector == null) { "$type is a normal memory and never strong" }
        }
        if (type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION) {
            require(hazard != null) { "$type needs the hazard where the crewmate died" }
            require(crewmate != null) { "$type needs the crewmate who died" }
        }
    }

    /** Strong through the end of [strongThroughSector], normal afterwards. GDD A.7 Fading. */
    fun strength(currentSector: Int): MemoryStrength =
        if (strongThroughSector != null && currentSector <= strongThroughSector) MemoryStrength.STRONG
        else MemoryStrength.NORMAL

    fun isStrong(currentSector: Int): Boolean = strength(currentSector) == MemoryStrength.STRONG

    /**
     * Whether this memory, while strong, applies to the current situation and can make its owner act
     * against their trait. Normal memories never apply. GDD A.7 "Applies when", 2.6 Memory.
     *
     * @param crewmateAboard whether at least one other crew member is aboard with the memory's owner.
     */
    fun appliesTo(currentSector: Int, hazard: Hazard, order: Order, crewmateAboard: Boolean): Boolean {
        if (!isStrong(currentSector)) return false
        return when (type) {
            MemoryType.CREWMATE_DIED_AFTER_MY_DECISION ->
                crewmateAboard && this.hazard?.category == hazard.category
            MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE ->
                order == Order.BRING_IT_HOME || order == Order.NOBODY_GETS_HURT
            else -> false
        }
    }

    companion object {
        /** A strong memory stays strong through the end of the sector after the one where it formed. GDD A.7. */
        const val STRONG_FOR_SECTORS_AFTER_FORMING = 1

        /** Creates a memory formed in [sector], with its fading sector set by the GDD A.7 rule. */
        fun formed(type: MemoryType, sector: Int, hazard: Hazard? = null, crewmate: String? = null): CrewMemory =
            CrewMemory(
                type = type,
                sector = sector,
                hazard = hazard,
                crewmate = crewmate,
                strongThroughSector = if (type.formsStrong) sector + STRONG_FOR_SECTORS_AFTER_FORMING else null,
            )
    }
}

/**
 * A crew member's memories, oldest first, at most [LIMIT]. GDD A.7 Limit, 3.3, 2.6.
 */
@Serializable
data class CrewMemoryLog(
    val memories: List<CrewMemory> = emptyList(),
) {
    init {
        require(memories.size <= LIMIT) { "A crew member keeps at most $LIMIT memories, had ${memories.size}" }
    }

    /**
     * Adds [memory], strong ones kept first. When the list is full, the oldest normal memory is removed.
     * If all are strong, a new normal memory isn't kept, and a new strong memory replaces the oldest
     * strong one. Strength is judged in [currentSector], so a faded strong memory counts as normal.
     * GDD A.7 Limit, 3.3.
     */
    fun add(memory: CrewMemory, currentSector: Int): CrewMemoryLog {
        if (memories.size < LIMIT) return CrewMemoryLog(memories + memory)
        val oldestNormal = memories.indexOfFirst { !it.isStrong(currentSector) }
        val removeAt = when {
            oldestNormal >= 0 -> oldestNormal
            memory.isStrong(currentSector) -> 0
            else -> return this
        }
        return CrewMemoryLog(memories.filterIndexed { i, _ -> i != removeAt } + memory)
    }

    /** The strong memories that apply to this situation. GDD A.7. */
    fun applying(currentSector: Int, hazard: Hazard, order: Order, crewmateAboard: Boolean): List<CrewMemory> =
        memories.filter { it.appliesTo(currentSector, hazard, order, crewmateAboard) }

    companion object {
        const val LIMIT = 5

        /** The log a crew member starts the run with (Okafor's backstory). GDD 2.6 Backstory. */
        fun starting(member: CrewMember): CrewMemoryLog = CrewMemoryLog(Backstory.forCrew(member))
    }
}

/** Backstory memories present at the start of every run. GDD 2.6 Backstory, A.7. */
object Backstory {
    /** Okafor's backstory is strong through Sector 2. GDD A.7 Fading. */
    const val OKAFOR_STRONG_THROUGH_SECTOR = 2

    /** "Tomas died at a cave-in. I pushed us deeper." Applies at Structural hazards. */
    val okaforTomas: CrewMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 0,
        hazard = Hazard("Cave-in", HazardCategory.STRUCTURAL),
        crewmate = "Tomas",
        strongThroughSector = OKAFOR_STRONG_THROUGH_SECTOR,
    )

    fun forCrew(member: CrewMember): List<CrewMemory> =
        if (member.name == StartingCrew.okafor.name) listOf(okaforTomas) else emptyList()
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Hazard.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Hazard categories. Opportunity hazards are countered by no one. GDD 2.7. */
@Serializable
enum class HazardCategory {
    @SerialName("Structural") STRUCTURAL,
    @SerialName("Fauna") FAUNA,
    @SerialName("Environmental") ENVIRONMENTAL,
    @SerialName("Opportunity") OPPORTUNITY,
}

/** A hazard on a planet. GDD 2.7. */
@Serializable
data class Hazard(
    val name: String,
    val category: HazardCategory,
)

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Mission.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The crew's decision at a hazard. Serial names match the Crew Agent output schema (GDD A.2, B.3). */
@Serializable
enum class Action {
    @SerialName("push_deeper") PUSH_DEEPER,
    @SerialName("proceed") PROCEED,
    @SerialName("abort") ABORT,
}

/** The Captain's Order for a mission. GDD 2.8. */
@Serializable
enum class Order {
    BRING_IT_HOME,
    NOBODY_GETS_HURT,
    YOUR_CALL,
}

/** The crew of one shuttle: 1 to 3 crew members, one of them the leader. GDD A.2. */
@Serializable
data class Shuttle(
    val crew: List<CrewMember>,
    val leader: CrewMember,
) {
    init {
        require(crew.size in 1..3) { "A shuttle carries 1 to 3 crew, had ${crew.size}" }
        require(leader in crew) { "The leader must be aboard" }
        require(crew.map { it.name }.toSet().size == crew.size) { "A crew member can't be aboard twice" }
    }

    val isSolo: Boolean get() = crew.size == 1

    fun hasClass(crewClass: CrewClass): Boolean = crew.any { it.crewClass == crewClass }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Planet.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What a planet offers. GDD 2.5. */
@Serializable
enum class Resource {
    @SerialName("fuel") FUEL,
    @SerialName("ore") ORE,
}

/** A planet, rated 1 to 5 danger stars. GDD 2.5. */
@Serializable
data class Planet(
    val resource: Resource,
    val danger: Int,
) {
    init {
        require(danger in 1..5) { "Danger must be 1 to 5 stars, was $danger" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/onboarding/OnboardingStatusDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.onboarding

import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import kotlinx.coroutines.flow.Flow

/** Whether the player has finished (or skipped) the first-launch onboarding. GDD 2.2, F36. */
interface OnboardingStatusDataSource {
    fun observeCompleted(): Flow<Boolean>
    suspend fun markCompleted(): EmptyResult<DataError.Local>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheck.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle

/**
 * GDD A.1 Safety Check.
 *
 * ```
 * Safety = 70%
 *        + 20% if a crew member who counters the hazard is aboard
 *        + 5% × leader's Rank
 *        + 5% if a Bonded pair is aboard
 *        − 8% × danger stars (+1 star if no Pilot is aboard)
 *        − 10% if the crew push deeper
 *        − 10% on a solo flight
 * Limited to 10%–95%. Opportunity hazards: no check when proceeding.
 * ```
 *
 * Abort has no check (A.2).
 */
object SafetyCheck {
    const val BASE = 70
    const val COUNTER_BONUS = 20
    const val PER_LEADER_RANK = 5
    const val BONDED_PAIR_BONUS = 5
    const val PER_DANGER_STAR = 8
    const val PUSH_DEEPER_PENALTY = 10
    const val SOLO_PENALTY = 10
    const val MIN = 10
    const val MAX = 95

    /**
     * Returns the chance of passing the hazard as a whole percent (10–95),
     * or `null` when the action needs no check.
     *
     * @param bondedPairAboard whether two crew members aboard are Bonded (A.4). Passed in
     *   because relationships are tracked elsewhere.
     */
    fun chance(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        action: Action,
        bondedPairAboard: Boolean = false,
    ): Int? {
        if (!needsCheck(hazard, action)) return null

        val counterAboard = shuttle.crew.any { it.crewClass.counters == hazard.category }
        val effectiveStars = planet.danger + if (shuttle.hasClass(CrewClass.PILOT)) 0 else 1

        val safety = BASE +
            (if (counterAboard) COUNTER_BONUS else 0) +
            PER_LEADER_RANK * shuttle.leader.rank +
            (if (bondedPairAboard) BONDED_PAIR_BONUS else 0) -
            PER_DANGER_STAR * effectiveStars -
            (if (action == Action.PUSH_DEEPER) PUSH_DEEPER_PENALTY else 0) -
            (if (shuttle.isSolo) SOLO_PENALTY else 0)

        return safety.coerceIn(MIN, MAX)
    }

    /** Abort never needs a check; proceeding at an Opportunity hazard doesn't either (A.1, A.2, 2.7). */
    fun needsCheck(hazard: Hazard, action: Action): Boolean = when (action) {
        Action.ABORT -> false
        Action.PROCEED -> hazard.category != HazardCategory.OPPORTUNITY
        Action.PUSH_DEEPER -> true
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/util/DataError.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.util

/** Errors from data sources (kmp-error-handling skill). Network errors come with the backend (F30). */
sealed interface DataError : Error {
    enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        UNKNOWN,
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/util/Result.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.util

/** A typed error. Features define their own by implementing this (kmp-error-handling skill). */
interface Error

/** A typed result for anything that can succeed or fail with a known error. */
sealed interface Result<out D, out E : Error> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Error<out E : com.pumpkincoding.starshipdispatch.core.domain.util.Error>(val error: E) :
        Result<Nothing, E>
}

typealias EmptyResult<E> = Result<Unit, E>

inline fun <T, E : Error, R> Result<T, E>.map(map: (T) -> R): Result<R, E> = when (this) {
    is Result.Error -> Result.Error(error)
    is Result.Success -> Result.Success(map(data))
}

inline fun <T, E : Error> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E> {
    if (this is Result.Success) action(data)
    return this
}

inline fun <T, E : Error> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E> {
    if (this is Result.Error) action(error)
    return this
}

fun <T, E : Error> Result<T, E>.asEmptyResult(): EmptyResult<E> = map { }

```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/MemoryLinesTest.kt
```kotlin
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

```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/CrewMemoryTest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD A.7 Memory Types, 3.3 Crew Memory, 2.6 Memory and Backstory. */
class CrewMemoryTest {
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)

    private fun normal(sector: Int, crewmate: String) =
        CrewMemory.formed(MemoryType.OVERRULED_BY, sector, crewmate = crewmate)

    private fun strong(sector: Int, crewmate: String) =
        CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, sector, swarmNest, crewmate)

    @Test
    fun typeStrengthsMatchA7() {
        val strongTypes = MemoryType.entries.filter { it.formsStrong }.toSet()
        assertEquals(
            setOf(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE),
            strongTypes,
        )
        assertEquals(7, MemoryType.entries.size)
    }

    @Test
    fun strongMemoryStaysStrongThroughTheNextSectorThenFades() {
        val memory = strong(sector = 3, crewmate = "Reyes")
        assertEquals(4, memory.strongThroughSector)
        assertEquals(MemoryStrength.STRONG, memory.strength(3))
        assertEquals(MemoryStrength.STRONG, memory.strength(4))
        assertEquals(MemoryStrength.NORMAL, memory.strength(5))
    }

    @Test
    fun normalMemoryIsNeverStrong() {
        val memory = normal(sector = 2, crewmate = "Okafor")
        assertNull(memory.strongThroughSector)
        assertEquals(MemoryStrength.NORMAL, memory.strength(2))
    }

    @Test
    fun crewmateDied_appliesAtSameCategoryWithCrewmateAboard() {
        val memory = strong(sector = 1, crewmate = "Reyes")
        val otherFauna = Hazard("Territorial beast", HazardCategory.FAUNA)
        assertTrue(memory.appliesTo(1, otherFauna, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(memory.appliesTo(1, acidStorm, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(memory.appliesTo(1, otherFauna, Order.YOUR_CALL, crewmateAboard = false))
    }

    @Test
    fun strongMemoryStopsApplyingOnceFaded() {
        val memory = strong(sector = 1, crewmate = "Reyes")
        assertTrue(memory.appliesTo(2, swarmNest, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(memory.appliesTo(3, swarmNest, Order.YOUR_CALL, crewmateAboard = true))
    }

    @Test
    fun disobedience_appliesOnlyUnderBringItHomeOrNobodyGetsHurt() {
        val memory = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 2, acidStorm, "Lin")
        assertTrue(memory.appliesTo(2, caveIn, Order.BRING_IT_HOME, crewmateAboard = false))
        assertTrue(memory.appliesTo(2, caveIn, Order.NOBODY_GETS_HURT, crewmateAboard = true))
        assertFalse(memory.appliesTo(2, caveIn, Order.YOUR_CALL, crewmateAboard = true))
    }

    @Test
    fun normalMemoriesNeverApply() {
        for (type in MemoryType.entries.filter { !it.formsStrong }) {
            val memory = CrewMemory.formed(type, 1, swarmNest, "Okafor")
            assertFalse(memory.appliesTo(1, swarmNest, Order.BRING_IT_HOME, crewmateAboard = true))
        }
    }

    @Test
    fun crewmateDiedRequiresHazardAndCrewmate() {
        assertFailsWith<IllegalArgumentException> {
            CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, hazard = null, crewmate = "Reyes")
        }
        assertFailsWith<IllegalArgumentException> {
            CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, hazard = caveIn, crewmate = null)
        }
    }

    @Test
    fun okaforBackstory_tomasAtCaveIn_strongThroughSector2() {
        val log = CrewMemoryLog.starting(StartingCrew.okafor)
        assertEquals(1, log.memories.size)
        val tomas = log.memories.single()
        assertEquals(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, tomas.type)
        assertEquals("Tomas", tomas.crewmate)
        assertEquals(0, tomas.sector)   // GDD B.2: formed before the run
        assertEquals(HazardCategory.STRUCTURAL, tomas.hazard?.category)
        assertEquals(MemoryStrength.STRONG, tomas.strength(1))
        assertEquals(MemoryStrength.STRONG, tomas.strength(2))
        assertEquals(MemoryStrength.NORMAL, tomas.strength(3))
    }

    @Test
    fun okaforBackstory_appliesAtStructuralWithCrewmateOnly() {
        val tomas = Backstory.okaforTomas
        val otherStructural = Hazard("Collapsing shaft", HazardCategory.STRUCTURAL)
        assertTrue(tomas.appliesTo(1, otherStructural, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(tomas.appliesTo(1, swarmNest, Order.YOUR_CALL, crewmateAboard = true))
        assertFalse(tomas.appliesTo(1, caveIn, Order.YOUR_CALL, crewmateAboard = false))
        assertFalse(tomas.appliesTo(3, caveIn, Order.YOUR_CALL, crewmateAboard = true))
    }

    @Test
    fun othersStartWithNoMemories() {
        for (member in listOf(StartingCrew.reyes, StartingCrew.lin, StartingCrew.vasquez)) {
            assertTrue(CrewMemoryLog.starting(member).memories.isEmpty())
        }
    }

    @Test
    fun addBelowLimitAppends() {
        val log = CrewMemoryLog().add(normal(1, "A"), 1).add(strong(1, "B"), 1)
        assertEquals(listOf("A", "B"), log.memories.map { it.crewmate })
    }

    @Test
    fun fullList_removesOldestNormalMemory() {
        var log = CrewMemoryLog()
        log = log.add(strong(1, "S1"), 1)
        log = log.add(normal(1, "N1"), 1)
        log = log.add(strong(1, "S2"), 1)
        log = log.add(normal(1, "N2"), 1)
        log = log.add(normal(1, "N3"), 1)
        log = log.add(normal(1, "New"), 1)
        assertEquals(CrewMemoryLog.LIMIT, log.memories.size)
        assertEquals(listOf("S1", "S2", "N2", "N3", "New"), log.memories.map { it.crewmate })
    }

    @Test
    fun fullOfStrongMemories_newNormalIsNotKept() {
        var log = CrewMemoryLog()
        for (i in 1..5) log = log.add(strong(1, "S$i"), 1)
        log = log.add(normal(1, "New"), 1)
        assertEquals(listOf("S1", "S2", "S3", "S4", "S5"), log.memories.map { it.crewmate })
    }

    @Test
    fun fullOfStrongMemories_newStrongReplacesOldestStrong() {
        var log = CrewMemoryLog()
        for (i in 1..5) log = log.add(strong(1, "S$i"), 1)
        log = log.add(strong(1, "New"), 1)
        assertEquals(listOf("S2", "S3", "S4", "S5", "New"), log.memories.map { it.crewmate })
    }

    @Test
    fun fadedStrongMemoryIsRemovedAsNormal() {
        var log = CrewMemoryLog()
        log = log.add(strong(3, "Recent"), 3)
        log = log.add(strong(1, "Faded"), 3)
        for (i in 1..3) log = log.add(strong(3, "S$i"), 3)
        log = log.add(strong(3, "New"), 3)
        assertEquals(listOf("Recent", "S1", "S2", "S3", "New"), log.memories.map { it.crewmate })
    }

    @Test
    fun okaforBackstoryIsKeptWhileStrong() {
        var log = CrewMemoryLog.starting(StartingCrew.okafor)
        for (i in 1..5) log = log.add(normal(1, "N$i"), 1)
        assertTrue(Backstory.okaforTomas in log.memories)
    }

    @Test
    fun jsonFieldNamesFollowB2() {
        val json = Json.encodeToString(CrewMemory.serializer(), strong(sector = 3, crewmate = "Reyes"))
        assertTrue("\"strongThroughSector\":4" in json, json)
        assertTrue("\"type\":\"CREWMATE_DIED_AFTER_MY_DECISION\"" in json, json)
        assertTrue("\"sector\":3" in json, json)
    }

    @Test
    fun logRejectsMoreThanFive() {
        assertFailsWith<IllegalArgumentException> {
            CrewMemoryLog(List(6) { normal(1, "N$it") })
        }
    }

    @Test
    fun applyingFiltersStrongApplicableMemories() {
        val log = CrewMemoryLog.starting(StartingCrew.okafor).add(normal(1, "Lin"), 1)
        assertEquals(listOf(Backstory.okaforTomas), log.applying(1, caveIn, Order.YOUR_CALL, crewmateAboard = true))
        assertTrue(log.applying(1, swarmNest, Order.YOUR_CALL, crewmateAboard = true).isEmpty())
    }
}

```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheckTest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GDD A.1 Safety Check. The first three tests are the worked examples in A.1. */
class SafetyCheckTest {
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val richVein = Hazard("Rich deep vein", HazardCategory.OPPORTUNITY)

    @Test
    fun a1Example1_okaforAndLin_threeStars_noPilot() {
        val shuttle = Shuttle(listOf(okafor, lin), leader = okafor)
        val planet = Planet(Resource.ORE, danger = 3)
        assertEquals(53, SafetyCheck.chance(shuttle, planet, acidStorm, Action.PROCEED))
        assertEquals(43, SafetyCheck.chance(shuttle, planet, acidStorm, Action.PUSH_DEEPER))
    }

    @Test
    fun a1Example2_okaforAndVasquez_fourStars_counterAboard_noPilot() {
        val shuttle = Shuttle(listOf(okafor, vasquez), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(65, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED))
        assertEquals(55, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PUSH_DEEPER))
    }

    @Test
    fun a1Example3_okaforAndReyes_fourStars_pilotAboard() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(73, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED))
        assertEquals(63, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PUSH_DEEPER))
    }

    @Test
    fun bondedPairAddsFive() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(78, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED, bondedPairAboard = true))
    }

    @Test
    fun soloFlightCostsTen() {
        // Vasquez alone (Rank 2), 2★, Cave-in (Engineer counters), no Pilot: 70 + 20 + 10 − 24 − 10 = 66
        val shuttle = Shuttle(listOf(vasquez), leader = vasquez)
        assertEquals(66, SafetyCheck.chance(shuttle, Planet(Resource.ORE, danger = 2), caveIn, Action.PROCEED))
    }

    @Test
    fun limitedTo10Through95() {
        // Lin alone (Rank 1), 5★, no counter, no Pilot, pushing: 70 + 5 − 48 − 10 − 10 = 7 → 10
        val low = SafetyCheck.chance(Shuttle(listOf(lin), leader = lin), Planet(Resource.ORE, 5), acidStorm, Action.PUSH_DEEPER)
        assertEquals(10, low)
        // Okafor leads Reyes, 1★, Fauna, Bonded: 70 + 20 + 15 + 5 − 8 = 102 → 95
        val high = SafetyCheck.chance(
            Shuttle(listOf(okafor, reyes), leader = okafor), Planet(Resource.FUEL, 1), territorialBeast, Action.PROCEED,
            bondedPairAboard = true,
        )
        assertEquals(95, high)
    }

    @Test
    fun abortNeverNeedsACheck() {
        val shuttle = Shuttle(listOf(okafor, lin), leader = okafor)
        assertNull(SafetyCheck.chance(shuttle, Planet(Resource.ORE, 3), acidStorm, Action.ABORT))
    }

    @Test
    fun opportunity_proceedHasNoCheck_pushDeeperHasNormalCheck() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.ORE, danger = 3)
        assertNull(SafetyCheck.chance(shuttle, planet, richVein, Action.PROCEED))
        // No one counters Opportunity: 70 + 15 − 24 − 10 = 51
        assertEquals(51, SafetyCheck.chance(shuttle, planet, richVein, Action.PUSH_DEEPER))
    }
}

```

## core/domain/src/desktopTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/PublishedMemoryLinesTest.kt
```kotlin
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

```

## System block 2: instructions

You are the Builder for Starship Dispatch, a mobile idle crew-management game. You write the Kotlin code for one feature from the Game Design Document's feature checklist (GDD Appendix F). The system context above holds the GDD sections this feature cites, the contract sections (Appendix B: the JSON the Crew Agent receives and returns, and the mission report), the checklist rows of the features it builds on, and every existing Kotlin file in the feature's module.

The GDD is the only source of design facts, and the developer owns every design decision. Implement exactly what the cited sections say: every number, name, rule and limit comes from them. When the GDD doesn't define something the code needs, don't invent it. Choose the smallest behavior that leaves the decision open (for example, take the value as a parameter rather than hard-coding a guess), and add a question to `gdd_questions` that names the section and says what is undefined.

## The codebase

- Kotlin 2.4 Multiplatform, built for Android, iOS and a desktop JVM target. Code lives in `commonMain`, so use only the Kotlin standard library, kotlinx.serialization and kotlinx.coroutines (already dependencies). No `java.*` imports, no `String.format`, no `System`.
- The checklist's `shared` module is the Gradle module `:core:domain`. Main code goes under `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/`, in the package that matches its folder: `model` for data, `rules` for rules, `content` for loading fixed text. Tests go under `core/domain/src/commonTest/kotlin/` in the same package as the code they test.
- The checklist's `app` module is several Gradle modules (`:core:data`, `:feature:<name>:presentation`, `:composeApp`...); `allowed_paths` lists them. Put code where the existing files of that kind are.
- Regex patterns: escape both braces, so the pattern contains `\{` and `\}`. Android's regex engine (ICU) rejects an unescaped `}` that the JVM accepts.
- Any type that appears in Appendix B's JSON uses exactly its field names and shapes, even when the feature's row doesn't cite Appendix B.
- Follow the patterns in the existing files: KDoc on each type citing its GDD section, `@Serializable` data classes with `@SerialName` matching the GDD's JSON names, `require()` for invariants, rules as `object`s with named constants for the GDD's numbers.
- Reuse existing types (`CrewMember`, `Hazard`, `Planet`, `Shuttle`, `Action`, `Order`, and so on). Don't redeclare or rename them. Change an existing main file only when this feature needs it, keep its public API compatible, and return the whole file.
- Anything random takes a `kotlin.random.Random` parameter, so tests can pass a seeded one (GDD 4.6, stage 8).

## What to write

- The types named in `code_types`, plus small private helpers if needed.
- The test class named in `test_class`, using `kotlin.test`. Test the rules the cited sections state, and turn every worked example in those sections into a test with the GDD's exact numbers. Name tests after what they check, in camelCase (`strongMemoryFadesAfterTheNextSector`): no backtick names with spaces, because the tests also run as Android device tests, where minSdk 26 doesn't allow spaces in names.
- Only files inside `allowed_paths`. You may not change another feature's test files.

## Reply

- `files`: every file you create or change, each with its path from the game root and its complete content.
- `summary`: two or three sentences on what you built and which sections it covers.
- `gdd_questions`: design questions the GDD doesn't answer (empty if none). Each names the section, for example "A.7: does a protected crew member also get INJURED_AT_HAZARD?".

If `previous_attempt` is present, your last reply for this feature failed. It holds the files you wrote and the compiler or test output. Fix the cause and return the complete corrected files.


## User message: request

```json
{
  "task": "Implement this feature from GDD Appendix F.",
  "feature": {
    "id": "F16",
    "name": "Ship time and the void storm",
    "gdd_sections": [
      "2.10",
      "A.9"
    ],
    "module": "shared",
    "code_types": [
      "ShipClock"
    ],
    "code_note": "`ShipClock`",
    "depends_on": [
      "F01"
    ],
    "tier": "Never cut",
    "test_class": "ShipClockTest"
  },
  "allowed_paths": [
    "core/domain/src/**/*.kt"
  ]
}
```