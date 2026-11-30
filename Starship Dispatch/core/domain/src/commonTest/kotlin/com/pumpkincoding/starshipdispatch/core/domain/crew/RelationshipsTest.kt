package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GDD A.4 Relationships; B.5 worked example. */
class RelationshipsTest {
    private val okafor = "Okafor"
    private val lin = "Lin"
    private val vasquez = "Vasquez"
    private val reyes = "Reyes"

    private fun rel(vararg entries: Triple<String, String, Int>): Relationships =
        Relationships().withChanges(entries.map { RelationshipChange(it.first, it.second, it.third) })

    @Test
    fun everyScoreStartsAtZeroAndNeutral() {
        val r = Relationships()
        assertEquals(0, r.score(okafor, lin))
        assertEquals(RelationshipState.NEUTRAL, r.state(okafor, lin))
        assertTrue(r.canFlyTogether(listOf(okafor, lin, vasquez)))
        assertFalse(r.bondedPairAboard(listOf(okafor, lin, vasquez)))
    }

    @Test
    fun missionTogetherWithAHazardPassedAndNoInjuryGivesEveryPairPlusOneBothWays() {
        val events = MissionRelationshipEvents(listOf(okafor, lin, vasquez), okafor, hazardPassed = true, anyInjury = false)
        val changes = Relationships.missionChanges(events)
        assertEquals(6, changes.size)
        assertTrue(changes.all { it.change == 1 })
        val after = Relationships().afterMission(events)
        for (a in events.crew) for (b in events.crew) if (a != b) assertEquals(1, after.score(a, b))
    }

    @Test
    fun noPlusOneWithoutAPassedHazardOrWithAnInjury() {
        val crew = listOf(okafor, lin)
        assertTrue(Relationships.missionChanges(MissionRelationshipEvents(crew, okafor, hazardPassed = false, anyInjury = false)).isEmpty())
        assertTrue(Relationships.missionChanges(MissionRelationshipEvents(crew, okafor, hazardPassed = true, anyInjury = true)).isEmpty())
    }

    @Test
    fun b5ShieldedVasquezGainsOneTowardOkafor() {
        val events = MissionRelationshipEvents(
            crew = listOf(vasquez, okafor),
            leader = okafor,
            hazardPassed = false,
            anyInjury = false,
            shielded = listOf(vasquez),
        )
        assertEquals(listOf(RelationshipChange(vasquez, okafor, 1)), Relationships.missionChanges(events))
    }

    @Test
    fun protectedCrewMemberGainsTwoTowardTheProtector() {
        val events = MissionRelationshipEvents(
            crew = listOf(reyes, lin),
            leader = reyes,
            hazardPassed = true,
            anyInjury = true,
            protections = listOf(Protection(protectedCrew = lin, protector = reyes)),
        )
        assertEquals(listOf(RelationshipChange(lin, reyes, 2)), Relationships.missionChanges(events))
    }

    @Test
    fun overruledOnAFailedCallCostsOneTowardTheLeaderAtMostOncePerMission() {
        val events = MissionRelationshipEvents(
            crew = listOf(okafor, lin),
            leader = okafor,
            hazardPassed = true,
            anyInjury = true,
            overruledOnFailedCalls = listOf(lin, lin),
        )
        assertEquals(listOf(RelationshipChange(lin, okafor, -1)), Relationships.missionChanges(events))
    }

    @Test
    fun injuredAfterAPushTheyVotedAgainstCostsOneTowardTheLeader() {
        val events = MissionRelationshipEvents(
            crew = listOf(okafor, lin, vasquez),
            leader = okafor,
            hazardPassed = true,
            anyInjury = true,
            injuredAfterPushAgainstVote = listOf(lin),
        )
        val after = Relationships().afterMission(events)
        assertEquals(-1, after.score(lin, okafor))
        assertEquals(0, after.score(okafor, lin))
        assertEquals(RelationshipState.STRAINED, after.state(okafor, lin))
    }

    @Test
    fun eventsOnTheSamePairAddUp() {
        // Passed hazard 1, then the leader aborted at hazard 2 protecting Lin; nobody hurt.
        val events = MissionRelationshipEvents(
            crew = listOf(okafor, lin),
            leader = okafor,
            hazardPassed = true,
            anyInjury = false,
            shielded = listOf(lin),
        )
        val after = Relationships().afterMission(events)
        assertEquals(2, after.score(lin, okafor))
        assertEquals(1, after.score(okafor, lin))
    }

    @Test
    fun soloFlightChangesNothing() {
        val events = MissionRelationshipEvents(listOf(okafor), okafor, hazardPassed = true, anyInjury = false)
        assertTrue(Relationships.missionChanges(events).isEmpty())
        assertEquals(Relationships(), Relationships().afterMission(events))
    }

    @Test
    fun scoresStayWithinMinusThreeAndPlusThree() {
        val high = rel(Triple(lin, okafor, 2)).withChanges(listOf(RelationshipChange(lin, okafor, 2)))
        assertEquals(3, high.score(lin, okafor))
        val low = rel(Triple(lin, okafor, -3)).withChanges(listOf(RelationshipChange(lin, okafor, -1)))
        assertEquals(-3, low.score(lin, okafor))
        assertFailsWith<IllegalArgumentException> { Relationships(mapOf(lin to mapOf(okafor to 4))) }
        assertFailsWith<IllegalArgumentException> { Relationships(mapOf(lin to mapOf(lin to 1))) }
    }

