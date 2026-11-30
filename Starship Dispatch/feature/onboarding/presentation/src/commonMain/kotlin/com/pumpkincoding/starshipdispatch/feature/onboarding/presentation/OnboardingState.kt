package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

data class OnboardingState(
    val page: Int = 0,
    val pageCount: Int = OnboardingPages.size,
    /** True while the "seen" flag is being saved, so Take command / Skip can't fire twice. */
    val isFinishing: Boolean = false,
) {
    val isLastPage: Boolean get() = page == pageCount - 1
}

sealed interface OnboardingAction {
    data object OnNextClick : OnboardingAction
    data object OnSkipClick : OnboardingAction
    data object OnTakeCommandClick : OnboardingAction
    /** The player swiped the pager to another page. */
    data class OnPageSettled(val page: Int) : OnboardingAction
}

sealed interface OnboardingEvent {
    /** The flag is saved (or saving failed); leave onboarding (for the Bridge, or back to Settings after a replay). */
    data object Finished : OnboardingEvent
}
