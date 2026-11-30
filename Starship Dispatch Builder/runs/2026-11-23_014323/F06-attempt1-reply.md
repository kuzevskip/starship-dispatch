# F06, attempt 1: reply

## Summary

Added `Relationships` (crew package): directed scores from −3 to +3 starting at 0, the Bonded/Neutral/Strained/Distrust states, refusal to fly together, Bonded-pair detection for the safety check, mission changes from A.4's event table (net per pair, reusing B.5's `RelationshipChange`, nothing on solo flights), easing of negative scores every 3 hours of ship time, and easing of all scores with each jump. `RelationshipsTest` covers every A.4 row, the state thresholds, clamping, easing, and the B.5 example (shielded Vasquez +1 toward Okafor).

## Questions for the developer

- A.4: Is "every 3 hours of ship time" counted on the run's ship clock (every 3-hour mark eases all negative scores, as implemented), or separately for each score from when it became negative?
- A.4: Are a mission's changes to one pair added up before the −3/+3 limit is applied (as implemented), or applied one by one? When a change is cut by the limit, should the report's relationshipChanges (B.5) show the event's change or the change actually applied?
- A.4: What counts as the leader's call having "failed" for the Overruled row: a failed safety check, an injury, a death, or an Abort that lost cargo? The mission rules must supply this; it is taken as input here.
- A.4: Do the scores of a crew member who dies stay in the table? Does a recruit joining mid-run start at 0 toward everyone (as the missing-entry default implies)?
- A.4: Can a crew member be shielded or protected more than once per mission? Only the Overruled row says "at most once per mission". Protections and shields are currently counted each time.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/Relationships.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.LaunchRequest
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import kotlinx.serialization.Serializable

/**
 * How two crew members stand with each other, as the player sees it. GDD A.4, 2.6 Relationships.
 *
 * - [BONDED]: both scores +2 or higher (safer together, A.1).
 * - [STRAINED]: either score -1 (one bad experience).
 * - [DISTRUST]: either score -2 or lower; they refuse to fly together.
 * - [NEUTRAL]: anything else.
 */
@Serializable
enum class RelationshipState {
    BONDED,
    NEUTRAL,
    STRAINED,
    DISTRUST,
}

/** A crew member who took [protectedCrew]'s injury instead of them (A.2 Protect, A.4). */
data class Protection(
    val protectedCrew: String,
    val protector: String,
) {
    init {
        require(protectedCrew != protector) { "A crew member can't protect themselves (A.2)" }
    }
}

/**
 * What happened on one mission that changes relationships when the shuttle returns. GDD A.4.
 *
 * The mission resolution (who passed, who was injured, whose call failed) is decided by the mission rules; this
 * only lists the A.4 events that came out of it.
 *
 * @param crew the names of everyone aboard, the leader included.
 * @param hazardPassed whether at least one hazard was passed.
 * @param anyInjury whether anyone aboard was injured.
 * @param protections each injury a crewmate took for someone else ("Protected by them").
 * @param shielded the crew members the leader aborted to protect ("Shielded by them", toward the leader).
 * @param overruledOnFailedCalls the crew members overruled by the leader on a call that then failed, once per
 *   such call; counted at most once per crew member per mission.
 * @param injuredAfterPushAgainstVote the crew members injured after the crew pushed deeper while they voted
 *   otherwise.
 */
data class MissionRelationshipEvents(
    val crew: List<String>,
    val leader: String,
    val hazardPassed: Boolean,
    val anyInjury: Boolean,
    val protections: List<Protection> = emptyList(),
    val shielded: List<String> = emptyList(),
    val overruledOnFailedCalls: List<String> = emptyList(),
    val injuredAfterPushAgainstVote: List<String> = emptyList(),
) {
    init {
        require(crew.size in 1..LaunchRequest.MAX_CREW) { "A shuttle carries 1 to ${LaunchRequest.MAX_CREW} crew, had ${crew.size}" }
        require(crew.toSet().size == crew.size) { "A crew member can't be aboard twice" }
        require(leader in crew) { "The leader $leader must be aboard" }
        protections.forEach {
            require(it.protectedCrew in crew && it.protector in crew) { "Protection $it must be between crew aboard" }
        }
        require(protections.isEmpty() || anyInjury) { "A protector took an injury, so the mission had one" }
        shielded.forEach {
            require(it in crew && it != leader) { "Only a crewmate of the leader can be shielded, not $it" }
        }
        overruledOnFailedCalls.forEach {
            require(it in crew && it != leader) { "Only a crewmate of the leader can be overruled, not $it" }
        }
        injuredAfterPushAgainstVote.forEach {
            require(it in crew && it != leader) { "The leader's vote is the decision, so only a crewmate can vote otherwise, not $it" }
        }
        require(injuredAfterPushAgainstVote.isEmpty() || anyInjury) { "An injured crew member means the mission had an injury" }
    }
}

