package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.doesNotContain
import assertk.assertions.isBetween
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClock
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/*
 * Break vectors for the Bridge's sounds and the jump animation:
 *  - opening the Bridge on a run that already has reports or has ended plays nothing (only changes sound)
 *  - a launch, a shuttle home: one sound each, in order
 *  - a refused jump plays nothing and starts no animation
 *  - the jump: sound, animation into the new sector, cleared when the animation reports it's done
 *  - the last jump wins the run: the fanfare waits for the animation instead of playing over the jump
 *  - the storm alarm sounds once, as the storm crosses the hour, not on every tick after
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BridgeSoundAndJumpTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })
    private val clock = TestClock()
    private val ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    private val played = mutableListOf<SoundEffect>()

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: SessionRepository) = BridgeViewModel(repo, clock, ticks = ticks, sound = { played += it })
    private fun tick(seconds: Long) { clock.now += seconds * 1000; ticks.tryEmit(Unit) }

    /** A run with the tutorial done, at ship time 210 s. */
    private fun afterTutorial(): RunState {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        clock.now = 210_000
        return s
    }

    @Test
    fun aLaunchAndAShuttleHomeEachPlayOnce() {
        val repo = SessionRepository(session, session.newRun(1, 0), clock)
        val vm = vm(repo)
        assertThat(played).isEqualTo(emptyList<SoundEffect>())
        vm.onAction(BridgeAction.OnTutorialClick(TutorialMission.FIRST))
        tick(150)
        tick(1)
        assertThat(played).containsExactly(SoundEffect.LAUNCH, SoundEffect.SHUTTLE_HOME)
    }

    @Test
    fun openingTheBridgeOnARunThatHasEndedPlaysNothing() {
        val lost = session.newRun(1, 0).let { it.copy(crew = emptyList(), crewLost = it.crew.map { r -> r.member.name }, injuries = emptyMap()) }
        vm(SessionRepository(session, lost, clock))
        assertThat(played).isEqualTo(emptyList<SoundEffect>())
    }

    @Test
    fun aRefusedJumpPlaysNothingAndDoesNotAnimate() {
        val vm = vm(SessionRepository(session, afterTutorial(), clock))   // 30 fuel of 125
        vm.onAction(BridgeAction.OnJumpClick)
        assertThat(played).doesNotContain(SoundEffect.JUMP)
        assertThat(vm.state.value.jumpingTo).isNull()
    }

    @Test
    fun theJumpAnimatesIntoTheNextSectorUntilItIsDone() {
        val vm = vm(SessionRepository(session, afterTutorial().copy(fuel = 200), clock))
        vm.onAction(BridgeAction.OnJumpClick)
        assertThat(played).containsExactly(SoundEffect.JUMP)
        assertThat(vm.state.value.jumpingTo).isEqualTo(2)
        assertThat(vm.state.value.sector).isEqualTo(2)
        vm.onAction(BridgeAction.OnJumpAnimationDone)
        assertThat(vm.state.value.jumpingTo).isNull()
    }

    @Test
    fun theLastJumpWinsAndTheFanfareWaitsForTheAnimation() = runTest {
        val s = afterTutorial().let { it.copy(fuel = 300, clock = it.clock.copy(sector = 4)) }
        val vm = vm(SessionRepository(session, s, clock))
        vm.onAction(BridgeAction.OnJumpClick)
        assertThat(vm.state.value.jumpingTo).isEqualTo(5)
        assertThat(vm.state.value.end?.won).isEqualTo(true)
        assertThat(played).containsExactly(SoundEffect.JUMP)
        advanceTimeBy(JUMP_ANIMATION_MILLIS + 1)
        assertThat(played).containsExactly(SoundEffect.JUMP, SoundEffect.WIN)
    }

    @Test
    fun theStormAlarmSoundsOnceAsTheStormCrossesTheHour() {
        val base = afterTutorial()                              // 30 ship seconds into the current minute
        val minutes = base.clock.stormArrivalMinutes - 61      // 3630 ship seconds left
        val s = base.copy(clock = base.clock.copy(shipMinutes = minutes, stormMinutes = minutes))
        val repo = SessionRepository(session, s, clock)
        val vm = vm(repo)
        val planet = s.planets.first().id
        val crew = s.crew.first { it.member.name !in s.injuries }.member.name
        val launched = session.launch(s, clock.now, planet, listOf(crew), crew, Order.YOUR_CALL, confirmed = true)
        repo.run.value = (launched as Result.Success).data
        tick(29)
        assertThat(played).doesNotContain(SoundEffect.STORM_WARNING)
        tick(2)                                                 // 3630 -> 3599: within the hour
        tick(1)
        tick(1)
        assertThat(played.count { it == SoundEffect.STORM_WARNING }).isEqualTo(1)
        assertThat(vm.state.value.storm.proximity()).isBetween(0.8f, 1f)
    }

    @Test
    fun aBridgeOpenedWithTheStormAlreadyCloseDoesNotSoundTheAlarm() {
        val base = afterTutorial()
        val minutes = base.clock.stormArrivalMinutes - 30
        vm(SessionRepository(session, base.copy(clock = base.clock.copy(shipMinutes = minutes, stormMinutes = minutes)), clock))
        tick(1)
        assertThat(played).doesNotContain(SoundEffect.STORM_WARNING)
    }

    @Test
    fun aShuttleFliesOutThenHome() {
        assertThat(tripPosition(elapsed = 0, total = 100, turnsBackAt = null)).isEqualTo(0f to true)
        assertThat(tripPosition(elapsed = 25, total = 100, turnsBackAt = null)).isEqualTo(0.5f to true)
        assertThat(tripPosition(elapsed = 50, total = 100, turnsBackAt = null)).isEqualTo(1f to false)
        assertThat(tripPosition(elapsed = 75, total = 100, turnsBackAt = null)).isEqualTo(0.5f to false)
        assertThat(tripPosition(elapsed = 100, total = 100, turnsBackAt = null)).isEqualTo(0f to false)
        assertThat(tripPosition(elapsed = 500, total = 100, turnsBackAt = null)).isEqualTo(0f to false)   // overdue
        assertThat(tripPosition(elapsed = -5, total = 100, turnsBackAt = null)).isEqualTo(0f to true)     // clock skew
    }

    @Test
    fun aShuttleThatTurnsBackHeadsHomeAtTheTurn() {
        assertThat(tripPosition(elapsed = 20, total = 100, turnsBackAt = 20).second).isFalse()
        assertThat(tripPosition(elapsed = 10, total = 100, turnsBackAt = 20)).isEqualTo(0.5f to true)
        assertThat(tripPosition(elapsed = 60, total = 100, turnsBackAt = 20)).isEqualTo(0.5f to false)
        // A turn outside the trip falls back to halfway; a zero-length trip doesn't divide by zero.
        assertThat(tripPosition(elapsed = 25, total = 100, turnsBackAt = 300)).isEqualTo(0.5f to true)
        assertThat(tripPosition(elapsed = 0, total = 0, turnsBackAt = null)).isEqualTo(0f to false)
        assertThat(tripPosition(elapsed = 0, total = 1, turnsBackAt = null).second).isTrue()
    }

    @Test
    fun theStormBarFillsAsTheStormClosesIn() {
        assertThat(StormUi.Reached.proximity()).isEqualTo(1f)
        assertThat(StormUi.Approaching(STORM_BAR_SECONDS * 2, holding = false).proximity()).isEqualTo(0f)
        assertThat(StormUi.Approaching(STORM_BAR_SECONDS / 2, holding = false).proximity()).isEqualTo(0.5f)
        assertThat(StormUi.Approaching(0, holding = false).proximity()).isEqualTo(1f)
        // During the tutorial the bar sits where the storm starts: 1.5 sectors behind.
        val start = ShipClock.STORM_START_BEHIND_MINUTES * 60
        assertThat(StormUi.HoldingForTutorial.proximity()).isEqualTo(StormUi.Approaching(start, holding = true).proximity())
        assertThat(StormUi.HoldingForTutorial.proximity() in 0f..1f).isTrue()
    }
}

