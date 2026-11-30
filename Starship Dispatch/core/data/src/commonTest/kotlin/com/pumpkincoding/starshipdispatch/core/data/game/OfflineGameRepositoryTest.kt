package com.pumpkincoding.starshipdispatch.core.data.game

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.data.content.BundledGameContentDataSource
import com.pumpkincoding.starshipdispatch.core.data.content.BundledMemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.core.domain.game.RunLocalDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialLaunchError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/*
 * Break vectors:
 *  - nothing to act on before the first run; a refresh with no run is fine
 *  - a run survives the app closing: a second repository on the same storage picks it up and catches up
 *  - time passes between launches: a shuttle out when the app closed is home on the next refresh
 *  - a refused action changes nothing but still saves the time update
 *  - storage and content failures are reported, not thrown
 *  - a debug time scale speeds ship time up
 */
class OfflineGameRepositoryTest {

    private class FakeRuns : RunLocalDataSource {
        var saved: RunState? = null
        var failLoad = false
        var failSave = false
        var failClear = false
        override suspend fun load(): Result<RunState?, DataError.Local> =
            if (failLoad) Result.Error(DataError.Local.UNKNOWN) else Result.Success(saved)
        override suspend fun save(state: RunState): EmptyResult<DataError.Local> =
            if (failSave) Result.Error(DataError.Local.DISK_FULL) else Result.Success(Unit).also { saved = state }
        override suspend fun clear(): EmptyResult<DataError.Local> =
            if (failClear) Result.Error(DataError.Local.UNKNOWN) else Result.Success(Unit).also { saved = null }
    }

    private class FakeClock(var now: Long = 1_000_000_000L) : GameClock {
        override fun nowEpochMillis(): Long = now
        fun advanceSeconds(seconds: Long) { now += seconds * 1000 }
    }

    private val runs = FakeRuns()
    private val clock = FakeClock()

    private fun repository(settings: GameSettings = GameSettings(), store: FakeRuns = runs) = OfflineGameRepository(
        runs = store,
        content = BundledGameContentDataSource(),
        memoryLines = BundledMemoryLinesDataSource(),
        clock = clock,
        settings = settings,
        seeds = { 7L },
    )

    private fun EmptyResult<GameActionError>.error(): GameActionError? = (this as? Result.Error)?.error

    @Test
    fun beforeTheFirstRunThereIsNothingToActOn() = runTest {
        val repo = repository()
        assertThat(repo.refresh().error()).isNull()
        assertThat(repo.run.value).isNull()
        assertThat(repo.launchTutorial(TutorialMission.FIRST).error()).isEqualTo(GameActionError.NoRun)
        assertThat(repo.end()).isNull()
    }

    @Test
    fun aNewRunIsSavedAndPublished() = runTest {
        val repo = repository()
        assertThat(repo.newRun().error()).isNull()
        val run = repo.run.value
        assertThat(run).isNotNull()
        assertThat(runs.saved).isEqualTo(run)
        assertThat(run!!.planets.size).isEqualTo(4)
    }

    @Test
    fun aShuttleOutWhenTheAppClosedIsHomeWhenItOpensAgain() = runTest {
        repository().apply {
            newRun()
            launchTutorial(TutorialMission.FIRST)
        }
        clock.advanceSeconds(10 * 60)   // the app was closed for 10 minutes
        val reopened = repository()
        assertThat(reopened.refresh().error()).isNull()
        val run = reopened.run.value!!
        assertThat(run.shuttles.isEmpty()).isTrue()
        assertThat(run.fuel).isEqualTo(30)
        assertThat(run.shipSeconds).isEqualTo(150L)   // ship time ran only while the shuttle was out
        assertThat(runs.saved).isEqualTo(run)
    }

    @Test
    fun theTutorialPlaysThroughTheRepository() = runTest {
        val repo = repository()
        repo.newRun()
        repo.launchTutorial(TutorialMission.FIRST)
        clock.advanceSeconds(150)
        assertThat(repo.collect("m-1").error()).isNull()
        repo.launchTutorial(TutorialMission.SECOND)
        clock.advanceSeconds(60)
        repo.refresh()
        val report = repo.run.value!!.reports.single().report
        assertThat(report.hazards.single().votes.first { it.crew == "Okafor" }.quote).isEqualTo("Not again. Not like Tomas.")
        repo.collect("m-2")
        assertThat(repo.run.value!!.tutorial.isComplete).isTrue()
    }