/**
 * Every crew member's relationship score toward every other crew member. GDD A.4, 2.6 Relationships.
 *
 * Scores run from -3 to +3 and start at 0 (a missing entry is 0). Mission changes apply when the shuttle
 * returns; negative scores ease one step toward 0 every 3 hours of ship time, and every score eases one step
 * toward 0 with each jump.
 *
 * @param scores the score of `scores[from][to]`: how `from` feels about `to`. Zero scores are left out.
 */
@Serializable
data class Relationships(
    val scores: Map<String, Map<String, Int>> = emptyMap(),
) {
    init {
        scores.forEach { (from, row) ->
            row.forEach { (to, score) ->
                require(from != to) { "$from can't have a relationship with themselves" }
                require(score in MIN_SCORE..MAX_SCORE) { "Scores run from $MIN_SCORE to $MAX_SCORE, $from toward $to was $score" }
            }
        }
    }

    /** How [from] feels about [to]; 0 if nothing has happened between them. */
    fun score(from: String, to: String): Int {
        require(from != to) { "$from can't have a relationship with themselves" }
        return scores[from]?.get(to) ?: 0
    }

    /** The state the player sees between [a] and [b] (A.4). Distrust comes before Strained, Strained before Bonded. */
    fun state(a: String, b: String): RelationshipState {
        val ab = score(a, b)
        val ba = score(b, a)
        return when {
            ab <= DISTRUST_AT_OR_BELOW || ba <= DISTRUST_AT_OR_BELOW -> RelationshipState.DISTRUST
            ab == STRAINED_AT || ba == STRAINED_AT -> RelationshipState.STRAINED
            ab >= BONDED_AT_OR_ABOVE && ba >= BONDED_AT_OR_ABOVE -> RelationshipState.BONDED
            else -> RelationshipState.NEUTRAL
        }
    }

    fun isBonded(a: String, b: String): Boolean = state(a, b) == RelationshipState.BONDED

    /** Distrust: they refuse to fly together (A.4). */
    fun refuseToFlyTogether(a: String, b: String): Boolean = state(a, b) == RelationshipState.DISTRUST

    /** Whether [crew] can share a shuttle: no pair among them is in Distrust (A.4). */
    fun canFlyTogether(crew: List<String>): Boolean = pairs(crew).none { (a, b) -> refuseToFlyTogether(a, b) }

    /** Whether two crew members in [crew] are Bonded, the `bondedPairAboard` of the safety check (A.1). */
    fun bondedPairAboard(crew: List<String>): Boolean = pairs(crew).any { (a, b) -> isBonded(a, b) }

    /** The crewmates in [aboard] that [member] is Bonded with, in [aboard] order (A.4, A.5 Loyal protection). */
    fun bondedCrewmates(member: String, aboard: List<String>): List<String> =
        aboard.filter { it != member && isBonded(member, it) }

    /**
     * Applies [changes]. Changes to the same pair are added up first, then the score is kept within -3 to +3.
     */
    fun withChanges(changes: List<RelationshipChange>): Relationships {
        if (changes.isEmpty()) return this
        val net = linkedMapOf<Pair<String, String>, Int>()
        changes.forEach { net[it.from to it.to] = (net[it.from to it.to] ?: 0) + it.change }
        val result = scores.mapValues { it.value.toMutableMap() }.toMutableMap()
        net.forEach { (pair, delta) ->
            val (from, to) = pair
            val row = result.getOrPut(from) { mutableMapOf() }
            row[to] = ((row[to] ?: 0) + delta).coerceIn(MIN_SCORE, MAX_SCORE)
        }
        return normalized(result)
    }

    /** The relationships once a shuttle with [events] has returned (A.4: changes apply when the shuttle returns). */
    fun afterMission(events: MissionRelationshipEvents): Relationships = withChanges(missionChanges(events))

    /**
     * Ship time ran from [fromShipMinutes] to [toShipMinutes] (all ship time so far, as in the ship clock):
     * negative scores move one step toward 0 for every 3-hour mark passed. Positive scores don't change (A.4).
     */
    fun easeForShipTime(fromShipMinutes: Long, toShipMinutes: Long): Relationships {
        require(fromShipMinutes >= 0) { "Ship time can't be negative, was $fromShipMinutes" }
        require(toShipMinutes >= fromShipMinutes) { "Ship time can't run backwards, $fromShipMinutes to $toShipMinutes" }
        val steps = toShipMinutes / EASE_EVERY_SHIP_MINUTES - fromShipMinutes / EASE_EVERY_SHIP_MINUTES
        if (steps == 0L) return this
        return mapScores { score ->
            if (score < 0) (score.toLong() + steps).coerceAtMost(0L).toInt() else score
        }
    }

    /** Each jump: every score moves one step toward 0 (A.4). */
    fun afterJump(): Relationships = mapScores { score ->
        when {
            score > 0 -> score - 1
            score < 0 -> score + 1
            else -> 0
        }
    }

    private fun mapScores(transform: (Int) -> Int): Relationships =
        normalized(scores.mapValues { (_, row) -> row.mapValues { transform(it.value) } })

    companion object {
        const val MIN_SCORE = -3
        const val MAX_SCORE = 3

        /** Bonded: both scores +2 or higher (A.4). */
        const val BONDED_AT_OR_ABOVE = 2

        /** Strained: either score -1 (A.4). */
        const val STRAINED_AT = -1

        /** Distrust: either score -2 or lower (A.4). */
        const val DISTRUST_AT_OR_BELOW = -2

        /** Mission together with at least one hazard passed and no injury (A.4). */
        const val MISSION_TOGETHER = 1

        /** Protected by them: they took my injury (A.4). */
        const val PROTECTED_BY = 2

        /** Shielded by them: they aborted to protect me (A.4). */
        const val SHIELDED_BY = 1

        /** Overruled by the leader, and the leader's call then failed; at most once per mission (A.4). */
        const val OVERRULED_CALL_FAILED = -1

        /** Injured after the crew pushed deeper and I voted otherwise (A.4). */
        const val HURT_BY_PUSH = -1

        /** Negative scores move 1 step toward 0 every 3 hours of ship time (A.4). */
        const val EASE_EVERY_SHIP_HOURS = 3L
        const val EASE_EVERY_SHIP_MINUTES = EASE_EVERY_SHIP_HOURS * 60L

        /**
         * The relationship changes of one mission, net per pair, as the report lists them (B.5). A solo flight
         * changes nothing (A.2). Pairs come in the order their first event is listed in A.4's table.
         */
        fun missionChanges(events: MissionRelationshipEvents): List<RelationshipChange> {
            if (events.crew.size == 1) return emptyList()
            val deltas = linkedMapOf<Pair<String, String>, Int>()
            fun add(from: String, to: String, delta: Int) {
                deltas[from to to] = (deltas[from to to] ?: 0) + delta
            }
            if (events.hazardPassed && !events.anyInjury) {
                for (a in events.crew) for (b in events.crew) if (a != b) add(a, b, MISSION_TOGETHER)
            }
            events.protections.forEach { add(it.protectedCrew, it.protector, PROTECTED_BY) }
            events.shielded.forEach { add(it, events.leader, SHIELDED_BY) }
            events.overruledOnFailedCalls.distinct().forEach { add(it, events.leader, OVERRULED_CALL_FAILED) }
            events.injuredAfterPushAgainstVote.forEach { add(it, events.leader, HURT_BY_PUSH) }
            return deltas.filter { it.value != 0 }.map { (pair, change) -> RelationshipChange(pair.first, pair.second, change) }
        }

        private fun pairs(crew: List<String>): List<Pair<String, String>> {
            val distinct = crew.distinct()
            return distinct.flatMapIndexed { i, a -> distinct.drop(i + 1).map { b -> a to b } }
        }

        private fun normalized(scores: Map<String, Map<String, Int>>): Relationships =
            Relationships(
                scores.mapValues { (_, row) -> row.filterValues { it != 0 } }.filterValues { it.isNotEmpty() },
            )
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RelationshipsTest.kt

```kotlin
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
}
```