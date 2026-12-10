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
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundPlayer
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

/** How long the jump animation plays; the Haven fanfare waits for it. */
const val JUMP_ANIMATION_MILLIS = 3400L

/** The storm alarm sounds when the storm comes within this many ship seconds (the bar also turns red). */
const val STORM_WARNING_SECONDS = 3600L

/**
 * The Bridge (GDD 2.3): the run's status, with countdowns that tick every second from the clock. The repository is
 * only asked to bring the run up to date when a shuttle is due, so the run isn't saved every second.
 * Sounds: a shuttle home, the storm within the hour, a launch, the jump, and the run's end.
 */
class BridgeViewModel(
    private val repository: GameRepository,
    private val clock: GameClock,
    private val settings: GameSettings = GameSettings(),
    ticks: Flow<Unit> = everySecond(),
    private val sound: SoundPlayer = SoundPlayer.Silent,
) : ViewModel() {

    private val _state = MutableStateFlow(BridgeState())
    val state = _state.asStateFlow()

    private var run: RunState? = null
    private var end: RunEnd? = null
    /** A jump has been asked for and its animation hasn't finished: the end-of-run sound waits for it. */
    private var jumpInProgress = false

    init {
        viewModelScope.launch {
            repository.refresh()
            repository.run.collect { r ->
                val before = run
                val endBefore = end
                run = r
                end = if (r == null) null else repository.end()
                if (before != null && r != null) playChanges(before, r, endBefore, end)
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
            BridgeAction.OnNewRunClick -> perform(onSuccess = { sound.play(SoundEffect.CLICK) }) { repository.newRun() }
            is BridgeAction.OnTutorialClick -> perform(onSuccess = { sound.play(SoundEffect.LAUNCH) }) { repository.launchTutorial(action.mission) }
            is BridgeAction.OnRecallClick -> perform(onSuccess = { sound.play(SoundEffect.CLICK) }) { repository.recall(action.missionId) }
            BridgeAction.OnRestClick -> perform(
                onNeedsConfirmation = { _state.update { it.copy(confirmRest = true) } },
                onSuccess = { sound.play(SoundEffect.CLICK) },
            ) {
                repository.rest(confirmed = false)
            }
            BridgeAction.OnConfirmRest -> {
                _state.update { it.copy(confirmRest = false) }
                perform(onSuccess = { sound.play(SoundEffect.CLICK) }) { repository.rest(confirmed = true) }
            }
            BridgeAction.OnDismissConfirm -> _state.update { it.copy(confirmRest = false) }
            BridgeAction.OnJumpClick -> {
                if (_state.value.isBusy) return
                jumpInProgress = true
                val to = (run?.clock?.sector ?: return) + 1
                perform(
                    onSuccess = {
                        sound.play(SoundEffect.JUMP)
                        _state.update { it.copy(jumpingTo = to) }
                    },
                    onFailure = { jumpInProgress = false },
                ) { repository.jump() }
            }
            BridgeAction.OnJumpAnimationDone -> {
                jumpInProgress = false
                _state.update { it.copy(jumpingTo = null) }
            }
            BridgeAction.OnErrorShown -> _state.update { it.copy(error = null) }
            BridgeAction.OnFiledShown -> _state.update { it.copy(filed = null) }
            BridgeAction.OnUpgradesClick -> _state.update { it.copy(showUpgrades = true) }
            BridgeAction.OnDismissUpgrades -> _state.update { it.copy(showUpgrades = false) }
            is BridgeAction.OnBuyUpgrade -> perform(onSuccess = { sound.play(SoundEffect.UPGRADE) }) { repository.buyUpgrade(action.upgrade) }
        }
    }

    private fun render() {
        val r = run
        val stormBefore = _state.value.storm
        _state.update { s ->
            if (r == null) s.copy(isLoading = false, noRun = true) else s.derive(r, clock.nowEpochMillis(), settings.timeScale, end)
        }
        val stormNow = _state.value.storm
        if (stormBefore is StormUi.Approaching && stormNow is StormUi.Approaching &&
            stormBefore.secondsLeft >= STORM_WARNING_SECONDS && stormNow.secondsLeft < STORM_WARNING_SECONDS
        ) {
            sound.play(SoundEffect.STORM_WARNING)
        }
    }

    /** Sounds for what changed in the run by itself: a shuttle home, the run ending. */
    private fun playChanges(before: RunState, now: RunState, endBefore: RunEnd?, endNow: RunEnd?) {
        val newReports = now.reports.map { it.missionId } - before.reports.map { it.missionId }.toSet()
        if (endBefore == null && endNow != null) {
            val effect = if (endNow is RunEnd.Won) SoundEffect.WIN else SoundEffect.LOSS
            if (jumpInProgress) {
                viewModelScope.launch {
                    delay(JUMP_ANIMATION_MILLIS)
                    sound.play(effect)
                }
            } else {
                sound.play(effect)
            }
        } else if (newReports.isNotEmpty()) {
            sound.play(SoundEffect.SHUTTLE_HOME)
        }
        // A report that left the list was filed (collected): say what it brought back.
        val nowIds = now.reports.map { it.missionId }.toSet()
        before.reports.lastOrNull { it.missionId !in nowIds }?.let { filed ->
            _state.update { it.copy(filed = filed.report.cargo) }
        }
    }

    private fun perform(
        onNeedsConfirmation: (() -> Unit)? = null,
        onSuccess: () -> Unit = {},
        onFailure: () -> Unit = {},
        action: suspend () -> EmptyResult<GameActionError>,
    ) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = action()
            _state.update { it.copy(isBusy = false) }
            if (result is Result.Success) onSuccess()
            if (result is Result.Error) {
                onFailure()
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
