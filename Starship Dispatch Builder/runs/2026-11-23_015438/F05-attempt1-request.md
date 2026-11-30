# F05, attempt 1: request

## System block 1: context (cached)

# Starship Dispatch GDD v1.5: sections cited by F05


### A.8 Cargo and Mission Return Time

```
Share per hazard = listed reward ÷ number of hazards (rounded down)
Hazard cargo     = share × push multiplier (×1.5 when pushed; ×2 when pushed at an Opportunity hazard)
                   × 1.2 on an ore planet with an Engineer aboard
                   × 1.2 on a fuel planet with the Fuel Refinery
                   (rounded down)
Cargo            = sum of hazard cargo for the hazards passed
Time per hazard  = planned duration ÷ number of hazards
Return time      = sum of the time for each hazard reached (×1.25 if pushed, ×0.5 if aborted)
```

The mission ends after an Abort, a failed check, or the last hazard.

| Planet | What happened | Cargo | Return time |
|---|---|---|---|
| 4★ fuel (150, 60 min) | Aborted at the first hazard (planet stays available) | 0 | 30 × 0.5 = **15 min** |
| 3★ ore (135, 40 min) | Pushed deeper at the first hazard and failed | 0 | 20 × 1.25 = **25 min** |
| 3★ fuel (90, 40 min) | Proceeded past both hazards | 45 + 45 = **90** | **40 min** |
| 3★ fuel (90, 40 min) | Pushed deeper past both hazards | 67 + 67 = **134** | 25 + 25 = **50 min** |
| 2★ ore (60, 20 min), Opportunity hazard | Pushed deeper and passed | **120** | **25 min** |

The Bridge countdown changes to the real return time at the moment the crew turn back, not at launch.

### 2.6 Crew

**Starting crew:**

| Name | Class | Trait | Rank |
|---|---|---|---|
| Reyes | Pilot | Loyal | 2 |
| Okafor | Soldier | Reckless | 3 |
| Lin | Medic | Cautious | 1 |
| Vasquez | Engineer | Greedy | 2 |

**Recruits** (one sector event each; maximum crew: 6): **Kade**, Pilot, Reckless, Rank 1 · **Mira**, Medic, Loyal, Rank 2.

**Classes:**

| Class | Strength |
|---|---|
| Pilot | Counters Environmental hazards. A shuttle without a Pilot is more dangerous. |
| Soldier | Counters Fauna hazards |
| Engineer | Counters Structural hazards; +20% ore on each hazard's share (A.8) |
| Medic | Halves the chance that an injured crew member dies |

**Traits** never change:

| Trait | How they tend to act |
|---|---|
| Reckless | Pushes deeper; ignores "Nobody gets hurt" |
| Cautious | Aborts on dangerous planets or when a crewmate is lying injured on the ship |
| Greedy | Pushes deeper only when the prize is big: 3★+ planets and Opportunity hazards |
| Loyal | Follows the captain's order; protects friends |

**Leader:** The player picks the leader of each shuttle. The leader decides when the crew disagree, and a higher-ranked leader makes the shuttle safer (A.1). So choosing a leader is a trade-off: experienced Okafor makes the mission safer but pushes deeper; Lin aborts more often but adds little safety. Other votes still matter: each crew member decides whether to protect someone, and being overruled on a call that then fails hurts how they feel about the leader.

**Relationships:** The player sees four states: **Bonded** (safer together), neutral, **Strained** (one bad experience), and **Distrust** (they refuse to fly together). Shared success and protection build trust; overruled calls that go wrong and injuries caused by a crewmate's push damage it. Bad feelings ease with time and with each jump (A.4).

**Memory:** Each crew member remembers their **5 most recent important events**, shown on the Crew screen. Most memories only nudge how a crew member acts. **Strong memories**, such as a crewmate dying after their decision, can make a crew member act against their personality, but only in situations the memory applies to, and only through the end of the next sector after it formed. A reversal is a chapter in a character's story, not a permanent personality change.

**Backstory:** Every run, Okafor starts with one strong memory: *"Tomas died at a cave-in. I pushed us deeper."* It applies at Structural hazards and fades after Sector 2.


# GDD sections cited by the features this one depends on (already built)


### 2.5 Planets

| Danger | Planned duration | Fuel | Ore | Hazards |
|---|---|---|---|---|
| 1★ | 10 min | 20 | 30 | 1 |
| 2★ | 20 min | 40 | 60 | 1 |
| 3★ | 40 min | 90 | 135 | 2 |
| 4★ | 60 min | 150 | 225 | 2 |
| 5★ | 90 min | 240 | 360 | 2 |

- Rewards per minute never fall as danger rises, and rise from 3★ up, so the risky planets are worth considering.
- **Danger by sector:** Sector 1: 1–3★ (no deaths possible) · Sector 2: 2–4★ · Sectors 3–4: 3–5★.
- Each planet offers fuel or ore and **can be visited once**. A planet whose mission was aborted at its first hazard stays available.
- The planet card shows the **first hazard's category**. The second hazard on 3–5★ planets is revealed in the report.
- Each sector always offers enough fuel to progress, and its hazards are chosen to test the crew's memories and relationships (A.6).

### A.6 Planets and Hazard Selection

- **Danger by sector:** Sector 1: 1–3★ · Sector 2: 2–4★ · Sectors 3–4: 3–5★.
- **Fuel guarantee:** each sector's first 4 planets include at least 2 fuel planets whose combined listed fuel is at least 1.5× the next jump cost. Each Deep Scan reveals 2 planets, at least one of them fuel.
- **Hazards:** any of the 12 can appear at any danger level; danger changes the safety check, not the hazard list. When choosing hazards for a sector or a Deep Scan:
  1. No hazard repeats in a sector until all 12 have appeared there.
  2. For each strong memory a living crew member holds, at least one planet has a hazard of that memory's category.
  3. If any crew member is injured or in a Distrust pair, at least one planet's first hazard is countered by that crew member's class.
  4. All other hazards are random.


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
| `missionSoFar` | Cargo collected, and the earlier hazards: each one's name, category and the decision taken. Every earlier hazard was passed (the mission ends after an Abort or a failed check, A.8), so the decision is its result | What has already happened |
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

