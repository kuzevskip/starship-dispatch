package com.pumpkincoding.starshipdispatch.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundSettingsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starshipdispatch.feature.settings.presentation.generated.resources.Res
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_failed

/**
 * Settings (GDD v1.5 2.3). Sound effects on or off. Replay onboarding is plain navigation; abandoning the run asks "This ends the run."
 * first, then discards the run and sends the player to the Bridge.
 */
class SettingsViewModel(
    private val repository: GameRepository,
    private val soundSettings: SoundSettingsDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()

    private val _events = Channel<SettingsEvent>()
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.refresh()   // loads a saved run the first time
            repository.run.collect { run -> _state.update { it.copy(hasRun = run != null) } }
        }
        viewModelScope.launch {
            soundSettings.observeEnabled().collect { on -> _state.update { it.copy(soundOn = on) } }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.OnSoundToggle -> {
                val on = !_state.value.soundOn
                viewModelScope.launch { soundSettings.setEnabled(on) }
            }
            SettingsAction.OnAbandonClick -> _state.update {
                if (it.hasRun && !it.isAbandoning) it.copy(isConfirmingAbandon = true, error = null) else it
            }
            SettingsAction.OnAbandonDismiss -> _state.update { it.copy(isConfirmingAbandon = false) }
            SettingsAction.OnAbandonConfirm -> abandon()
        }
    }

    private fun abandon() {
        val current = _state.value
        if (!current.isConfirmingAbandon || current.isAbandoning) return
        _state.update { it.copy(isConfirmingAbandon = false, isAbandoning = true) }
        viewModelScope.launch {
            when (repository.abandon()) {
                is Result.Success -> {
                    _state.update { it.copy(isAbandoning = false) }
                    _events.send(SettingsEvent.RunAbandoned)
                }
                is Result.Error -> _state.update {
                    it.copy(isAbandoning = false, error = UiText.Resource(Res.string.settings_abandon_failed))
                }
            }
        }
    }
}
