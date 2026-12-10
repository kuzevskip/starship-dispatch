package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.content.CrewLines
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundPlayer
import com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarningError
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_error
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_error_crew
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_error_distrust
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_error_no_shuttle
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_error_planet
import starshipdispatch.feature.sector.presentation.generated.resources.scan_run_over

/** The Dispatch screen (GDD 2.3): pick 1-3 crew, a leader and an order for [planetId], then launch. */
class DispatchViewModel(
    private val planetId: String,
    private val repository: GameRepository,
    private val content: GameContentDataSource,
    private val sound: SoundPlayer = SoundPlayer.Silent,
) : ViewModel() {

    private val choice = MutableStateFlow(DispatchChoice())
    private val _state = MutableStateFlow(DispatchState())
    val state = _state.asStateFlow()

    private val _events = Channel<DispatchEvent>()
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val lines: CrewLines? = (content.crewLines() as? Result.Success)?.data
            repository.refresh()
            combine(repository.run, choice) { run, c -> run to c }.collect { (run, c) ->
                _state.update { s ->
                    if (run == null) s.copy(isLoading = false, planetMissing = true) else s.derive(run, planetId, c, lines)
                }
            }
        }
    }

    fun onAction(action: DispatchAction) {
        when (action) {
            is DispatchAction.OnCrewClick -> toggle(action.name)
            is DispatchAction.OnLeaderClick -> choice.update { if (action.name in it.selected) it.copy(leader = action.name) else it }
            is DispatchAction.OnOrderClick -> choice.update { it.copy(order = action.order) }
            DispatchAction.OnLaunchClick -> {
                val s = _state.value
                if (!s.canLaunch || s.isLaunching) return
                if (s.stormWarning) _state.update { it.copy(confirmLaunch = true) } else launchShuttle(confirmed = false)
            }
            DispatchAction.OnConfirmLaunch -> launchShuttle(confirmed = true)
            DispatchAction.OnDismissConfirm -> _state.update { it.copy(confirmLaunch = false) }
            DispatchAction.OnErrorShown -> _state.update { it.copy(error = null) }
        }
    }

    private fun toggle(name: String) {
        val member = _state.value.crew.firstOrNull { it.name == name } ?: return
        choice.update { c ->
            when {
                name in c.selected -> c.copy(selected = c.selected - name, leader = c.leader.takeIf { it != name })
                member.unavailable != null || c.selected.size >= MAX_CREW -> c
                else -> c.copy(selected = c.selected + name)
            }
        }
    }

    private fun launchShuttle(confirmed: Boolean) {
        val s = _state.value
        val c = choice.value
        val leader = s.crew.firstOrNull { it.isLeader }?.name ?: return
        val order = c.order ?: return
        _state.update { it.copy(isLaunching = true, confirmLaunch = false) }
        viewModelScope.launch {
            when (val result = repository.launch(planetId, c.selected, leader, order, confirmed)) {
                is Result.Success -> {
                    _state.update { it.copy(isLaunching = false) }
                    sound.play(SoundEffect.LAUNCH)
                    _events.send(DispatchEvent.Launched)
                }
                is Result.Error -> {
                    val reason = (result.error as? GameActionError.Refused)?.reason
                    if (reason is GameError.Storm && reason.reason is StormWarningError.NeedsConfirmation) {
                        _state.update { it.copy(isLaunching = false, confirmLaunch = true) }
                    } else {
                        _state.update { it.copy(isLaunching = false, error = result.error.toUiText()) }
                    }
                }
            }
        }
    }

    private companion object {
        const val MAX_CREW = 3
    }
}

/** A refused launch, in words (GDD v1.5 F37). */
internal fun GameActionError.toUiText(): UiText = UiText.Resource(
    when ((this as? GameActionError.Refused)?.reason) {
        GameError.RunOver -> Res.string.scan_run_over
        GameError.NoShuttleFree -> Res.string.dispatch_error_no_shuttle
        GameError.CrewInDistrust -> Res.string.dispatch_error_distrust
        is GameError.CrewUnavailable -> Res.string.dispatch_error_crew
        is GameError.PlanetVisited, is GameError.PlanetNotOffered -> Res.string.dispatch_error_planet
        else -> Res.string.dispatch_error
    }
)
