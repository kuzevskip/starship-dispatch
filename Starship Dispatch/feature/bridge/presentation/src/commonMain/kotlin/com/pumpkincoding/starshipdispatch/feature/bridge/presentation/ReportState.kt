package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.compose.runtime.Stable
import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource

data class VoteUi(val crew: String, val action: Action, val quote: String, val protect: String?)

data class TagUi(val crew: String, val kind: ReportTagKind, val memoryOf: String?)

/** One hazard of the report (GDD 2.3, B.5): its setup line, every vote and quote, the decision, the result. */
data class HazardReportUi(
    val number: Int,
    val name: String,
    val category: HazardCategory,
    val setup: String?,
    val votes: List<VoteUi>,
    val decision: Action,
    val decidedBy: String,
    val result: HazardResult,
    val safetyChance: Int?,
    val cargo: Int,
    val outcome: String?,
    val tags: List<TagUi>,
)

data class InjuryUi(val crew: String, val died: Boolean, val recoversInShipMinutes: Long?, val protectedCrew: String?)

data class RelationshipChangeUi(val from: String, val to: String, val change: Int)

/** "Okafor will remember this." and the memory's Crew screen line (2.3, 3.3). */
data class NewMemoryUi(val crew: String, val line: String?)

@Stable
data class ReportState(
    val isLoading: Boolean = true,
    /** The report was already filed, or there's no such mission. */
    val filed: Boolean = false,
    val minutesAway: Int = 0,
    val returnedEarly: Boolean = false,
    val recalled: Boolean = false,
    val cargo: Map<Resource, Int> = emptyMap(),
    val stormDelayMinutes: Int = 0,
    val hazards: List<HazardReportUi> = emptyList(),
    val injuries: List<InjuryUi> = emptyList(),
    val relationshipChanges: List<RelationshipChangeUi> = emptyList(),
    val newMemories: List<NewMemoryUi> = emptyList(),
    val isFiling: Boolean = false,
)

sealed interface ReportAction {
    data object OnFileClick : ReportAction
}

sealed interface ReportEvent {
    /** The report is filed: back to the Bridge. */
    data object Filed : ReportEvent
}
