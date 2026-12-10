package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.content.ContentError
import com.pumpkincoding.starshipdispatch.core.domain.content.ContentLoader
import com.pumpkincoding.starshipdispatch.core.domain.content.CrewLines
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.HazardText
import com.pumpkincoding.starshipdispatch.core.domain.content.SectorEventsText
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClock
import com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarningAction
import com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarningError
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
 *  - the tutorial isn't done: nothing can launch
 *  - the leader is the highest rank by default, the player's pick once made, and falls back when that pick leaves
 *  - a 4th crew member, a flying one and an injured one can't be picked; picking again un-picks
 *  - a crew member in Distrust with someone picked is blocked, in their own words
 *  - safety appears only once there's a crew and an order
 *  - Launch sends the picks in order, then leaves; a storm warning asks first; a refusal shows an error
 *  - the planet is gone (visited, or another sector)
 */
class DispatchViewModelTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })

    private class FakeContent(private val lines: CrewLines?) : GameContentDataSource {
        override suspend fun crewLines(): Result<CrewLines, ContentError> =
            lines?.let { Result.Success(it) } ?: Result.Error(ContentError.Malformed("none"))
        override suspend fun hazardText(): Result<HazardText, ContentError> = Result.Error(ContentError.Malformed("none"))
        override suspend fun sectorEvents(): Result<SectorEventsText, ContentError> = Result.Error(ContentError.Malformed("none"))
    }

    private val refusals = (ContentLoader.crewLines(
        """{"game": "Starship Dispatch", "contentType": "crewLines", "schemaVersion": 1, "lines": [
           {"id": "lin.refusal", "speakerId": "lin", "kind": "refusal", "text": "I can't share a shuttle with {crewmate}."}]}""",
    ) as Result.Success).data

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun afterTutorial(): RunState {
        var s = session.newRun(seed = 3, nowEpochMillis = 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        return s
    }

    private fun vm(run: RunState?, repo: FakeGameRepository = FakeGameRepository(run), lines: CrewLines? = refusals) =
        DispatchViewModel(run?.planets?.first()?.id ?: "s1-p1", repo, FakeContent(lines))

    private fun DispatchViewModel.pick(vararg names: String) = names.forEach { onAction(DispatchAction.OnCrewClick(it)) }
    private val DispatchViewModel.picked get() = state.value.crew.filter { it.selected }.map { it.name }
    private val DispatchViewModel.leader get() = state.value.crew.firstOrNull { it.isLeader }?.name

    @Test
    fun duringTheTutorialNothingCanLaunch() {
        val vm = vm(session.newRun(1, 0))
        vm.pick("Okafor")
        vm.onAction(DispatchAction.OnOrderClick(Order.YOUR_CALL))
        assertThat(vm.state.value.canLaunch).isFalse()
    }

    @Test
    fun theLeaderIsTheHighestRankUntilThePlayerPicksAndFallsBackWhenTheyLeave() {
        val vm = vm(afterTutorial())
        vm.pick("Lin", "Okafor")
        assertThat(vm.leader).isEqualTo("Okafor")   // Rank 3 over Rank 1
        vm.onAction(DispatchAction.OnLeaderClick("Lin"))
        assertThat(vm.leader).isEqualTo("Lin")
        vm.pick("Lin")                              // un-pick Lin
        assertThat(vm.picked).containsExactly("Okafor")
        assertThat(vm.leader).isEqualTo("Okafor")
    }

    @Test
    fun aFourthCrewMemberCantBePicked() {
        val vm = vm(afterTutorial())
        vm.pick("Reyes", "Okafor", "Lin", "Vasquez")
        assertThat(vm.picked).containsExactly("Reyes", "Okafor", "Lin")
    }

    @Test
    fun anInjuredCrewMemberIsGrayedOutWithTheirTimer() {
        val vm = vm(afterTutorial().copy(injuries = mapOf("Vasquez" to 80L)))
        vm.pick("Vasquez")
        assertThat(vm.picked.isEmpty()).isTrue()
        assertThat(vm.state.value.crew.first { it.name == "Vasquez" }.unavailable).isEqualTo(CrewUnavailable.Injured(80))
    }

    @Test
    fun crewWhoseClassCountersAHazardHereAreTagged() {
        val run = afterTutorial()
        val vm = vm(run)
        val hazards = run.planets.first().generated.hazards.map { it.category }.toSet()
        vm.state.value.crew.forEach { c ->
            val counter = c.crewClass.counters
            assertThat(c.counters).isEqualTo(counter?.takeIf { it in hazards })
        }
    }

    @Test
    fun withTheMedbayAnInjuredCrewMemberIsShownInIt() {
        val run = afterTutorial().let { it.copy(injuries = mapOf("Vasquez" to 50L), upgrades = com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrades(setOf(com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade.MEDBAY))) }
        val vm = vm(run)
        assertThat(vm.state.value.crew.first { it.name == "Vasquez" }.unavailable).isEqualTo(CrewUnavailable.Injured(50, inMedbay = true))
    }

    @Test
    fun aCrewMemberInDistrustWithSomeonePickedRefusesInTheirOwnWords() {
        val run = afterTutorial().copy(relationships = Relationships(mapOf("Lin" to mapOf("Okafor" to -2))))
        val vm = vm(run)
        vm.pick("Okafor", "Lin")
        assertThat(vm.picked).containsExactly("Okafor")
        assertThat(vm.state.value.crew.first { it.name == "Lin" }.unavailable)
            .isEqualTo(CrewUnavailable.Distrust("Okafor", "I can't share a shuttle with Okafor."))
    }

    @Test
    fun safetyAppearsOnceThereIsACrewAndAnOrder() {
        val vm = vm(afterTutorial())
        vm.pick("Okafor", "Reyes")
        assertThat(vm.state.value.safetyPercent == null && !vm.state.value.noCheckAtFirstHazard).isTrue()
        vm.onAction(DispatchAction.OnOrderClick(Order.BRING_IT_HOME))
        val s = vm.state.value
        assertThat(s.safetyPercent != null || s.noCheckAtFirstHazard).isTrue()
        assertThat(s.canLaunch).isTrue()
    }

    @Test
    fun launchSendsThePicksInOrderThenLeaves() = runTest {
        val run = afterTutorial()
        val repo = FakeGameRepository(run)
        val vm = vm(run, repo)
        vm.pick("Lin", "Okafor")
        vm.onAction(DispatchAction.OnOrderClick(Order.NOBODY_GETS_HURT))
        vm.events.test {
            vm.onAction(DispatchAction.OnLaunchClick)
            assertThat(awaitItem()).isEqualTo(DispatchEvent.Launched)
        }
        assertThat(repo.launches.single()).isEqualTo(listOf(run.planets.first().id, listOf("Lin", "Okafor"), "Okafor", Order.NOBODY_GETS_HURT, false))
    }

    @Test
    fun aLaunchThatCouldOutlastTheStormAsksFirst() {
        val run = afterTutorial().let { it.copy(clock = ShipClock(sector = 1, shipMinutes = 400, stormMinutes = 359, tutorialComplete = true)) }
        val repo = FakeGameRepository(run)
        val vm = vm(run, repo)
        vm.pick("Okafor")
        vm.onAction(DispatchAction.OnOrderClick(Order.YOUR_CALL))
        assertThat(vm.state.value.stormWarning).isTrue()
        vm.onAction(DispatchAction.OnLaunchClick)
        assertThat(vm.state.value.confirmLaunch).isTrue()
        assertThat(repo.launches.isEmpty()).isTrue()
        vm.onAction(DispatchAction.OnConfirmLaunch)
        assertThat(repo.launches.single().last()).isEqualTo(true)
    }

    @Test
    fun aStormRefusalFromTheRulesAlsoAsks() {
        val run = afterTutorial()
        val repo = FakeGameRepository(run).apply {
            launchResult = Result.Error(GameActionError.Refused(GameError.Storm(StormWarningError.NeedsConfirmation(StormWarningAction.LAUNCH))))
        }
        val vm = vm(run, repo)
        vm.pick("Okafor")
        vm.onAction(DispatchAction.OnOrderClick(Order.YOUR_CALL))
        vm.onAction(DispatchAction.OnLaunchClick)
        assertThat(vm.state.value.confirmLaunch).isTrue()
    }

    @Test
    fun aRefusedLaunchShowsAnError() {
        val run = afterTutorial()
        val repo = FakeGameRepository(run).apply { launchResult = Result.Error(GameActionError.Refused(GameError.NoShuttleFree)) }
        val vm = vm(run, repo)
        vm.pick("Okafor")
        vm.onAction(DispatchAction.OnOrderClick(Order.YOUR_CALL))
        vm.onAction(DispatchAction.OnLaunchClick)
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.isLaunching).isFalse()
        vm.onAction(DispatchAction.OnErrorShown)
        assertThat(vm.state.value.error).isNull()
    }

    @Test
    fun aPlanetThatIsGoneShowsNothingToDispatch() {
        val run = afterTutorial()
        val vm = DispatchViewModel("s9-p9", FakeGameRepository(run), FakeContent(null))
        assertThat(vm.state.value.planetMissing).isTrue()
        assertThat(vm.state.value.planet).isNull()
        assertThat(vm.state.value).isInstanceOf(DispatchState::class)
    }
}
