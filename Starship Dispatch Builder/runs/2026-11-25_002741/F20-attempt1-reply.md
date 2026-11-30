# F20, attempt 1: reply

## Summary

Added `Recall` (A.9, 4.6). It turns a sealed mission back as if the crew had aborted at their next hazard. Hazards are decided at the end of their part of the trip; decided hazards keep their cargo, injuries, memories and beacon delay, and the rest is discarded. The return time comes from A.8's abort rules. Recall is refused during the tutorial, when the shuttle is home, when it has already been recalled, or when the crew have already turned back.

The result is a new `SealedMission` with a new `recalled` flag (the default is false, so existing callers are unaffected). `MissionReturn.apply` now copies that flag into the B.5 report, which then lists only the decided hazards with `recalled: true`.

## Questions for the developer

- A.9: when a recall happens at exactly the moment a hazard's part of the trip ends, has that hazard been decided? Implemented: yes, it counts as decided.
- A.9/A.8: sometimes the abort-rule return time falls before the recall moment, for example late in a part, or during a pushed part (a recall at minute 22 of a pushed 25-minute part gives an abort return at minute 10). When does the shuttle return then? Implemented: at the recall moment.
- A.9/2.9: can a shuttle be recalled after its crew have already turned back on their own, after the turn-back moment of an Abort or of a failed check before the last hazard? Implemented: no (RecallError.AlreadyReturning).
- B.5: should a recalled mission's report have returnedEarly = true? Implemented: true, since the shuttle turns back before going through every hazard.
- A.9: is Recall still available after the storm has reached the ship (the run is lost)? Not handled by Recall.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Recall.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** Why a shuttle can't be recalled now. GDD A.9, 4.6. */
sealed interface RecallError : Error {
    /** Recall is locked until both tutorial missions are collected (A.9). */
    data object TutorialNotFinished : RecallError

    /** The shuttle has already been recalled. */
    data object AlreadyRecalled : RecallError

    /** The shuttle is already home: the recall moment is at or after its return. */
    data object AlreadyHome : RecallError

    /**
     * The crew have already turned back on their own (an Abort, or a failed check before the last hazard, 2.9), so
     * the shuttle is already returning.
     */
    data object AlreadyReturning : RecallError
}

/**
 * Recall. GDD A.9, 4.6, A.8.
 *
 * Each hazard is decided at the end of its part of the trip. A recall turns the shuttle back as if the crew had
 * aborted at their next hazard: decided hazards keep all their results (cargo, injuries, deaths, memories), and the
 * rest of the sealed result is discarded. The return time uses A.8's abort rules at the hazard where the shuttle
 * turns back.
 *
 * The result is a new [SealedMission] with [SealedMission.recalled] set: it lists only the decided hazards, so
 * [MissionReturn.apply] builds a report with only those hazards and `recalled: true` (B.5). It replaces the pending
 * sealed result.
 *
 * Choices the GDD leaves open (see the feature's questions):
 * - a recall at the very moment a hazard's part ends counts that hazard as decided;
 * - when A.8's abort return time is earlier than the recall moment, the shuttle is home at the recall moment;
 * - a shuttle whose crew already turned back can't be recalled ([RecallError.AlreadyReturning]).
 */
object Recall {

    /**
     * Why [mission] can't be recalled at [recallSeconds] (seconds from launch), or `null` when it can.
     *
     * @param tutorialComplete whether both tutorial missions have been collected (A.9: Recall is locked until then).
     */
    fun blockedBy(mission: SealedMission, recallSeconds: Long, tutorialComplete: Boolean): RecallError? {
        require(recallSeconds >= 0) { "A recall comes after the launch, was $recallSeconds" }
        val turnBack = mission.turnBackSeconds
        return when {
            !tutorialComplete -> RecallError.TutorialNotFinished
            mission.recalled -> RecallError.AlreadyRecalled
            recallSeconds >= mission.returnSeconds -> RecallError.AlreadyHome
            turnBack != null && recallSeconds >= turnBack -> RecallError.AlreadyReturning
            else -> null
        }
    }

    /** Whether [mission] can be recalled at [recallSeconds]. */
    fun canRecall(mission: SealedMission, recallSeconds: Long, tutorialComplete: Boolean): Boolean =
        blockedBy(mission, recallSeconds, tutorialComplete) == null