/*
 * Break vectors for the next-step card and the filed message (GDD v1.5 2.3):
 *  - no card during the tutorial (its own card says it) or after the run ends
 *  - priority: a waiting report beats the jump, the jump beats a planet, a planet beats waiting
 *  - a free shuttle with no planet left and nobody out: Deep Scan; with someone out: wait
 *  - filing says what came back, once; opening the Bridge with nothing filed says nothing
 */
class BridgeNextStepTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })
    private val clock = TestClock()
    private val ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: SessionRepository) = BridgeViewModel(repo, clock, ticks = ticks)

    private fun afterTutorial(): RunState {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        clock.now = 210_000
        return s
    }

    @Test
    fun noCardDuringTheTutorialOrAfterTheEnd() {
        assertThat(vm(SessionRepository(session, session.newRun(1, 0), clock)).state.value.nextStep).isNull()
        val lost = session.newRun(1, 0).let { it.copy(crew = emptyList(), crewLost = it.crew.map { r -> r.member.name }, injuries = emptyMap()) }
        assertThat(vm(SessionRepository(session, lost, clock)).state.value.nextStep).isNull()
    }

    @Test
    fun afterTheTutorialItPointsAtScan() {
        assertThat(vm(SessionRepository(session, afterTutorial(), clock)).state.value.nextStep).isEqualTo(NextStepUi.PickPlanet(0))
    }

    @Test
    fun theJumpComesBeforeAPlanetAndAReportBeforeTheJump() {
        val rich = afterTutorial().copy(fuel = 500)
        assertThat(vm(SessionRepository(session, rich, clock)).state.value.nextStep).isEqualTo(NextStepUi.Jump(2))
        val haven = rich.copy(clock = rich.clock.copy(sector = 4))
        assertThat(vm(SessionRepository(session, haven, clock)).state.value.nextStep).isEqualTo(NextStepUi.Jump(5))
        val one = afterTutorial()
        val crew = one.crew.first { it.member.name !in one.injuries }.member.name
        val out = (session.launch(one, clock.now, one.planets.first().id, listOf(crew), crew, Order.YOUR_CALL, confirmed = true) as Result.Success).data
        val home = session.tick(out, clock.now + 2 * 3600 * 1000L)   // back, its report waiting
        assertThat(home.reports.size).isEqualTo(1)
        clock.now += 2 * 3600 * 1000L
        assertThat(vm(SessionRepository(session, home.copy(fuel = 500), clock)).state.value.nextStep).isEqualTo(NextStepUi.ReadReport)
    }

    @Test
    fun withNoPlanetLeftItSaysDeepScanOrWait() {
        val s = afterTutorial().let { it.copy(planets = it.planets.map { p -> p.copy(visited = true) }) }
        assertThat(vm(SessionRepository(session, s, clock)).state.value.nextStep).isEqualTo(NextStepUi.DeepScan)
        val one = afterTutorial()
        val crew = one.crew.first { it.member.name !in one.injuries }.member.name
        val out = (session.launch(one, clock.now, one.planets.first().id, listOf(crew), crew, Order.YOUR_CALL, confirmed = true) as Result.Success).data
        val noneLeft = out.copy(planets = out.planets.map { p -> p.copy(visited = true) })
        assertThat(vm(SessionRepository(session, noneLeft, clock)).state.value.nextStep).isEqualTo(NextStepUi.WaitForShuttles)
        assertThat(vm(SessionRepository(session, out, clock)).state.value.nextStep).isEqualTo(NextStepUi.PickPlanet(1))
    }

    @Test
    fun filingAReportSaysWhatCameBackOnce() {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        clock.now = 150_000
        val repo = SessionRepository(session, session.tick(s, 150_000), clock)
        val vm = vm(repo)
        assertThat(vm.state.value.filed).isNull()
        kotlinx.coroutines.test.runTest { repo.collect("m-1") }
        assertThat(vm.state.value.filed).isEqualTo(mapOf(com.pumpkincoding.starshipdispatch.core.domain.model.Resource.FUEL to 30))
        vm.onAction(BridgeAction.OnFiledShown)
        assertThat(vm.state.value.filed).isNull()
    }
}

