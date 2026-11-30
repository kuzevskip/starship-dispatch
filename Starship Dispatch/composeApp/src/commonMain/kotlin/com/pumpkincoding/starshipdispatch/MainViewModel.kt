package com.pumpkincoding.starshipdispatch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.OnboardingStatusDataSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainState(
    /** True until the onboarding flag is read; the Android system splash stays up until then. */
    val isCheckingOnboarding: Boolean = true,
    val showOnboarding: Boolean = false,
    /** True once the splash has been up long enough to read the game's name (GDD v1.5 2.2). */
    val splashTimeIsUp: Boolean = false,
) {
    /** The splash shows until the start screen is known and its minimum time has passed. */
    val isSplashShowing: Boolean get() = isCheckingOnboarding || !splashTimeIsUp
}

/**
 * Decides the start screen once per launch: onboarding on first launch, otherwise the Bridge (GDD 2.2, 2.3). The
 * splash, with the game's name, stays up for at least [splashMillis] (GDD v1.5 2.2: 1.5 seconds).
 */
class MainViewModel(
    private val onboardingStatus: OnboardingStatusDataSource,
    private val splashMillis: Long = SPLASH_MILLIS,
) : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Read once: finishing onboarding later must not swap the start destination under the player.
            val completed = onboardingStatus.observeCompleted().first()
            _state.update { it.copy(isCheckingOnboarding = false, showOnboarding = !completed) }
        }
        viewModelScope.launch {
            delay(splashMillis)
            _state.update { it.copy(splashTimeIsUp = true) }
        }
    }

    companion object {
        const val SPLASH_MILLIS = 1_500L
    }
}
