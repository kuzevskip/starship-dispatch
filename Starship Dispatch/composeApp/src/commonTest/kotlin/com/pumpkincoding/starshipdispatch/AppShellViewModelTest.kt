package com.pumpkincoding.starshipdispatch

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.PendingReport
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.TipsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors for AppShellViewModel (first-visit tips, the reports badge):
 *  - tips must not start before the seen set is read (or they'd flash for players who've seen them)
 *  - a seen set never starts again; a second screen's tips don't interrupt the first's
 *  - Next walks the steps; Got it on the last, or Skip, marks the set seen, locally at once and in the store
 *  - Show tips again clears the store, so every set starts again
 *  - the badge follows the run's waiting reports, and no run means no badge
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppShellViewModelTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private class FakeTips(initial: Set<String>?) : TipsDataSource {
        val seen = MutableStateFlow(initial)
        var marked = mutableListOf<String>()
        override fun observeSeen() = kotlinx.coroutines.flow.flow { seen.collect { if (it != null) emit(it) } }
        override suspend fun markSeen(id: String): EmptyResult<DataError.Local> {
            marked += id
            seen.value = (seen.value ?: emptySet()) + id
            return Result.Success(Unit)
        }
        override suspend fun resetAll(): EmptyResult<DataError.Local> { seen.value = emptySet(); return Result.Success(Unit) }
    }

    private class FakeRepository(start: RunState?) : GameRepository {
        override val run = MutableStateFlow(start)
        override suspend fun refresh(): EmptyResult<GameActionError> = Result.Success(Unit)
        override suspend fun newRun(): EmptyResult<GameActionError> = Result.Success(Unit)
        override suspend fun launch(planetId: String, crew: List<String>, leader: String, order: Order, confirmed: Boolean) = Result.Success(Unit)
        override suspend fun launchTutorial(mission: TutorialMission) = Result.Success(Unit)
        override suspend fun recall(missionId: String) = Result.Success(Unit)
        override suspend fun collect(missionId: String) = Result.Success(Unit)
        override suspend fun deepScan(confirmed: Boolean) = Result.Success(Unit)
        override suspend fun rest(confirmed: Boolean) = Result.Success(Unit)
        override suspend fun jump() = Result.Success(Unit)
        override suspend fun buyUpgrade(upgrade: Upgrade): EmptyResult<GameActionError> = Result.Success(Unit)
        override suspend fun end(): RunEnd? = null
        override suspend fun abandon(): EmptyResult<GameActionError> = Result.Success(Unit)
    }

    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })

    @Test
    fun tipsWaitForTheSeenSetAndNeverRepeat() {
        val tips = FakeTips(initial = null)
        val vm = AppShellViewModel(tips, FakeRepository(null))
        vm.onAction(AppShellAction.OnTipsReady("bridge"))
        assertThat(vm.state.value.activeTips).isNull()          // not read yet
        tips.seen.value = setOf("scan")
        vm.onAction(AppShellAction.OnTipsReady("scan"))
        assertThat(vm.state.value.activeTips).isNull()          // already seen
        vm.onAction(AppShellAction.OnTipsReady("bridge"))
        assertThat(vm.state.value.activeTips).isEqualTo("bridge")
        vm.onAction(AppShellAction.OnTipsReady("crew"))          // doesn't interrupt
        assertThat(vm.state.value.activeTips).isEqualTo("bridge")
    }

    @Test
    fun nextWalksTheStepsAndTheLastMarksTheSetSeen() {
        val tips = FakeTips(initial = emptySet())
        val vm = AppShellViewModel(tips, FakeRepository(null))
        vm.onAction(AppShellAction.OnTipsReady("bridge"))
        vm.onAction(AppShellAction.OnTipNext(wasLast = false))
        assertThat(vm.state.value.tipStep).isEqualTo(1)
        vm.onAction(AppShellAction.OnTipNext(wasLast = true))
        assertThat(vm.state.value.activeTips).isNull()
        assertThat(vm.state.value.tipStep).isEqualTo(0)
        assertThat(tips.marked).isEqualTo(listOf("bridge"))
        vm.onAction(AppShellAction.OnTipsReady("bridge"))
        assertThat(vm.state.value.activeTips).isNull()
    }

    @Test
    fun skipMarksSeenAndShowTipsAgainBringsThemBack() {
        val tips = FakeTips(initial = emptySet())
        val vm = AppShellViewModel(tips, FakeRepository(null))
        vm.onAction(AppShellAction.OnTipsReady("scan"))
        vm.onAction(AppShellAction.OnSkipTips)
        assertThat(tips.marked).isEqualTo(listOf("scan"))
        vm.onAction(AppShellAction.OnSkipTips)                  // nothing active: nothing more marked
        assertThat(tips.marked).isEqualTo(listOf("scan"))
        vm.onAction(AppShellAction.OnShowTipsAgain)
        vm.onAction(AppShellAction.OnTipsReady("scan"))
        assertThat(vm.state.value.activeTips).isEqualTo("scan")
    }

    @Test
    fun theBadgeCountsWaitingReports() {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = session.tick(s, 150_000)
        val repo = FakeRepository(null)
        val vm = AppShellViewModel(FakeTips(emptySet()), repo)
        assertThat(vm.state.value.reportsWaiting).isEqualTo(0)
        repo.run.value = s
        assertThat(vm.state.value.reportsWaiting).isEqualTo(s.reports.size)
        assertThat(s.reports.size).isEqualTo(1)
        repo.run.value = s.copy(reports = emptyList<PendingReport>())
        assertThat(vm.state.value.reportsWaiting).isEqualTo(0)
    }
}
