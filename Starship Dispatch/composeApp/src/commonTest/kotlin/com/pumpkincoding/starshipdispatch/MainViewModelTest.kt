package com.pumpkincoding.starshipdispatch

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.OnboardingStatusDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors for MainViewModel (the start screen):
 *  - before the flag is read: still checking (the Android splash stays up), no onboarding decision yet
 *  - first launch: onboarding; later launches: straight to the Bridge
 *  - the flag changing after the first read (onboarding just finished) must not change the start screen
 *  - the splash (GDD v1.5 2.2) stays at least 1.5 s even when the flag is read at once, and longer when reading is
 *    slow; one millisecond short isn't enough
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    private fun passTime(millis: Long) {
        dispatcher.scheduler.advanceTimeBy(millis)
        dispatcher.scheduler.runCurrent()
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeOnboardingStatus : OnboardingStatusDataSource {
        val completed = MutableSharedFlow<Boolean>(replay = 1)
        override fun observeCompleted(): Flow<Boolean> = completed
        override suspend fun markCompleted(): EmptyResult<DataError.Local> = Result.Success(Unit)
    }

    @Test
    fun keepsCheckingUntilTheFlagIsRead() {
        val vm = MainViewModel(FakeOnboardingStatus())
        assertThat(vm.state.value).isEqualTo(MainState(isCheckingOnboarding = true, showOnboarding = false))
    }

    @Test
    fun firstLaunchShowsOnboardingAndLaterLaunchesDoNot() {
        listOf(false to true, true to false).forEach { (seen, showOnboarding) ->
            val status = FakeOnboardingStatus().apply { completed.tryEmit(seen) }
            val vm = MainViewModel(status)
            assertThat(vm.state.value, name = "seen=$seen")
                .isEqualTo(MainState(isCheckingOnboarding = false, showOnboarding = showOnboarding, splashTimeIsUp = false))
        }
    }

    @Test
    fun finishingOnboardingDoesNotChangeTheStartScreenAfterwards() {
        val status = FakeOnboardingStatus().apply { completed.tryEmit(false) }
        val vm = MainViewModel(status)
        status.completed.tryEmit(true)
        assertThat(vm.state.value.showOnboarding).isEqualTo(true)
    }

    @Test
    fun splashStaysForItsMinimumTimeEvenWhenTheFlagIsReadAtOnce() {
        val vm = MainViewModel(FakeOnboardingStatus().apply { completed.tryEmit(true) })
        assertThat(vm.state.value.isSplashShowing).isTrue()
        passTime(MainViewModel.SPLASH_MILLIS - 1)
        assertThat(vm.state.value.isSplashShowing).isTrue()
        passTime(1)
        assertThat(vm.state.value.isSplashShowing).isFalse()
    }

    @Test
    fun splashWaitsForASlowFlagAfterItsMinimumTime() {
        val status = FakeOnboardingStatus()
        val vm = MainViewModel(status)
        passTime(MainViewModel.SPLASH_MILLIS * 3)
        assertThat(vm.state.value.isSplashShowing).isTrue()
        status.completed.tryEmit(false)
        assertThat(vm.state.value).isEqualTo(MainState(isCheckingOnboarding = false, showOnboarding = true, splashTimeIsUp = true))
        assertThat(vm.state.value.isSplashShowing).isFalse()
    }
}
