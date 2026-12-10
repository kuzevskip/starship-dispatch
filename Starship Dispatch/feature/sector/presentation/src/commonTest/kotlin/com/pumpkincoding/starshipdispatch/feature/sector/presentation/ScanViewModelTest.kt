package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.rules.TimeSkipError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors:
 *  - no run yet: an empty screen pointing to the Bridge, not a crash or a spinner forever
 *  - during the tutorial the planets show but are locked, and Deep Scan says why it's unavailable
 *  - the tutorial card names the right step: launch 1, mission 1 out, report 1 waiting, launch 2; none after
 *  - tapping a locked planet says why, once
 *  - after the tutorial: unlocked, Deep Scan available
 *  - a visited planet is marked
 *  - Deep Scan that would end the run asks first; confirming retries with confirmation; cancelling does nothing
 *  - another failure shows an error once
 *  - a double tap doesn't scan twice
 */
class ScanViewModelTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun newRun(): RunState = session.newRun(seed = 3, nowEpochMillis = 0)

    private fun afterTutorial(): RunState {
        var s = newRun()
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        return s
    }

    @Test
    fun withoutARunTheScreenPointsToTheBridge() {
        val state = ScanViewModel(FakeGameRepository(null)).state.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.noRun).isTrue()
    }

    @Test
    fun duringTheTutorialThePlanetsAreLockedAndDeepScanSaysWhy() {
        val state = ScanViewModel(FakeGameRepository(newRun())).state.value
        assertThat(state.planets.size).isEqualTo(4)
        assertThat(state.locked).isTrue()
        assertThat(state.deepScanEnabled).isFalse()
        assertThat(state.deepScanBlockedReason).isNotNull()
        assertThat(state.sector).isEqualTo(1)
        assertThat(state.tutorialStep).isEqualTo(TutorialStepUi.Launch(1))
    }

    @Test
    fun theTutorialCardFollowsTheMissions() {
        var s = newRun()
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        assertThat(s.tutorialStep()).isEqualTo(TutorialStepUi.Out(1))
        s = session.tick(s, 150_000)
        assertThat(s.tutorialStep()).isEqualTo(TutorialStepUi.Report(1))
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        assertThat(s.tutorialStep()).isEqualTo(TutorialStepUi.Launch(2))
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        assertThat(s.tutorialStep()).isEqualTo(TutorialStepUi.Out(2))
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        assertThat(s.tutorialStep()).isNull()
        assertThat(ScanViewModel(FakeGameRepository(s)).state.value.tutorialStep).isNull()
    }

    @Test
    fun tappingALockedPlanetSaysWhyOnce() {
        val vm = ScanViewModel(FakeGameRepository(newRun()))
        vm.onAction(ScanAction.OnLockedPlanetClick)
        assertThat(vm.state.value.notice).isNotNull()
        vm.onAction(ScanAction.OnNoticeShown)
        assertThat(vm.state.value.notice).isNull()
    }

    @Test
    fun afterTheTutorialThePlanetsAndDeepScanAreAvailable() {
        val run = afterTutorial()
        val state = ScanViewModel(FakeGameRepository(run)).state.value
        assertThat(state.locked).isFalse()
        assertThat(state.deepScanEnabled).isTrue()
        assertThat(state.deepScanBlockedReason).isNull()
        val first = run.planets.first()
        val card = state.planets.first()
        assertThat(card.id).isEqualTo(first.id)
        assertThat(card.danger).isEqualTo(first.generated.planet.danger)
        assertThat(card.firstHazard).isEqualTo(first.generated.firstHazard.category)
        // Every hazard is shown, in order (GDD v1.5 2.5), not only the first.
        assertThat(card.hazards).isEqualTo(first.generated.hazards.map { it.category })
    }

    @Test
    fun aVisitedPlanetIsMarked() {
        val run = afterTutorial().let { r -> r.copy(planets = r.planets.mapIndexed { i, p -> if (i == 0) p.copy(visited = true) else p }) }
        val state = ScanViewModel(FakeGameRepository(run)).state.value
        assertThat(state.planets.map { it.visited }).containsExactly(true, false, false, false)
    }

    @Test
    fun aDeepScanThatWouldEndTheRunAsksFirstAndConfirmingRetries() {
        val repo = FakeGameRepository(afterTutorial())
        repo.deepScanResults.add(Result.Error(GameActionError.Refused(GameError.TimeSkip(TimeSkipError.NeedsConfirmation))))
        val vm = ScanViewModel(repo)
        vm.onAction(ScanAction.OnDeepScanClick)
        assertThat(vm.state.value.confirmDeepScan).isTrue()
        vm.onAction(ScanAction.OnConfirmDeepScan)
        assertThat(repo.deepScanCalls).containsExactly(false, true)
        assertThat(vm.state.value.confirmDeepScan).isFalse()
    }

    @Test
    fun cancellingTheConfirmationDoesNothing() {
        val repo = FakeGameRepository(afterTutorial())
        repo.deepScanResults.add(Result.Error(GameActionError.Refused(GameError.TimeSkip(TimeSkipError.NeedsConfirmation))))
        val vm = ScanViewModel(repo)
        vm.onAction(ScanAction.OnDeepScanClick)
        vm.onAction(ScanAction.OnDismissConfirm)
        assertThat(vm.state.value.confirmDeepScan).isFalse()
        assertThat(repo.deepScanCalls).containsExactly(false)
    }

    @Test
    fun anotherFailureShowsAnErrorOnce() {
        val repo = FakeGameRepository(afterTutorial())
        repo.deepScanResults.add(Result.Error(GameActionError.Storage(DataError.Local.DISK_FULL)))
        val vm = ScanViewModel(repo)
        vm.onAction(ScanAction.OnDeepScanClick)
        assertThat(vm.state.value.error).isNotNull()
        vm.onAction(ScanAction.OnErrorShown)
        assertThat(vm.state.value.error).isNull()
        assertThat(vm.state.value.isScanning).isFalse()
    }
}
