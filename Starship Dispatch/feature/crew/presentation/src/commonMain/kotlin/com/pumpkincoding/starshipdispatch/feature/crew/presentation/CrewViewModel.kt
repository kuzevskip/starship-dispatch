package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starshipdispatch.feature.crew.presentation.generated.resources.Res
import starshipdispatch.feature.crew.presentation.generated.resources.crew_lines_unavailable

/**
 * The Crew screen shows the crew, who is injured or out on a shuttle, and updates when they change. Its one action opens and closes a crew member's
 * memories section (GDD v1.5, 2.3).
 */
class CrewViewModel(
    private val crewDataSource: CrewDataSource,
    private val memoryLinesDataSource: MemoryLinesDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow(CrewState())
    val state = _state.asStateFlow()

    fun onAction(action: CrewAction) {
        when (action) {
            is CrewAction.OnMemoriesClick -> _state.update {
                val open = it.expandedMemories
                it.copy(expandedMemories = if (action.name in open) open - action.name else open + action.name)
            }
        }
    }

    init {
        viewModelScope.launch {
            val lines: MemoryLines? = when (val result = memoryLinesDataSource.memoryLines()) {
                is Result.Success -> result.data
                is Result.Error -> null
            }
            val error = if (lines == null) UiText.Resource(Res.string.crew_lines_unavailable) else null
            combine(crewDataSource.observeRoster(), crewDataSource.observeStatus(), ::Pair).collect { (roster, status) ->
                _state.update {
                    it.copy(
                        crew = roster.crew.map { record ->
                            record.toCrewMemberUi(roster.sector, lines, status[record.member.name])
                        },
                        isLoading = false,
                        error = error,
                    )
                }
            }
        }
    }
}
