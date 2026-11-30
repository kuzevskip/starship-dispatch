package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.OnboardingStatusDataSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val onboardingStatus: OnboardingStatusDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    private val _events = Channel<OnboardingEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.OnNextClick -> _state.update {
                it.copy(page = (it.page + 1).coerceAtMost(it.pageCount - 1))
            }
            is OnboardingAction.OnPageSettled -> _state.update {
                it.copy(page = action.page.coerceIn(0, it.pageCount - 1))
            }
            OnboardingAction.OnSkipClick, OnboardingAction.OnTakeCommandClick -> finish()
        }
    }

    /**
     * Saves the "seen" flag, then leaves. If saving fails the player still goes on: onboarding would only show
     * again next launch, which is better than keeping them here.
     */
    private fun finish() {
        if (_state.value.isFinishing) return
        _state.update { it.copy(isFinishing = true) }
        viewModelScope.launch {
            onboardingStatus.markCompleted()
            _events.send(OnboardingEvent.Finished)
        }
    }
}
