package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.rules.LossCause
import com.pumpkincoding.starshipdispatch.core.domain.rules.RecallError
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClock
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClockError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialLaunchError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** GDD v1.5 F37: the game session (2.1, 2.4, 2.9, 2.10, A.9, 4.6 stages 1-2 and 9-10). */
class GameSessionTest {
    private val quotes = FallbackQuotes { member, action, _ -> "${member.name}: $action" }
    private val session = GameSession(quotes)
    private val t0 = 1_000_000_000L

    private fun at(seconds: Long) = t0 + seconds * 1000

    private fun <T> Result<T, GameError>.ok(): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("expected success, got $error")
    }

    private fun <T> Result<T, GameError>.err(): GameError = when (this) {
        is Result.Success -> fail("expected a refusal")
        is Result.Error -> error
    }

    /** A new run with both tutorial missions flown and collected, at ship time 3.5 minutes (150 s + 60 s). */
    private fun afterTutorial(seed: Long = 7): Pair<RunState, Long> {
        var s = session.newRun(seed, t0)
        s = session.launchTutorial(s, at(0), TutorialMission.FIRST).ok()
        s = session.collect(s, at(150), "m-1").ok()
        s = session.launchTutorial(s, at(200), TutorialMission.SECOND).ok()
        s = session.collect(s, at(260), "m-2").ok()
        return s to 260
    }

    /** Two available crew members who aren't in Distrust, and an unvisited planet. */
    private fun RunState.anyLaunchable(): Triple<String, List<String>, String> {
        val free = crew.map { it.member.name }.filter { it !in crewOut && it !in injuries }
        return Triple(planets.first { !it.visited }.id, free.take(2), free.first())
    }

    @Test
    fun aNewRunStartsWithTheCrewOkaforsBackstoryAndFourLockedPlanets() {
        val s = session.newRun(seed = 1, nowEpochMillis = t0)
        assertEquals(listOf("Reyes", "Okafor", "Lin", "Vasquez"), s.crew.map { it.member.name })
        assertEquals(1, s.crewRecord("Okafor")!!.memories.memories.size)
        assertEquals(4, s.planets.size)
        assertEquals(0, s.fuel)
        assertEquals(0, s.ore)
        assertFalse(s.clock.tutorialComplete)
        val planet = s.planets.first().id
        assertEquals(
            GameError.Tutorial(TutorialLaunchError.SectorPlanetsLocked),
            session.launch(s, t0, planet, listOf("Reyes"), "Reyes", Order.YOUR_CALL).err(),
        )
    }

    @Test
    fun theTutorialPlaysOutAndUnlocksTheGame() {
        var s = session.newRun(seed = 1, nowEpochMillis = t0)
        s = session.launchTutorial(s, at(0), TutorialMission.FIRST).ok()
        assertEquals(
            GameError.Tutorial(TutorialLaunchError.FirstMissionNotCollected),
            session.launchTutorial(s, at(10), TutorialMission.SECOND).err(),
        )
        // Mission 1 returns after 2.5 minutes with 30 fuel (2.2).
        s = session.tick(s, at(149))
        assertTrue(s.shuttles.isNotEmpty())
        s = session.tick(s, at(150))
        assertTrue(s.shuttles.isEmpty())
        assertEquals(30, s.fuel)
        assertEquals(150L, s.shipSeconds)
        assertEquals("m-1", s.reports.single().missionId)
        s = session.collect(s, at(150), "m-1").ok()
        // Mission 2: Okafor aborts at the cave-in, remembering Tomas; home after 1 minute.
        s = session.launchTutorial(s, at(200), TutorialMission.SECOND).ok()
        s = session.tick(s, at(260))
        val report = s.reports.single().report
        assertTrue(report.hazards.single().tags.any { it.crew == "Okafor" && it.tag == ReportTagKind.ACTED_AGAINST_TYPE })
        assertFalse(s.clock.tutorialComplete)
        s = session.collect(s, at(260), "m-2").ok()
        assertTrue(s.tutorial.isComplete)
        assertTrue(s.clock.tutorialComplete)
    }

    @Test
    fun shipTimeRunsOnlyWhileAShuttleIsOut() {
        val (s, now) = afterTutorial()
        val later = session.tick(s, at(now + 3600))
        assertEquals(s.shipSeconds, later.shipSeconds)
        assertEquals(s.clock, later.clock)
    }

    @Test
    fun aLaunchedMissionIsSealedAndAppliedWhenItReturns() {
        val (s0, now) = afterTutorial()
        val (planet, crew, leader) = s0.anyLaunchable()
        val launched = session.launch(s0, at(now), planet, crew, leader, Order.YOUR_CALL, confirmed = true).ok()
        val out = launched.shuttles.single()
        assertTrue(launched.planet(planet)!!.visited)
        val back = session.tick(launched, at(now) + out.mission.returnSeconds * 1000)
        assertTrue(back.shuttles.isEmpty())
        assertEquals(s0.shipSeconds + out.mission.returnSeconds, back.shipSeconds)
        val report = back.reports.single { it.missionId == out.missionId }.report
        val resource = out.mission.launch.planet.resource
        assertEquals(mapOf(resource to out.mission.cargo), report.cargo)
        val gained = if (resource == Resource.FUEL) back.fuel - s0.fuel else back.ore - s0.ore
        assertEquals(out.mission.cargo, gained)
    }

    @Test
    fun crewStatusNamesTheShuttleInLaunchOrderAndTheInjured() {
        // GDD v1.5 2.3 Crew: "Out on Shuttle 1" matches the Bridge, which numbers shuttles in launch order.
        val (s0, now) = afterTutorial()
        val p = s0.planets.filter { !it.visited }.map { it.id }
        val one = session.launch(s0, at(now), p[0], listOf("Okafor", "Reyes"), "Okafor", Order.YOUR_CALL, true).ok()
        val two = session.launch(one, at(now), p[1], listOf("Lin"), "Lin", Order.YOUR_CALL, true).ok()
        assertEquals(
            mapOf("Okafor" to CrewStatus.OnShuttle(1), "Reyes" to CrewStatus.OnShuttle(1), "Lin" to CrewStatus.OnShuttle(2)),
            two.crewStatus,
        )
        // Mission numbers compare as numbers: m-10 was launched after m-9, so it's Shuttle 2, not Shuttle 1.
        val renumbered = two.copy(shuttles = listOf(two.shuttles[1].copy(missionId = "m-10"), two.shuttles[0].copy(missionId = "m-9")))
        assertEquals(CrewStatus.OnShuttle(2), renumbered.crewStatus["Lin"])
        assertEquals(CrewStatus.OnShuttle(1), renumbered.crewStatus["Okafor"])
        // Injured crew at home are listed with their time left; free crew aren't listed.
        val injured = s0.copy(injuries = mapOf("Vasquez" to 80L))
        assertEquals(mapOf("Vasquez" to CrewStatus.Injured(80)), injured.crewStatus)
        assertTrue(s0.crewStatus.isEmpty())
    }

    @Test
    fun crewMustBeFreeAndShuttlesAreLimited() {
        val (s0, now) = afterTutorial()
        val p = s0.planets.filter { !it.visited }.map { it.id }
        val one = session.launch(s0, at(now), p[0], listOf("Okafor"), "Okafor", Order.YOUR_CALL, true).ok()
        assertEquals(
            GameError.CrewUnavailable("Okafor"),
            session.launch(one, at(now), p[1], listOf("Okafor", "Lin"), "Lin", Order.YOUR_CALL, true).err(),
        )
        assertEquals(GameError.PlanetVisited(p[0]), session.launch(one, at(now), p[0], listOf("Lin"), "Lin", Order.YOUR_CALL, true).err())
        assertEquals(GameError.LeaderNotAboard, session.launch(one, at(now), p[1], listOf("Lin"), "Reyes", Order.YOUR_CALL, true).err())
        assertEquals(GameError.CrewCount(0), session.launch(one, at(now), p[1], emptyList(), "Lin", Order.YOUR_CALL, true).err())
        val two = session.launch(one, at(now), p[1], listOf("Lin"), "Lin", Order.YOUR_CALL, true).ok()
        assertEquals(GameError.NoShuttleFree, session.launch(two, at(now), p[2], listOf("Reyes"), "Reyes", Order.YOUR_CALL, true).err())
    }

    @Test
    fun crewInDistrustRefuseToFlyTogether() {
        val (s0, now) = afterTutorial()
        val s = s0.copy(relationships = Relationships(mapOf("Lin" to mapOf("Okafor" to -2))))
        val planet = s.planets.first().id
        assertEquals(
            GameError.CrewInDistrust,
            session.launch(s, at(now), planet, listOf("Okafor", "Lin"), "Okafor", Order.YOUR_CALL, true).err(),
        )
    }

    @Test
    fun aSavedRunPlaysOnExactlyAsItWouldHave() {
        val (s0, now) = afterTutorial(seed = 42)
        val (planet, crew, leader) = s0.anyLaunchable()
        val launched = session.launch(s0, at(now), planet, crew, leader, Order.BRING_IT_HOME, confirmed = true).ok()
        val json = ContractJson.json.encodeToString(RunState.serializer(), launched)
        val loaded = ContractJson.json.decodeFromString(RunState.serializer(), json)
        assertEquals(launched, loaded)
        val later = at(now + 2 * 3600)
        assertEquals(session.tick(launched, later), session.tick(loaded, later))
    }

    @Test
    fun theSameSeedGivesTheSameRun() {
        assertEquals(session.newRun(9, t0), session.newRun(9, t0))
        assertEquals(afterTutorial(9), afterTutorial(9))
    }

    @Test
    fun aJumpPaysFuelEasesRelationshipsAndOffersTheNextSector() {
        val (s0, now) = afterTutorial()
        val s = s0.copy(fuel = 140, ore = 20, relationships = Relationships(mapOf("Lin" to mapOf("Okafor" to -2))))
        val jumped = session.jump(s, at(now)).ok()
        assertEquals(2, jumped.clock.sector)
        assertEquals(15, jumped.fuel)
        assertEquals(20, jumped.ore)
        assertEquals(-1, jumped.relationships.score("Lin", "Okafor"))
        assertEquals(4, jumped.planets.size)
        assertTrue(jumped.planets.all { it.id.startsWith("s2-") && !it.visited })
    }

    @Test
    fun noJumpWithoutEnoughFuel() {
        val (s0, now) = afterTutorial()
        val refused = session.jump(s0.copy(fuel = 30), at(now)).err()
        assertEquals(GameError.Jump(ShipClockError.NotEnoughFuel(needed = 125, have = 30)), refused)
    }

    @Test
    fun deepScanAddsTwoPlanetsAndAnHourOfShipTime() {
        val (s0, now) = afterTutorial()
        val scanned = session.deepScan(s0, at(now)).ok()
        assertEquals(6, scanned.planets.size)
        assertEquals(listOf("s1-p5", "s1-p6"), scanned.planets.drop(4).map { it.id })
        assertEquals(s0.clock.shipMinutes + 60, scanned.clock.shipMinutes)
    }

    @Test
    fun aRecallBringsTheShuttleBackEarly() {
        val (s0, now) = afterTutorial(seed = 3)
        val (planet, crew, leader) = s0.anyLaunchable()
        val launched = session.launch(s0, at(now), planet, crew, leader, Order.YOUR_CALL, confirmed = true).ok()
        val out = launched.shuttles.single()
        val recalled = session.recall(launched, at(now + 30), out.missionId).ok()
        val after = recalled.shuttles.singleOrNull()
        if (after != null) {
            assertTrue(after.mission.recalled)
            assertTrue(after.returnsAtShipSeconds < out.returnsAtShipSeconds)
            val back = session.tick(recalled, at(now) + after.mission.returnSeconds * 1000)
            assertTrue(back.reports.single { it.missionId == out.missionId }.report.recalled)
        } else {
            assertTrue(recalled.reports.single { it.missionId == out.missionId }.report.recalled)
        }
        assertEquals(
            GameError.Recall(RecallError.AlreadyRecalled).takeIf { after != null } ?: GameError.NoSuchMission(out.missionId),
            session.recall(recalled, at(now + 31), out.missionId).err(),
        )
    }

    @Test
    fun recallIsLockedDuringTheTutorial() {
        var s = session.newRun(1, t0)
        s = session.launchTutorial(s, t0, TutorialMission.FIRST).ok()
        assertEquals(GameError.Recall(RecallError.TutorialNotFinished), session.recall(s, at(10), "m-1").err())
    }

    @Test
    fun whenTheStormReachesTheShipTheRunIsLost() {
        val (s0, now) = afterTutorial()
        // Put the storm 1 minute from the ship, then fly a mission longer than that.
        val nearly = s0.copy(clock = ShipClock(sector = 1, shipMinutes = 400, stormMinutes = 359, tutorialComplete = true))
        val (planet, crew, leader) = nearly.anyLaunchable()
        val launched = session.launch(nearly, at(now), planet, crew, leader, Order.YOUR_CALL, confirmed = true).ok()
        val caught = session.tick(launched, at(now + 3600))
        assertTrue(caught.clock.stormHasReachedShip)
        assertTrue(session.isOver(caught))
        assertEquals(LossCause.STORM, assertIs<RunEnd.Lost>(session.end(caught)).cause)
        assertEquals(GameError.RunOver, session.deepScan(caught, at(now + 3601)).err())
    }

    @Test
    fun anUnconfirmedLaunchThatCouldOutlastTheStormAsksFirst() {
        val (s0, now) = afterTutorial()
        val nearly = s0.copy(clock = ShipClock(sector = 1, shipMinutes = 400, stormMinutes = 359, tutorialComplete = true))
        val (planet, crew, leader) = nearly.anyLaunchable()
        assertIs<GameError.Storm>(session.launch(nearly, at(now), planet, crew, leader, Order.YOUR_CALL).err())
    }

    @Test
    fun aDebugTimeScaleSpeedsUpShipTime() {
        val fast = GameSession(quotes, timeScale = 60)
        var s = fast.newRun(1, t0)
        s = fast.launchTutorial(s, t0, TutorialMission.FIRST).ok()
        s = fast.tick(s, at(3))   // 3 real seconds = 180 ship seconds: mission 1 (150 s) is home
        assertTrue(s.shuttles.isEmpty())
        assertEquals(150L, s.shipSeconds)
        assertNotNull(s.reports.singleOrNull())
    }

    @Test
    fun collectingAnUnknownReportIsRefused() {
        assertEquals(GameError.NoSuchMission("m-9"), session.collect(session.newRun(1, t0), t0, "m-9").err())
        assertNull(session.end(session.newRun(1, t0)))
    }
}