The full report (each hazard's category, injuries, deaths and cargo share; the shape of a new strong memory) is written with F15, results at return. **A recalled mission** (A.9) lists only the hazards the crew decided, with `recalled: true`; the hazard where the shuttle turned back isn't listed.

```json
{
  "missionId": "m-0412",
  "returnedEarly": true,
  "recalled": false,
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


- F04 Planet table: duration, fuel and ore by danger; danger range by sector (GDD 2.5, A.6): types PlanetTable; test PlanetTableTest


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

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/ContractJson.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/**
 * The one JSON configuration every pipeline contract is read and written with. GDD 4.6 "One source of truth for
 * every JSON format", Appendix B.
 *
 * - Unknown fields are rejected, so a format change that one side doesn't know about fails loudly (4.6).
 * - A missing value (`null`) is left out of the JSON, as in B.2 (a faded memory has no `strongThroughSector`) and
 *   B.5 (a vote without a protected crewmate has no `protect`). When reading, a missing nullable field is `null`.
 */
object ContractJson {
    @OptIn(ExperimentalSerializationApi::class)
    val json: Json = Json {
        ignoreUnknownKeys = false
        explicitNulls = false
        encodeDefaults = true
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/CrewAgentInput.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryStrength
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One memory as the Crew Agent sees it (`memories`, B.1, B.2): type, strength, whether it applies now, sector,
 * hazard and category, crewmate, and when a strong memory fades. [strongThroughSector] is sent only while the
 * memory is strong (B.2: Okafor's faded Tomas memory has none).
 */
@Serializable
data class CrewAgentMemory(
    val type: MemoryType,
    val strength: MemoryStrength,
    val appliesNow: Boolean,
    val sector: Int,
    val hazard: String? = null,
    val category: HazardCategory? = null,
    val crewmate: String? = null,
    val strongThroughSector: Int? = null,
) {
    init {
        require(sector >= 0) { "Sector must be 0 (before the run) or higher, was $sector" }
        require(strength == MemoryStrength.STRONG || (strongThroughSector == null && !appliesNow)) {
            "Only a strong memory applies or has a fading sector"
        }
    }

    companion object {
        /** The memory as it stands in [currentSector] at [hazard] under [order] (A.7). */
        fun from(
            memory: CrewMemory,
            currentSector: Int,
            hazard: Hazard,
            order: Order,
            crewmateAboard: Boolean,
        ): CrewAgentMemory {
            val strength = memory.strength(currentSector)
            return CrewAgentMemory(
                type = memory.type,
                strength = strength,
                appliesNow = memory.appliesTo(currentSector, hazard, order, crewmateAboard),
                sector = memory.sector,
                hazard = memory.hazard?.name,
                category = memory.hazard?.category,
                crewmate = memory.crewmate,
                strongThroughSector = if (strength == MemoryStrength.STRONG) memory.strongThroughSector else null,
            )
        }
    }
}

/** A crewmate aboard and this crew member's relationship score toward them (`aboard`, B.1, B.2). */
@Serializable
data class CrewAgentCrewmate(
    val name: String,
    @SerialName("class") val crewClass: CrewClass,
    val trait: Trait,
    val rank: Int,
    val myRelationship: Int,
) {
    init {
        require(rank >= 1) { "Rank must be 1 or higher, was $rank" }
    }

    companion object {
        fun from(crewmate: CrewmateAboard): CrewAgentCrewmate = CrewAgentCrewmate(
            name = crewmate.member.name,
            crewClass = crewmate.member.crewClass,
            trait = crewmate.member.trait,
            rank = crewmate.member.rank,
            myRelationship = crewmate.myRelationship,
        )
    }
}

/** The planet: resource type, danger, planned duration (`planet`, B.1, B.2). */
@Serializable
data class CrewAgentPlanet(
    val resource: Resource,
    val danger: Int,
    val plannedMinutes: Int,
) {
    init {
        require(danger in 1..5) { "Danger must be 1 to 5 stars, was $danger" }
        require(plannedMinutes > 0) { "Planned duration must be positive, was $plannedMinutes" }
    }
}

/** The hazard: name, category, number (1 of 2), whether a counter class is aboard (`hazard`, B.1, B.2). */
@Serializable
data class CrewAgentHazard(
    val name: String,
    val category: HazardCategory,
    val number: Int,
    val of: Int,
    val counterAboard: Boolean,
) {
    init {
        require(of >= 1) { "A mission meets at least one hazard, had $of" }
        require(number in 1..of) { "Hazard number must be 1 to $of, was $number" }
    }
}

/** A hazard already met on this mission and the crew's decision there (`missionSoFar.earlierHazards`, B.1). */
@Serializable
data class CrewAgentEarlierHazard(
    val name: String,
    val category: HazardCategory,
    val decision: Action,
)

/** What has already happened: cargo collected, earlier hazards and their results (`missionSoFar`, B.1, B.2). */
@Serializable
data class CrewAgentMissionSoFar(
    val cargo: Int,
    val earlierHazards: List<CrewAgentEarlierHazard>,
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
    }
}

/**
 * The ship's situation (`ship`, B.1, B.2): fuel, fuel needed for the next jump (absent when no jump is left),
 * storm distance in ship hours, crew injured on the ship.
 */
@Serializable
data class CrewAgentShip(
    val fuel: Int,
    val fuelNeededToJump: Int? = null,
    val stormShipHours: Double,
    val injuredOnShip: List<String>,
) {
    init {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
    }
}

/**
 * The Crew Agent input contract (pipeline stage 4). GDD 4.6, B.1; the JSON is exactly B.2.
 *
 * Built from the same [CrewDecisionRequest] the rules version receives (3.5), so [allowedActions] are the ones
 * the rules computed; they also build the output schema ([CrewAgentOutputSchema], B.3).
 */
@Serializable
data class CrewAgentInput(
    val crewMember: CrewMember,
    val isLeader: Boolean,
    val memories: List<CrewAgentMemory>,
    val aboard: List<CrewAgentCrewmate>,
    val planet: CrewAgentPlanet,
    val hazard: CrewAgentHazard,
    val missionSoFar: CrewAgentMissionSoFar,
    val order: Order,
    val ship: CrewAgentShip,
    val allowedActions: List<Action>,
) {
    init {
        require(memories.size <= CrewMemoryLog.LIMIT) {
            "A crew member keeps at most ${CrewMemoryLog.LIMIT} memories, had ${memories.size}"
        }
        require(aboard.size <= LaunchRequest.MAX_CREW - 1) { "At most ${LaunchRequest.MAX_CREW - 1} crewmates, had ${aboard.size}" }
        require(aboard.none { it.name == crewMember.name }) { "aboard lists the other crew members, not ${crewMember.name}" }
        require(allowedActions.isNotEmpty()) { "A vote needs at least one allowed action" }
        require(allowedActions.toSet().size == allowedActions.size) { "Allowed actions are listed once each" }
        require(missionSoFar.earlierHazards.size == hazard.number - 1) {
            "Hazard ${hazard.number} comes after ${hazard.number - 1} earlier hazards, had ${missionSoFar.earlierHazards.size}"
        }
    }

    companion object {
        /** The B.1 contents of [request] in the B.2 JSON shape. */
        fun from(request: CrewDecisionRequest): CrewAgentInput {
            val crewmateAboard = request.aboard.isNotEmpty()
            return CrewAgentInput(
                crewMember = request.crewMember,
                isLeader = request.isLeader,
                memories = request.memories.memories.map {
                    CrewAgentMemory.from(it, request.sector, request.hazard, request.order, crewmateAboard)
                },
                aboard = request.aboard.map { CrewAgentCrewmate.from(it) },
                planet = CrewAgentPlanet(request.planet.resource, request.planet.danger, request.plannedMinutes),
                hazard = CrewAgentHazard(
                    name = request.hazard.name,
                    category = request.hazard.category,
                    number = request.hazardNumber,
                    of = request.hazardCount,
                    counterAboard = request.counterAboard,
                ),
                missionSoFar = CrewAgentMissionSoFar(
                    cargo = request.missionSoFar.cargo,
                    earlierHazards = request.missionSoFar.earlierHazards.map {
                        CrewAgentEarlierHazard(it.hazard.name, it.hazard.category, it.decision)
                    },
                ),
                order = request.order,
                ship = CrewAgentShip(
                    fuel = request.ship.fuel,
                    fuelNeededToJump = request.ship.fuelNeededToJump,
                    stormShipHours = request.ship.stormShipHours,
                    injuredOnShip = request.ship.injuredOnShip,
                ),
                allowedActions = request.allowedActions,
            )
        }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/CrewVoteDto.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The Crew Agent's reply, parsed (pipeline stage 6). GDD 4.6, B.3, B.4: `action`, `protect` (a crewmate's name or
 * null) and `reason`. Stage 7 checks what the schema can't (whether the protected crewmate is aboard, the quote
 * length, profanity) before it becomes a vote.
 */
@Serializable
data class CrewVoteDto(
    val action: Action,
    val protect: String? = null,
    val reason: String,
) {
    /** The vote as the rules engine's [CrewDecision] (3.5). */
    fun toDecision(): CrewDecision = CrewDecision(action, protect, reason)

    companion object {
        fun from(decision: CrewDecision): CrewVoteDto = CrewVoteDto(decision.action, decision.protect, decision.reason)
    }
}

/**
 * The output schema sent with each Crew Agent call (stage 4), enforced by the API's structured output. GDD B.3.
 * The `action` enum is built for each call from the allowed actions, in their order.
 */
object CrewAgentOutputSchema {
    fun forActions(allowedActions: List<Action>): JsonObject {
        require(allowedActions.isNotEmpty()) { "A vote needs at least one allowed action" }
        require(allowedActions.toSet().size == allowedActions.size) { "Allowed actions are listed once each" }
        return buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("action") {
                    put("type", "string")
                    putJsonArray("enum") { allowedActions.forEach { add(serialName(it)) } }
                }
                putJsonObject("protect") {
                    putJsonArray("type") {
                        add("string")
                        add("null")
                    }
                }
                putJsonObject("reason") { put("type", "string") }
            }
            putJsonArray("required") {
                add("action")
                add("protect")
                add("reason")
            }
            put("additionalProperties", false)
        }
    }

    fun forInput(input: CrewAgentInput): JsonObject = forActions(input.allowedActions)

    private fun serialName(action: Action): String =
        ContractJson.json.encodeToJsonElement(Action.serializer(), action).jsonPrimitive.content
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/LaunchRequest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import kotlinx.serialization.Serializable

/**
 * What the app sends when the player taps Launch (pipeline stage 1). GDD 4.6: `planetId`, `crewIds`, `leaderId`,
 * `order`.
 *
 * A shuttle carries 1 to 3 crew, and the leader is one of them (A.2). The format of the IDs isn't defined by the
 * GDD, so they are plain strings here.
 */
@Serializable
data class LaunchRequest(
    val planetId: String,
    val crewIds: List<String>,
    val leaderId: String,
    val order: Order,
) {
    init {
        require(planetId.isNotBlank()) { "A launch needs a planet" }
        require(crewIds.size in 1..MAX_CREW) { "A shuttle carries 1 to $MAX_CREW crew, had ${crewIds.size}" }
        require(crewIds.toSet().size == crewIds.size) { "A crew member can't be aboard twice" }
        require(leaderId in crewIds) { "The leader $leaderId must be aboard" }
    }

    companion object {
        /** Crew size: 1-3 per shuttle (A.2). */
        const val MAX_CREW = 3
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/MissionReport.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlinx.serialization.Serializable

/** One crew member's vote at a hazard, as the report shows it (B.5). [quote] is the vote's `reason` (B.4). */
@Serializable
data class ReportVote(
    val crew: String,
    val action: Action,
    val quote: String,
    val protect: String? = null,
) {
    init {
        require(protect != crew) { "A crew member can't protect themselves (A.2)" }
    }

    companion object {
        /** The report line for [crew]'s parsed vote: `reason` becomes `quote` (B.4 to B.5). */
        fun from(crew: String, vote: CrewVoteDto): ReportVote = ReportVote(crew, vote.action, vote.reason, vote.protect)
    }
}

/** The tags a report can mark a crew member with (B.5, 2.8, A.2). */
@Serializable
enum class ReportTagKind {
    /** The leader's decision went against the order (2.8, A.2). */
    DISOBEYED,

    /** A strong memory drove the leader's decision: "Acted against type - remembers [name]" (2.8, A.2). */
    ACTED_AGAINST_TYPE,

    /** The leader aborted while protecting this crewmate (A.2). */
    SHIELDED,
}

/** A tag on a crew member at one hazard (B.5). [memoryOf] names who the driving memory is about. */
@Serializable
data class ReportTag(
    val crew: String,
    val tag: ReportTagKind,
    val memoryOf: String? = null,
) {
    init {
        require(memoryOf == null || tag == ReportTagKind.ACTED_AGAINST_TYPE) {
            "Only an Acted against type tag names a memory, not $tag"
        }
    }
}

/** One hazard of the mission: the votes, the decision and who made it, and the tags (B.5). */
@Serializable
data class ReportHazard(
    val name: String,
    val votes: List<ReportVote>,
    val decision: Action,
    val decidedBy: String,
    val tags: List<ReportTag>,
)

/** A change in how one crew member feels about another (B.5). */
@Serializable
data class RelationshipChange(
    val from: String,
    val to: String,
    val change: Int,
) {
    init {
        require(from != to) { "A relationship is between two crew members" }
    }
}

/**
 * A strong memory formed on this mission (`newStrongMemories`, B.5). B.5 abbreviates its shape: here, the crew
 * member, the structured memory (3.3), and its memory line if one was built (stage 10).
 */
@Serializable
data class ReportMemory(
    val crew: String,
    val memory: CrewMemory,
    val line: String? = null,
)

/**
 * The mission report sent to the app (pipeline stages 10-11). GDD 4.6, B.5 (abbreviated there; these are the
 * fields it shows).
 *
 * @param cargo the cargo brought back, by resource (`{"fuel": 0}`).
 * @param usedFallback whether a fallback decision was used; the app then shows the "Comms static" icon (4.6).
 */
@Serializable
data class MissionReport(
    val missionId: String,
    val returnedEarly: Boolean,
    /** A recall turned the shuttle back (A.9). Only the hazards the crew decided are listed (GDD v1.5 B.5). */
    val recalled: Boolean = false,
    val minutesAway: Int,
    val hazards: List<ReportHazard>,
    val cargo: Map<Resource, Int>,
    val planetStillAvailable: Boolean,
    val relationshipChanges: List<RelationshipChange>,
    val newStrongMemories: List<ReportMemory>,
    val usedFallback: Boolean,
) {
    init {
        require(minutesAway >= 0) { "Time away can't be negative, was $minutesAway" }
        require(cargo.values.all { it >= 0 }) { "Cargo can't be negative, was $cargo" }
    }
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

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecider.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable

/**
 * Where every crew vote comes from. GDD 3.5 "How the AI layer is attached".
 *
 * Two implementations: the rules version ([RulesCrewDecider]) and the Crew Agent. Both receive the same
 * [CrewDecisionRequest], with the same [CrewDecisionRequest.allowedActions], and return the same [CrewDecision],
 * so the rules engine works identically with either.
 */
interface CrewDecider {
    suspend fun decide(request: CrewDecisionRequest): CrewDecision
}

/**
 * One crew member's vote at a hazard. Field names and shapes follow the Crew Agent output schema (GDD B.3)
 * and reply (B.4): `action`, `protect` (a crewmate's name or null) and `reason` (the quote shown in the report, B.5).
 */
@Serializable
data class CrewDecision(
    val action: Action,
    val protect: String?,
    val reason: String,
)

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecisionRequest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable

/** A crewmate aboard the shuttle and the deciding crew member's relationship score toward them (`aboard`, B.1). */
data class CrewmateAboard(
    val member: CrewMember,
    val myRelationship: Int,
)

/** A hazard already met on this mission and the crew's decision there (`missionSoFar.earlierHazards`, B.1, B.5). */
data class EarlierHazard(
    val hazard: Hazard,
    val decision: Action,
)

/** What has already happened on the mission (`missionSoFar`, B.1). */
data class MissionSoFar(
    val cargo: Int = 0,
    val earlierHazards: List<EarlierHazard> = emptyList(),
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
    }
}

/** The ship's situation (`ship`, B.1): urgency, and a Cautious crew member's trigger (A.5). */
data class ShipStatus(
    val fuel: Int,
    val fuelNeededToJump: Int?,
    val stormShipHours: Double,
    val injuredOnShip: List<String> = emptyList(),
) {
    init {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
        require(fuelNeededToJump == null || fuelNeededToJump > 0) { "Jump fuel must be positive, was $fuelNeededToJump" }
    }
}

/**
 * Everything a [CrewDecider] receives for one vote. GDD 3.5, B.1.
 *
 * It carries the B.1 contents as domain types; the Crew Agent turns them into the B.1 JSON. [allowedActions]
 * is computed here by the crew rules (A.5, 3.2), so both deciders receive the same allowed actions.
 *
 * @param sector the current sector, which decides whether a memory is still strong (A.7).
 * @param aboard the other crew members on the shuttle, not including [crewMember].
 * @param hazardNumber which hazard of the mission this is, from 1 (`hazard.number`, B.1).
 * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects in the rules version, if any
 *   (A.4 decides who is Bonded). Must be one of [aboard].
 */
data class CrewDecisionRequest(
    val crewMember: CrewMember,
    val isLeader: Boolean,
    val memories: CrewMemoryLog,
    val sector: Int,
    val aboard: List<CrewmateAboard>,
    val planet: Planet,
    val hazard: Hazard,
    val hazardNumber: Int,
    val missionSoFar: MissionSoFar,
    val order: Order,
    val ship: ShipStatus,
    val bondedCrewmate: String? = null,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
        require(hazardNumber in 1..PlanetTable.hazardCount(planet)) {
            "Hazard number must be 1 to ${PlanetTable.hazardCount(planet)} on a ${planet.danger}-star planet, was $hazardNumber"
        }
        require(missionSoFar.earlierHazards.size == hazardNumber - 1) {
            "Hazard $hazardNumber comes after ${hazardNumber - 1} earlier hazards, had ${missionSoFar.earlierHazards.size}"
        }
        require(bondedCrewmate == null || aboard.any { it.member.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
    }

    /** The crewmates aboard as crew members. */
    val aboardMembers: List<CrewMember> get() = aboard.map { it.member }

    /** The actions the rules allow for this vote (`allowedActions`, B.1; A.5, 3.2). Also validates [aboard]. */
    val allowedActions: List<Action> =
        CrewRules.allowedActions(crewMember, order, hazard, aboard.map { it.member }, memories, sector)

    /** How many hazards this mission meets (`hazard.of`, B.1; 2.5). */
    val hazardCount: Int get() = PlanetTable.hazardCount(planet)

    /** The mission's planned duration (`planet.plannedMinutes`, B.1; 2.5). */
    val plannedMinutes: Int get() = PlanetTable.plannedMinutes(planet)

    /** Whether a crew member of the hazard's counter class is aboard, this one included (`counterAboard`, B.1; 2.7). */
    val counterAboard: Boolean
        get() = (aboardMembers + crewMember).any { it.crewClass.counters == hazard.category }

    /** Whether [decision] fits this vote: an allowed action, and a protected crewmate who is aboard (B.1, B.3). */
    fun accepts(decision: CrewDecision): Boolean =
        decision.action in allowedActions &&
            (decision.protect == null || aboard.any { it.member.name == decision.protect })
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

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/Relationships.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.LaunchRequest
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import kotlinx.serialization.Serializable

/**
 * How two crew members stand with each other, as the player sees it. GDD A.4, 2.6 Relationships.
 *
 * - [BONDED]: both scores +2 or higher (safer together, A.1).
 * - [STRAINED]: either score -1 (one bad experience).
 * - [DISTRUST]: either score -2 or lower; they refuse to fly together.
 * - [NEUTRAL]: anything else.
 */
@Serializable
enum class RelationshipState {
    BONDED,
    NEUTRAL,
    STRAINED,
    DISTRUST,
}

/** A crew member who took [protectedCrew]'s injury instead of them (A.2 Protect, A.4). */
data class Protection(
    val protectedCrew: String,
    val protector: String,
) {
    init {
        require(protectedCrew != protector) { "A crew member can't protect themselves (A.2)" }
    }
}

/**
 * What happened on one mission that changes relationships when the shuttle returns. GDD A.4.
 *
 * The mission resolution (who passed, who was injured, whose call failed) is decided by the mission rules; this
 * only lists the A.4 events that came out of it.
 *
 * @param crew the names of everyone aboard, the leader included.
 * @param hazardPassed whether at least one hazard was passed.
 * @param anyInjury whether anyone aboard was injured.
 * @param protections each injury a crewmate took for someone else ("Protected by them").
 * @param shielded the crew members the leader aborted to protect ("Shielded by them", toward the leader).
 * @param overruledOnFailedCalls the crew members overruled by the leader on a call that then failed, once per
 *   such call; counted at most once per crew member per mission.
 * @param injuredAfterPushAgainstVote the crew members injured after the crew pushed deeper while they voted
 *   otherwise.
 */
data class MissionRelationshipEvents(
    val crew: List<String>,
    val leader: String,
    val hazardPassed: Boolean,
    val anyInjury: Boolean,
    val protections: List<Protection> = emptyList(),
    val shielded: List<String> = emptyList(),
    val overruledOnFailedCalls: List<String> = emptyList(),
    val injuredAfterPushAgainstVote: List<String> = emptyList(),
) {
    init {
        require(crew.size in 1..LaunchRequest.MAX_CREW) { "A shuttle carries 1 to ${LaunchRequest.MAX_CREW} crew, had ${crew.size}" }
        require(crew.toSet().size == crew.size) { "A crew member can't be aboard twice" }
        require(leader in crew) { "The leader $leader must be aboard" }
        protections.forEach {
            require(it.protectedCrew in crew && it.protector in crew) { "Protection $it must be between crew aboard" }
        }
        require(protections.isEmpty() || anyInjury) { "A protector took an injury, so the mission had one" }
        shielded.forEach {
            require(it in crew && it != leader) { "Only a crewmate of the leader can be shielded, not $it" }
        }
        overruledOnFailedCalls.forEach {
            require(it in crew && it != leader) { "Only a crewmate of the leader can be overruled, not $it" }
        }
        injuredAfterPushAgainstVote.forEach {
            require(it in crew && it != leader) { "The leader's vote is the decision, so only a crewmate can vote otherwise, not $it" }
        }
        require(injuredAfterPushAgainstVote.isEmpty() || anyInjury) { "An injured crew member means the mission had an injury" }
    }
}

/**
 * Every crew member's relationship score toward every other crew member. GDD A.4, 2.6 Relationships.
 *
 * Scores run from -3 to +3 and start at 0 (a missing entry is 0). Mission changes apply when the shuttle
 * returns; negative scores ease one step toward 0 every 3 hours of ship time, and every score eases one step
 * toward 0 with each jump.
 *
 * @param scores the score of `scores[from][to]`: how `from` feels about `to`. Zero scores are left out.
 */
@Serializable
data class Relationships(
    val scores: Map<String, Map<String, Int>> = emptyMap(),
) {
    init {
        scores.forEach { (from, row) ->
            row.forEach { (to, score) ->
                require(from != to) { "$from can't have a relationship with themselves" }
                require(score in MIN_SCORE..MAX_SCORE) { "Scores run from $MIN_SCORE to $MAX_SCORE, $from toward $to was $score" }
            }
        }
    }

    /** How [from] feels about [to]; 0 if nothing has happened between them. */
    fun score(from: String, to: String): Int {
        require(from != to) { "$from can't have a relationship with themselves" }
        return scores[from]?.get(to) ?: 0
    }

    /** The state the player sees between [a] and [b] (A.4). Distrust comes before Strained, Strained before Bonded. */
    fun state(a: String, b: String): RelationshipState {
        val ab = score(a, b)
        val ba = score(b, a)
        return when {
            ab <= DISTRUST_AT_OR_BELOW || ba <= DISTRUST_AT_OR_BELOW -> RelationshipState.DISTRUST
            ab == STRAINED_AT || ba == STRAINED_AT -> RelationshipState.STRAINED
            ab >= BONDED_AT_OR_ABOVE && ba >= BONDED_AT_OR_ABOVE -> RelationshipState.BONDED
            else -> RelationshipState.NEUTRAL
        }
    }

    fun isBonded(a: String, b: String): Boolean = state(a, b) == RelationshipState.BONDED

    /** Distrust: they refuse to fly together (A.4). */
    fun refuseToFlyTogether(a: String, b: String): Boolean = state(a, b) == RelationshipState.DISTRUST

    /** Whether [crew] can share a shuttle: no pair among them is in Distrust (A.4). */
    fun canFlyTogether(crew: List<String>): Boolean = pairs(crew).none { (a, b) -> refuseToFlyTogether(a, b) }

    /** Whether two crew members in [crew] are Bonded, the `bondedPairAboard` of the safety check (A.1). */
    fun bondedPairAboard(crew: List<String>): Boolean = pairs(crew).any { (a, b) -> isBonded(a, b) }

    /** The crewmates in [aboard] that [member] is Bonded with, in [aboard] order (A.4, A.5 Loyal protection). */
    fun bondedCrewmates(member: String, aboard: List<String>): List<String> =
        aboard.filter { it != member && isBonded(member, it) }

    /**
     * Applies [changes]. Changes to the same pair are added up first, then the score is kept within -3 to +3.
     */
    fun withChanges(changes: List<RelationshipChange>): Relationships {
        if (changes.isEmpty()) return this
        val net = linkedMapOf<Pair<String, String>, Int>()
        changes.forEach { net[it.from to it.to] = (net[it.from to it.to] ?: 0) + it.change }
        val result = scores.mapValues { it.value.toMutableMap() }.toMutableMap()
        net.forEach { (pair, delta) ->
            val (from, to) = pair
            val row = result.getOrPut(from) { mutableMapOf() }
            row[to] = ((row[to] ?: 0) + delta).coerceIn(MIN_SCORE, MAX_SCORE)
        }
        return normalized(result)
    }

    /** The relationships once a shuttle with [events] has returned (A.4: changes apply when the shuttle returns). */
    fun afterMission(events: MissionRelationshipEvents): Relationships = withChanges(missionChanges(events))

    /**
     * Ship time ran from [fromShipMinutes] to [toShipMinutes] (all ship time so far, as in the ship clock):
     * negative scores move one step toward 0 for every 3-hour mark passed. Positive scores don't change (A.4).
     */
    fun easeForShipTime(fromShipMinutes: Long, toShipMinutes: Long): Relationships {
        require(fromShipMinutes >= 0) { "Ship time can't be negative, was $fromShipMinutes" }
        require(toShipMinutes >= fromShipMinutes) { "Ship time can't run backwards, $fromShipMinutes to $toShipMinutes" }
        val steps = toShipMinutes / EASE_EVERY_SHIP_MINUTES - fromShipMinutes / EASE_EVERY_SHIP_MINUTES
        if (steps == 0L) return this
        return mapScores { score ->
            if (score < 0) (score.toLong() + steps).coerceAtMost(0L).toInt() else score
        }
    }

    /** A crew member died: their scores, and everyone's toward them, leave the table (GDD v1.5 A.4). */
    fun withoutCrewMember(name: String): Relationships = normalized(
        scores.filterKeys { it != name }.mapValues { (_, row) -> row.filterKeys { it != name } },
    )

    /** Each jump: every score moves one step toward 0 (A.4). */
    fun afterJump(): Relationships = mapScores { score ->
        when {
            score > 0 -> score - 1
            score < 0 -> score + 1
            else -> 0
        }
    }

    private fun mapScores(transform: (Int) -> Int): Relationships =
        normalized(scores.mapValues { (_, row) -> row.mapValues { transform(it.value) } })

    companion object {
        const val MIN_SCORE = -3
        const val MAX_SCORE = 3

        /** Bonded: both scores +2 or higher (A.4). */
        const val BONDED_AT_OR_ABOVE = 2

        /** Strained: either score -1 (A.4). */
        const val STRAINED_AT = -1

        /** Distrust: either score -2 or lower (A.4). */
        const val DISTRUST_AT_OR_BELOW = -2

        /** Mission together with at least one hazard passed and no injury (A.4). */
        const val MISSION_TOGETHER = 1

        /** Protected by them: they took my injury (A.4). */
        const val PROTECTED_BY = 2

        /** Shielded by them: they aborted to protect me (A.4). */
        const val SHIELDED_BY = 1

        /** Overruled by the leader, and the leader's call then failed; at most once per mission (A.4). */
        const val OVERRULED_CALL_FAILED = -1

        /** Injured after the crew pushed deeper and I voted otherwise (A.4). */
        const val HURT_BY_PUSH = -1

        /** Negative scores move 1 step toward 0 every 3 hours of ship time (A.4). */
        const val EASE_EVERY_SHIP_HOURS = 3L
        const val EASE_EVERY_SHIP_MINUTES = EASE_EVERY_SHIP_HOURS * 60L

        /**
         * The relationship changes of one mission, net per pair, as the report lists them (B.5). A solo flight
         * changes nothing (A.2). Pairs come in the order their first event is listed in A.4's table.
         */
        fun missionChanges(events: MissionRelationshipEvents): List<RelationshipChange> {
            if (events.crew.size == 1) return emptyList()
            val deltas = linkedMapOf<Pair<String, String>, Int>()
            fun add(from: String, to: String, delta: Int) {
                deltas[from to to] = (deltas[from to to] ?: 0) + delta
            }
            if (events.hazardPassed && !events.anyInjury) {
                for (a in events.crew) for (b in events.crew) if (a != b) add(a, b, MISSION_TOGETHER)
            }
            events.protections.forEach { add(it.protectedCrew, it.protector, PROTECTED_BY) }
            events.shielded.forEach { add(it, events.leader, SHIELDED_BY) }
            events.overruledOnFailedCalls.distinct().forEach { add(it, events.leader, OVERRULED_CALL_FAILED) }
            events.injuredAfterPushAgainstVote.forEach { add(it, events.leader, HURT_BY_PUSH) }
            return deltas.filter { it.value != 0 }.map { (pair, change) -> RelationshipChange(pair.first, pair.second, change) }
        }

        private fun pairs(crew: List<String>): List<Pair<String, String>> {
            val distinct = crew.distinct()
            return distinct.flatMapIndexed { i, a -> distinct.drop(i + 1).map { b -> a to b } }
        }

        private fun normalized(scores: Map<String, Map<String, Int>>): Relationships =
            Relationships(
                scores.mapValues { (_, row) -> row.filterValues { it != 0 } }.filterValues { it.isNotEmpty() },
            )
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDecider.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules

/**
 * The fixed quotes of the version without AI: one for each crew member's actions and memory types, written with
 * the content tools (GDD 3.5, 4.9). The game loads them from content; this module only asks for one.
 */
fun interface FallbackQuotes {
    /**
     * The quote for [crewMember] voting [action].
     *
     * @param memory the strong memory that drove the vote (A.5), or null when the trait decided.
     */
    fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String
}

/**
 * The rules version of [CrewDecider]: the trait's usual choice, plus one fixed reaction for each strong memory
 * when it applies (A.5, via [CrewRules.fallbackVote]), with a fixed quote. GDD 3.5.
 *
 * Because it reacts to strong memories too, a crew member's story stays consistent during an AI outage.
 * It is the first playable build, the Balance Simulator's engine, and the fallback when the AI is unavailable.
 */
class RulesCrewDecider(private val quotes: FallbackQuotes) : CrewDecider {

    override suspend fun decide(request: CrewDecisionRequest): CrewDecision = vote(request)

    /** The same decision as [decide], without suspending (for the Balance Simulator, 4.8). */
    fun vote(request: CrewDecisionRequest): CrewDecision {
        val aboard = request.aboardMembers
        val fallback = CrewRules.fallbackVote(
            member = request.crewMember,
            order = request.order,
            planet = request.planet,
            hazard = request.hazard,
            aboard = aboard,
            memories = request.memories,
            sector = request.sector,
            crewInjuredOnShip = request.ship.injuredOnShip.isNotEmpty(),
            bondedCrewmate = request.bondedCrewmate,
        )
        val reason = quotes.quote(request.crewMember, fallback.action, drivingMemory(request))
        val decision = CrewDecision(fallback.action, fallback.protect, reason)
        check(request.accepts(decision)) { "The rules vote $decision is outside ${request.allowedActions}" }
        return decision
    }

    /**
     * The strong memory that decides the fallback vote, in A.5's priority: CREWMATE_DIED_AFTER_MY_DECISION first,
     * then MY_DISOBEDIENCE_HURT_CREWMATE. When several of the same type apply, the most recent one is quoted.
     */
    private fun drivingMemory(request: CrewDecisionRequest): CrewMemory? {
        val applying = CrewRules.applyingMemories(
            request.memories, request.sector, request.hazard, request.order, request.aboardMembers,
        )
        return applying.lastOrNull { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }
            ?: applying.lastOrNull { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }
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

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRules.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait

/**
 * Crew rules: the actions a crew member may vote for and their fallback vote without AI. GDD A.5, 3.2.
 *
 * The rules set the options; the Crew Agent chooses among them (3.2). Normally only the trait's actions are
 * allowed. A strong memory that applies (A.7) adds exactly the action it justifies, so out-of-character
 * choices can only come from memories.
 *
 * | Trait | Allowed actions | Fallback vote |
 * |---|---|---|
 * | Reckless | Push deeper, Proceed | Push deeper |
 * | Cautious | Proceed, Abort | Abort on 3★+ or while a crewmate is injured on the ship; otherwise Proceed |
 * | Greedy | Push deeper, Proceed | Push deeper on 3★+ and at Opportunity hazards; otherwise Proceed |
 * | Loyal | by order (see [traitActions]) | Push deeper · Abort on 3★+, otherwise Proceed · Proceed; protects a Bonded crewmate |
 *
 * | Strong memory | Adds | Fallback vote |
 * |---|---|---|
 * | CREWMATE_DIED_AFTER_MY_DECISION | Abort | Abort, and protect the lowest-ranked crewmate aboard |
 * | MY_DISOBEDIENCE_HURT_CREWMATE | The order's action | Push deeper under "Bring it home"; Abort under "Nobody gets hurt" |
 */
object CrewRules {
    /** Cautious, Greedy and Loyal ("Nobody gets hurt") votes change on planets of this many stars or more (A.5). */
    const val HIGH_DANGER_STARS = 3

    /** A crew member's vote when no AI is used: an action and, optionally, the crewmate they protect (B.3 fields). */
    data class FallbackVote(
        val action: Action,
        val protect: String?,
    )

    /** The actions a crew member's trait allows, before any memory adds one. A Loyal's depend on the order. A.5. */
    fun traitActions(trait: Trait, order: Order): List<Action> = when (trait) {
        Trait.RECKLESS, Trait.GREEDY -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
        Trait.CAUTIOUS -> listOf(Action.PROCEED, Action.ABORT)
        Trait.LOYAL -> when (order) {
            Order.BRING_IT_HOME -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
            Order.NOBODY_GETS_HURT -> listOf(Action.PROCEED, Action.ABORT)
            Order.YOUR_CALL -> listOf(Action.PUSH_DEEPER, Action.PROCEED, Action.ABORT)
        }
    }

    /**
     * The action an order calls for: Push deeper under "Bring it home", Abort under "Nobody gets hurt",
     * none under "Your call". A.5, 3.2.
     */
    fun orderAction(order: Order): Action? = when (order) {
        Order.BRING_IT_HOME -> Action.PUSH_DEEPER
        Order.NOBODY_GETS_HURT -> Action.ABORT
        Order.YOUR_CALL -> null
    }

    /**
     * The action a strong memory adds when it applies (A.5, 3.2). Normal memory types add none.
     * Call it only for memories that apply ([CrewMemory.appliesTo]).
     */
    fun actionAddedBy(memory: CrewMemory, order: Order): Action? = when (memory.type) {
        MemoryType.CREWMATE_DIED_AFTER_MY_DECISION -> Action.ABORT
        MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE -> orderAction(order)
        else -> null
    }

    /** The crew member's strong memories that apply at this hazard (A.7), given the crewmates [aboard] with them. */
    fun applyingMemories(
        memories: CrewMemoryLog,
        sector: Int,
        hazard: Hazard,
        order: Order,
        aboard: List<CrewMember>,
    ): List<CrewMemory> = memories.applying(sector, hazard, order, crewmateAboard = aboard.isNotEmpty())

    /**
     * The `allowedActions` for one vote (B.1): the trait's actions plus the action each applying strong memory
     * adds, in the order push_deeper, proceed, abort (B.2). 3.2, A.5.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param sector the current sector, which decides whether a memory is still strong.
     */
    fun allowedActions(
        member: CrewMember,
        order: Order,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
    ): List<Action> {
        requireAboard(member, aboard)
        val added = applyingMemories(memories, sector, hazard, order, aboard).mapNotNull { actionAddedBy(it, order) }
        val allowed = traitActions(member.trait, order).toSet() + added
        return Action.entries.filter { it in allowed }
    }

    /**
     * The vote a crew member casts without AI. A.5.
     *
     * An applying CREWMATE_DIED_AFTER_MY_DECISION memory turns the vote to Abort and protects the lowest-ranked
     * crewmate aboard (the first of them in [aboard] order on a tie). Otherwise an applying
     * MY_DISOBEDIENCE_HURT_CREWMATE memory turns the vote to the order's action. Otherwise the trait decides.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param crewInjuredOnShip whether a crewmate is injured on the ship (`injuredOnShip` in B.1), a Cautious trigger.
     * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects, if any (A.4 decides who is
     *   Bonded). Must be one of [aboard].
     */
    fun fallbackVote(
        member: CrewMember,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String? = null,
    ): FallbackVote {
        requireAboard(member, aboard)
        require(bondedCrewmate == null || aboard.any { it.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
        val applying = applyingMemories(memories, sector, hazard, order, aboard)

        if (applying.any { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }) {
            return FallbackVote(Action.ABORT, protect = aboard.minByOrNull { it.rank }?.name)
        }

        val traitVote = traitFallback(member.trait, order, planet, hazard, crewInjuredOnShip, bondedCrewmate)
        if (applying.any { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }) {
            orderAction(order)?.let { return traitVote.copy(action = it) }
        }
        return traitVote
    }

    /** The trait's usual choice (A.5). */
    private fun traitFallback(
        trait: Trait,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String?,
    ): FallbackVote {
        val highDanger = planet.danger >= HIGH_DANGER_STARS
        return when (trait) {
            Trait.RECKLESS -> FallbackVote(Action.PUSH_DEEPER, null)
            Trait.CAUTIOUS ->
                FallbackVote(if (highDanger || crewInjuredOnShip) Action.ABORT else Action.PROCEED, null)
            Trait.GREEDY -> FallbackVote(
                if (highDanger || hazard.category == HazardCategory.OPPORTUNITY) Action.PUSH_DEEPER else Action.PROCEED,
                null,
            )
            Trait.LOYAL -> {
                val action = when (order) {
                    Order.BRING_IT_HOME -> Action.PUSH_DEEPER
                    Order.NOBODY_GETS_HURT -> if (highDanger) Action.ABORT else Action.PROCEED
                    Order.YOUR_CALL -> Action.PROCEED
                }
                FallbackVote(action, bondedCrewmate)
            }
        }
    }

    private fun requireAboard(member: CrewMember, aboard: List<CrewMember>) {
        require(aboard.none { it.name == member.name }) { "aboard lists the other crew members, not ${member.name}" }
        require(aboard.size <= 2) { "A shuttle carries at most 3 crew, so at most 2 crewmates, had ${aboard.size}" }
        require(aboard.map { it.name }.toSet().size == aboard.size) { "A crew member can't be aboard twice" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/PlanetTable.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource

/**
 * One row of the planet table: what a planet of [danger] stars takes and gives. GDD 2.5.
 *
 * @param plannedMinutes the mission's planned duration (`plannedMinutes` in the Crew Agent input, B.1).
 * @param fuel the fuel a fuel planet of this danger offers.
 * @param ore the ore an ore planet of this danger offers.
 * @param hazards how many hazards the mission meets (the second one on 3-5 stars is revealed in the report).
 */
data class PlanetStats(
    val danger: Int,
    val plannedMinutes: Int,
    val fuel: Int,
    val ore: Int,
    val hazards: Int,
) {
    init {
        require(danger in PlanetTable.MIN_DANGER..PlanetTable.MAX_DANGER) { "Danger must be 1 to 5 stars, was $danger" }
        require(plannedMinutes > 0) { "Planned duration must be positive, was $plannedMinutes" }
        require(hazards >= 1) { "A mission meets at least one hazard, had $hazards" }
    }

    /** The listed amount of [resource]; each planet offers fuel or ore (2.5). */
    fun reward(resource: Resource): Int = when (resource) {
        Resource.FUEL -> fuel
        Resource.ORE -> ore
    }
}

/**
 * The planet table and the danger range of each sector. GDD 2.5, A.6.
 *
 * | Danger | Planned duration | Fuel | Ore | Hazards |
 * |---|---|---|---|---|
 * | 1 | 10 min | 20 | 30 | 1 |
 * | 2 | 20 min | 40 | 60 | 1 |
 * | 3 | 40 min | 90 | 135 | 2 |
 * | 4 | 60 min | 150 | 225 | 2 |
 * | 5 | 90 min | 240 | 360 | 2 |
 *
 * Danger by sector: Sector 1: 1-3 (no deaths possible), Sector 2: 2-4, Sectors 3-4: 3-5.
 */
object PlanetTable {
    const val MIN_DANGER = 1
    const val MAX_DANGER = 5

    /** The rows of the 2.5 table, by danger from 1 to 5 stars. */
    val rows: List<PlanetStats> = listOf(
        PlanetStats(danger = 1, plannedMinutes = 10, fuel = 20, ore = 30, hazards = 1),
        PlanetStats(danger = 2, plannedMinutes = 20, fuel = 40, ore = 60, hazards = 1),
        PlanetStats(danger = 3, plannedMinutes = 40, fuel = 90, ore = 135, hazards = 2),
        PlanetStats(danger = 4, plannedMinutes = 60, fuel = 150, ore = 225, hazards = 2),
        PlanetStats(danger = 5, plannedMinutes = 90, fuel = 240, ore = 360, hazards = 2),
    )

    /** Danger range of each sector that has one (2.5, A.6). */
    val DANGER_BY_SECTOR: Map<Int, IntRange> = mapOf(
        1 to 1..3,
        2 to 2..4,
        3 to 3..5,
        4 to 3..5,
    )

    /** The row for [danger] stars. */
    fun stats(danger: Int): PlanetStats {
        require(danger in MIN_DANGER..MAX_DANGER) { "Danger must be 1 to 5 stars, was $danger" }
        return rows[danger - MIN_DANGER]
    }

    fun stats(planet: Planet): PlanetStats = stats(planet.danger)

    /** The planned duration of a mission to [planet], in minutes. */
    fun plannedMinutes(planet: Planet): Int = stats(planet).plannedMinutes

    /** The listed amount of the planet's resource (fuel or ore). */
    fun reward(planet: Planet): Int = stats(planet).reward(planet.resource)

    /** How many hazards a mission to [planet] meets. */
    fun hazardCount(planet: Planet): Int = stats(planet).hazards

    /**
     * The danger range of planets offered in [sector], or `null` for a sector the GDD gives no range for
     * (Sector 5 and beyond).
     */
    fun dangerRange(sector: Int): IntRange? {
        require(sector >= 1) { "Sector must be 1 or higher, was $sector" }
        return DANGER_BY_SECTOR[sector]
    }

    /** Whether a planet of [danger] stars can be offered in [sector]. */
    fun isDangerAllowed(sector: Int, danger: Int): Boolean = dangerRange(sector)?.let { danger in it } ?: false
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

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClock.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.Serializable

/** Why a Deep Scan, Rest or jump was refused. GDD 2.10, A.9. */
sealed interface ShipClockError : Error {
    /** Deep Scan, Rest and jumping need every shuttle home (2.10, A.9). */
    data object ShuttlesOut : ShipClockError

    /** Deep Scan and Rest are locked until both tutorial missions are collected (A.9). */
    data object TutorialNotFinished : ShipClockError

    /** Rest is available only when someone is injured (A.9). */
    data object NobodyInjured : ShipClockError

    /** A jump needs enough fuel (2.10, A.9). */
    data class NotEnoughFuel(val needed: Int, val have: Int) : ShipClockError

    /** The jump table (2.10) has no jump out of this sector. */
    data class NoJumpFromSector(val sector: Int) : ShipClockError
}

/** The result of a jump: the clock in the new sector and the fuel that carries over (A.9). */
data class Jumped(val clock: ShipClock, val fuelLeft: Int)

/**
 * Ship time and the void storm. GDD 2.10, A.9.
 *
 * Ship time is counted in minutes and runs one-for-one with real time, but only while at least one shuttle
 * is out; several shuttles out at once share the same ship time. Deep Scan (+1 hour) and Rest (to the next
 * recovery) advance it instantly, only with every shuttle home.
 *
 * The storm starts 1.5 sectors behind the ship and advances 1 sector for every 4 hours of ship time. It
 * doesn't move during the 2-mission tutorial, so [stormMinutes] counts only the ship time since the tutorial
 * was finished, while [shipMinutes] counts all of it.
 *
 * @param sector the sector the ship is in.
 * @param shipMinutes all ship time so far.
 * @param stormMinutes the ship time that has moved the storm (none during the tutorial).
 * @param tutorialComplete whether both tutorial missions have been collected (A.9).
 */
@Serializable
data class ShipClock(
    val sector: Int = 1,
    val shipMinutes: Long = 0,
    val stormMinutes: Long = 0,
    val tutorialComplete: Boolean = false,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher, was $sector" }
        require(shipMinutes >= 0) { "Ship time can't be negative, was $shipMinutes" }
        require(stormMinutes in 0..shipMinutes) { "Storm time must be 0 to ship time ($shipMinutes), was $stormMinutes" }
    }

    /** The storm time at which the storm reaches the ship in its current sector. */
    val stormArrivalMinutes: Long
        get() = STORM_START_BEHIND_MINUTES + (sector - 1) * MINUTES_PER_STORM_SECTOR

    /** Ship time left before the storm reaches the ship, in minutes; negative once it has. */
    val stormMinutesLeft: Long get() = stormArrivalMinutes - stormMinutes

    /** Storm distance in ship hours, the `stormShipHours` the Crew Agent receives (B.1). */
    val stormShipHours: Double get() = stormMinutesLeft.toDouble() / MINUTES_PER_HOUR

    /** How many sectors behind the ship the storm is. */
    val stormSectorsBehind: Double get() = stormMinutesLeft.toDouble() / MINUTES_PER_STORM_SECTOR

    /**
     * Whether the storm has reached the ship: ship time has passed its arrival. Reaching the arrival exactly
     * is not yet caught, matching A.9's launch warning ("later than the storm's arrival").
     */
    val stormHasReachedShip: Boolean get() = stormMinutes > stormArrivalMinutes

    /**
     * Real time passes. Ship time runs only while at least one shuttle is out ([shuttlesOut] > 0); several
     * shuttles share the same ship time, so pass the real time once, not once per shuttle. The storm
     * doesn't move during the tutorial.
     */
    fun advance(realMinutes: Long, shuttlesOut: Int): ShipClock {
        require(realMinutes >= 0) { "Time can't run backwards, was $realMinutes" }
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        if (shuttlesOut == 0 || realMinutes == 0L) return this
        return copy(
            shipMinutes = shipMinutes + realMinutes,
            stormMinutes = stormMinutes + if (tutorialComplete) realMinutes else 0,
        )
    }

    /** Both tutorial missions were collected: the storm starts moving and Deep Scan and Rest unlock (A.9). */
    fun tutorialCompleted(): ShipClock = copy(tutorialComplete = true)

    /** Deep Scan: +1 hour of ship time at once. Needs every shuttle home and the tutorial done. 2.10, A.9. */
    fun deepScan(shuttlesOut: Int): Result<ShipClock, ShipClockError> {
        lockedReason(shuttlesOut)?.let { return Result.Error(it) }
        return Result.Success(skip(DEEP_SCAN_MINUTES))
    }

    /**
     * Rest: ship time jumps to the next recovery. Needs every shuttle home, someone injured and the tutorial
     * done. 2.10, A.9.
     *
     * @param minutesToNextRecovery ship time until the next injured crew member recovers (set by the injury rules).
     */
    fun rest(shuttlesOut: Int, anyoneInjured: Boolean, minutesToNextRecovery: Long): Result<ShipClock, ShipClockError> {
        require(minutesToNextRecovery > 0) { "The next recovery must be in the future, was $minutesToNextRecovery" }
        lockedReason(shuttlesOut)?.let { return Result.Error(it) }
        if (!anyoneInjured) return Result.Error(ShipClockError.NobodyInjured)
        return Result.Success(skip(minutesToNextRecovery))
    }

    /** Whether [minutes] more ship time would let the storm reach the ship. Events don't offer such options (A.9). */
    fun wouldLetStormReachShip(minutes: Long): Boolean {
        require(minutes >= 0) { "Time can't run backwards, was $minutes" }
        return tutorialComplete && stormMinutes + minutes > stormArrivalMinutes
    }

    /** A Deep Scan that would let the storm reach the ship asks for confirmation first (A.9). */
    fun deepScanNeedsConfirmation(): Boolean = wouldLetStormReachShip(DEEP_SCAN_MINUTES)

    /** A Rest that would let the storm reach the ship asks for confirmation first (A.9). */
    fun restNeedsConfirmation(minutesToNextRecovery: Long): Boolean = wouldLetStormReachShip(minutesToNextRecovery)

    /**
     * A launch whose longest possible return time (every hazard pushed) is later than the storm's arrival asks
     * for confirmation first (A.9). This is the only way the game can be lost while the player is away (2.10).
     *
     * @param longestReturnMinutes ship time from now until the shuttle is back if every hazard is pushed.
     */
    fun launchNeedsConfirmation(longestReturnMinutes: Long): Boolean = wouldLetStormReachShip(longestReturnMinutes)

    /**
     * Jumps to the next sector. Needs every shuttle home and enough fuel; leftover fuel carries over (A.9).
     * The storm keeps its position, so the ship gains one sector of distance.
     */
    fun jump(shuttlesOut: Int, fuel: Int): Result<Jumped, ShipClockError> {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
        val cost = JUMP_FUEL_COST[sector] ?: return Result.Error(ShipClockError.NoJumpFromSector(sector))
        if (shuttlesOut > 0) return Result.Error(ShipClockError.ShuttlesOut)
        if (fuel < cost) return Result.Error(ShipClockError.NotEnoughFuel(needed = cost, have = fuel))
        return Result.Success(Jumped(copy(sector = sector + 1), fuelLeft = fuel - cost))
    }

    /** Fuel needed for the next jump, the `fuelNeededToJump` the Crew Agent receives (B.1); null with no jump left. */
    val fuelNeededToJump: Int? get() = JUMP_FUEL_COST[sector]

    private fun lockedReason(shuttlesOut: Int): ShipClockError? = when {
        !tutorialComplete -> ShipClockError.TutorialNotFinished
        shuttlesOut > 0 -> ShipClockError.ShuttlesOut
        else -> null
    }

    /** Instant ship time from Deep Scan or Rest: the storm moves by the same amount (2.10). */
    private fun skip(minutes: Long): ShipClock =
        copy(shipMinutes = shipMinutes + minutes, stormMinutes = stormMinutes + minutes)

    companion object {
        const val MINUTES_PER_HOUR = 60L

        /** The storm advances 1 sector for every 4 hours of ship time (2.10). */
        const val STORM_HOURS_PER_SECTOR = 4L
        const val MINUTES_PER_STORM_SECTOR = STORM_HOURS_PER_SECTOR * MINUTES_PER_HOUR

        /** The storm starts 1.5 sectors behind the ship (2.10): 6 hours. */
        const val STORM_START_SECTORS_BEHIND = 1.5
        val STORM_START_BEHIND_MINUTES: Long = (STORM_START_SECTORS_BEHIND * MINUTES_PER_STORM_SECTOR).toLong()

        /** Deep Scan advances ship time by 1 hour (2.10, A.9). */
        const val DEEP_SCAN_MINUTES = 1L * MINUTES_PER_HOUR

        /** Fuel cost of the jump out of each sector (2.10). */
        val JUMP_FUEL_COST: Map<Int, Int> = mapOf(1 to 125, 2 to 150, 3 to 175, 4 to 200)

        /** The full run needs 650 fuel (2.10). */
        val FULL_RUN_FUEL: Int = JUMP_FUEL_COST.values.sum()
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

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/ContractsTest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.EarlierHazard
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryStrength
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 4.6 pipeline formats; B.1-B.5 worked example. */
class ContractsTest {
    private val json = ContractJson.json
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)

    private val reyesMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 3,
        hazard = swarmNest,
        crewmate = "Reyes",
        strongThroughSector = 4,
    )

    /** The B.2 situation: Okafor leads Vasquez on a 4-star fuel planet in Sector 4. */
    private val b2Request = CrewDecisionRequest(
        crewMember = okafor,
        isLeader = true,
        memories = CrewMemoryLog(listOf(reyesMemory, Backstory.okaforTomas)),
        sector = 4,
        aboard = listOf(CrewmateAboard(vasquez, myRelationship = 1)),
        planet = Planet(Resource.FUEL, 4),
        hazard = territorialBeast,
        hazardNumber = 1,
        missionSoFar = MissionSoFar(cargo = 0, earlierHazards = emptyList()),
        order = Order.BRING_IT_HOME,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5, injuredOnShip = emptyList()),
    )

    private val b2Json = """
        {
          "crewMember": {"name": "Okafor", "class": "Soldier", "trait": "Reckless", "rank": 3},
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
            {"name": "Vasquez", "class": "Engineer", "trait": "Greedy", "rank": 2, "myRelationship": 1}
          ],
          "planet": {"resource": "fuel", "danger": 4, "plannedMinutes": 60},
          "hazard": {"name": "Territorial beast", "category": "Fauna", "number": 1, "of": 2, "counterAboard": true},
          "missionSoFar": {"cargo": 0, "earlierHazards": []},
          "order": "BRING_IT_HOME",
          "ship": {"fuel": 120, "fuelNeededToJump": 200, "stormShipHours": 2.5, "injuredOnShip": []},
          "allowedActions": ["push_deeper", "proceed", "abort"]
        }
    """

    private val b3Json = """
        {
          "type": "object",
          "properties": {
            "action": {"type": "string", "enum": ["push_deeper", "proceed", "abort"]},
            "protect": {"type": ["string", "null"]},
            "reason": {"type": "string"}
          },
          "required": ["action", "protect", "reason"],
          "additionalProperties": false
        }
    """

    private val b4Json = """
        {"action": "abort", "protect": "Vasquez", "reason": "Not losing another one. Not like Reyes."}
    """

    private val b5Json = """
        {
          "missionId": "m-0412",
          "returnedEarly": true,
          "recalled": false,
          "minutesAway": 15,
          "hazards": [
            {
              "name": "Territorial beast",
              "votes": [
                {"crew": "Vasquez", "action": "push_deeper", "quote": "We need every drop."},
                {"crew": "Okafor", "action": "abort", "protect": "Vasquez", "quote": "Not losing another one. Not like Reyes."}
              ],
              "decision": "abort",
              "decidedBy": "Okafor",
              "tags": [
                {"crew": "Okafor", "tag": "ACTED_AGAINST_TYPE", "memoryOf": "Reyes"},
                {"crew": "Vasquez", "tag": "SHIELDED"}
              ]
            }
          ],
          "cargo": {"fuel": 0},
          "planetStillAvailable": true,
          "relationshipChanges": [{"from": "Vasquez", "to": "Okafor", "change": 1}],
          "newStrongMemories": [],
          "usedFallback": false
        }
    """

    private val b5Report = MissionReport(
        missionId = "m-0412",
        returnedEarly = true,
        minutesAway = 15,
        hazards = listOf(
            ReportHazard(
                name = "Territorial beast",
                votes = listOf(
                    ReportVote("Vasquez", Action.PUSH_DEEPER, "We need every drop."),
                    ReportVote("Okafor", Action.ABORT, "Not losing another one. Not like Reyes.", protect = "Vasquez"),
                ),
                decision = Action.ABORT,
                decidedBy = "Okafor",
                tags = listOf(
                    ReportTag("Okafor", ReportTagKind.ACTED_AGAINST_TYPE, memoryOf = "Reyes"),
                    ReportTag("Vasquez", ReportTagKind.SHIELDED),
                ),
            ),
        ),
        cargo = mapOf(Resource.FUEL to 0),
        planetStillAvailable = true,
        relationshipChanges = listOf(RelationshipChange("Vasquez", "Okafor", 1)),
        newStrongMemories = emptyList(),
        usedFallback = false,
    )

    private fun encode(input: CrewAgentInput) = json.encodeToJsonElement(CrewAgentInput.serializer(), input)

    // --- B.1, B.2: Crew Agent input ---

    @Test
    fun b2InputEncodesToTheExampleJson() {
        assertEquals(json.parseToJsonElement(b2Json), encode(CrewAgentInput.from(b2Request)))
    }

    @Test
    fun b2ExampleJsonDecodesToTheSameInput() {
        assertEquals(CrewAgentInput.from(b2Request), json.decodeFromString(CrewAgentInput.serializer(), b2Json))
    }

    @Test
    fun strongThroughSectorIsSentOnlyWhileTheMemoryIsStrong() {
        val memories = encode(CrewAgentInput.from(b2Request)).jsonObject["memories"]!!.jsonArray
        assertTrue("strongThroughSector" in memories[0].jsonObject)
        assertFalse("strongThroughSector" in memories[1].jsonObject)
    }

    @Test
    fun okaforsMemoryOfReyesIsNormalAndNoLongerAppliesOnceFaded() {
        val input = CrewAgentInput.from(b2Request.copy(sector = 5))
        val reyes = input.memories[0]
        assertEquals(MemoryStrength.NORMAL, reyes.strength)
        assertFalse(reyes.appliesNow)
        assertNull(reyes.strongThroughSector)
        assertEquals(listOf(Action.PUSH_DEEPER, Action.PROCEED), input.allowedActions)
    }

    @Test
    fun okaforsBackstoryAppliesInSectorOneWithACrewmateButNotOnASoloFlight() {
        fun request(aboard: List<CrewmateAboard>) = CrewDecisionRequest(
            crewMember = okafor,
            isLeader = true,
            memories = CrewMemoryLog.starting(okafor),
            sector = 1,
            aboard = aboard,
            planet = Planet(Resource.ORE, 2),
            hazard = caveIn,
            hazardNumber = 1,
            missionSoFar = MissionSoFar(),
            order = Order.YOUR_CALL,
            ship = ShipStatus(fuel = 0, fuelNeededToJump = 125, stormShipHours = 6.0),
        )
        val withLin = CrewAgentInput.from(request(listOf(CrewmateAboard(lin, 0)))).memories.single()
        assertTrue(withLin.appliesNow)
        assertEquals(MemoryStrength.STRONG, withLin.strength)
        assertEquals(2, withLin.strongThroughSector)

        val solo = CrewAgentInput.from(request(emptyList()))
        assertFalse(solo.memories.single().appliesNow)
        assertEquals(listOf(Action.PUSH_DEEPER, Action.PROCEED), solo.allowedActions)
        assertEquals(1, solo.hazard.of)
    }

    @Test
    fun secondHazardCarriesItsNumberAndTheEarlierHazard() {
        val second = b2Request.copy(
            hazard = caveIn,
            hazardNumber = 2,
            missionSoFar = MissionSoFar(cargo = 75, earlierHazards = listOf(EarlierHazard(territorialBeast, Action.PROCEED))),
        )
        val input = CrewAgentInput.from(second)
        assertEquals(CrewAgentHazard("Cave-in", HazardCategory.STRUCTURAL, number = 2, of = 2, counterAboard = true), input.hazard)
        assertEquals(
            CrewAgentMissionSoFar(75, listOf(CrewAgentEarlierHazard("Territorial beast", HazardCategory.FAUNA, Action.PROCEED))),
            input.missionSoFar,
        )
        assertEquals(input, json.decodeFromString(CrewAgentInput.serializer(), json.encodeToString(CrewAgentInput.serializer(), input)))
    }

    @Test
    fun noJumpLeftLeavesOutFuelNeededToJump() {
        val input = CrewAgentInput.from(b2Request.copy(ship = ShipStatus(fuel = 50, fuelNeededToJump = null, stormShipHours = 1.0)))
        assertFalse("fuelNeededToJump" in encode(input).jsonObject["ship"]!!.jsonObject)
    }

    @Test
    fun inputWithAnUnknownFieldIsRejected() {
        val extra = b2Json.trimEnd().removeSuffix("}") + ", \"mood\": \"grim\"}"
        assertFailsWith<SerializationException> { json.decodeFromString(CrewAgentInput.serializer(), extra) }
    }

    // --- B.3: output schema ---

    @Test
    fun b3SchemaIsBuiltFromTheB2AllowedActions() {
        val input = CrewAgentInput.from(b2Request)
        assertEquals(json.parseToJsonElement(b3Json), CrewAgentOutputSchema.forInput(input))
    }

    @Test
    fun schemaEnumFollowsEachCallsAllowedActions() {
        val schema = CrewAgentOutputSchema.forActions(listOf(Action.PROCEED, Action.ABORT))
        val enum = schema["properties"]!!.jsonObject["action"]!!.jsonObject["enum"]
        assertEquals(json.parseToJsonElement("""["proceed", "abort"]"""), enum)
    }

    @Test
    fun schemaNeedsAtLeastOneDistinctAction() {
        assertFailsWith<IllegalArgumentException> { CrewAgentOutputSchema.forActions(emptyList()) }
        assertFailsWith<IllegalArgumentException> { CrewAgentOutputSchema.forActions(listOf(Action.ABORT, Action.ABORT)) }
    }

    // --- B.4: Crew Agent reply ---

    @Test
    fun b4ReplyDecodesToTheVote() {
        assertEquals(
            CrewVoteDto(Action.ABORT, "Vasquez", "Not losing another one. Not like Reyes."),
            json.decodeFromString(CrewVoteDto.serializer(), b4Json),
        )
    }

    @Test
    fun replyWithANullProtectDecodes() {
        val vote = json.decodeFromString(CrewVoteDto.serializer(), """{"action":"push_deeper","protect":null,"reason":"We need every drop."}""")
        assertEquals(CrewVoteDto(Action.PUSH_DEEPER, null, "We need every drop."), vote)
    }

    @Test
    fun malformedRepliesAreRejected() {
        listOf(
            """{"action":"retreat","protect":null,"reason":"x"}""",
            """{"action":"abort","protect":null,"reason":"x","mood":"grim"}""",
            """{"action":"abort","protect":null}""",
            """{"action":"abort","protect":null,"reason":"Not lik""",
            "not json",
        ).forEach { reply ->
            assertFailsWith<IllegalArgumentException>(reply) { json.decodeFromString(CrewVoteDto.serializer(), reply) }
        }
    }

    @Test
    fun voteConvertsToTheRulesDecisionAndBack() {
        val decision = CrewDecision(Action.ABORT, "Vasquez", "Not losing another one. Not like Reyes.")
        val vote = json.decodeFromString(CrewVoteDto.serializer(), b4Json)
        assertEquals(decision, vote.toDecision())
        assertEquals(vote, CrewVoteDto.from(decision))
    }

    // --- 4.6 stage 1: launch request ---

    @Test
    fun launchRequestUsesThePipelineFieldNamesAndRoundTrips() {
        val request = LaunchRequest("p-7", listOf("Okafor", "Vasquez"), "Okafor", Order.BRING_IT_HOME)
        val encoded = json.encodeToJsonElement(LaunchRequest.serializer(), request).jsonObject
        assertEquals(setOf("planetId", "crewIds", "leaderId", "order"), encoded.keys)
        assertEquals(request, json.decodeFromJsonElement(LaunchRequest.serializer(), encoded))
    }

    @Test
    fun launchRequestNeedsOneToThreeCrewIncludingTheLeader() {
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", emptyList(), "Okafor", Order.YOUR_CALL) }
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", listOf("A", "B", "C", "D"), "A", Order.YOUR_CALL) }
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", listOf("Lin"), "Okafor", Order.YOUR_CALL) }
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", listOf("Lin", "Lin"), "Lin", Order.YOUR_CALL) }
        LaunchRequest("p-7", listOf("Lin"), "Lin", Order.NOBODY_GETS_HURT)
        assertFailsWith<IllegalArgumentException> {
            json.decodeFromString(LaunchRequest.serializer(), """{"planetId":"p-7","crewIds":["Lin"],"leaderId":"Okafor","order":"YOUR_CALL"}""")
        }
    }

    // --- B.5: mission report ---

    @Test
    fun b5ReportDecodesToTheExampleTypes() {
        assertEquals(b5Report, json.decodeFromString(MissionReport.serializer(), b5Json))
    }

    @Test
    fun b5ReportEncodesToTheExampleJson() {
        assertEquals(json.parseToJsonElement(b5Json), json.encodeToJsonElement(MissionReport.serializer(), b5Report))
    }

    @Test
    fun b4ReplyBecomesOkaforsB5Vote() {
        val vote = json.decodeFromString(CrewVoteDto.serializer(), b4Json)
        assertEquals(b5Report.hazards.single().votes[1], ReportVote.from("Okafor", vote))
    }

    @Test
    fun reportRejectsImpossibleValues() {
        assertFailsWith<IllegalArgumentException> { b5Report.copy(minutesAway = -1) }
        assertFailsWith<IllegalArgumentException> { b5Report.copy(cargo = mapOf(Resource.ORE to -5)) }
        assertFailsWith<IllegalArgumentException> { ReportTag("Okafor", ReportTagKind.DISOBEYED, memoryOf = "Reyes") }
        assertFailsWith<IllegalArgumentException> { ReportVote("Okafor", Action.ABORT, "x", protect = "Okafor") }
        assertFailsWith<IllegalArgumentException> { RelationshipChange("Lin", "Lin", 1) }
    }

    @Test
    fun newStrongMemoriesCarryTheStructuredMemory() {
        val memory = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, swarmNest, "Reyes")
        val report = b5Report.copy(newStrongMemories = listOf(ReportMemory("Okafor", memory)))
        val text = json.encodeToString(MissionReport.serializer(), report)
        assertEquals(report, json.decodeFromString(MissionReport.serializer(), text))
    }
}

```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RelationshipsTest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GDD A.4 Relationships; B.5 worked example. */
class RelationshipsTest {
    private val okafor = "Okafor"
    private val lin = "Lin"
    private val vasquez = "Vasquez"
    private val reyes = "Reyes"

    private fun rel(vararg entries: Triple<String, String, Int>): Relationships =
        Relationships().withChanges(entries.map { RelationshipChange(it.first, it.second, it.third) })

    @Test
    fun everyScoreStartsAtZeroAndNeutral() {
        val r = Relationships()
        assertEquals(0, r.score(okafor, lin))
        assertEquals(RelationshipState.NEUTRAL, r.state(okafor, lin))
        assertTrue(r.canFlyTogether(listOf(okafor, lin, vasquez)))
        assertFalse(r.bondedPairAboard(listOf(okafor, lin, vasquez)))
    }

    @Test
    fun missionTogetherWithAHazardPassedAndNoInjuryGivesEveryPairPlusOneBothWays() {
        val events = MissionRelationshipEvents(listOf(okafor, lin, vasquez), okafor, hazardPassed = true, anyInjury = false)
        val changes = Relationships.missionChanges(events)
        assertEquals(6, changes.size)
        assertTrue(changes.all { it.change == 1 })
        val after = Relationships().afterMission(events)
        for (a in events.crew) for (b in events.crew) if (a != b) assertEquals(1, after.score(a, b))
    }

    @Test
    fun noPlusOneWithoutAPassedHazardOrWithAnInjury() {
        val crew = listOf(okafor, lin)
        assertTrue(Relationships.missionChanges(MissionRelationshipEvents(crew, okafor, hazardPassed = false, anyInjury = false)).isEmpty())
        assertTrue(Relationships.missionChanges(MissionRelationshipEvents(crew, okafor, hazardPassed = true, anyInjury = true)).isEmpty())
    }

    @Test
    fun b5ShieldedVasquezGainsOneTowardOkafor() {
        val events = MissionRelationshipEvents(
            crew = listOf(vasquez, okafor),
            leader = okafor,
            hazardPassed = false,
            anyInjury = false,
            shielded = listOf(vasquez),
        )
        assertEquals(listOf(RelationshipChange(vasquez, okafor, 1)), Relationships.missionChanges(events))
    }

    @Test
    fun protectedCrewMemberGainsTwoTowardTheProtector() {
        val events = MissionRelationshipEvents(
            crew = listOf(reyes, lin),
            leader = reyes,
            hazardPassed = true,
            anyInjury = true,
            protections = listOf(Protection(protectedCrew = lin, protector = reyes)),
        )
        assertEquals(listOf(RelationshipChange(lin, reyes, 2)), Relationships.missionChanges(events))
    }

    @Test
    fun overruledOnAFailedCallCostsOneTowardTheLeaderAtMostOncePerMission() {
        val events = MissionRelationshipEvents(
            crew = listOf(okafor, lin),
            leader = okafor,
            hazardPassed = true,
            anyInjury = true,
            overruledOnFailedCalls = listOf(lin, lin),
        )
        assertEquals(listOf(RelationshipChange(lin, okafor, -1)), Relationships.missionChanges(events))
    }

    @Test
    fun injuredAfterAPushTheyVotedAgainstCostsOneTowardTheLeader() {
        val events = MissionRelationshipEvents(
            crew = listOf(okafor, lin, vasquez),
            leader = okafor,
            hazardPassed = true,
            anyInjury = true,
            injuredAfterPushAgainstVote = listOf(lin),
        )
        val after = Relationships().afterMission(events)
        assertEquals(-1, after.score(lin, okafor))
        assertEquals(0, after.score(okafor, lin))
        assertEquals(RelationshipState.STRAINED, after.state(okafor, lin))
    }

    @Test
    fun eventsOnTheSamePairAddUp() {
        // Passed hazard 1, then the leader aborted at hazard 2 protecting Lin; nobody hurt.
        val events = MissionRelationshipEvents(
            crew = listOf(okafor, lin),
            leader = okafor,
            hazardPassed = true,
            anyInjury = false,
            shielded = listOf(lin),
        )
        val after = Relationships().afterMission(events)
        assertEquals(2, after.score(lin, okafor))
        assertEquals(1, after.score(okafor, lin))
    }

    @Test
    fun soloFlightChangesNothing() {
        val events = MissionRelationshipEvents(listOf(okafor), okafor, hazardPassed = true, anyInjury = false)
        assertTrue(Relationships.missionChanges(events).isEmpty())
        assertEquals(Relationships(), Relationships().afterMission(events))
    }

    @Test
    fun scoresStayWithinMinusThreeAndPlusThree() {
        val high = rel(Triple(lin, okafor, 2)).withChanges(listOf(RelationshipChange(lin, okafor, 2)))
        assertEquals(3, high.score(lin, okafor))
        val low = rel(Triple(lin, okafor, -3)).withChanges(listOf(RelationshipChange(lin, okafor, -1)))
        assertEquals(-3, low.score(lin, okafor))
        assertFailsWith<IllegalArgumentException> { Relationships(mapOf(lin to mapOf(okafor to 4))) }
        assertFailsWith<IllegalArgumentException> { Relationships(mapOf(lin to mapOf(lin to 1))) }
    }

    @Test
    fun statesFollowTheScoresBothWays() {
        assertEquals(RelationshipState.BONDED, rel(Triple(lin, okafor, 2), Triple(okafor, lin, 2)).state(lin, okafor))
        assertEquals(RelationshipState.BONDED, rel(Triple(lin, okafor, 3), Triple(okafor, lin, 2)).state(okafor, lin))
        assertEquals(RelationshipState.NEUTRAL, rel(Triple(lin, okafor, 2), Triple(okafor, lin, 1)).state(lin, okafor))
        assertEquals(RelationshipState.STRAINED, rel(Triple(lin, okafor, -1), Triple(okafor, lin, 3)).state(okafor, lin))
        assertEquals(RelationshipState.DISTRUST, rel(Triple(lin, okafor, -2)).state(lin, okafor))
        assertEquals(RelationshipState.DISTRUST, rel(Triple(lin, okafor, -1), Triple(okafor, lin, -3)).state(lin, okafor))
    }

    @Test
    fun distrustRefusesToFlyTogether() {
        val r = rel(Triple(lin, okafor, -2))
        assertTrue(r.refuseToFlyTogether(okafor, lin))
        assertFalse(r.canFlyTogether(listOf(okafor, vasquez, lin)))
        assertTrue(r.canFlyTogether(listOf(okafor, vasquez)))
        assertTrue(rel(Triple(lin, okafor, -1)).canFlyTogether(listOf(okafor, lin)))
    }

    @Test
    fun bondedPairAboardAndBondedCrewmates() {
        val r = rel(Triple(reyes, okafor, 2), Triple(okafor, reyes, 3))
        assertTrue(r.bondedPairAboard(listOf(lin, okafor, reyes)))
        assertFalse(r.bondedPairAboard(listOf(lin, okafor)))
        assertEquals(listOf(okafor), r.bondedCrewmates(reyes, listOf(lin, okafor)))
        assertTrue(r.bondedCrewmates(lin, listOf(okafor, reyes)).isEmpty())
    }

    @Test
    fun negativeScoresEaseOneStepEveryThreeHoursOfShipTime() {
        val r = rel(Triple(lin, okafor, -2), Triple(okafor, lin, 2))
        assertEquals(r, r.easeForShipTime(0, 179))
        val threeHours = r.easeForShipTime(0, 180)
        assertEquals(-1, threeHours.score(lin, okafor))
        assertEquals(2, threeHours.score(okafor, lin))
        val nineHours = r.easeForShipTime(0, 9 * 60)
        assertEquals(0, nineHours.score(lin, okafor))
        assertEquals(2, nineHours.score(okafor, lin))
    }

    @Test
    fun shipTimeEasingCountsThreeHourMarksPassed() {
        val r = rel(Triple(lin, okafor, -3))
        assertEquals(-2, r.easeForShipTime(170, 190).score(lin, okafor))
        assertEquals(-3, r.easeForShipTime(190, 359).score(lin, okafor))
        assertEquals(-2, r.easeForShipTime(0, 100).easeForShipTime(100, 200).score(lin, okafor))
        assertFailsWith<IllegalArgumentException> { r.easeForShipTime(200, 100) }
    }

    @Test
    fun strainedEasesBackToNeutralAfterThreeHours() {
        val r = rel(Triple(lin, okafor, -1))
        assertEquals(RelationshipState.STRAINED, r.state(lin, okafor))
        assertEquals(RelationshipState.NEUTRAL, r.easeForShipTime(0, 180).state(lin, okafor))
    }

    @Test
    fun eachJumpMovesEveryScoreOneStepTowardZero() {
        val r = rel(
            Triple(lin, okafor, 3),
            Triple(okafor, lin, -3),
            Triple(vasquez, lin, 1),
            Triple(lin, vasquez, -1),
        )
        val jumped = r.afterJump()
        assertEquals(2, jumped.score(lin, okafor))
        assertEquals(-2, jumped.score(okafor, lin))
        assertEquals(0, jumped.score(vasquez, lin))
        assertEquals(0, jumped.score(lin, vasquez))
        assertEquals(0, jumped.score(reyes, okafor))
        assertEquals(Relationships(), jumped.afterJump().afterJump())
    }

    @Test
    fun impossibleMissionEventsAreRejected() {
        assertFailsWith<IllegalArgumentException> { MissionRelationshipEvents(listOf(okafor), lin, true, false) }
        assertFailsWith<IllegalArgumentException> { MissionRelationshipEvents(listOf(okafor, lin, vasquez, reyes), okafor, true, false) }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, false, shielded = listOf(okafor))
        }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, false, protections = listOf(Protection(lin, okafor)))
        }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, true, overruledOnFailedCalls = listOf(vasquez))
        }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, true, injuredAfterPushAgainstVote = listOf(okafor))
        }
        assertFailsWith<IllegalArgumentException> { Protection(lin, lin) }
    }

    @Test
    fun relationshipsSurviveAJsonRoundTrip() {
        val r = rel(Triple(lin, okafor, -2), Triple(okafor, reyes, 3))
        val text = ContractJson.json.encodeToString(Relationships.serializer(), r)
        assertEquals(r, ContractJson.json.decodeFromString(Relationships.serializer(), text))
    }

    @Test
    fun aCrewMemberWhoDiesLeavesTheTableBothWays() {
        val before = Relationships(
            mapOf(
                "Reyes" to mapOf("Okafor" to -2, "Lin" to 2),
                "Okafor" to mapOf("Reyes" to 1),
                "Lin" to mapOf("Reyes" to 2, "Vasquez" to -1),
            ),
        )
        val after = before.withoutCrewMember("Reyes")
        assertEquals(Relationships(mapOf("Lin" to mapOf("Vasquez" to -1))), after)
        assertEquals(0, after.score("Okafor", "Reyes"))
        assertEquals(before, before.withoutCrewMember("Kade"))   // someone not in the table: nothing changes
    }
}

