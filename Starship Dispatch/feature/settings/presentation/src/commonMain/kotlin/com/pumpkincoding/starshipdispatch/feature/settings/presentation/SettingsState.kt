package com.pumpkincoding.starshipdispatch.feature.settings.presentation

import com.pumpkincoding.starshipdispatch.core.presentation.UiText

data class SettingsState(
    /** A run exists, so it can be abandoned. */
    val hasRun: Boolean = false,
    /** Sound effects are on. */
    val soundOn: Boolean = true,
    /** The "This ends the run." confirmation is open. */
    val isConfirmingAbandon: Boolean = false,
    val isAbandoning: Boolean = false,
    val error: UiText? = null,
)

sealed interface SettingsAction {
    data object OnSoundToggle : SettingsAction
    data object OnAbandonClick : SettingsAction
    data object OnAbandonConfirm : SettingsAction
    data object OnAbandonDismiss : SettingsAction
}

sealed interface SettingsEvent {
    /** The run is gone; leave for the Bridge, which offers a new run. */
    data object RunAbandoned : SettingsEvent
}
