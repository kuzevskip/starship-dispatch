package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.RulesCrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import kotlinx.serialization.Serializable

/** The two scripted tutorial missions, in the order GDD 2.2 lists them. */
@Serializable
enum class TutorialMission {
    /** Okafor leads Reyes to a 1-star fuel planet with "Bring it home" and pushes deeper (2.2). */
    FIRST,

    /** Okafor leads Lin to a 1-star ore planet and aborts at a cave-in, remembering Tomas (2.2). */
    SECOND,
}

/**
 * Which tutorial missions have been launched and collected. GDD A.9, 2.2.
 *
 * A mission is collected when its shuttle has returned and its result was applied. The tutorial is over once both
 * are collected.
 */
@Serializable
data class TutorialProgress(
    val launched: Set<TutorialMission> = emptySet(),
    val collected: Set<TutorialMission> = emptySet(),
) {
    init {
        require(launched.containsAll(collected)) { "Only a launched mission can be collected, had $collected of $launched" }
    }

    /** Both tutorial missions are collected (A.9). */
    val isComplete: Boolean get() = collected.containsAll(TutorialMission.entries)

    fun launch(mission: TutorialMission): TutorialProgress {
        require(mission !in launched) { "Tutorial mission $mission was already launched" }
        return copy(launched = launched + mission)
    }

    fun collect(mission: TutorialMission): TutorialProgress {
        require(mission in launched) { "Tutorial mission $mission wasn't launched" }
        require(mission !in collected) { "Tutorial mission $mission was already collected" }
        return copy(collected = collected + mission)
    }
}

/** The actions locked until both tutorial missions are collected (A.9). */
enum class TutorialLockedAction {
    DEEP_SCAN,
    REST,
    RECALL,
    UPGRADE,
    JUMP,
}

/** Why a launch isn't allowed by the tutorial (A.9). */
sealed interface TutorialLaunchError : Error {
    /** Sector 1's planets unlock only after both tutorial missions are collected (A.9). */
    data object SectorPlanetsLocked : TutorialLaunchError

    /** Each scripted tutorial mission is flown once. */
    data object AlreadyLaunched : TutorialLaunchError

    /** Mission 2 unlocks once mission 1 is collected, so the lessons come in order (GDD v1.5 A.9). */
    data object FirstMissionNotCollected : TutorialLaunchError
}

/**
 * The tutorial: two scripted missions with fixed outcomes, and the locks that hold until both are collected.
 * GDD 2.2 (First session), A.9 (Tutorial).
 *
 * - Two fixed 1-star planets outside Sector 1's four, 2 minutes each, with fixed outcomes (A.9).
 * - Mission 1: Okafor leads Reyes to a 1-star fuel planet with "Bring it home". Okafor pushes deeper; they bring
 *   back 30 fuel instead of 20, a little late (2.2).
 * - Mission 2: Okafor leads Lin to a 1-star ore planet. At a cave-in, Reckless Okafor votes Abort: "Not again. Not
 *   like Tomas." The report marks Acted against type, remembers Tomas (2.2).
 * - Deep Scan, Rest, Recall, upgrades and jumping are locked, and the storm doesn't move, until both missions are
 *   collected. Only the two tutorial missions can be launched until then; Sector 1's four planets unlock after.
 *   Ship time still runs, so injury timers do too; only the storm holds (A.9).
 *
 * The votes come from the rules version (3.5, [RulesCrewDecider]) with the crew's memories, which give Okafor's
 * scripted actions; Okafor's cave-in quote is the GDD's line. The outcome is fixed: no random draw is made, and a
 * hazard the leader doesn't abort is passed. The result is a [SealedMission] applied at return by [MissionReturn].
 */
object Tutorial {
    /** The tutorial is played in Sector 1. */
    const val SECTOR = 1

    /** Each tutorial mission's planned duration: 2 minutes (A.9). */
    const val PLANNED_MINUTES = 2L

    const val PLANNED_SECONDS = PLANNED_MINUTES * CargoAndTime.SECONDS_PER_MINUTE

    /** A tutorial planet meets one hazard (1-star, 2.5). */
    const val HAZARD_NUMBER = 1

    /** Okafor's quote at the cave-in (2.2). */
    const val OKAFOR_CAVE_IN_QUOTE = "Not again. Not like Tomas."

    /** Mission 1's planet: 1-star fuel (2.2). */
    val firstPlanet = Planet(Resource.FUEL, danger = 1)

