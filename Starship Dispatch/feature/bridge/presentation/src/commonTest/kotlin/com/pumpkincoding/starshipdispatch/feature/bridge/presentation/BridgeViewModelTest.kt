package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TimeSkipError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors:
 *  - no run: New run starts one
 *  - the tutorial: the next mission to launch, then "read the report first", then gone
 *  - countdowns move with the clock only while a shuttle is out, and a due shuttle makes the repository catch up
 *  - "returning early" appears once the crew turn back, and Recall then disappears
 *  - Rest that would end the run asks first; another failure shows an error
 *  - a run that's over shows how it ended and no tutorial
 */
class BridgeViewModelTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })

    private val clock = TestClock()
    private val ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: GameRepository) = BridgeViewModel(repo, clock, ticks = ticks)
    private fun tick(seconds: Long) { clock.now += seconds * 1000; ticks.tryEmit(Unit) }

    @Test
    fun withoutARunNewRunStartsOne() {
        val repo = SessionRepository(session, null, clock)
        val vm = vm(repo)
        assertThat(vm.state.value.noRun).isTrue()
        vm.onAction(BridgeAction.OnNewRunClick)
        assertThat(vm.state.value.noRun).isFalse()
        assertThat(vm.state.value.tutorial).isEqualTo(TutorialStepUi(TutorialMission.FIRST, waitingForReport = false))
        assertThat(vm.state.value.storm).isEqualTo(StormUi.HoldingForTutorial)
    }

    @Test
    fun theTutorialStepsAndTheCountdownFollowTheClock() = runTest {
        val repo = SessionRepository(session, session.newRun(1, 0), clock)
        val vm = vm(repo)
        vm.onAction(BridgeAction.OnTutorialClick(TutorialMission.FIRST))
        val shuttle = vm.state.value.shuttles.single()
        assertThat(shuttle.secondsLeft).isEqualTo(150L)
        assertThat(shuttle.canRecall).isFalse()   // locked in the tutorial (A.9)
        assertThat(vm.state.value.tutorial).isEqualTo(TutorialStepUi(null, waitingForReport = false))
        tick(100)
        assertThat(vm.state.value.shuttles.single().secondsLeft).isEqualTo(50L)
        val before = repo.refreshes
        tick(50)                                  // due: the repository catches up and the report waits
        assertThat(repo.refreshes > before).isTrue()
        assertThat(vm.state.value.shuttles.isEmpty()).isTrue()
        assertThat(vm.state.value.reports.single().missionId).isEqualTo("m-1")
        assertThat(vm.state.value.tutorial).isEqualTo(TutorialStepUi(null, waitingForReport = true))
        repo.collect("m-1")
        assertThat(vm.state.value.tutorial).isEqualTo(TutorialStepUi(TutorialMission.SECOND, waitingForReport = false))
        vm.onAction(BridgeAction.OnTutorialClick(TutorialMission.SECOND))
        tick(150)                                 // mission 2's report waits: the card names mission 2, not 1
        assertThat(vm.state.value.tutorial).isEqualTo(TutorialStepUi(null, waitingForReport = true, reportNumber = 2))
    }

    @Test
    fun withNoShuttleOutTheStormHoldsAndNothingCountsDown() {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        clock.now = 210_000
        val vm = vm(SessionRepository(session, s, clock))
        val storm = vm.state.value.storm
        assertThat(storm).isInstanceOf(StormUi.Approaching::class)
        storm as StormUi.Approaching
        assertThat(storm.holding).isTrue()
        tick(600)
        assertThat(vm.state.value.storm).isEqualTo(storm)
        assertThat(vm.state.value.tutorial).isNull()
        assertThat(vm.state.value.restEnabled).isFalse()   // nobody injured
        assertThat(vm.state.value.jumpEnabled).isFalse()   // 30 fuel of 125
    }

    @Test
    fun aShuttleReturningEarlySaysSoAndCantBeRecalled() {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data   // Okafor aborts: turns back at 30 s
        clock.now = 150_000
        val vm = vm(SessionRepository(session, s, clock))
        assertThat(vm.state.value.shuttles.single().returningEarly).isFalse()
        tick(30)
        assertThat(vm.state.value.shuttles.single().returningEarly).isTrue()
        assertThat(vm.state.value.shuttles.single().canRecall).isFalse()
    }

    @Test
    fun aRestThatWouldEndTheRunAsksFirst() {
        val repo = SessionRepository(session, session.newRun(1, 0), clock)
        repo.restResults.add(Result.Error(GameActionError.Refused(GameError.TimeSkip(TimeSkipError.NeedsConfirmation))))
        val vm = vm(repo)
        vm.onAction(BridgeAction.OnRestClick)
        assertThat(vm.state.value.confirmRest).isTrue()
        vm.onAction(BridgeAction.OnDismissConfirm)
        assertThat(vm.state.value.confirmRest).isFalse()
        vm.onAction(BridgeAction.OnRestClick)                 // the session refuses: nobody injured, tutorial
        assertThat(vm.state.value.error).isNotNull()
        vm.onAction(BridgeAction.OnErrorShown)
        assertThat(vm.state.value.error).isNull()
    }

    @Test
    fun aRunThatsOverShowsHowItEnded() {
        val lost = session.newRun(1, 0).let { it.copy(crew = emptyList(), crewLost = it.crew.map { r -> r.member.name }, injuries = emptyMap()) }
        val vm = vm(SessionRepository(session, lost, clock))
        val end = vm.state.value.end
        assertThat(end).isNotNull()
        assertThat(end!!.won).isFalse()
        assertThat(vm.state.value.tutorial).isNull()
        assertThat(vm.state.value.restEnabled).isFalse()
    }
}
