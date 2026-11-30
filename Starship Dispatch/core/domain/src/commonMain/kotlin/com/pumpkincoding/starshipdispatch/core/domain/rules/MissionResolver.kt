package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.EarlierHazard
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * Everything fixed at launch that the whole mission is worked out from. GDD 2.9, A.8, 4.6 stages 1-2.
 *
 * Only applied state is used (4.6 stage 2): memories, relationships and the ship as they stand at launch. Results
 * of this mission (or sealed results of other missions) never change them while the mission is worked out.
 * A shuttle's bonuses are fixed at launch (A.8): the Engineer counts at every hazard because [shuttle] is the
 * launch crew, and [fuelRefinery] says whether the Fuel Refinery was bought before the launch.
 *
 * @param hazards the planet's hazards, in the order the crew meet them; one per hazard of the planet (2.5).
 * @param sector the current sector, which decides whether a memory is still strong (A.7).
 * @param ship the ship's situation at launch (`ship`, B.1).
 * @param memories each crew member's memories by name; a crew member without an entry has none.
 */
@Serializable
data class MissionLaunch(
    val shuttle: Shuttle,
    val planet: Planet,
    val hazards: List<Hazard>,
    val order: Order,
    val sector: Int,
    val ship: ShipStatus,
    val relationships: Relationships = Relationships(),
    val memories: Map<String, CrewMemoryLog> = emptyMap(),
    val fuelRefinery: Boolean = false,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
        require(hazards.size == PlanetTable.hazardCount(planet)) {
            "A ${planet.danger}-star mission meets ${PlanetTable.hazardCount(planet)} hazards, had ${hazards.size}"
        }
        val names = shuttle.crew.map { it.name }
        memories.keys.forEach { require(it in names) { "Memories of $it, who isn't aboard" } }
    }

    /** [name]'s memories at launch. */
    fun memoriesOf(name: String): CrewMemoryLog = memories[name] ?: CrewMemoryLog()
}

/** One crew member's vote at a hazard, as sealed (4.6 stages 5-7). */
@Serializable
data class SealedVote(
    val crew: String,
    val decision: CrewDecision,
)

/**
 * One hazard the mission reached, as sealed: the votes in shuttle crew order, the result, and when its part of the
 * trip runs, in exact seconds from launch (A.8).
 *
 * @param number which hazard of the mission this is, from 1.
 */
@Serializable
data class SealedHazard(
    val number: Int,
    val votes: List<SealedVote>,
    val resolution: HazardResolution,
    val startSeconds: Long,
    val endSeconds: Long,
) {
    init {
        require(number >= 1) { "Hazard numbers start at 1, was $number" }
        require(startSeconds in 0..endSeconds) { "A part of the trip runs forward: $startSeconds to $endSeconds" }
    }

    val hazard: Hazard get() = resolution.hazard
}

/**
 * The whole mission, worked out at launch and kept sealed until the shuttle returns. GDD 2.9, A.8, 4.6 stage 9.
 *
 * Cargo, injuries, deaths, memories and relationship changes take effect at return (2.9, stage 10); this only
 * holds them.
 *
 * @param outcome cargo, exact return time and whether the planet stays available (A.8).
 * @param turnBackSeconds when the crew turned back early, in seconds from launch (halfway through the last part of
 *   the trip, GDD v1.5 2.9), or the recall moment for a recalled mission (A.9): the moment the Bridge
 *   countdown changes to the real return time (2.9, A.8). `null` when the crew went through every hazard.
 * @param stormDelayMinutes the storm-tracking beacon's delay, applied at return (2.7, B.5).
 * @param recalled whether a recall turned the shuttle back (A.9, [Recall]). A recalled mission lists only the
 *   hazards the crew decided (possibly none); the hazard where it turned back isn't listed (B.5).
 */
@Serializable
data class SealedMission(
    val launch: MissionLaunch,
    val hazards: List<SealedHazard>,
    val outcome: MissionOutcome,
    val turnBackSeconds: Long?,
    val stormDelayMinutes: Long,
    val recalled: Boolean = false,
) {
    init {
        require(hazards.isNotEmpty() || recalled) { "A mission reaches at least one hazard" }
        require(hazards.size <= launch.hazards.size) { "At most ${launch.hazards.size} hazards, had ${hazards.size}" }
        if (recalled) {
            require(hazards.size < launch.hazards.size) { "A recall turns back at a hazard the crew haven't decided" }
            require(turnBackSeconds != null) { "A recalled shuttle turns back at the recall" }
            require(hazards.isEmpty() || hazards.last().endSeconds <= outcome.returnSeconds) {
                "Decided hazards end before the return"
            }
        } else {
            require(hazards.last().endSeconds == outcome.returnSeconds) { "The last part of the trip ends at the return" }
        }
        require(turnBackSeconds == null || turnBackSeconds in 0..outcome.returnSeconds) {
            "The crew turn back between launch and return, was $turnBackSeconds"
        }
        require(stormDelayMinutes >= 0) { "A storm delay can't be negative, was $stormDelayMinutes" }
    }

    val cargo: Int get() = outcome.cargo
    val returnSeconds: Long get() = outcome.returnSeconds

    /** The report's `minutesAway` (B.5), rounded up. */
    val minutesAway: Int get() = outcome.minutesAway

    val planetStillAvailable: Boolean get() = outcome.planetStillAvailable

    /** Whether the crew turned back before going through every hazard. */
    val endedEarly: Boolean get() = turnBackSeconds != null

    /** The injuries (and deaths) of the mission, applied at return (A.3). */
    val injuries: List<HazardInjury> get() = hazards.mapNotNull { it.resolution.injury }
}

