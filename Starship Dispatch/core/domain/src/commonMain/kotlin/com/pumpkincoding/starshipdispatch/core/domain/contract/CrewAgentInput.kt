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
