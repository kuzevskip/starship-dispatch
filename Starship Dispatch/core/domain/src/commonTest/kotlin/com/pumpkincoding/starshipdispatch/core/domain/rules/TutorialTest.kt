package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTag
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorialTest {
    private val quotes = FallbackQuotes { member, action, _ -> "${member.name} $action" }
    private val ship = ShipStatus(fuel = 0, fuelNeededToJump = 125, stormShipHours = 10.0)

    private fun first() = Tutorial.firstMission(ship = ship, quotes = quotes)
    private fun second(order: Order = Tutorial.secondOrder) = Tutorial.secondMission(order, ship, quotes)

    @Test
    fun tutorialPlanetsAreOneStarAndTwoMinutes() {
        assertEquals(1, Tutorial.firstPlanet.danger)
        assertEquals(Resource.FUEL, Tutorial.firstPlanet.resource)
        assertEquals(1, Tutorial.secondPlanet.danger)
        assertEquals(Resource.ORE, Tutorial.secondPlanet.resource)
        assertEquals(2L, Tutorial.PLANNED_MINUTES)
        assertEquals(120L, Tutorial.PLANNED_SECONDS)
    }

    @Test
    fun firstMissionOkaforPushesDeeperWithReyesUnderBringItHome() {
        val mission = first()
        assertEquals("Okafor", mission.launch.shuttle.leader.name)
        assertEquals(listOf("Okafor", "Reyes"), mission.launch.shuttle.crew.map { it.name })
        assertEquals(Order.BRING_IT_HOME, mission.launch.order)
        val hazard = mission.hazards.single()
        assertEquals(Action.PUSH_DEEPER, hazard.resolution.decision)
        assertTrue(hazard.resolution.passed)
        assertNull(hazard.resolution.injury)
    }

    @Test
    fun firstMissionBringsBack30FuelInsteadOf20() {
        val mission = first()
        assertEquals(30, mission.cargo)
        val report = MissionReturn.apply("t1", mission, Relationships()).report
        assertEquals(mapOf(Resource.FUEL to 30), report.cargo)
        assertEquals(HazardResult.PASSED, report.hazards.single().result)
    }

    @Test
    fun firstMissionReturnsALittleLate() {
        val mission = first()
        assertEquals(150L, mission.returnSeconds)
        assertTrue(mission.returnSeconds > Tutorial.PLANNED_SECONDS)
        assertEquals(3, mission.minutesAway)
        assertFalse(mission.endedEarly)
    }

    @Test
    fun firstMissionReportsTheSafetyChanceButAlwaysPasses() {
        // 70 + 20 (Reyes counters the radiation spike) + 15 (Rank 3) - 8 (1 star, Pilot aboard) - 10 (push) = 87
        val mission = first()
        assertEquals(87, mission.hazards.single().resolution.safetyChance)
    }

    @Test
    fun firstMissionBuildsTrustBetweenOkaforAndReyes() {
        val returned = MissionReturn.apply("t1", first(), Relationships())
        assertEquals(
            listOf(RelationshipChange("Okafor", "Reyes", 1), RelationshipChange("Reyes", "Okafor", 1)),
            returned.report.relationshipChanges,
        )
        assertTrue(returned.formedMemories.isEmpty())
    }

    @Test
    fun firstMissionHazardMustBeFaunaOrEnvironmental() {
        assertFailsWith<IllegalArgumentException> { Tutorial.firstMission(Hazards.caveIn, ship, quotes) }
        assertFailsWith<IllegalArgumentException> { Tutorial.firstMission(Hazards.richDeepVein, ship, quotes) }
        assertEquals(30, Tutorial.firstMission(Hazards.acidStorm, ship, quotes).cargo)
    }

    @Test
    fun secondMissionOkaforAbortsAtTheCaveInRememberingTomas() {
        val mission = second()
        assertEquals(listOf("Okafor", "Lin"), mission.launch.shuttle.crew.map { it.name })
        val hazard = mission.hazards.single()
        assertEquals(Hazards.caveIn, hazard.hazard)
        assertEquals(Action.ABORT, hazard.resolution.decision)
        val okaforVote = hazard.votes.first { it.crew == "Okafor" }.decision
        assertEquals("Not again. Not like Tomas.", okaforVote.reason)
    }

    @Test
    fun secondMissionReportMarksActedAgainstTypeRemembersTomas() {
        for (order in Order.entries) {
            val report = MissionReturn.apply("t2", second(order), Relationships()).report
            val tags = report.hazards.single().tags
            assertTrue(ReportTag("Okafor", ReportTagKind.ACTED_AGAINST_TYPE, "Tomas") in tags, "$order: $tags")
            assertTrue(tags.none { it.tag == ReportTagKind.DISOBEYED })
        }
    }

    @Test
    fun secondMissionBringsNothingAndReturnsEarly() {
        val mission = second()
        assertEquals(0, mission.cargo)
        assertEquals(60L, mission.returnSeconds)
        assertEquals(30L, mission.turnBackSeconds)
        val report = MissionReturn.apply("t2", mission, Relationships()).report
        assertTrue(report.returnedEarly)
        assertEquals(1, report.minutesAway)
        assertEquals(mapOf(Resource.ORE to 0), report.cargo)
        assertEquals(HazardResult.ABORTED, report.hazards.single().result)
    }

    @Test
    fun secondMissionNeedsOkaforsMemoryOfTomas() {
        assertFailsWith<IllegalArgumentException> {
            Tutorial.secondMission(Order.BRING_IT_HOME, ship, quotes, memories = emptyMap())
        }
    }

    @Test
    fun missionsAreFixedAndRepeatable() {
        assertEquals(first(), first())
        assertEquals(second(), second())
    }

    @Test
    fun everythingIsLockedUntilBothMissionsAreCollected() {
        var progress = TutorialProgress()
        fun allLocked() = TutorialLockedAction.entries.all { Tutorial.isLocked(progress, it) }
        assertTrue(allLocked())
        assertFalse(Tutorial.stormMoves(progress))
        progress = progress.launch(TutorialMission.FIRST).collect(TutorialMission.FIRST)
        assertTrue(allLocked())
        assertFalse(Tutorial.stormMoves(progress))
        assertFalse(Tutorial.sectorPlanetsUnlocked(progress))
        progress = progress.launch(TutorialMission.SECOND)
        assertTrue(allLocked())
        progress = progress.collect(TutorialMission.SECOND)
        assertTrue(progress.isComplete)
        assertTrue(TutorialLockedAction.entries.none { Tutorial.isLocked(progress, it) })
        assertTrue(Tutorial.stormMoves(progress))
        assertTrue(Tutorial.sectorPlanetsUnlocked(progress))
    }

    @Test
    fun onlyTutorialMissionsCanBeLaunchedUntilBothAreCollected() {
        var progress = TutorialProgress()
        assertEquals(TutorialLaunchError.SectorPlanetsLocked, Tutorial.launchBlockedBy(progress, null))
        assertNull(Tutorial.launchBlockedBy(progress, TutorialMission.FIRST))
        // GDD v1.5 A.9: mission 2 waits until mission 1 is collected.
        assertEquals(TutorialLaunchError.FirstMissionNotCollected, Tutorial.launchBlockedBy(progress, TutorialMission.SECOND))
        progress = progress.launch(TutorialMission.FIRST)
        assertEquals(TutorialLaunchError.AlreadyLaunched, Tutorial.launchBlockedBy(progress, TutorialMission.FIRST))
        assertEquals(TutorialLaunchError.FirstMissionNotCollected, Tutorial.launchBlockedBy(progress, TutorialMission.SECOND))
        progress = progress.collect(TutorialMission.FIRST)
        assertNull(Tutorial.launchBlockedBy(progress, TutorialMission.SECOND))
        progress = progress.launch(TutorialMission.SECOND).collect(TutorialMission.SECOND)
        assertNull(Tutorial.launchBlockedBy(progress, null))
    }

    @Test
    fun onlyALaunchedMissionCanBeCollected() {
        assertFailsWith<IllegalArgumentException> { TutorialProgress().collect(TutorialMission.SECOND) }
        assertFailsWith<IllegalArgumentException> {
            TutorialProgress(launched = emptySet(), collected = setOf(TutorialMission.FIRST))
        }
    }

    @Test
    fun recallIsRefusedDuringTheTutorial() {
        val mission = first()
        assertEquals(RecallError.TutorialNotFinished, Recall.blockedBy(mission, 10L, tutorialComplete = TutorialProgress().isComplete))
    }

    @Test
    fun theScriptedChoicesAreTheGdds() {
        // GDD v1.5 2.2: a radiation spike in mission 1, "Your call" in mission 2.
        assertEquals(Hazards.radiationSpike, first().hazards.single().hazard)
        assertEquals(Order.YOUR_CALL, second().launch.order)
    }

    @Test
    fun theTutorialPlanetsLeaveWithTheTutorial() {
        // GDD v1.5 A.9: even mission 2's planet, aborted at its first hazard, isn't offered again.
        assertFalse(second().planetStillAvailable)
        assertFalse(MissionReturn.apply("t2", second(), Relationships()).report.planetStillAvailable)
        assertFalse(first().planetStillAvailable)
    }
}
