# F11, attempt 1: reply

## Summary

Added the shared JSON contracts in a new `contract` package: `LaunchRequest` (4.6 stage 1), `CrewAgentInput` built from a `CrewDecisionRequest` in exactly the B.1/B.2 shape (strength, appliesNow, and strongThroughSector only while strong), `CrewVoteDto` with the per-call B.3 output schema builder, and `MissionReport` matching B.5, all read and written through one strict `ContractJson` configuration. `ContractsTest` checks the B.2 input, B.3 schema, B.4 reply and B.5 report against the GDD's example JSON, plus rejection of malformed replies and invalid launch requests.

## Questions for the developer

- B.1/B.2: what does each entry of `missionSoFar.earlierHazards` contain ("earlier hazards and their results")? B.2 only shows an empty list; this build sends name, category and decision.
- B.5 is abbreviated: which other fields does each report hazard carry (category, safety result, injuries, deaths, cargo share), and what is the shape of a `newStrongMemories` entry? This build uses crew, structured memory and an optional memory line.
- B.5: what is the full list of report tag values? This build defines DISOBEYED, ACTED_AGAINST_TYPE and SHIELDED (from 2.8 and A.2); are there others (e.g. protected, injured, died)?
- 4.6 stage 1: what are `planetId`, `crewIds` and `leaderId` (crew names, or generated IDs)? This build treats them as opaque strings.
- 4.6 Recall: how does a recalled mission appear in B.5 — is the recall hazard listed with decision `abort` and no votes, or not listed at all?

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