    @Test
    fun statesFollowTheScoresBothWays() {
        assertEquals(RelationshipState.BONDED, rel(Triple(lin, okafor, 2), Triple(okafor, lin, 2)).state(lin, okafor))
        assertEquals(RelationshipState.BONDED, rel(Triple(lin, okafor, 3), Triple(okafor, lin, 2)).state(okafor, lin))
        assertEquals(RelationshipState.NEUTRAL, rel(Triple(lin, okafor, 2), Triple(okafor, lin, 1)).state(lin, okafor))
        assertEquals(RelationshipState.STRAINED, rel(Triple(lin, okafor, -1), Triple(okafor, lin, 3)).state(okafor, lin))
        assertEquals(RelationshipState.DISTRUST, rel(Triple(lin, okafor, -2)).state(lin, okafor))
        assertEquals(RelationshipState.DISTRUST, rel(Triple(lin, okafor, -1), Triple(okafor, lin, -3)).state(lin, okafor))
    }

    @Test
    fun distrustRefusesToFlyTogether() {
        val r = rel(Triple(lin, okafor, -2))
        assertTrue(r.refuseToFlyTogether(okafor, lin))
        assertFalse(r.canFlyTogether(listOf(okafor, vasquez, lin)))
        assertTrue(r.canFlyTogether(listOf(okafor, vasquez)))
        assertTrue(rel(Triple(lin, okafor, -1)).canFlyTogether(listOf(okafor, lin)))
    }

    @Test
    fun bondedPairAboardAndBondedCrewmates() {
        val r = rel(Triple(reyes, okafor, 2), Triple(okafor, reyes, 3))
        assertTrue(r.bondedPairAboard(listOf(lin, okafor, reyes)))
        assertFalse(r.bondedPairAboard(listOf(lin, okafor)))
        assertEquals(listOf(okafor), r.bondedCrewmates(reyes, listOf(lin, okafor)))
        assertTrue(r.bondedCrewmates(lin, listOf(okafor, reyes)).isEmpty())
    }

    @Test
    fun negativeScoresEaseOneStepEveryThreeHoursOfShipTime() {
        val r = rel(Triple(lin, okafor, -2), Triple(okafor, lin, 2))
        assertEquals(r, r.easeForShipTime(0, 179))
        val threeHours = r.easeForShipTime(0, 180)
        assertEquals(-1, threeHours.score(lin, okafor))
        assertEquals(2, threeHours.score(okafor, lin))
        val nineHours = r.easeForShipTime(0, 9 * 60)
        assertEquals(0, nineHours.score(lin, okafor))
        assertEquals(2, nineHours.score(okafor, lin))
    }

    @Test
    fun shipTimeEasingCountsThreeHourMarksPassed() {
        val r = rel(Triple(lin, okafor, -3))
        assertEquals(-2, r.easeForShipTime(170, 190).score(lin, okafor))
        assertEquals(-3, r.easeForShipTime(190, 359).score(lin, okafor))
        assertEquals(-2, r.easeForShipTime(0, 100).easeForShipTime(100, 200).score(lin, okafor))
        assertFailsWith<IllegalArgumentException> { r.easeForShipTime(200, 100) }
    }

    @Test
    fun strainedEasesBackToNeutralAfterThreeHours() {
        val r = rel(Triple(lin, okafor, -1))
        assertEquals(RelationshipState.STRAINED, r.state(lin, okafor))
        assertEquals(RelationshipState.NEUTRAL, r.easeForShipTime(0, 180).state(lin, okafor))
    }

    @Test
    fun eachJumpMovesEveryScoreOneStepTowardZero() {
        val r = rel(
            Triple(lin, okafor, 3),
            Triple(okafor, lin, -3),
            Triple(vasquez, lin, 1),
            Triple(lin, vasquez, -1),
        )
        val jumped = r.afterJump()
        assertEquals(2, jumped.score(lin, okafor))
        assertEquals(-2, jumped.score(okafor, lin))
        assertEquals(0, jumped.score(vasquez, lin))
        assertEquals(0, jumped.score(lin, vasquez))
        assertEquals(0, jumped.score(reyes, okafor))
        assertEquals(Relationships(), jumped.afterJump().afterJump())
    }

    @Test
    fun impossibleMissionEventsAreRejected() {
        assertFailsWith<IllegalArgumentException> { MissionRelationshipEvents(listOf(okafor), lin, true, false) }
        assertFailsWith<IllegalArgumentException> { MissionRelationshipEvents(listOf(okafor, lin, vasquez, reyes), okafor, true, false) }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, false, shielded = listOf(okafor))
        }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, false, protections = listOf(Protection(lin, okafor)))
        }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, true, overruledOnFailedCalls = listOf(vasquez))
        }
        assertFailsWith<IllegalArgumentException> {
            MissionRelationshipEvents(listOf(okafor, lin), okafor, true, true, injuredAfterPushAgainstVote = listOf(okafor))
        }
        assertFailsWith<IllegalArgumentException> { Protection(lin, lin) }
    }

    @Test
    fun relationshipsSurviveAJsonRoundTrip() {
        val r = rel(Triple(lin, okafor, -2), Triple(okafor, reyes, 3))
        val text = ContractJson.json.encodeToString(Relationships.serializer(), r)
        assertEquals(r, ContractJson.json.decodeFromString(Relationships.serializer(), text))
    }

    @Test
    fun aCrewMemberWhoDiesLeavesTheTableBothWays() {
        val before = Relationships(
            mapOf(
                "Reyes" to mapOf("Okafor" to -2, "Lin" to 2),
                "Okafor" to mapOf("Reyes" to 1),
                "Lin" to mapOf("Reyes" to 2, "Vasquez" to -1),
            ),
        )
        val after = before.withoutCrewMember("Reyes")
        assertEquals(Relationships(mapOf("Lin" to mapOf("Vasquez" to -1))), after)
        assertEquals(0, after.score("Okafor", "Reyes"))
        assertEquals(before, before.withoutCrewMember("Kade"))   // someone not in the table: nothing changes
    }
}
