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
