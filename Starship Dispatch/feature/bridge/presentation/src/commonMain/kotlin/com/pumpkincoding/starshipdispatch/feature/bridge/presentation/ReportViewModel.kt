package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.HazardText
import com.pumpkincoding.starshipdispatch.core.domain.contract.MissionReport
import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundPlayer
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The Mission Report (GDD 2.3, B.5) of [missionId]; filing it collects it (2.4 Collect). */
class ReportViewModel(
    private val missionId: String,
    private val repository: GameRepository,
    private val content: GameContentDataSource,
    private val sound: SoundPlayer = SoundPlayer.Silent,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportState())
    val state = _state.asStateFlow()

    private val _events = Channel<ReportEvent>()
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val hazardText = (content.hazardText() as? Result.Success)?.data
            val report = repository.run.value?.reports?.firstOrNull { it.missionId == missionId }?.report
            _state.update { if (report == null) it.copy(isLoading = false, filed = true) else report.toState(hazardText) }
            if (report != null) sound.play(report.soundEffect())
        }
    }

    fun onAction(action: ReportAction) {
        when (action) {
            ReportAction.OnFileClick -> {
                if (_state.value.isFiling) return
                _state.update { it.copy(isFiling = true) }
                viewModelScope.launch {
                    repository.collect(missionId)
                    _state.update { it.copy(isFiling = false) }
                    _events.send(ReportEvent.Filed)
                }
            }
        }
    }
}

/** How the report sounds when it opens: a death, else a failed check, else the crew got through. */
fun MissionReport.soundEffect(): SoundEffect = when {
    injuries.any { it.died } -> SoundEffect.CREW_KILLED
    hazards.any { it.result == HazardResult.FAILED } -> SoundEffect.HAZARD_FAILED
    else -> SoundEffect.HAZARD_PASSED
}

/** The report's view (GDD 2.3, B.5), with the hazard lines from `hazard-text.json` (4.9) when they load. */
fun MissionReport.toState(text: HazardText?): ReportState = ReportState(
    isLoading = false,
    filed = false,
    minutesAway = minutesAway,
    returnedEarly = returnedEarly,
    recalled = recalled,
    cargo = cargo,
    stormDelayMinutes = stormDelayMinutes,
    hazards = hazards.mapIndexed { i, h ->
        val lines = text?.forHazard(h.name)
        val injured = injuries.firstOrNull { it.hazard == h.name }?.crew
        HazardReportUi(
            number = i + 1,
            name = h.name,
            category = h.category,
            setup = lines?.setup,
            votes = h.votes.map { VoteUi(it.crew, it.action, it.quote, it.protect) },
            decision = h.decision,
            decidedBy = h.decidedBy,
            result = h.result,
            safetyChance = h.safetyChance,
            cargo = h.cargo,
            outcome = lines?.outcome(h.result, injured),
            tags = h.tags.map { TagUi(it.crew, it.tag, it.memoryOf) },
        )
    },
    injuries = injuries.map { InjuryUi(it.crew, it.died, it.recoversInShipMinutes, it.protectedCrew) },
    relationshipChanges = relationshipChanges.map { RelationshipChangeUi(it.from, it.to, it.change) },
    newMemories = newStrongMemories.map { NewMemoryUi(it.crew, it.line) },
)
