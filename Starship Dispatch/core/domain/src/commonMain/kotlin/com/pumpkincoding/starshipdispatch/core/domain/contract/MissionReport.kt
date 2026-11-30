package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlinx.serialization.SerialName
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

/** How a hazard ended (B.5): got past it, failed the check, or turned back. */
@Serializable
enum class HazardResult {
    @SerialName("passed") PASSED,
    @SerialName("failed") FAILED,
    @SerialName("aborted") ABORTED,
}

/**
 * One hazard of the mission: the votes, the decision and who made it, how it ended, and the tags (GDD v1.5 B.5).
 *
 * @param safetyChance the A.1 chance in percent; `null` when no check was made (Abort, or proceeding at an
 *   Opportunity hazard).
 * @param cargo this hazard's cargo (A.8); 0 unless passed.
 */
@Serializable
data class ReportHazard(
    val name: String,
    val category: HazardCategory,
    val votes: List<ReportVote>,
    val decision: Action,
    val decidedBy: String,
    val result: HazardResult,
    val safetyChance: Int? = null,
    val cargo: Int = 0,
    val tags: List<ReportTag>,
) {
    init {
        require((result == HazardResult.ABORTED) == (decision == Action.ABORT)) {
            "An Abort, and only an Abort, ends as aborted; was $decision, $result"
        }
        require(result != HazardResult.ABORTED || safetyChance == null) { "An Abort has no check (A.2)" }
        require(result != HazardResult.FAILED || safetyChance != null) { "A failed check had a chance" }
        require(safetyChance == null || safetyChance in 0..100) { "A chance is 0 to 100%, was $safetyChance" }
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(result == HazardResult.PASSED || cargo == 0) { "Only a passed hazard brings cargo (A.3)" }
    }
}

/**
 * An injury on the mission (GDD v1.5 B.5, A.3).
 *
 * @param protectedCrew who the injury struck first, when a protector ([crew]) took it instead (A.2); else `null`.
 * @param recoversInShipMinutes 120, or 60 with the Medbay, counted from the return; `null` if they died.
 */
@Serializable
data class ReportInjury(
    val crew: String,
    val hazard: String,
    val protectedCrew: String? = null,
    val died: Boolean,
    val recoversInShipMinutes: Long? = null,
) {
    init {
        require(protectedCrew != crew) { "A crew member can't protect themselves (A.2)" }
        require(died == (recoversInShipMinutes == null)) { "The living recover; the dead don't" }
        require(recoversInShipMinutes == null || recoversInShipMinutes > 0) {
            "Recovery takes time, was $recoversInShipMinutes"
        }
    }
}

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
 * A strong memory formed on this mission (`newStrongMemories`, GDD v1.5 B.5): the crew member, the structured
 * memory (3.3), and its Crew screen line (4.9) if one was built (stage 10).
 */
@Serializable
data class ReportMemory(
    val crew: String,
    val memory: CrewMemory,
    val line: String? = null,
)

/**
 * The mission report sent to the app (pipeline stages 10-11). GDD 4.6, v1.5 B.5.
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
    /** Ship minutes the storm-tracking beacon delayed the storm by; 0 when it wasn't passed (GDD v1.5 2.7, B.5). */
    val stormDelayMinutes: Int = 0,
    val hazards: List<ReportHazard>,
    val cargo: Map<Resource, Int>,
    val planetStillAvailable: Boolean,
    val relationshipChanges: List<RelationshipChange>,
    /** Injuries and deaths, applied at return (GDD v1.5 B.5, A.3). */
    val injuries: List<ReportInjury> = emptyList(),
    val newStrongMemories: List<ReportMemory>,
    val usedFallback: Boolean,
) {
    init {
        require(minutesAway >= 0) { "Time away can't be negative, was $minutesAway" }
        require(stormDelayMinutes >= 0) { "The storm delay can't be negative, was $stormDelayMinutes" }
        require(cargo.values.all { it >= 0 }) { "Cargo can't be negative, was $cargo" }
    }
}