```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDeciderTest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 3.5 The Game Without the AI Layer; B.1-B.5 worked example. */
class RulesCrewDeciderTest {
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)

    private val push = Action.PUSH_DEEPER
    private val proceed = Action.PROCEED
    private val abort = Action.ABORT
    private val none = CrewMemoryLog()

    private data class Asked(val member: String, val action: Action, val memory: CrewMemory?)

    private val asked = mutableListOf<Asked>()

    private val quotes = FallbackQuotes { member, action, memory ->
        asked += Asked(member.name, action, memory)
        when {
            memory?.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION ->
                "Not losing another one. Not like ${memory.crewmate}."
            member.name == "Vasquez" && action == Action.PUSH_DEEPER -> "We need every drop."
            else -> "${member.name} ${action.name} ${memory?.type}"
        }
    }

    private val decider = RulesCrewDecider(quotes)

    private val reyesMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 3,
        hazard = swarmNest,
        crewmate = "Reyes",
        strongThroughSector = 4,
    )

    private fun log(vararg memories: CrewMemory) = CrewMemoryLog(memories.toList())

    private fun <T> runNow(block: suspend () -> T): T {
        var outcome: kotlin.Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome = it })
        return checkNotNull(outcome) { "the decider suspended" }.getOrThrow()
    }

    private fun request(
        member: CrewMember,
        order: Order = Order.YOUR_CALL,
        danger: Int = 2,
        resource: Resource = Resource.ORE,
        hazard: Hazard = acidStorm,
        aboard: List<CrewMember> = emptyList(),
        memories: CrewMemoryLog = none,
        sector: Int = 1,
        injured: List<String> = emptyList(),
        bonded: String? = null,
        hazardNumber: Int = 1,
        earlier: List<EarlierHazard> = emptyList(),
        cargo: Int = 0,
    ) = CrewDecisionRequest(
        crewMember = member,
        isLeader = true,
        memories = memories,
        sector = sector,
        aboard = aboard.map { CrewmateAboard(it, myRelationship = 0) },
        planet = Planet(resource, danger),
        hazard = hazard,
        hazardNumber = hazardNumber,
        missionSoFar = MissionSoFar(cargo, earlier),
        order = order,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 125, stormShipHours = 6.0, injuredOnShip = injured),
        bondedCrewmate = bonded,
    )

    /** The B.2 input: Okafor leads Vasquez on a 4-star fuel planet in Sector 4. */
    private val b2 = CrewDecisionRequest(
        crewMember = okafor,
        isLeader = true,
        memories = log(reyesMemory, Backstory.okaforTomas),
        sector = 4,
        aboard = listOf(CrewmateAboard(vasquez, myRelationship = 1)),
        planet = Planet(Resource.FUEL, 4),
        hazard = territorialBeast,
        hazardNumber = 1,
        missionSoFar = MissionSoFar(cargo = 0, earlierHazards = emptyList()),
        order = Order.BRING_IT_HOME,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5, injuredOnShip = emptyList()),
    )

    @Test
    fun b2RequestCarriesTheAllowedActionsAndDerivedFields() {
        assertEquals(listOf(push, proceed, abort), b2.allowedActions)
        assertEquals(2, b2.hazardCount)
        assertEquals(60, b2.plannedMinutes)
        assertTrue(b2.counterAboard)
    }

    @Test
    fun b4TraumatizedOkaforAbortsAndProtectsVasquezWithoutAI() {
        val decision = runNow { decider.decide(b2) }
        assertEquals(CrewDecision(abort, "Vasquez", "Not losing another one. Not like Reyes."), decision)
        assertEquals(Asked("Okafor", abort, reyesMemory), asked.single())
    }

    @Test
    fun b5VasquezPushesDeeperWithTheTraitQuote() {
        val vasquezVote = b2.copy(
            crewMember = vasquez,
            isLeader = false,
            memories = none,
            aboard = listOf(CrewmateAboard(okafor, myRelationship = 0)),
        )
        assertEquals(CrewDecision(push, null, "We need every drop."), decider.vote(vasquezVote))
        assertNull(asked.single().memory)
    }

    @Test
    fun deciderWorksThroughTheInterface() {
        val asInterface: CrewDecider = decider
        assertEquals(decider.vote(b2), runNow { asInterface.decide(b2) })
    }

    @Test
    fun okaforTurnsRecklessAgainOnlyOnceTheMemoryFades() {
        val faded = b2.copy(sector = 5)
        assertEquals(listOf(push, proceed), faded.allowedActions)
        val decision = decider.vote(faded)
        assertEquals(push, decision.action)
        assertNull(decision.protect)
        assertNull(asked.single().memory)
    }

    @Test
    fun okaforsBackstoryMakesHimAbortAtAStructuralHazardInSectorOne() {
        val decision = decider.vote(
            request(okafor, hazard = caveIn, aboard = listOf(vasquez, lin), memories = CrewMemoryLog.starting(okafor)),
        )
        assertEquals(abort, decision.action)
        assertEquals("Lin", decision.protect)
        assertEquals("Not losing another one. Not like Tomas.", decision.reason)
    }

    @Test
    fun theMostRecentApplyingMemoryIsQuoted() {
        val older = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, caveIn, "Tomas")
        val newer = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 2, caveIn, "Kade")
        val decision = decider.vote(request(okafor, hazard = caveIn, aboard = listOf(lin), memories = log(older, newer), sector = 2))
        assertEquals("Not losing another one. Not like Kade.", decision.reason)
    }

    @Test
    fun disobedienceMemoryVoteIsQuotedWithThatMemory() {
        val memory = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 2, acidStorm, "Reyes")
        val decision = decider.vote(request(lin, Order.BRING_IT_HOME, danger = 3, memories = log(memory), sector = 2))
        assertEquals(push, decision.action)
        assertEquals(Asked("Lin", push, memory), asked.single())
    }

    @Test
    fun aCrewmateInjuredOnTheShipMakesACautiousCrewMemberAbort() {
        assertEquals(proceed, decider.vote(request(lin, danger = 1)).action)
        assertEquals(abort, decider.vote(request(lin, danger = 1, injured = listOf("Reyes"))).action)
    }

    @Test
    fun aLoyalCrewMemberProtectsTheBondedCrewmate() {
        val decision = decider.vote(request(reyes, aboard = listOf(okafor, lin), bonded = "Okafor"))
        assertEquals("Okafor", decision.protect)
    }

    @Test
    fun requestRejectsAHazardNumberThePlanetDoesNotHave() {
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 2, hazardNumber = 2, earlier = listOf(EarlierHazard(caveIn, proceed))) }
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 4, hazardNumber = 0) }
        request(okafor, danger = 4, hazardNumber = 2, earlier = listOf(EarlierHazard(caveIn, proceed)))
    }

    @Test
    fun requestNeedsOneEarlierHazardPerHazardBeforeThisOne() {
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 4, hazardNumber = 2) }
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 4, hazardNumber = 1, earlier = listOf(EarlierHazard(caveIn, proceed))) }
    }

    @Test
    fun requestRejectsInvalidCrewAndCargo() {
        assertFailsWith<IllegalArgumentException> { request(okafor, aboard = listOf(okafor)) }
        assertFailsWith<IllegalArgumentException> { request(reyes, aboard = listOf(lin), bonded = "Okafor") }
        assertFailsWith<IllegalArgumentException> { request(okafor, cargo = -1) }
        assertFailsWith<IllegalArgumentException> { request(okafor, sector = 0) }
    }

    @Test
    fun acceptsOnlyAllowedActionsAndCrewmatesAboard() {
        assertTrue(b2.accepts(CrewDecision(abort, "Vasquez", "x")))
        assertTrue(b2.accepts(CrewDecision(proceed, null, "x")))
        assertFalse(b2.accepts(CrewDecision(abort, "Lin", "x")))
        assertFalse(b2.copy(sector = 5).accepts(CrewDecision(abort, null, "x")))
    }

    @Test
    fun everyRulesDecisionIsAcceptedByItsRequest() {
        val died = { hazard: Hazard -> CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, hazard, "Z") }
        val disobeyed = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 1, acidStorm, "Z")
        for (trait in Trait.entries) for (order in Order.entries) for (danger in 1..5)
            for (category in HazardCategory.entries) for (injured in listOf(false, true))
                for (withCrewmate in listOf(false, true)) for (memoryCase in 0..3) {
                    val hazard = Hazard("H", category)
                    val member = CrewMember("X", CrewClass.MEDIC, trait, rank = 2)
                    val aboard = if (withCrewmate) listOf(CrewMember("Y", CrewClass.PILOT, Trait.LOYAL, rank = 1)) else emptyList()
                    val memories = when (memoryCase) {
                        0 -> none
                        1 -> log(died(hazard))
                        2 -> log(disobeyed)
                        else -> log(died(hazard), disobeyed)
                    }
                    val req = request(
                        member, order, danger, hazard = hazard, aboard = aboard, memories = memories,
                        injured = if (injured) listOf("W") else emptyList(),
                    )
                    val decision = decider.vote(req)
                    assertTrue(req.accepts(decision), "$trait $order $danger $category $injured $withCrewmate $memoryCase")
                }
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

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRulesTest.kt left out: context limit reached)

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/PlanetTableTest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 2.5 Planets, A.6 Planets and Hazard Selection. */
class PlanetTableTest {

    @Test
    fun tableMatchesSection25() {
        val expected = listOf(
            listOf(1, 10, 20, 30, 1),
            listOf(2, 20, 40, 60, 1),
            listOf(3, 40, 90, 135, 2),
            listOf(4, 60, 150, 225, 2),
            listOf(5, 90, 240, 360, 2),
        )
        assertEquals(expected, PlanetTable.rows.map { listOf(it.danger, it.plannedMinutes, it.fuel, it.ore, it.hazards) })
    }

    @Test
    fun statsLookUpByDanger() {
        for (danger in 1..5) assertEquals(danger, PlanetTable.stats(danger).danger)
        assertEquals(60, PlanetTable.stats(4).plannedMinutes)
    }

    @Test
    fun dangerOutsideOneToFiveIsRejected() {
        assertFailsWith<IllegalArgumentException> { PlanetTable.stats(0) }
        assertFailsWith<IllegalArgumentException> { PlanetTable.stats(6) }
    }

    @Test
    fun planetRewardIsItsResourceAmount() {
        assertEquals(150, PlanetTable.reward(Planet(Resource.FUEL, 4)))
        assertEquals(225, PlanetTable.reward(Planet(Resource.ORE, 4)))
        assertEquals(20, PlanetTable.reward(Planet(Resource.FUEL, 1)))
        assertEquals(360, PlanetTable.reward(Planet(Resource.ORE, 5)))
    }

    @Test
    fun plannedDurationAndHazardCountComeFromTheTable() {
        assertEquals(60, PlanetTable.plannedMinutes(Planet(Resource.FUEL, 4)))
        assertEquals(1, PlanetTable.hazardCount(Planet(Resource.ORE, 2)))
        assertEquals(2, PlanetTable.hazardCount(Planet(Resource.ORE, 3)))
        assertEquals(90, PlanetTable.plannedMinutes(Planet(Resource.ORE, 5)))
    }

    @Test
    fun oneAndTwoStarPlanetsHaveOneHazardThreeToFiveHaveTwo() {
        assertEquals(listOf(1, 1, 2, 2, 2), PlanetTable.rows.map { it.hazards })
    }

    @Test
    fun rewardsPerMinuteNeverFallAsDangerRises() {
        for (resource in Resource.entries) {
            PlanetTable.rows.zipWithNext().forEach { (low, high) ->
                // low/lowMin <= high/highMin, compared without division
                assertTrue(
                    low.reward(resource) * high.plannedMinutes <= high.reward(resource) * low.plannedMinutes,
                    "$resource per minute fell from ${low.danger} to ${high.danger} stars",
                )
            }
            val one = PlanetTable.stats(1)
            val five = PlanetTable.stats(5)
            assertTrue(one.reward(resource) * five.plannedMinutes < five.reward(resource) * one.plannedMinutes)
        }
    }

    @Test
    fun dangerRangesBySectorMatchA6() {
        assertEquals(1..3, PlanetTable.dangerRange(1))
        assertEquals(2..4, PlanetTable.dangerRange(2))
        assertEquals(3..5, PlanetTable.dangerRange(3))
        assertEquals(3..5, PlanetTable.dangerRange(4))
    }

    @Test
    fun sectorOneOffersNoFourOrFiveStarPlanets() {
        assertTrue(PlanetTable.isDangerAllowed(1, 3))
        assertFalse(PlanetTable.isDangerAllowed(1, 4))
        assertFalse(PlanetTable.isDangerAllowed(1, 5))
    }

    @Test
    fun laterSectorsDropTheLowestDangers() {
        assertFalse(PlanetTable.isDangerAllowed(2, 1))
        assertTrue(PlanetTable.isDangerAllowed(2, 4))
        assertFalse(PlanetTable.isDangerAllowed(2, 5))
        assertFalse(PlanetTable.isDangerAllowed(3, 2))
        assertTrue(PlanetTable.isDangerAllowed(4, 5))
    }

    @Test
    fun aSectorWithoutAListedRangeHasNone() {
        assertNull(PlanetTable.dangerRange(5))
        assertFalse(PlanetTable.isDangerAllowed(5, 3))
        assertFailsWith<IllegalArgumentException> { PlanetTable.dangerRange(0) }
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

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClockTest.kt left out: context limit reached)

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

You are the Builder for Starship Dispatch, a mobile idle crew-management game. You write the Kotlin code for one feature from the Game Design Document's feature checklist (GDD Appendix F). The system context above holds the GDD sections this feature cites, the GDD sections its dependencies cite, the contract sections (Appendix B: the JSON the Crew Agent receives and returns, and the mission report), the checklist rows of the features it builds on, and every existing Kotlin file in the feature's module.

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
    "id": "F05",
    "name": "Cargo and return time, including the Engineer's +20% ore",
    "gdd_sections": [
      "A.8",
      "2.6"
    ],
    "module": "shared",
    "code_types": [
      "CargoAndTime"
    ],
    "code_note": "`CargoAndTime`",
    "depends_on": [
      "F04"
    ],
    "tier": "Minimum",
    "test_class": "CargoAndTimeTest"
  },
  "allowed_paths": [
    "core/domain/src/**/*.kt"
  ]
}
```