    /** Mission 2's planet: 1-star ore (2.2). */
    val secondPlanet = Planet(Resource.ORE, danger = 1)

    /** Mission 1's order: "Bring it home" (2.2). */
    val firstOrder = Order.BRING_IT_HOME

    /** Mission 1's hazard: a radiation spike, which Reyes the Pilot counters (GDD v1.5 2.2). */
    val firstHazard: Hazard = Hazards.radiationSpike

    /** Mission 2's order: "Your call", so the abort is clearly Okafor's own (GDD v1.5 2.2). */
    val secondOrder = Order.YOUR_CALL

    /** Mission 2's hazard: a cave-in (2.2). */
    val secondHazard: Hazard = Hazards.caveIn

    /** Okafor leads Reyes (2.2). */
    val firstShuttle = Shuttle(listOf(StartingCrew.okafor, StartingCrew.reyes), leader = StartingCrew.okafor)

    /** Okafor leads Lin (2.2). */
    val secondShuttle = Shuttle(listOf(StartingCrew.okafor, StartingCrew.lin), leader = StartingCrew.okafor)

    /** The categories at which mission 1's push brings 30 fuel and Okafor's Tomas memory doesn't apply (2.2, A.8). */
    val FIRST_HAZARD_CATEGORIES: Set<HazardCategory> = setOf(HazardCategory.FAUNA, HazardCategory.ENVIRONMENTAL)

    fun planet(mission: TutorialMission): Planet = when (mission) {
        TutorialMission.FIRST -> firstPlanet
        TutorialMission.SECOND -> secondPlanet
    }

    fun shuttle(mission: TutorialMission): Shuttle = when (mission) {
        TutorialMission.FIRST -> firstShuttle
        TutorialMission.SECOND -> secondShuttle
    }

    /** Deep Scan, Rest, Recall, upgrades and jumping are locked until both missions are collected (A.9). */
    fun isLocked(progress: TutorialProgress, action: TutorialLockedAction): Boolean = !progress.isComplete

    /** The storm doesn't move until both missions are collected (A.9). Ship time still runs. */
    fun stormMoves(progress: TutorialProgress): Boolean = progress.isComplete

    /** Sector 1's four planets unlock after both missions are collected (A.9). */
    fun sectorPlanetsUnlocked(progress: TutorialProgress): Boolean = progress.isComplete

    /**
     * Why a launch is refused by the tutorial, or `null` when the tutorial allows it (A.9).
     *
     * @param mission the tutorial mission to launch, or `null` for one of the sector's planets.
     */
    fun launchBlockedBy(progress: TutorialProgress, mission: TutorialMission?): TutorialLaunchError? = when {
        mission == null -> if (progress.isComplete) null else TutorialLaunchError.SectorPlanetsLocked
        mission in progress.launched -> TutorialLaunchError.AlreadyLaunched
        mission == TutorialMission.SECOND && TutorialMission.FIRST !in progress.collected ->
            TutorialLaunchError.FirstMissionNotCollected
        else -> null
    }

    /** The starting crew's memories (Okafor's backstory, 2.6). */
    fun startingMemories(): Map<String, CrewMemoryLog> =
        StartingCrew.all.associate { it.name to CrewMemoryLog.starting(it) }

    /**
     * Mission 1, sealed: Okafor pushes deeper and the crew get past the hazard; 30 fuel, back after 2.5 minutes.
     *
     * @param hazard the hazard met: [firstHazard] (GDD v1.5 2.2). Any other must be Fauna or Environmental (pushing
     *   at an Opportunity hazard would double the share, and a Structural one would bring back Okafor's Tomas memory).
     */
    fun firstMission(
        hazard: Hazard = firstHazard,
        ship: ShipStatus,
        quotes: FallbackQuotes,
        relationships: Relationships = Relationships(),
        memories: Map<String, CrewMemoryLog> = startingMemories(),
    ): SealedMission {
        require(hazard.category in FIRST_HAZARD_CATEGORIES) {
            "Mission 1's hazard must be Fauna or Environmental, was ${hazard.category}"
        }
        return seal(
            shuttle = firstShuttle,
            planet = firstPlanet,
            hazard = hazard,
            order = firstOrder,
            ship = ship,
            quotes = quotes,
            relationships = relationships,
            memories = memories,
            scriptedAction = Action.PUSH_DEEPER,
            scriptedQuote = null,
        )
    }

