package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.content.ContentError
import com.pumpkincoding.starshipdispatch.core.domain.content.ContentLoader
import com.pumpkincoding.starshipdispatch.core.domain.content.CrewLines
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.HazardText
import com.pumpkincoding.starshipdispatch.core.domain.content.SectorEventsText
import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors:
 *  - the tutorial's cave-in report: Okafor's abort, his quote, Acted against type remembering Tomas, Lin shielded
 *  - the hazard's setup and outcome lines come from the content; without them the report still shows
 *  - a mission with no pending report shows "filed", not a crash
 *  - filing collects the report once and leaves
 */
class ReportViewModelTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> if (m.name == "Okafor" && a == Action.ABORT) "Not again. Not like Tomas." else "${m.name} $a" })
    private val clock = TestClock()

    private class FakeContent(private val hazards: HazardText?) : GameContentDataSource {
        override suspend fun crewLines(): Result<CrewLines, ContentError> = Result.Error(ContentError.Malformed("none"))
        override suspend fun hazardText(): Result<HazardText, ContentError> =
            hazards?.let { Result.Success(it) } ?: Result.Error(ContentError.Malformed("none"))
        override suspend fun sectorEvents(): Result<SectorEventsText, ContentError> = Result.Error(ContentError.Malformed("none"))
    }

    private val caveInText = (ContentLoader.hazardText(
        """{"game": "Starship Dispatch", "contentType": "hazardText", "schemaVersion": 1, "hazards": [
           {"id": "cave_in", "name": "Cave-in", "setup": {"text": "Dust sifts from the ceiling."},
            "passed": {"text": "They got through."}, "failed": {"text": "{crewmate} was hurt."},
            "aborted": {"text": "They backed out of the tunnel."}}]}""",
    ) as Result.Success).data

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    /** The run after tutorial mission 2 (Okafor aborts at the cave-in) is home, its report waiting. */
    private fun repoWithCaveInReport(): SessionRepository {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = session.tick(s, 210_000)
        clock.now = 210_000
        return SessionRepository(session, s, clock)
    }

    @Test
    fun theCaveInReportShowsOkaforActingAgainstTypeRememberingTomas() {
        val state = ReportViewModel("m-2", repoWithCaveInReport(), FakeContent(caveInText)).state.value
        assertThat(state.filed).isFalse()
        assertThat(state.returnedEarly).isTrue()
        val hazard = state.hazards.single()
        assertThat(hazard.name).isEqualTo("Cave-in")
        assertThat(hazard.decision).isEqualTo(Action.ABORT)
        assertThat(hazard.decidedBy).isEqualTo("Okafor")
        assertThat(hazard.result).isEqualTo(HazardResult.ABORTED)
        assertThat(hazard.votes.first { it.crew == "Okafor" }.quote).isEqualTo("Not again. Not like Tomas.")
        assertThat(hazard.tags.first { it.kind == ReportTagKind.ACTED_AGAINST_TYPE }.memoryOf).isEqualTo("Tomas")
        assertThat(hazard.tags.any { it.crew == "Lin" && it.kind == ReportTagKind.SHIELDED }).isTrue()
        assertThat(hazard.setup).isEqualTo("Dust sifts from the ceiling.")
        assertThat(hazard.outcome).isEqualTo("They backed out of the tunnel.")
    }

    @Test
    fun withoutTheHazardTextTheReportStillShows() {
        val hazard = ReportViewModel("m-2", repoWithCaveInReport(), FakeContent(null)).state.value.hazards.single()
        assertThat(hazard.setup == null && hazard.outcome == null).isTrue()
        assertThat(hazard.votes.size).isEqualTo(2)
    }

    @Test
    fun aMissionWithoutAPendingReportShowsFiled() {
        val state = ReportViewModel("m-9", repoWithCaveInReport(), FakeContent(null)).state.value
        assertThat(state.filed).isTrue()
    }

    @Test
    fun filingCollectsTheReportOnceAndLeaves() = runTest {
        val repo = repoWithCaveInReport()
        val vm = ReportViewModel("m-2", repo, FakeContent(null))
        vm.events.test {
            vm.onAction(ReportAction.OnFileClick)
            assertThat(awaitItem()).isEqualTo(ReportEvent.Filed)
        }
        assertThat(repo.collected).containsExactly("m-2")
        assertThat(repo.run.value!!.tutorial.isComplete).isTrue()
    }
}
