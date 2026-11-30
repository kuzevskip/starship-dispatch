package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

import app.cash.turbine.test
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors for OnboardingViewModel:
 *  - first state: page 1 of 6, not the last
 *  - Next walks to the last page and never past it; a swipe outside 0..5 is clamped
 *  - Skip (any page) and Take command both save the flag once and leave
 *  - a double tap on Take command (or Skip then Take command) saves once and leaves once
 *  - saving fails: the player still leaves (they'd only see onboarding again next launch)
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeOnboardingStatus(var result: EmptyResult<DataError.Local> = Result.Success(Unit)) :
        OnboardingStatusDataSource {
        val completed = MutableStateFlow(false)
        var saves = 0
        override fun observeCompleted(): Flow<Boolean> = completed
        override suspend fun markCompleted(): EmptyResult<DataError.Local> {
            saves++
            if (result is Result.Success) completed.value = true
            return result
        }
    }

    @Test
    fun startsOnTheFirstOfFivePages() {
        val state = OnboardingViewModel(FakeOnboardingStatus()).state.value
        assertThat(state.page).isEqualTo(0)
        assertThat(state.pageCount).isEqualTo(6)
        assertThat(state.isLastPage).isFalse()
    }

    @Test
    fun nextReachesTheLastPageAndStopsThere() {
        val vm = OnboardingViewModel(FakeOnboardingStatus())
        repeat(10) { vm.onAction(OnboardingAction.OnNextClick) }
        assertThat(vm.state.value.page).isEqualTo(5)
        assertThat(vm.state.value.isLastPage).isTrue()
    }

    @Test
    fun aSwipeOutsideThePagesIsClamped() {
        val vm = OnboardingViewModel(FakeOnboardingStatus())
        listOf(-1 to 0, 99 to 5, 2 to 2).forEach { (swiped, expected) ->
            vm.onAction(OnboardingAction.OnPageSettled(swiped))
            assertThat(vm.state.value.page, name = "swiped to $swiped").isEqualTo(expected)
        }
    }

    @Test
    fun skipOnTheFirstPageSavesTheFlagAndLeaves() = runTest {
        val status = FakeOnboardingStatus()
        val vm = OnboardingViewModel(status)
        vm.events.test {
            vm.onAction(OnboardingAction.OnSkipClick)
            assertThat(awaitItem()).isEqualTo(OnboardingEvent.Finished)
        }
        assertThat(status.completed.value).isTrue()
    }

    @Test
    fun takeCommandTappedTwiceSavesOnceAndLeavesOnce() = runTest {
        val status = FakeOnboardingStatus()
        val vm = OnboardingViewModel(status)
        repeat(5) { vm.onAction(OnboardingAction.OnNextClick) }
        vm.events.test {
            vm.onAction(OnboardingAction.OnTakeCommandClick)
            vm.onAction(OnboardingAction.OnTakeCommandClick)
            vm.onAction(OnboardingAction.OnSkipClick)
            assertThat(awaitItem()).isEqualTo(OnboardingEvent.Finished)
            expectNoEvents()
        }
        assertThat(status.saves).isEqualTo(1)
        assertThat(vm.state.value.isFinishing).isTrue()
    }

    @Test
    fun whenSavingFailsThePlayerStillLeaves() = runTest {
        val status = FakeOnboardingStatus(result = Result.Error(DataError.Local.DISK_FULL))
        val vm = OnboardingViewModel(status)
        vm.events.test {
            vm.onAction(OnboardingAction.OnSkipClick)
            assertThat(awaitItem()).isEqualTo(OnboardingEvent.Finished)
        }
        assertThat(status.completed.value).isFalse()
    }
}