    /**
     * Mission 2, sealed: Okafor aborts at the cave-in, remembering Tomas; nothing brought back, home after 1 minute.
     *
     * @param order the Captain's Order: [secondOrder] (GDD v1.5 2.2).
     */
    fun secondMission(
        order: Order = secondOrder,
        ship: ShipStatus,
        quotes: FallbackQuotes,
        relationships: Relationships = Relationships(),
        memories: Map<String, CrewMemoryLog> = startingMemories(),
    ): SealedMission = seal(
        shuttle = secondShuttle,
        planet = secondPlanet,
        hazard = secondHazard,
        order = order,
        ship = ship,
        quotes = quotes,
        relationships = relationships,
        memories = memories,
        scriptedAction = Action.ABORT,
        scriptedQuote = OKAFOR_CAVE_IN_QUOTE,
    )

    /** Return time in exact seconds of a 2-minute mission whose one hazard ended with [action] (A.8 multipliers). */
    fun returnSeconds(action: Action): Long {
        val percent = CargoAndTime.returnTimePercent(action).toLong()
        val base = CargoAndTime.BASE_PERCENT.toLong()
        return (PLANNED_SECONDS * percent + base - 1) / base
    }

    private fun seal(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        order: Order,
        ship: ShipStatus,
        quotes: FallbackQuotes,
        relationships: Relationships,
        memories: Map<String, CrewMemoryLog>,
        scriptedAction: Action,
        scriptedQuote: String?,
    ): SealedMission {
        val names = shuttle.crew.map { it.name }
        val launch = MissionLaunch(
            shuttle = shuttle,
            planet = planet,
            hazards = listOf(hazard),
            order = order,
            sector = SECTOR,
            ship = ship,
            relationships = relationships,
            memories = memories.filterKeys { it in names },
            fuelRefinery = false,
        )
        val leader = shuttle.leader
        val decider = RulesCrewDecider(quotes)
        val votes = shuttle.crew.map { member ->
            var decision = decider.vote(request(launch, member, hazard))
            if (member.name == leader.name) {
                require(decision.action == scriptedAction) {
                    "The script has ${leader.name} vote $scriptedAction, but his memories give ${decision.action}"
                }
                if (scriptedQuote != null) decision = decision.copy(reason = scriptedQuote)
            }
            SealedVote(member.name, decision)
        }
        val leaderVote = votes.first { it.crew == leader.name }.decision
        val action = leaderVote.action
        val aborted = action == Action.ABORT
        val chance = SafetyCheck.chance(shuttle, planet, hazard, action, relationships.bondedPairAboard(names))
        val cargo = if (aborted) 0 else CargoAndTime.hazardCargo(planet, hazard, action, shuttle.crew, fuelRefinery = false)
        val resolution = HazardResolution(
            hazard = hazard,
            decision = action,
            decidedBy = leader.name,
            safetyChance = chance,
            passed = !aborted,
            cargo = cargo,
            injury = null,
            shielded = if (aborted) leaderVote.protect else null,
            leaderTag = HazardResolver.leaderTag(leader, order, action),
            overruled = votes.filter { it.crew != leader.name && it.decision.action != action }.map { it.crew },
        )
        val end = returnSeconds(action)
        val outcome = MissionOutcome(
            resource = planet.resource,
            cargo = cargo,
            returnSeconds = end,
            // The tutorial planets leave with the tutorial, even after an Abort at the first hazard (GDD v1.5 A.9).
            planetStillAvailable = false,
        )
        return SealedMission(
            launch = launch,
            hazards = listOf(SealedHazard(HAZARD_NUMBER, votes, resolution, startSeconds = 0L, endSeconds = end)),
            outcome = outcome,
            // An Abort turns back halfway through the part of the trip (2.9); the last hazard passed returns on time.
            turnBackSeconds = if (aborted) end / 2 else null,
            // No storm-tracking beacon in the tutorial, and the storm holds anyway (2.7, A.9).
            stormDelayMinutes = 0L,
        )
    }

    private fun request(launch: MissionLaunch, member: CrewMember, hazard: Hazard): CrewDecisionRequest {
        val others = launch.shuttle.crew.filter { it.name != member.name }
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
            hazardNumber = HAZARD_NUMBER,
            missionSoFar = MissionSoFar(),
            order = launch.order,
            ship = launch.ship,
            bondedCrewmate = bonded,
        )
    }
}