    /** The hazards decided by [recallSeconds]: each is decided at the end of its part of the trip (A.9). */
    fun decidedHazards(mission: SealedMission, recallSeconds: Long): List<SealedHazard> {
        require(recallSeconds >= 0) { "A recall comes after the launch, was $recallSeconds" }
        return mission.hazards.takeWhile { it.endSeconds <= recallSeconds }
    }

    /** The hazard where a recall at [recallSeconds] turns the shuttle back: the crew's next hazard (A.9). */
    fun turnBackHazard(mission: SealedMission, recallSeconds: Long): Hazard {
        val decided = decidedHazards(mission, recallSeconds)
        require(decided.size < mission.launch.hazards.size) { "Every hazard is decided; the shuttle is home" }
        return mission.launch.hazards[decided.size]
    }

    /**
     * Recalls [mission] at [recallSeconds] (seconds from launch). The new sealed mission keeps the decided hazards,
     * returns by A.8's abort rules at the next hazard (never before the recall moment), changes the Bridge countdown
     * at the recall moment, and keeps only the decided hazards' storm delay (2.7).
     */
    fun recall(
        mission: SealedMission,
        recallSeconds: Long,
        tutorialComplete: Boolean,
    ): Result<SealedMission, RecallError> {
        blockedBy(mission, recallSeconds, tutorialComplete)?.let { return Result.Error(it) }
        val launch = mission.launch
        val decided = decidedHazards(mission, recallSeconds)
        val turnBack = launch.hazards[decided.size]
        val steps = decided.map { it.resolution.step } + HazardStep(turnBack, Action.ABORT, passed = false)
        val abortOutcome = CargoAndTime.resolve(launch.planet, steps, launch.shuttle.crew, launch.fuelRefinery)
        val outcome = abortOutcome.copy(returnSeconds = maxOf(abortOutcome.returnSeconds, recallSeconds))
        return Result.Success(
            SealedMission(
                launch = launch,
                hazards = decided,
                outcome = outcome,
                turnBackSeconds = recallSeconds,
                stormDelayMinutes = decided.sumOf { Hazards.stormDelayMinutes(launch.planet, it.resolution.step) },
                recalled = true,
            ),
        )
    }
}
```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolver.kt

```kotlin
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
```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturn.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.MissionReport
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportHazard
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportInjury
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportMemory
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTag
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportVote
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionRelationshipEvents
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource

/** A memory formed on a mission, for crew member [crew] (GDD 3.3, A.7). */
data class FormedMemory(
    val crew: String,
    val memory: CrewMemory,
)

/**
 * What a returned mission changes, once applied (pipeline stage 10, GDD 4.6, 2.9): the report for the app and the
 * new applied state.
 *
 * @param memories the memories of every living crew member who was aboard, with this mission's memories added.
 * @param relationships every relationship score after the mission (dead crew members removed, A.4).
 * @param injured each living injured crew member and their recovery time in ship minutes, from the return (A.3).
 * @param died the crew members who died on the mission (A.3).
 * @param formedMemories every memory formed, in the order they were added (A.7).
 */
data class ReturnedMission(
    val report: MissionReport,
    val resource: Resource,
    val cargo: Int,
    val memories: Map<String, CrewMemoryLog>,
    val relationships: Relationships,
    val injured: Map<String, Long>,
    val died: List<String>,
    val stormDelayMinutes: Long,
    val planetStillAvailable: Boolean,
    val formedMemories: List<FormedMemory>,
)

/**
 * Applies a sealed mission when its shuttle returns (GDD 4.6 stage 10, 2.9): cargo, injuries, deaths, memories
 * (3.3, A.7) and relationship changes (A.4) become active, and the [MissionReport] (B.5) is built with its
 * Disobeyed, Acted against type and Shielded tags (A.2) and its memory lines.
 *
 * Memories follow the decision actually carried out (3.3), hazard by hazard; for each hazard, the crew are taken in
 * shuttle order and each crew member's memories in the order of A.7's table. A Big haul memory is added last.
 *
 * A recalled mission ([Recall], A.9) holds only the hazards the crew decided, so only those are applied and listed,
 * and the report has `recalled: true` (B.5).
 */
object MissionReturn {
    /** A Big haul is possible on 4-5 star planets (A.7). */
    const val BIG_HAUL_MIN_STARS = 4

    /** A Big haul brings back at least 1.5x (150%) the planet's listed share (A.7). */
    const val BIG_HAUL_SHARE_PERCENT = 150

    private const val PERCENT = 100

    /**
     * Applies [mission] at return.
     *
     * @param relationships the applied relationships at the moment of return (4.6 stage 2: applied state only).
     * @param medbay whether the ship has the Medbay at return: injuries then take 1 hour instead of 2 (A.3).
     * @param memoryLines the Crew screen lines for the report's new strong memories (4.9); `null` gives no line.
     * @param usedFallback whether any vote of the mission was made by the fallback rules (3.5, 4.6).
     * @param memories the crew's memories at return; by default the ones at launch.
     */
    fun apply(
        missionId: String,
        mission: SealedMission,
        relationships: Relationships,
        medbay: Boolean = false,
        memoryLines: MemoryLines? = null,
        usedFallback: Boolean = false,
        memories: Map<String, CrewMemoryLog> = mission.launch.memories,
    ): ReturnedMission {
        val launch = mission.launch
        val sector = launch.sector
        val crew = launch.shuttle.crew.map { it.name }
        val dead = deaths(mission)

        // Memories (3.3, A.7)
        val formed = formedMemories(mission)
        val logs = linkedMapOf<String, CrewMemoryLog>()
        crew.filter { it !in dead }.forEach { logs[it] = memories[it] ?: CrewMemoryLog() }
        formed.forEach { f -> logs[f.crew] = logs.getValue(f.crew).add(f.memory, sector) }

        // Relationships (A.4)
        val changes = Relationships.missionChanges(relationshipEvents(mission))
        var after = relationships.withChanges(changes)
        dead.forEach { after = after.withoutCrewMember(it) }
        val applied = changes
            .filter { it.from !in dead && it.to !in dead }
            .mapNotNull { c ->
                val delta = after.score(c.from, c.to) - relationships.score(c.from, c.to)
                if (delta == 0) null else RelationshipChange(c.from, c.to, delta)
            }

        // Injuries and deaths (A.3)
        val recovery = HazardResolver.injuryShipMinutes(medbay)
        val reportInjuries = mission.hazards.mapNotNull { sealed ->
            val injury = sealed.resolution.injury ?: return@mapNotNull null
            ReportInjury(
                crew = injury.injured,
                hazard = sealed.hazard.name,
                protectedCrew = injury.protectedCrew,
                died = injury.died,
                recoversInShipMinutes = if (injury.died) null else recovery,
            )
        }
        val injured = reportInjuries.filter { !it.died }.associate { it.crew to recovery }

        val report = MissionReport(
            missionId = missionId,
            returnedEarly = mission.endedEarly,
            recalled = mission.recalled,
            minutesAway = mission.minutesAway,
            stormDelayMinutes = mission.stormDelayMinutes.toInt(),
            hazards = mission.hazards.map { reportHazard(launch, it) },
            cargo = mapOf(launch.planet.resource to mission.cargo),
            planetStillAvailable = mission.planetStillAvailable,
            relationshipChanges = applied,
            injuries = reportInjuries,
            newStrongMemories = formed
                .filter { it.memory.type.formsStrong }
                .map { ReportMemory(it.crew, it.memory, memoryLines?.crewScreen(it.memory)) },
            usedFallback = usedFallback,
        )

        return ReturnedMission(
            report = report,
            resource = launch.planet.resource,
            cargo = mission.cargo,
            memories = logs,
            relationships = after,
            injured = injured,
            died = dead,
            stormDelayMinutes = mission.stormDelayMinutes,
            planetStillAvailable = mission.planetStillAvailable,
            formedMemories = formed,
        )
    }

    /** The crew members who died on [mission] (A.3). */
    fun deaths(mission: SealedMission): List<String> = mission.injuries.filter { it.died }.map { it.injured }

    /** Whether bringing back [cargo] from [planet] is a Big haul: 4-5 stars and at least 1.5x the listed share (A.7). */
    fun bigHaul(planet: Planet, cargo: Int): Boolean =
        planet.danger >= BIG_HAUL_MIN_STARS &&
            cargo.toLong() * PERCENT >= CargoAndTime.share(planet).toLong() * BIG_HAUL_SHARE_PERCENT

    /**
     * The memories the mission forms (GDD 3.3, A.7), for living crew members only, in the order they are added.
     */
    fun formedMemories(mission: SealedMission): List<FormedMemory> {
        val launch = mission.launch
        val sector = launch.sector
        val leader = launch.shuttle.leader.name
        val dead = deaths(mission).toSet()
        val living = launch.shuttle.crew.map { it.name }.filter { it !in dead }
        val result = mutableListOf<FormedMemory>()

        for (sealed in mission.hazards) {
            val r = sealed.resolution
            val hazard = r.hazard
            val votes = sealed.votes.associate { it.crew to it.decision.action }
            val injury = r.injury
            val pushed = r.decision == Action.PUSH_DEEPER
            for (name in living) {
                fun add(type: MemoryType, crewmate: String?) {
                    result += FormedMemory(name, CrewMemory.formed(type, sector, hazard, crewmate))
                }
                val votedForDecision = name == leader || votes[name] == r.decision
                val overruled = name in r.overruled
                val hurt = injury?.injured == name

                if (pushed && votedForDecision && injury != null && injury.died && injury.injured != name) {
                    add(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, injury.injured)
                }
                if (name == leader && r.leaderTag == ReportTagKind.DISOBEYED && injury != null && injury.injured != name) {
                    add(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, injury.injured)
                }
                if (hurt && pushed && overruled) add(MemoryType.HURT_BY_CREWMATE_PUSH, leader)
                if (overruled) add(MemoryType.OVERRULED_BY, leader)
                if (hurt && !(pushed && overruled)) add(MemoryType.INJURED_AT_HAZARD, null)
                if (injury?.protectedCrew == name) add(MemoryType.PROTECTED_BY, injury.injured)
                if (r.shielded == name) add(MemoryType.PROTECTED_BY, leader)
            }
        }

        if (bigHaul(launch.planet, mission.cargo)) {
            living.forEach { result += FormedMemory(it, CrewMemory.formed(MemoryType.BIG_HAUL, sector)) }
        }
        return result
    }

    /** The A.4 events of [mission]. */
    fun relationshipEvents(mission: SealedMission): MissionRelationshipEvents {
        val launch = mission.launch
        val resolutions = mission.hazards.map { it.resolution }
        return MissionRelationshipEvents(
            crew = launch.shuttle.crew.map { it.name },
            leader = launch.shuttle.leader.name,
            hazardPassed = resolutions.any { it.passed },
            anyInjury = resolutions.any { it.injury != null },
            protections = resolutions.mapNotNull { it.injury?.protection },
            shielded = resolutions.mapNotNull { it.shielded },
            overruledOnFailedCalls = resolutions.filter { it.failedCheck }.flatMap { it.overruled },
            injuredAfterPushAgainstVote = resolutions
                .filter { it.decision == Action.PUSH_DEEPER }
                .mapNotNull { r -> r.injury?.injured?.takeIf { it in r.overruled } },
        )
    }

    private fun reportHazard(launch: MissionLaunch, sealed: SealedHazard): ReportHazard {
        val r = sealed.resolution
        val result = when {
            r.passed -> HazardResult.PASSED
            r.decision == Action.ABORT -> HazardResult.ABORTED
            else -> HazardResult.FAILED
        }
        return ReportHazard(
            name = r.hazard.name,
            category = r.hazard.category,
            votes = sealed.votes.map { ReportVote(it.crew, it.decision.action, it.decision.reason, it.decision.protect) },
            decision = r.decision,
            decidedBy = r.decidedBy,
            result = result,
            safetyChance = r.safetyChance,
            cargo = r.cargo,
            tags = tags(launch, r),
        )
    }

    /** The leader's tag (Acted against type replaces Disobeyed, A.2), then the shielded crewmate (A.2). */
    private fun tags(launch: MissionLaunch, r: HazardResolution): List<ReportTag> {
        val tags = mutableListOf<ReportTag>()
        when (r.leaderTag) {
            ReportTagKind.ACTED_AGAINST_TYPE ->
                tags += ReportTag(r.decidedBy, ReportTagKind.ACTED_AGAINST_TYPE, drivingMemory(launch, r)?.crewmate)
            ReportTagKind.DISOBEYED -> tags += ReportTag(r.decidedBy, ReportTagKind.DISOBEYED)
            else -> Unit
        }
        r.shielded?.let { tags += ReportTag(it, ReportTagKind.SHIELDED) }
        return tags
    }

    /** The leader's applying strong memory that added the action taken; the most recent one when several do (3.5). */
    private fun drivingMemory(launch: MissionLaunch, r: HazardResolution): CrewMemory? {
        val leader = launch.shuttle.leader
        val aboard = launch.shuttle.crew.filter { it.name != leader.name }
        return CrewRules.applyingMemories(launch.memoriesOf(leader.name), launch.sector, r.hazard, launch.order, aboard)
            .lastOrNull { CrewRules.actionAddedBy(it, launch.order) == r.decision }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RecallTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.domain.util.map
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecallTest {

    /** Returns the scripted values for each nextInt(until) call, in order. */
    private class ScriptedRandom(vararg values: Int) : Random() {
        private val queue = ArrayDeque(values.toList())
        override fun nextBits(bitCount: Int): Int = error("Only nextInt(until) is scripted")
        override fun nextInt(until: Int): Int {
            val v = queue.removeFirst()
            require(v in 0 until until) { "Scripted $v is outside 0 until $until" }
            return v
        }
    }

    private val okafor = StartingCrew.okafor
    private val vasquez = StartingCrew.vasquez
    private val lin = StartingCrew.lin

    // 3-star fuel planet: 90 fuel, 40 minutes, 2 hazards (2.5): 20 minutes = 1200 seconds per hazard (A.8).
    private val planet = Planet(Resource.FUEL, 3)

    private fun seal(
        crew: List<CrewMember>,
        leader: CrewMember,
        votes: Map<String, Action>,
        random: Random,
        hazards: List<Hazard> = listOf(Hazards.territorialBeast, Hazards.acidStorm),
    ): SealedMission {
        val launch = MissionLaunch(
            shuttle = Shuttle(crew, leader),
            planet = planet,
            hazards = hazards,
            order = Order.YOUR_CALL,
            sector = 1,
            ship = ShipStatus(fuel = 0, fuelNeededToJump = 125, stormShipHours = 6.0),
        )
        return MissionResolver.resolveWith(launch, random) {
            CrewDecision(votes.getValue(it.crewMember.name), null, "Moving.")
        }
    }

    private fun proceedMission(): SealedMission = seal(
        listOf(okafor, vasquez), okafor,
        mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PROCEED),
        ScriptedRandom(0, 0),
    )

    private fun Result<SealedMission, RecallError>.value(): SealedMission {
        var v: SealedMission? = null
        map { v = it }
        return assertNotNull(v, "Expected a recall, was $this")
    }

    private fun Result<SealedMission, RecallError>.errorOrNull(): RecallError? = when (this) {
        is Result.Error -> error
        is Result.Success -> null
    }

    @Test
    fun recallBeforeTheFirstHazardIsDecidedReturnsByTheAbortRules() {
        val sealed = proceedMission()
        assertEquals(2400L, sealed.returnSeconds)
        val recalled = Recall.recall(sealed, 300, tutorialComplete = true).value()

        assertTrue(recalled.recalled)
        assertTrue(recalled.hazards.isEmpty())
        assertEquals(600L, recalled.returnSeconds) // 20 min x 0.5 = 10 min
        assertEquals(0, recalled.cargo)
        assertEquals(300L, recalled.turnBackSeconds)
        assertTrue(recalled.planetStillAvailable)

        val report = MissionReturn.apply("m-1", recalled, Relationships()).report
        assertTrue(report.recalled)
        assertTrue(report.returnedEarly)
        assertTrue(report.hazards.isEmpty())
        assertEquals(10, report.minutesAway)
        assertEquals(mapOf(Resource.FUEL to 0), report.cargo)
        assertTrue(report.planetStillAvailable)
    }

    @Test
    fun recallAfterTheFirstHazardKeepsItsCargoAndAbortsAtTheNext() {
        val sealed = proceedMission()
        val recalled = Recall.recall(sealed, 1500, tutorialComplete = true).value()

        assertEquals(1, recalled.hazards.size)
        assertEquals(Hazards.territorialBeast, recalled.hazards.single().hazard)
        assertEquals(45, recalled.cargo)
        assertEquals(1800L, recalled.returnSeconds) // 20 + 20 x 0.5 = 30 min
        assertFalse(recalled.planetStillAvailable)
        assertEquals(Hazards.acidStorm, Recall.turnBackHazard(sealed, 1500))

        val report = MissionReturn.apply("m-2", recalled, Relationships()).report
        assertTrue(report.recalled)
        assertEquals(listOf("Territorial beast"), report.hazards.map { it.name })
        assertEquals(mapOf(Resource.FUEL to 45), report.cargo)
        assertEquals(30, report.minutesAway)
    }

    @Test
    fun recallLaterThanTheAbortReturnComesHomeAtTheRecall() {
        val recalled = Recall.recall(proceedMission(), 2000, tutorialComplete = true).value()
        assertEquals(2000L, recalled.returnSeconds)
        assertEquals(34, recalled.minutesAway)
        assertEquals(45, recalled.cargo)
    }

    @Test
    fun pushedHazardIsDecidedAtTheEndOfItsLongerPart() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PUSH_DEEPER, vasquez.name to Action.PUSH_DEEPER),
            ScriptedRandom(0, 0),
        )
        assertEquals(1500L, sealed.hazards.first().endSeconds) // 20 x 1.25 = 25 min

        val before = Recall.recall(sealed, 1499, tutorialComplete = true).value()
        assertTrue(before.hazards.isEmpty())
        assertEquals(0, before.cargo)
        assertEquals(1499L, before.returnSeconds)

        val atEnd = Recall.recall(sealed, 1500, tutorialComplete = true).value()
        assertEquals(1, atEnd.hazards.size)
        assertEquals(67, atEnd.cargo) // 45 x 1.5
        assertEquals(2100L, atEnd.returnSeconds) // 25 + 10 = 35 min
    }

    @Test
    fun recallDiscardsAnUndecidedFailedCheckAndItsInjury() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PROCEED),
            ScriptedRandom(0, 99, 0),
        )
        assertEquals(1, sealed.injuries.size)
        assertNull(sealed.turnBackSeconds)

        val recalled = Recall.recall(sealed, 1500, tutorialComplete = true).value()
        assertTrue(recalled.injuries.isEmpty())
        val returned = MissionReturn.apply("m-3", recalled, Relationships())
        assertTrue(returned.report.injuries.isEmpty())
        assertTrue(returned.injured.isEmpty())
        assertEquals(45, returned.cargo)
    }

    @Test
    fun recallKeepsMemoriesOfDecidedHazardsOnly() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PUSH_DEEPER),
            ScriptedRandom(0, 0),
        )
        val recalled = Recall.recall(sealed, 1500, tutorialComplete = true).value()
        val returned = MissionReturn.apply("m-4", recalled, Relationships())
        assertEquals(
            listOf(
                FormedMemory(
                    vasquez.name,
                    CrewMemory.formed(MemoryType.OVERRULED_BY, 1, Hazards.territorialBeast, okafor.name),
                ),
            ),
            returned.formedMemories,
        )

        val early = Recall.recall(sealed, 600, tutorialComplete = true).value()
        assertTrue(MissionReturn.apply("m-5", early, Relationships()).formedMemories.isEmpty())
    }

    @Test
    fun beaconDelayIsKeptOnlyWhenItsHazardIsDecided() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PROCEED),
            ScriptedRandom(0),
            hazards = listOf(Hazards.stormTrackingBeacon, Hazards.acidStorm),
        )
        assertEquals(20L, sealed.stormDelayMinutes)
        assertEquals(20L, Recall.recall(sealed, 1500, tutorialComplete = true).value().stormDelayMinutes)
        val early = Recall.recall(sealed, 600, tutorialComplete = true).value()
        assertEquals(0L, early.stormDelayMinutes)
        assertEquals(0, MissionReturn.apply("m-6", early, Relationships()).report.stormDelayMinutes)
    }

    @Test
    fun abortingCrewCanBeRecalledOnlyBeforeTheyTurnBack() {
        val sealed = seal(
            listOf(lin, vasquez), lin,
            mapOf(lin.name to Action.ABORT, vasquez.name to Action.PUSH_DEEPER),
            ScriptedRandom(),
        )
        assertEquals(300L, sealed.turnBackSeconds)
        assertEquals(600L, sealed.returnSeconds)

        val recalled = Recall.recall(sealed, 299, tutorialComplete = true).value()
        assertTrue(recalled.hazards.isEmpty())
        assertEquals(600L, recalled.returnSeconds)
        assertEquals(RecallError.AlreadyReturning, Recall.recall(sealed, 300, tutorialComplete = true).errorOrNull())
    }

    @Test
    fun recallIsRefusedWhenHomeAlreadyRecalledOrDuringTheTutorial() {
        val sealed = proceedMission()
        assertEquals(RecallError.AlreadyHome, Recall.recall(sealed, 2400, tutorialComplete = true).errorOrNull())
        assertEquals(RecallError.TutorialNotFinished, Recall.recall(sealed, 100, tutorialComplete = false).errorOrNull())
        val recalled = Recall.recall(sealed, 100, tutorialComplete = true).value()
        assertEquals(RecallError.AlreadyRecalled, Recall.recall(recalled, 200, tutorialComplete = true).errorOrNull())
        assertTrue(Recall.canRecall(sealed, 0, tutorialComplete = true))
        assertFalse(Recall.canRecall(sealed, 2400, tutorialComplete = true))
    }
}
```