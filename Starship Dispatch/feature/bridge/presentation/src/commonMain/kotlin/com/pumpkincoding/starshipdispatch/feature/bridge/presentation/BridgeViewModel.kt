package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TimeSkipError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_error

/** One tick per second, for the countdowns. */
private fun everySecond(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(1000)
    }
}

/**
 * The Bridge (GDD 2.3): the run's status, with countdowns that tick every second from the clock. The repository is
 * only asked to bring the run up to date when a shuttle is due, so the run isn't saved every second.
 */
class BridgeViewModel(
    private val repository: GameRepository,
    private val clock: GameClock,
    private val settings: GameSettings = GameSettings(),
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {

    private val _state = MutableStateFlow(BridgeState())
    val state = _state.asStateFlow()

    private var run: RunState? = null
    private var end: RunEnd? = null

    init {
        viewModelScope.launch {
            repository.refresh()
            repository.run.collect { r ->
                run = r
                end = if (r == null) null else repository.end()
                render()
            }
        }
        viewModelScope.launch {
            ticks.collect {
                render()
                if (_state.value.anyShuttleDue()) repository.refresh()
            }
        }
    }

    fun onAction(action: BridgeAction) {
        when (action) {
            BridgeAction.OnNewRunClick -> perform { repository.newRun() }
            is BridgeAction.OnTutorialClick -> perform { repository.launchTutorial(action.mission) }
            is BridgeAction.OnRecallClick -> perform { repository.recall(action.missionId) }
            BridgeAction.OnRestClick -> perform(onNeedsConfirmation = { _state.update { it.copy(confirmRest = true) } }) {
                repository.rest(confirmed = false)
            }
            BridgeAction.OnConfirmRest -> {
                _state.update { it.copy(confirmRest = false) }
                perform { repository.rest(confirmed = true) }
            }
            BridgeAction.OnDismissConfirm -> _state.update { it.copy(confirmRest = false) }
            BridgeAction.OnJumpClick -> perform { repository.jump() }
            BridgeAction.OnErrorShown -> _state.update { it.copy(error = null) }
        }
    }

    private fun render() {
        val r = run
        _state.update { s ->
            if (r == null) s.copy(isLoading = false, noRun = true) else s.derive(r, clock.nowEpochMillis(), settings.timeScale, end)
        }
    }

    private fun perform(onNeedsConfirmation: (() -> Unit)? = null, action: suspend () -> EmptyResult<GameActionError>) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = action()
            _state.update { it.copy(isBusy = false) }
            if (result is Result.Error) {
                val reason = (result.error as? GameActionError.Refused)?.reason
                if (onNeedsConfirmation != null && reason == GameError.TimeSkip(TimeSkipError.NeedsConfirmation)) {
                    onNeedsConfirmation()
                } else {
                    _state.update { it.copy(error = UiText.Resource(Res.string.bridge_error)) }
                }
            }
        }
    }
}