    @Test
    fun aRefusedActionChangesNothingButKeepsTheTimeUpdate() = runTest {
        val repo = repository()
        repo.newRun()
        repo.launchTutorial(TutorialMission.FIRST)
        clock.advanceSeconds(30)
        val refused = repo.launch("s1-p1", listOf("Lin"), "Lin", Order.YOUR_CALL)
        assertThat(refused.error()).isEqualTo(GameActionError.Refused(GameError.Tutorial(TutorialLaunchError.SectorPlanetsLocked)))
        assertThat(repo.run.value!!.shipSeconds).isEqualTo(30L)
        assertThat(runs.saved!!.shipSeconds).isEqualTo(30L)
    }

    @Test
    fun anAbandonedRunIsGoneAndDoesNotComeBackOnTheNextLaunch() = runTest {
        val repo = repository()
        repo.newRun()
        repo.launchTutorial(TutorialMission.FIRST)   // even with a shuttle out
        assertThat(repo.abandon().error()).isNull()
        assertThat(repo.run.value).isNull()
        assertThat(runs.saved).isNull()
        assertThat(repo.refresh().error()).isNull()   // refreshing doesn't reload it
        assertThat(repo.run.value).isNull()
        val reopened = repository()
        reopened.refresh()
        assertThat(reopened.run.value).isNull()
        assertThat(repo.launchTutorial(TutorialMission.FIRST).error()).isEqualTo(GameActionError.NoRun)
    }

    @Test
    fun abandoningBeforeTheRunIsLoadedStillRemovesTheSavedRun() = runTest {
        repository().newRun()
        val reopened = repository()   // abandon is the first thing this instance does
        assertThat(reopened.abandon().error()).isNull()
        assertThat(runs.saved).isNull()
        assertThat(reopened.run.value).isNull()
    }

    @Test
    fun aRunThatCannotBeRemovedIsKept() = runTest {
        val repo = repository()
        repo.newRun()
        val before = repo.run.value
        runs.failClear = true
        assertThat(repo.abandon().error()).isEqualTo(GameActionError.Storage(DataError.Local.UNKNOWN))
        assertThat(repo.run.value).isEqualTo(before)
        assertThat(runs.saved).isEqualTo(before)
    }

    @Test
    fun aNewRunAfterAbandoningStartsFresh() = runTest {
        val repo = repository()
        repo.newRun()
        repo.launchTutorial(TutorialMission.FIRST)
        repo.abandon()
        assertThat(repo.newRun().error()).isNull()
        val run = repo.run.value!!
        assertThat(run.shuttles.isEmpty()).isTrue()
        assertThat(run.missionsLaunched).isEqualTo(0)
    }

    @Test
    fun storageFailuresAreReported() = runTest {
        runs.failLoad = true
        assertThat(repository().refresh().error()).isEqualTo(GameActionError.Storage(DataError.Local.UNKNOWN))
        runs.failLoad = false
        runs.failSave = true
        assertThat(repository().newRun().error()).isEqualTo(GameActionError.Storage(DataError.Local.DISK_FULL))
    }

    @Test
    fun brokenCrewLinesAreReportedAsAContentError() = runTest {
        val repo = OfflineGameRepository(runs, BundledGameContentDataSource(crewLinesJson = "{}"), BundledMemoryLinesDataSource(), clock)
        assertThat(repo.newRun().error()).isNotNull().isInstanceOf(GameActionError.Content::class)
    }

    @Test
    fun aDebugTimeScaleSpeedsShipTimeUp() = runTest {
        val repo = repository(GameSettings(timeScale = 60))
        repo.newRun()
        repo.launchTutorial(TutorialMission.FIRST)
        clock.advanceSeconds(3)   // 180 ship seconds: mission 1 (150 s) is home
        repo.refresh()
        assertThat(repo.run.value!!.fuel).isEqualTo(30)
    }

    @Test
    fun theBundledContentLoads() = runTest {
        val content = BundledGameContentDataSource()
        assertThat(content.crewLines()).isInstanceOf(Result.Success::class)
        assertThat(content.hazardText()).isInstanceOf(Result.Success::class)
        assertThat(content.sectorEvents()).isInstanceOf(Result.Success::class)
    }
}