/**
 * Works out a whole mission at launch, hazard by hazard (GDD 2.9, A.8, 4.6 stages 3-9):
 * every crew member votes (stages 3-7, through a [CrewDecider]), the hazard is resolved ([HazardResolver],
 * stage 8), and the mission ends after an Abort, a failed check, or the last hazard (A.8). The result is sealed
 * with its return time and, when the crew turned back early, the turn-back time (stage 9).
 *
 * Return times keep exact seconds (A.8). Each hazard's part of the trip runs from the return time of the hazards
 * before it to the return time including it.
 *
 * The turn-back time is halfway through the part where the mission ended, the moment the crew reach the hazard
 * they turn back at (GDD v1.5 2.9): never at launch, so the player learns of it partway through. The mission is
 * turned back when it ends with an Abort, or with a failed check before its last hazard; a failed check at the
 * last hazard returns on schedule, so it isn't a turn-back. Until a turn-back, the Bridge shows the planned
 * duration, so pushes stay sealed (a pushed shuttle is overdue, not announced).
 */
object MissionResolver {

    /** Works out and seals the mission described by [launch], with votes from [decider]. */
    suspend fun resolve(launch: MissionLaunch, decider: CrewDecider, random: Random): SealedMission =
        seal(launch, random) { decider.decide(it) }

    /** The same as [resolve], with votes from a function that doesn't suspend (rules version, Balance Simulator). */
    fun resolveWith(
        launch: MissionLaunch,
        random: Random,
        vote: (CrewDecisionRequest) -> CrewDecision,
    ): SealedMission = seal(launch, random) { vote(it) }

    private inline fun seal(
        launch: MissionLaunch,
        random: Random,
        vote: (CrewDecisionRequest) -> CrewDecision,
    ): SealedMission {
        val shuttle = launch.shuttle
        val planet = launch.planet
        val bondedPairAboard = launch.relationships.bondedPairAboard(shuttle.crew.map { it.name })
        val sealed = mutableListOf<SealedHazard>()
        val steps = mutableListOf<HazardStep>()
        var cargo = 0

        for ((index, hazard) in launch.hazards.withIndex()) {
            val number = index + 1
            val soFar = MissionSoFar(
                cargo = cargo,
                earlierHazards = sealed.map { EarlierHazard(it.resolution.hazard, it.resolution.decision) },
            )
            val votes = shuttle.crew.map { member ->
                val request = request(launch, member, hazard, number, soFar)
                val decision = vote(request)
                check(request.accepts(decision)) {
                    "${member.name}'s vote $decision is outside ${request.allowedActions} or protects someone not aboard"
                }
                SealedVote(member.name, decision)
            }
            val resolution = HazardResolver.resolve(
                shuttle = shuttle,
                planet = planet,
                hazard = hazard,
                order = launch.order,
                votes = votes.associate { it.crew to it.decision },
                fuelRefinery = launch.fuelRefinery,
                random = random,
                bondedPairAboard = bondedPairAboard,
            )
            val start = CargoAndTime.returnSeconds(planet, steps)
            steps += resolution.step
            val end = CargoAndTime.returnSeconds(planet, steps)
            sealed += SealedHazard(number, votes, resolution, start, end)
            cargo += resolution.cargo
            if (resolution.endsMission) break
        }

        val outcome = CargoAndTime.resolve(planet, steps, shuttle.crew, launch.fuelRefinery)
        check(outcome.cargo == cargo) { "Cargo ${outcome.cargo} differs from the hazards' $cargo" }
        val last = sealed.last()
        val turnedBack = last.resolution.decision == Action.ABORT ||
            (last.resolution.failedCheck && sealed.size < launch.hazards.size)
        return SealedMission(
            launch = launch,
            hazards = sealed,
            outcome = outcome,
            turnBackSeconds = if (turnedBack) last.startSeconds + (last.endSeconds - last.startSeconds) / 2 else null,
            stormDelayMinutes = sealed.sumOf { Hazards.stormDelayMinutes(planet, it.resolution.step) },
        )
    }

    /** The B.1 contents for [member]'s vote at hazard [number]. */
    private fun request(
        launch: MissionLaunch,
        member: CrewMember,
        hazard: Hazard,
        number: Int,
        soFar: MissionSoFar,
    ): CrewDecisionRequest {
        val others = launch.shuttle.crew.filter { it.name != member.name }
        // A.5: a Loyal crew member protects a Bonded crewmate aboard; with two, the lower-ranked one, a tie going
        // to the one picked first for the shuttle (the crew order).
        val bonded = if (member.trait == Trait.LOYAL) {
            val bondedNames = launch.relationships.bondedCrewmates(member.name, others.map { it.name })
            others.filter { it.name in bondedNames }.minByOrNull { it.rank }?.name
        } else {
            null
        }
        return CrewDecisionRequest(
            crewMember = member,
            isLeader = member.name == launch.shuttle.leader.name,
            memories = launch.memoriesOf(member.name),
            sector = launch.sector,
            aboard = others.map { CrewmateAboard(it, launch.relationships.score(member.name, it.name)) },
            planet = launch.planet,
            hazard = hazard,
            hazardNumber = number,
            missionSoFar = soFar,
            order = launch.order,
            ship = launch.ship,
            bondedCrewmate = bonded,
        )
    }
}
