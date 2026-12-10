package com.pumpkincoding.starshipdispatch.feature.settings.presentation

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundSettingsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors for SettingsViewModel (GDD v1.5 2.3 Settings):
 *  - a saved run that isn't loaded yet must still count (refresh on open), and no run means nothing to abandon
 *  - abandon only after "This ends the run.": the click opens it, Cancel closes it with the run kept
 *  - confirming twice (double tap) abandons once; a click while abandoning doesn't reopen the dialog
 *  - a confirm without the dialog open (stale action) does nothing
 *  - storage failure: the run is kept, an error shows, no navigation; a retry can still succeed
 *  - success: one RunAbandoned event, and the screen follows the run going away
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val aRun: RunState = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" }).newRun(seed = 1, nowEpochMillis = 0)

    /** A repository whose saved run appears only after [refresh], like the real one on first use. */
    private class FakeRepository(private val saved: RunState?) : GameRepository {
        override val run = MutableStateFlow<RunState?>(null)
        var refreshes = 0
        var abandonCalls = 0
        val abandonResults = ArrayDeque<EmptyResult<GameActionError>>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun refresh(): EmptyResult<GameActionError> {
            refreshes++
            if (refreshes == 1) run.value = saved
            return Result.Success(Unit)
        }
        override suspend fun abandon(): EmptyResult<GameActionError> {
            abandonCalls++
            gate?.await()
            return (abandonResults.removeFirstOrNull() ?: Result.Success(Unit)).also { if (it is Result.Success) run.value = null }
        }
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
    }

    private class FakeSoundSettings : SoundSettingsDataSource {
        val enabled = MutableStateFlow(true)
        override fun observeEnabled() = enabled
        override suspend fun setEnabled(enabled: Boolean): EmptyResult<DataError.Local> {
            this.enabled.value = enabled
            return Result.Success(Unit)
        }
    }

    private val sound = FakeSoundSettings()

    private val storageError: EmptyResult<GameActionError> = Result.Error(GameActionError.Storage(DataError.Local.UNKNOWN))

    @Test
    fun aSavedRunCountsOnceLoadedAndNoRunMeansNothingToAbandon() {
        val withRun = SettingsViewModel(FakeRepository(aRun), sound)
        assertThat(withRun.state.value.hasRun).isTrue()
        val empty = FakeRepository(null)
        val vm = SettingsViewModel(empty, sound)
        assertThat(vm.state.value.hasRun).isFalse()
        vm.onAction(SettingsAction.OnAbandonClick)
        assertThat(vm.state.value.isConfirmingAbandon).isFalse()
        vm.onAction(SettingsAction.OnAbandonConfirm)
        assertThat(empty.abandonCalls).isEqualTo(0)
    }

    @Test
    fun abandoningAsksFirstAndCancelKeepsTheRun() {
        val repo = FakeRepository(aRun)
        val vm = SettingsViewModel(repo, sound)
        vm.onAction(SettingsAction.OnAbandonClick)
        assertThat(vm.state.value.isConfirmingAbandon).isTrue()
        assertThat(repo.abandonCalls).isEqualTo(0)
        vm.onAction(SettingsAction.OnAbandonDismiss)
        assertThat(vm.state.value.isConfirmingAbandon).isFalse()
        assertThat(repo.run.value).isEqualTo(aRun)
        vm.onAction(SettingsAction.OnAbandonConfirm)   // a stale confirm after Cancel
        assertThat(repo.abandonCalls).isEqualTo(0)
    }

    @Test
    fun confirmingAbandonsOnceAndLeavesForTheBridge() = runTest {
        val repo = FakeRepository(aRun)
        val vm = SettingsViewModel(repo, sound)
        vm.events.test {
            vm.onAction(SettingsAction.OnAbandonClick)
            vm.onAction(SettingsAction.OnAbandonConfirm)
            vm.onAction(SettingsAction.OnAbandonConfirm)   // double tap
            assertThat(awaitItem()).isEqualTo(SettingsEvent.RunAbandoned)
            expectNoEvents()
        }
        assertThat(repo.abandonCalls).isEqualTo(1)
        assertThat(vm.state.value.hasRun).isFalse()
        assertThat(vm.state.value.isAbandoning).isFalse()
    }

    @Test
    fun whileAbandoningTheDialogDoesNotReopen() {
        val repo = FakeRepository(aRun).apply { gate = CompletableDeferred() }
        val vm = SettingsViewModel(repo, sound)
        vm.onAction(SettingsAction.OnAbandonClick)
        vm.onAction(SettingsAction.OnAbandonConfirm)
        assertThat(vm.state.value.isAbandoning).isTrue()
        vm.onAction(SettingsAction.OnAbandonClick)
        assertThat(vm.state.value.isConfirmingAbandon).isFalse()
        repo.gate!!.complete(Unit)
        assertThat(vm.state.value.isAbandoning).isFalse()
        assertThat(repo.abandonCalls).isEqualTo(1)
    }

    @Test
    fun aStorageFailureKeepsTheRunShowsAnErrorAndARetryWorks() = runTest {
        val repo = FakeRepository(aRun).apply { abandonResults += storageError }
        val vm = SettingsViewModel(repo, sound)
        vm.events.test {
            vm.onAction(SettingsAction.OnAbandonClick)
            vm.onAction(SettingsAction.OnAbandonConfirm)
            expectNoEvents()
            assertThat(vm.state.value.error).isNotNull()
            assertThat(vm.state.value.hasRun).isTrue()
            vm.onAction(SettingsAction.OnAbandonClick)   // opening the dialog again clears the error
            assertThat(vm.state.value.error).isNull()
            vm.onAction(SettingsAction.OnAbandonConfirm)
            assertThat(awaitItem()).isEqualTo(SettingsEvent.RunAbandoned)
        }
        assertThat(repo.abandonCalls).isEqualTo(2)
    }

    @Test
    fun theSoundSwitchFollowsTheSavedSettingAndTogglesIt() {
        val vm = SettingsViewModel(FakeRepository(aRun), sound)
        assertThat(vm.state.value.soundOn).isTrue()
        vm.onAction(SettingsAction.OnSoundToggle)
        assertThat(sound.enabled.value).isFalse()
        assertThat(vm.state.value.soundOn).isFalse()
        vm.onAction(SettingsAction.OnSoundToggle)
        assertThat(vm.state.value.soundOn).isTrue()
    }
}
