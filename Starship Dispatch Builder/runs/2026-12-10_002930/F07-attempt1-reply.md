# F07, attempt 1: reply

## Summary

Added Relationships.loyalProtects, which picks the Bonded crewmate a Loyal crew member protects under A.5. With two Bonded crewmates aboard it picks the lower-ranked one, and a rank tie goes to the one picked first; non-Loyal crew protect no one this way. BondedTest covers the Bonded state and how it forms and fades (A.4), the +5% safety bonus on A.1's Okafor-and-Reyes 4★ Fauna example (73%→78%, pushing 63%→68%) and the 95% cap, and Loyal protection in the fallback vote. That includes the disobedience memory changing a Loyal vote while protection stays, and the death memory taking priority.

## Questions for the developer

- A.5: when a Loyal crew member's CREWMATE_DIED_AFTER_MY_DECISION memory applies, A.5 says to protect the lowest-ranked crewmate aboard. Does that replace protecting their Bonded crewmate, or should they still protect the Bonded one? The current code protects the lowest-ranked crewmate.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/Relationships.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.LaunchRequest
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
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
 * Bonded (both scores +2 or higher) makes a shuttle safer (+5% safety, A.1, through [bondedPairAboard]) and makes
 * a Loyal crew member protect their Bonded crewmate (A.5, through [loyalProtects]).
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

    /** Whether two crew members in [crew] are Bonded, the `bondedPairAboard` of the safety check (A.1: +5%). */
    fun bondedPairAboard(crew: List<String>): Boolean = pairs(crew).any { (a, b) -> isBonded(a, b) }

    /** The crewmates in [aboard] that [member] is Bonded with, in [aboard] order (A.4, A.5 Loyal protection). */
    fun bondedCrewmates(member: String, aboard: List<String>): List<String> =
        aboard.filter { it != member && isBonded(member, it) }

    /**
     * The Bonded crewmate a Loyal [member] protects (A.5), or `null` when [member] isn't Loyal or has no Bonded
     * crewmate aboard. With two Bonded crewmates aboard, the lower-ranked one; on a tie, the one picked first for
     * the shuttle (the first in [aboard], which lists the crewmates in the shuttle's crew order).
     *
     * @param aboard the other crew members on the shuttle, in the order they were picked.
     */
    fun loyalProtects(member: CrewMember, aboard: List<CrewMember>): String? {
        if (member.trait != Trait.LOYAL) return null
        val bonded = bondedCrewmates(member.name, aboard.map { it.name }).toSet()
        return aboard.filter { it.name in bonded }.minByOrNull { it.rank }?.name
    }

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

    /** A crew member died: their scores, and everyone's toward them, leave the table (GDD v1.5 A.4). */
    fun withoutCrewMember(name: String): Relationships = normalized(
        scores.filterKeys { it != name }.mapValues { (_, row) -> row.filterKeys { it != name } },
    )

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

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/BondedTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Recruits
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.SafetyCheck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BondedTest {
    private val reyes = StartingCrew.reyes
    private val okafor = StartingCrew.okafor
    private val lin = StartingCrew.lin
    private val vasquez = StartingCrew.vasquez
    private val mira = Recruits.mira

    private val beast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)

    private fun bonded(vararg pairs: Pair<String, String>, score: Int = 2): Relationships {
        val scores = mutableMapOf<String, MutableMap<String, Int>>()
        pairs.forEach { (a, b) ->
            scores.getOrPut(a) { mutableMapOf() }[b] = score
            scores.getOrPut(b) { mutableMapOf() }[a] = score
        }
        return Relationships(scores)
    }

    // --- Bonded state (A.4) ---

    @Test
    fun bothScoresAtTwoAreBonded() {
        val r = bonded("Reyes" to "Lin")
        assertEquals(RelationshipState.BONDED, r.state("Reyes", "Lin"))
        assertTrue(r.isBonded("Lin", "Reyes"))
    }

    @Test
    fun oneScoreBelowTwoIsNotBonded() {
        val r = Relationships(mapOf("Reyes" to mapOf("Lin" to 3), "Lin" to mapOf("Reyes" to 1)))
        assertEquals(RelationshipState.NEUTRAL, r.state("Reyes", "Lin"))
        assertFalse(r.isBonded("Reyes", "Lin"))
    }

    @Test
    fun twoSuccessfulMissionsTogetherMakeABond() {
        val events = MissionRelationshipEvents(
            crew = listOf("Reyes", "Lin"), leader = "Reyes", hazardPassed = true, anyInjury = false,
        )
        val once = Relationships().afterMission(events)
        assertFalse(once.isBonded("Reyes", "Lin"))
        val twice = once.afterMission(events)
        assertTrue(twice.isBonded("Reyes", "Lin"))
    }

    @Test
    fun protectionAloneBondsOnlyOneWay() {
        val events = MissionRelationshipEvents(
            crew = listOf("Reyes", "Lin"), leader = "Reyes", hazardPassed = false, anyInjury = true,
            protections = listOf(Protection(protectedCrew = "Lin", protector = "Reyes")),
        )
        val r = Relationships().afterMission(events)
        assertEquals(2, r.score("Lin", "Reyes"))
        assertEquals(0, r.score("Reyes", "Lin"))
        assertFalse(r.isBonded("Reyes", "Lin"))
    }

    @Test
    fun aJumpCanEndABondButShipTimeDoesNot() {
        val r = bonded("Reyes" to "Lin")
        assertTrue(r.easeForShipTime(0, 600).isBonded("Reyes", "Lin"))
        assertFalse(r.afterJump().isBonded("Reyes", "Lin"))
        assertTrue(bonded("Reyes" to "Lin", score = 3).afterJump().isBonded("Reyes", "Lin"))
    }

    @Test
    fun bondedPairAboardNeedsBothOfThePairAboard() {
        val r = bonded("Reyes" to "Lin")
        assertTrue(r.bondedPairAboard(listOf("Okafor", "Reyes", "Lin")))
        assertFalse(r.bondedPairAboard(listOf("Okafor", "Reyes")))
        assertFalse(r.bondedPairAboard(listOf("Reyes")))
    }

    // --- +5% safety (A.1) ---

    @Test
    fun bondedPairAddsFivePercentToTheGddExample() {
        // Okafor (leader) and Reyes, 4★, Fauna hazard: 73% per hazard (A.1); +5% when Bonded.
        val shuttle = Shuttle(listOf(okafor, reyes), okafor)
        val planet = Planet(Resource.FUEL, 4)
        assertEquals(73, SafetyCheck.chance(shuttle, planet, beast, Action.PROCEED, false))
        assertEquals(78, SafetyCheck.chance(shuttle, planet, beast, Action.PROCEED, true))
        // Pushing deeper: 63%, and 68% when Bonded.
        assertEquals(63, SafetyCheck.chance(shuttle, planet, beast, Action.PUSH_DEEPER, false))
        assertEquals(68, SafetyCheck.chance(shuttle, planet, beast, Action.PUSH_DEEPER, true))
    }

    @Test
    fun bondedBonusStaysWithinTheNinetyFivePercentLimit() {
        val shuttle = Shuttle(listOf(okafor, reyes), okafor)
        val planet = Planet(Resource.ORE, 1)
        // 70 + 20 + 15 + 5 - 8 = 102, limited to 95.
        assertEquals(95, SafetyCheck.chance(shuttle, planet, beast, Action.PROCEED, true))
    }

    @Test
    fun relationshipsFeedTheSafetyBonus() {
        val r = bonded("Okafor" to "Reyes")
        val shuttle = Shuttle(listOf(okafor, reyes), okafor)
        val planet = Planet(Resource.FUEL, 4)
        val aboard = r.bondedPairAboard(shuttle.crew.map { it.name })
        assertEquals(78, SafetyCheck.chance(shuttle, planet, beast, Action.PROCEED, aboard))
    }

    // --- Loyal protects a Bonded crewmate (A.5) ---

    @Test
    fun loyalProtectsTheirBondedCrewmate() {
        val r = bonded("Reyes" to "Vasquez")
        assertEquals("Vasquez", r.loyalProtects(reyes, listOf(okafor, vasquez)))
    }

    @Test
    fun loyalWithoutABondedCrewmateProtectsNoOne() {
        val r = bonded("Okafor" to "Vasquez")
        assertNull(r.loyalProtects(reyes, listOf(okafor, vasquez)))
    }

    @Test
    fun onlyLoyalCrewProtectABondedCrewmate() {
        val r = bonded("Okafor" to "Lin")
        assertNull(r.loyalProtects(okafor, listOf(lin)))
    }

    @Test
    fun loyalWithTwoBondedCrewmatesProtectsTheLowerRanked() {
        val r = bonded("Mira" to "Reyes", "Mira" to "Lin")
        assertEquals("Lin", r.loyalProtects(mira, listOf(reyes, lin)))
    }

    @Test
    fun loyalRankTieGoesToTheCrewmatePickedFirst() {
        val r = bonded("Mira" to "Reyes", "Mira" to "Vasquez")
        assertEquals("Vasquez", r.loyalProtects(mira, listOf(vasquez, reyes)))
        assertEquals("Reyes", r.loyalProtects(mira, listOf(reyes, vasquez)))
    }

    @Test
    fun loyalFallbackVoteProtectsTheBondedCrewmateUnderEveryOrder() {
        val r = bonded("Reyes" to "Lin")
        val aboard = listOf(okafor, lin)
        val expected = mapOf(
            Order.BRING_IT_HOME to Action.PUSH_DEEPER,
            Order.NOBODY_GETS_HURT to Action.PROCEED,
            Order.YOUR_CALL to Action.PROCEED,
        )
        expected.forEach { (order, action) ->
            val vote = CrewRules.fallbackVote(
                member = reyes, order = order, planet = Planet(Resource.ORE, 2), hazard = caveIn, aboard = aboard,
                memories = CrewMemoryLog(), sector = 1, crewInjuredOnShip = false,
                bondedCrewmate = r.loyalProtects(reyes, aboard),
            )
            assertEquals(CrewRules.FallbackVote(action, "Lin"), vote, "under $order")
        }
    }

    @Test
    fun disobedienceMemoryChangesTheActionButLoyalStillProtects() {
        val r = bonded("Reyes" to "Lin")
        val aboard = listOf(lin)
        val memories = CrewMemoryLog(
            listOf(CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, sector = 1, hazard = caveIn, crewmate = "Lin")),
        )
        val vote = CrewRules.fallbackVote(
            member = reyes, order = Order.NOBODY_GETS_HURT, planet = Planet(Resource.ORE, 2), hazard = caveIn,
            aboard = aboard, memories = memories, sector = 1, crewInjuredOnShip = false,
            bondedCrewmate = r.loyalProtects(reyes, aboard),
        )
        assertEquals(CrewRules.FallbackVote(Action.ABORT, "Lin"), vote)
    }

    @Test
    fun deathMemoryProtectsTheLowestRankedInsteadOfTheBondedCrewmate() {
        val r = bonded("Mira" to "Reyes")
        val aboard = listOf(reyes, lin)
        val memories = CrewMemoryLog(
            listOf(CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, sector = 2, hazard = beast, crewmate = "Kade")),
        )
        val vote = CrewRules.fallbackVote(
            member = mira, order = Order.BRING_IT_HOME, planet = Planet(Resource.FUEL, 3), hazard = beast,
            aboard = aboard, memories = memories, sector = 2, crewInjuredOnShip = false,
            bondedCrewmate = r.loyalProtects(mira, aboard),
        )
        assertEquals(CrewRules.FallbackVote(Action.ABORT, "Lin"), vote)
    }
}
```