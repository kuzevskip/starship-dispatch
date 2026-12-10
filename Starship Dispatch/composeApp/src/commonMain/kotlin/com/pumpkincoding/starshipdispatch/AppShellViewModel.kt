package com.pumpkincoding.starshipdispatch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.TipsDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppShellState(
    /** Tip sets already seen; `null` until read, so no tips show before we know. */
    val seenTips: Set<String>? = null,
    /** The tip set showing now, and its step. */
    val activeTips: String? = null,
    val tipStep: Int = 0,
    /** Reports waiting to be read: the Bridge tab's badge (GDD v1.5 2.3). */
    val reportsWaiting: Int = 0,
)

sealed interface AppShellAction {
    /** The screen with tip set [tipsId] is on screen and its first tip's element is laid out. */
    data class OnTipsReady(val tipsId: String) : AppShellAction
    /** Next, or Got it on the last step ([wasLast]). */
    data class OnTipNext(val wasLast: Boolean) : AppShellAction
    data object OnSkipTips : AppShellAction
    /** Settings: show every screen's tips again. */
    data object OnShowTipsAgain : AppShellAction
}

/**
 * What the app shell shows over every screen: the first-visit spotlight tips (one set per screen, shown once, GDD
 * v1.5 2.2) and the count of reports waiting.
 */
class AppShellViewModel(
    private val tips: TipsDataSource,
    repository: GameRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AppShellState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch { tips.observeSeen().collect { seen -> _state.update { it.copy(seenTips = seen) } } }
        viewModelScope.launch { repository.run.collect { run -> _state.update { it.copy(reportsWaiting = run?.reports?.size ?: 0) } } }
    }

    fun onAction(action: AppShellAction) {
        when (action) {
            is AppShellAction.OnTipsReady -> _state.update { s ->
                val seen = s.seenTips
                if (seen == null || s.activeTips != null || action.tipsId in seen) s else s.copy(activeTips = action.tipsId, tipStep = 0)
            }
            is AppShellAction.OnTipNext -> if (action.wasLast) finish() else _state.update { it.copy(tipStep = it.tipStep + 1) }
            AppShellAction.OnSkipTips -> finish()
            AppShellAction.OnShowTipsAgain -> viewModelScope.launch { tips.resetAll() }
        }
    }

    private fun finish() {
        val id = _state.value.activeTips ?: return
        // Marked seen locally at once, so the same tips can't start again before the store answers.
        _state.update { it.copy(activeTips = null, tipStep = 0, seenTips = (it.seenTips ?: emptySet()) + id) }
        viewModelScope.launch { tips.markSeen(id) }
    }
}