/*
 * Break vectors for ship upgrades on the Bridge (GDD 2.12):
 *  - the ore chip's dot and the next-step hint show only when the ore pays for a module not yet bought
 *  - the sheet opens and closes; buying spends the ore, marks the module installed and plays its sound
 *  - in the tutorial every module says so and nothing is "ready"
 */
class BridgeUpgradesTest {
    private val session = GameSession(FallbackQuotes { m, a, _ -> "${m.name} $a" })
    private val clock = TestClock()
    private val ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    private val played = mutableListOf<com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect>()

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: SessionRepository) = BridgeViewModel(repo, clock, ticks = ticks, sound = { played += it })

    private fun afterTutorial(): RunState {
        var s = session.newRun(1, 0)
        s = (session.launchTutorial(s, 0, TutorialMission.FIRST) as Result.Success).data
        s = (session.collect(s, 150_000, "m-1") as Result.Success).data
        s = (session.launchTutorial(s, 150_000, TutorialMission.SECOND) as Result.Success).data
        s = (session.collect(s, 210_000, "m-2") as Result.Success).data
        clock.now = 210_000
        return s
    }

    @Test
    fun inTheTutorialNothingIsReady() {
        val state = vm(SessionRepository(session, session.newRun(1, 0).copy(ore = 500), clock)).state.value
        assertThat(state.upgradeReady).isFalse()
        assertThat(state.upgrades.all { it.lockedByTutorial && !it.canBuy }).isTrue()
    }

    @Test
    fun readyOnlyWhenTheOrePaysForAModule() {
        assertThat(vm(SessionRepository(session, afterTutorial().copy(ore = 79), clock)).state.value.upgradeReady).isFalse()
        val state = vm(SessionRepository(session, afterTutorial().copy(ore = 80), clock)).state.value
        assertThat(state.upgradeReady).isTrue()
        assertThat(state.upgrades.filter { it.canBuy }.map { it.upgrade })
            .isEqualTo(listOf(com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade.FUEL_REFINERY, com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade.MEDBAY))
    }

    @Test
    fun buyingFromTheSheetSpendsOreAndInstallsTheModule() {
        val repo = SessionRepository(session, afterTutorial().copy(ore = 100), clock)
        val vm = vm(repo)
        vm.onAction(BridgeAction.OnUpgradesClick)
        assertThat(vm.state.value.showUpgrades).isTrue()
        vm.onAction(BridgeAction.OnBuyUpgrade(com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade.SHUTTLE_BAY))
        assertThat(vm.state.value.ore).isEqualTo(0)
        assertThat(vm.state.value.shuttleSlots).isEqualTo(3)
        assertThat(vm.state.value.upgrades.single { it.owned }.upgrade).isEqualTo(com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade.SHUTTLE_BAY)
        assertThat(vm.state.value.upgradeReady).isFalse()
        assertThat(played).containsExactly(com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect.UPGRADE)
        vm.onAction(BridgeAction.OnDismissUpgrades)
        assertThat(vm.state.value.showUpgrades).isFalse()
    }
}
