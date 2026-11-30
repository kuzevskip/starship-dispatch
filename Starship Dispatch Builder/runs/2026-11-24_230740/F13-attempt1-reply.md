# F13, attempt 1: reply

## Summary

Added `HazardResolver` (rules package) with `HazardResolution` and `HazardInjury`. It resolves one hazard as A.2, A.3 and 2.9 describe: the leader's vote is the decision; the A.1 safety check is rolled with a seeded `Random`; cargo comes from A.8; protect and shield follow A.2, with the highest-ranked protector winning; a failed check injures one random crew member, and on 4–5★ planets that crew member dies at 25% (12.5% with a Medic aboard). It also sets the Disobeyed or Acted-against-type tag, plus injury durations of 2 hours (1 hour with the Medbay). `HazardResolverTest` covers the A.1, A.8 and B.5 worked examples with scripted and seeded randomness.

## Questions for the developer

- A.2: when several crew members of the same highest rank protect the same person, who protects? (Implemented: the first of them in the shuttle's crew order.)
- A.2: if a protector is themselves protected by someone else, does the injury pass on a second time? (Implemented: only one redirect; the direct protector takes it.)
- A.3: is the injured crew member picked uniformly from everyone aboard, the leader included? (Implemented: uniform over the whole crew, then redirected to the protector.)
- A.3: when the Medic is the injured crew member, does their presence still halve their own chance of death? (Implemented: yes, any Medic aboard halves it.)
- A.2/2.8: is a memory-driven decision that doesn't go against the order (e.g. Okafor aborting under "Your call") also tagged Acted against type? (Implemented: the tag is only produced in place of Disobeyed, as A.2 states.)

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardResolver.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Protection
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import kotlin.random.Random

/**
 * The injury of a failed check. GDD A.3, A.2 Protect.
 *
 * @param injured the crew member who took the injury.
 * @param protectedCrew the crew member the injury struck first, when a protector ([injured]) took it instead.
 * @param died whether the injured crew member died (4-5 stars only, A.3).
 */
data class HazardInjury(
    val injured: String,
    val protectedCrew: String? = null,
    val died: Boolean = false,
) {
    init {
        require(protectedCrew != injured) { "A crew member can't protect themselves (A.2)" }
    }

    /** The protection that happened, for the relationship changes ("Protected by them", A.4). */
    val protection: Protection? get() = protectedCrew?.let { Protection(protectedCrew = it, protector = injured) }
}

/**
 * What happened at one hazard. GDD A.2, A.3, 2.9.
 *
 * @param decision the leader's vote, which is the decision (A.2).
 * @param decidedBy the leader's name.
 * @param safetyChance the A.1 chance of passing in percent, or `null` when no check was made (Abort, or
 *   proceeding at an Opportunity hazard).
 * @param passed whether the crew got past the hazard; an Abort never passes.
 * @param cargo this hazard's cargo (A.8); 0 unless passed.
 * @param injury the injury of a failed check (A.3); `null` otherwise.
 * @param shielded the crewmate the leader protected while aborting (A.2).
 * @param leaderTag [ReportTagKind.DISOBEYED] or [ReportTagKind.ACTED_AGAINST_TYPE] when the decision went
 *   against the order (A.2); `null` otherwise.
 * @param overruled the crewmates whose vote differed from the decision, in shuttle order.
 */
data class HazardResolution(
    val hazard: Hazard,
    val decision: Action,
    val decidedBy: String,
    val safetyChance: Int?,
    val passed: Boolean,
    val cargo: Int,
    val injury: HazardInjury?,
    val shielded: String?,
    val leaderTag: ReportTagKind?,
    val overruled: List<String>,
) {
    init {
        require(decision != Action.ABORT || (!passed && safetyChance == null && injury == null)) {
            "An Abort has no check, passes nothing and injures no one (A.2)"
        }
        require(passed || decision == Action.ABORT || injury != null) { "A failed check injures one crew member (A.3)" }
        require(injury == null || !passed) { "Only a failed check injures (A.3)" }
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(passed || cargo == 0) { "A hazard that wasn't passed brings no cargo (A.3)" }
        require(shielded == null || decision == Action.ABORT) { "Only an Abort shields (A.2)" }
        require(shielded != decidedBy) { "The leader can't shield themselves" }
        require(leaderTag == null || leaderTag != ReportTagKind.SHIELDED) { "The leader's tag is Disobeyed or Acted against type" }
    }

    /** Whether the check failed (as opposed to an Abort). */
    val failedCheck: Boolean get() = !passed && decision != Action.ABORT

    /** The mission ends after an Abort or a failed check (A.2, A.3); after the last hazard the caller ends it too. */
    val endsMission: Boolean get() = !passed

    /** This hazard as a step for cargo and return time (A.8). */
    val step: HazardStep get() = HazardStep(hazard, decision, passed)
}

/**
 * Resolves one hazard: the leader's decision, the safety check, protect and shield, injury and death.
 * GDD A.2, A.3, 2.9.
 *
 * Random draws, in this order, all with [Random.nextInt] (GDD 4.6 stage 8, seeded in tests):
 * 1. the safety check, `nextInt(100) < chance`, only when the decision needs a check (A.1);
 * 2. on a failure, the crew member struck, `nextInt(crew size)` over the shuttle's crew in order;
 * 3. on 4-5 stars, whether the injured crew member dies, `nextInt(1000) < chance in per mille`.
 */
object HazardResolver {
    /** The safety check rolls a whole percent. */
    const val CHECK_ROLL = 100

    /** Deaths are possible on 4-5 star planets only (A.3). */
    const val DEATH_MIN_STARS = 4

    const val PER_MILLE = 1000

    /** 25% chance that the injured crew member dies (A.3). */
    const val DEATH_CHANCE_PER_MILLE = 250

    /** 12.5% with a Medic aboard (A.3, 2.6). */
    const val DEATH_CHANCE_WITH_MEDIC_PER_MILLE = 125

    /** An injury takes 2 hours of ship time (A.3). */
    const val INJURY_SHIP_MINUTES = 120L

    /** 1 hour with the Medbay (A.3, 2.12). */
    const val INJURY_WITH_MEDBAY_SHIP_MINUTES = 60L

    /**
     * Resolves [hazard] for [shuttle] on [planet] under [order].
     *
     * @param votes every crew member's vote, by name: exactly the shuttle's crew. A vote may protect a crewmate
     *   aboard, never the voter (so no one protects on a solo flight, A.2).
     * @param fuelRefinery whether the Fuel Refinery was bought before the launch (A.8).
     * @param bondedPairAboard whether a Bonded pair is aboard (A.1, A.4).
     */
    fun resolve(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        order: Order,
        votes: Map<String, CrewDecision>,
        fuelRefinery: Boolean,
        random: Random,
        bondedPairAboard: Boolean = false,
    ): HazardResolution {
        requireVotes(shuttle, votes)
        val leader = shuttle.leader
        val leaderVote = votes.getValue(leader.name)
        val decision = leaderVote.action
        val overruled = shuttle.crew
            .filter { it.name != leader.name && votes.getValue(it.name).action != decision }
            .map { it.name }
        val tag = leaderTag(leader, order, decision)
        val chance = SafetyCheck.chance(shuttle, planet, hazard, decision, bondedPairAboard)

        if (decision == Action.ABORT) {
            return HazardResolution(
                hazard = hazard,
                decision = decision,
                decidedBy = leader.name,
                safetyChance = null,
                passed = false,
                cargo = 0,
                injury = null,
                shielded = leaderVote.protect,
                leaderTag = tag,
                overruled = overruled,
            )
        }

        val passed = chance == null || random.nextInt(CHECK_ROLL) < chance
        val cargo = if (passed) CargoAndTime.hazardCargo(planet, hazard, decision, shuttle.crew, fuelRefinery) else 0
        val injury = if (passed) null else injure(shuttle, planet, votes, random)
        return HazardResolution(
            hazard = hazard,
            decision = decision,
            decidedBy = leader.name,
            safetyChance = chance,
            passed = passed,
            cargo = cargo,
            injury = injury,
            shielded = null,
            leaderTag = tag,
            overruled = overruled,
        )
    }

    /**
     * Who protects whom: protected name to protector name (A.2). If several protect the same person, the highest
     * rank does; on a tie, the first of them in the shuttle's crew order.
     */
    fun protectors(shuttle: Shuttle, votes: Map<String, CrewDecision>): Map<String, String> {
        requireVotes(shuttle, votes)
        return shuttle.crew
            .filter { votes.getValue(it.name).protect != null }
            .groupBy { votes.getValue(it.name).protect!! }
            .mapValues { (_, protectors) -> protectors.maxBy { it.rank }.name }
    }

    /** The decision goes against the order: Abort under "Bring it home", Push deeper under "Nobody gets hurt" (A.2). */
    fun disobeys(order: Order, decision: Action): Boolean = when (order) {
        Order.BRING_IT_HOME -> decision == Action.ABORT
        Order.NOBODY_GETS_HURT -> decision == Action.PUSH_DEEPER
        Order.YOUR_CALL -> false
    }

    /**
     * The leader's tag (A.2): Disobeyed when the decision goes against the order; Acted against type instead when
     * a strong memory added that action, i.e. the leader's trait doesn't allow it (A.5: only memories add actions).
     */
    fun leaderTag(leader: CrewMember, order: Order, decision: Action): ReportTagKind? = when {
        !disobeys(order, decision) -> null
        decision in CrewRules.traitActions(leader.trait, order) -> ReportTagKind.DISOBEYED
        else -> ReportTagKind.ACTED_AGAINST_TYPE
    }

    /** The chance that an injured crew member dies, in per mille, or `null` below 4 stars (A.3). */
    fun deathChancePerMille(shuttle: Shuttle, planet: Planet): Int? = when {
        planet.danger < DEATH_MIN_STARS -> null
        shuttle.hasClass(CrewClass.MEDIC) -> DEATH_CHANCE_WITH_MEDIC_PER_MILLE
        else -> DEATH_CHANCE_PER_MILLE
    }

    /** How long an injury lasts in ship time, from the shuttle's return (A.3). */
    fun injuryShipMinutes(medbay: Boolean): Long = if (medbay) INJURY_WITH_MEDBAY_SHIP_MINUTES else INJURY_SHIP_MINUTES

    private fun injure(shuttle: Shuttle, planet: Planet, votes: Map<String, CrewDecision>, random: Random): HazardInjury {
        val struck = shuttle.crew[random.nextInt(shuttle.crew.size)].name
        val protector = protectors(shuttle, votes)[struck]
        val injured = protector ?: struck
        val died = deathChancePerMille(shuttle, planet)?.let { random.nextInt(PER_MILLE) < it } ?: false
        return HazardInjury(injured = injured, protectedCrew = if (protector != null) struck else null, died = died)
    }

    private fun requireVotes(shuttle: Shuttle, votes: Map<String, CrewDecision>) {
        val names = shuttle.crew.map { it.name }
        require(votes.keys == names.toSet()) { "Every crew member aboard votes once: expected $names, had ${votes.keys}" }
        votes.forEach { (voter, vote) ->
            val protect = vote.protect ?: return@forEach
            require(protect != voter) { "$voter can't protect themselves (A.2)" }
            require(protect in names) { "$voter protects $protect, who isn't aboard" }
        }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardResolverTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Protection
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** GDD A.2 Actions and Decisions, A.3 Failure, Injury and Death, 2.9; A.1 and A.8 worked examples. */
class HazardResolverTest {
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val beast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val opportunity = Hazard("Crystal vein", HazardCategory.OPPORTUNITY)

    /** Hands out the given rolls to nextInt(until) and fails on any other draw. */
    private class ScriptedRandom(vararg values: Int) : Random() {
        private val queue = ArrayDeque(values.toList())
        val left: Int get() = queue.size
        override fun nextBits(bitCount: Int): Int = fail("unexpected random draw")
        override fun nextInt(until: Int): Int {
            val v = queue.removeFirstOrNull() ?: fail("no more scripted rolls")
            if (v !in 0 until until) fail("roll $v outside 0 until $until")
            return v
        }
    }

    private fun vote(action: Action, protect: String? = null) = CrewDecision(action, protect, "...")

    private fun resolve(
        crew: List<CrewMember>,
        leader: CrewMember,
        planet: Planet,
        hazard: Hazard,
        votes: Map<String, CrewDecision>,
        random: Random,
        order: Order = Order.YOUR_CALL,
        fuelRefinery: Boolean = false,
    ) = HazardResolver.resolve(Shuttle(crew, leader), planet, hazard, order, votes, fuelRefinery, random)

    @Test
    fun b5OkaforAbortsProtectingVasquezSoVasquezIsShieldedAndOkaforActedAgainstType() {
        val random = ScriptedRandom()
        val r = resolve(
            listOf(vasquez, okafor), okafor, Planet(Resource.FUEL, 4), beast,
            mapOf("Vasquez" to vote(Action.PUSH_DEEPER), "Okafor" to vote(Action.ABORT, "Vasquez")),
            random, order = Order.BRING_IT_HOME,
        )
        assertEquals(Action.ABORT, r.decision)
        assertEquals("Okafor", r.decidedBy)
        assertNull(r.safetyChance)
        assertFalse(r.passed)
        assertFalse(r.failedCheck)
        assertEquals(0, r.cargo)
        assertNull(r.injury)
        assertEquals("Vasquez", r.shielded)
        assertEquals(ReportTagKind.ACTED_AGAINST_TYPE, r.leaderTag)
        assertEquals(listOf("Vasquez"), r.overruled)
        assertTrue(r.endsMission)
        assertEquals(HazardStep(beast, Action.ABORT, false), r.step)
    }

    @Test
    fun theLeadersVoteIsTheDecision() {
        val r = resolve(
            listOf(lin, okafor), lin, Planet(Resource.ORE, 3), acidStorm,
            mapOf("Lin" to vote(Action.PROCEED), "Okafor" to vote(Action.PUSH_DEEPER)),
            ScriptedRandom(0),
        )
        assertEquals(Action.PROCEED, r.decision)
        assertEquals("Lin", r.decidedBy)
        assertEquals(listOf("Okafor"), r.overruled)
    }

    @Test
    fun a1OkaforAndLinAtTheAcidStormHave53PercentAnd43WhenPushing() {
        val ore3 = Planet(Resource.ORE, 3)
        val crew = listOf(okafor, lin)
        val proceed = mapOf("Okafor" to vote(Action.PROCEED), "Lin" to vote(Action.PROCEED))
        val pass = resolve(crew, okafor, ore3, acidStorm, proceed, ScriptedRandom(52))
        assertEquals(53, pass.safetyChance)
        assertTrue(pass.passed)
        assertEquals(67, pass.cargo)
        assertFalse(pass.endsMission)
        val fail = resolve(crew, okafor, ore3, acidStorm, proceed, ScriptedRandom(53, 0))
        assertFalse(fail.passed)
        assertTrue(fail.failedCheck)

        val push = mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Lin" to vote(Action.PROCEED))
        val pushed = resolve(crew, okafor, ore3, acidStorm, push, ScriptedRandom(42))
        assertEquals(43, pushed.safetyChance)
        assertEquals(100, pushed.cargo)
    }

    @Test
    fun a1OkaforAndVasquezAtTheTerritorialBeastHave65PercentAnd55WhenPushing() {
        val fuel4 = Planet(Resource.FUEL, 4)
        val crew = listOf(okafor, vasquez)
        val proceed = mapOf("Okafor" to vote(Action.PROCEED), "Vasquez" to vote(Action.PROCEED))
        assertEquals(65, resolve(crew, okafor, fuel4, beast, proceed, ScriptedRandom(0)).safetyChance)
        val push = mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Vasquez" to vote(Action.PUSH_DEEPER))
        val pushed = resolve(crew, okafor, fuel4, beast, push, ScriptedRandom(54))
        assertEquals(55, pushed.safetyChance)
        assertTrue(pushed.passed)
        assertEquals(112, pushed.cargo)
    }

    @Test
    fun a1OkaforAndReyesAtAFaunaHazardHave73Percent() {
        val r = resolve(
            listOf(okafor, reyes), okafor, Planet(Resource.FUEL, 4), beast,
            mapOf("Okafor" to vote(Action.PROCEED), "Reyes" to vote(Action.PROCEED)),
            ScriptedRandom(72),
        )
        assertEquals(73, r.safetyChance)
        assertTrue(r.passed)
        assertEquals(75, r.cargo)
    }

    @Test
    fun a8ThreeStarFuelHazardBrings45Proceeding67PushedAnd54WithTheRefinery() {
        val fuel3 = Planet(Resource.FUEL, 3)
        val crew = listOf(okafor, reyes)
        fun run(action: Action, refinery: Boolean) = resolve(
            crew, okafor, fuel3, beast, mapOf("Okafor" to vote(action), "Reyes" to vote(action)),
            ScriptedRandom(0), fuelRefinery = refinery,
        ).cargo
        assertEquals(45, run(Action.PROCEED, false))
        assertEquals(67, run(Action.PUSH_DEEPER, false))
        assertEquals(54, run(Action.PROCEED, true))
    }

    @Test
    fun proceedingAtAnOpportunityHazardHasNoCheckAndAlwaysPasses() {
        val random = ScriptedRandom()
        val r = resolve(
            listOf(okafor, reyes), okafor, Planet(Resource.ORE, 2), opportunity,
            mapOf("Okafor" to vote(Action.PROCEED), "Reyes" to vote(Action.PROCEED)), random,
        )
        assertNull(r.safetyChance)
        assertTrue(r.passed)
        assertEquals(60, r.cargo)
    }

    @Test
    fun a8PushingDeeperAtAnOpportunityHazardIsCheckedAndDoublesTheShare() {
        val r = resolve(
            listOf(okafor, reyes), okafor, Planet(Resource.ORE, 2), opportunity,
            mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Reyes" to vote(Action.PROCEED)), ScriptedRandom(0),
        )
        assertEquals(59, r.safetyChance)
        assertEquals(120, r.cargo)
    }

    @Test
    fun aFailedCheckLosesTheShareInjuresOneCrewMemberAndEndsTheMission() {
        val random = ScriptedRandom(99, 1)
        val r = resolve(
            listOf(okafor, lin, reyes), okafor, Planet(Resource.ORE, 3), acidStorm,
            mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Lin" to vote(Action.ABORT), "Reyes" to vote(Action.PROCEED)), random,
        )
        assertFalse(r.passed)
        assertEquals(0, r.cargo)
        assertEquals(HazardInjury("Lin"), r.injury)
        assertNull(r.injury!!.protection)
        assertTrue(r.endsMission)
        assertEquals(0, random.left)   // 3 stars: no death roll
    }

    @Test
    fun theProtectorTakesTheInjuryInstead() {
        val r = resolve(
            listOf(okafor, reyes, lin), okafor, Planet(Resource.ORE, 3), acidStorm,
            mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Reyes" to vote(Action.PROCEED, "Lin"), "Lin" to vote(Action.PROCEED)),
            ScriptedRandom(99, 2),
        )
        assertEquals(HazardInjury("Reyes", protectedCrew = "Lin"), r.injury)
        assertEquals(Protection(protectedCrew = "Lin", protector = "Reyes"), r.injury!!.protection)
    }

    @Test
    fun anUnprotectedCrewMemberStruckTakesTheInjuryThemselves() {
        val r = resolve(
            listOf(okafor, reyes, lin), okafor, Planet(Resource.ORE, 3), acidStorm,
            mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Reyes" to vote(Action.PROCEED, "Lin"), "Lin" to vote(Action.PROCEED)),
            ScriptedRandom(99, 0),
        )
        assertEquals(HazardInjury("Okafor"), r.injury)
    }

    @Test
    fun whenSeveralProtectTheSamePersonTheHighestRankDoes() {
        val votes = mapOf(
            "Lin" to vote(Action.PROCEED), "Reyes" to vote(Action.PROCEED, "Lin"), "Okafor" to vote(Action.PROCEED, "Lin"),
        )
        val crew = listOf(lin, reyes, okafor)
        assertEquals(mapOf("Lin" to "Okafor"), HazardResolver.protectors(Shuttle(crew, lin), votes))
        val r = resolve(crew, lin, Planet(Resource.ORE, 3), acidStorm, votes, ScriptedRandom(99, 0))
        assertEquals(HazardInjury("Okafor", protectedCrew = "Lin"), r.injury)
    }

    @Test
    fun onlyALeaderWhoAbortsWhileProtectingShields() {
        val proceeding = resolve(
            listOf(okafor, reyes), okafor, Planet(Resource.FUEL, 4), beast,
            mapOf("Okafor" to vote(Action.PROCEED, "Reyes"), "Reyes" to vote(Action.PROCEED)), ScriptedRandom(0),
        )
        assertNull(proceeding.shielded)
        val crewmateProtects = resolve(
            listOf(lin, reyes), lin, Planet(Resource.FUEL, 4), beast,
            mapOf("Lin" to vote(Action.ABORT), "Reyes" to vote(Action.PROCEED, "Lin")), ScriptedRandom(),
        )
        assertNull(crewmateProtects.shielded)
    }

    @Test
    fun onFourStarsAnInjuredCrewMemberDiesOneTimeInFour() {
        val crew = listOf(okafor, vasquez)
        val votes = mapOf("Okafor" to vote(Action.PROCEED), "Vasquez" to vote(Action.PROCEED))
        val fuel4 = Planet(Resource.FUEL, 4)
        assertEquals(250, HazardResolver.deathChancePerMille(Shuttle(crew, okafor), fuel4))
        assertEquals(HazardInjury("Okafor", died = true), resolve(crew, okafor, fuel4, beast, votes, ScriptedRandom(99, 0, 249)).injury)
        assertEquals(HazardInjury("Okafor", died = false), resolve(crew, okafor, fuel4, beast, votes, ScriptedRandom(99, 0, 250)).injury)
    }

    @Test
    fun aMedicAboardHalvesTheChanceOfDeathTo12AndAHalfPercent() {
        val crew = listOf(okafor, lin)
        val votes = mapOf("Okafor" to vote(Action.PROCEED), "Lin" to vote(Action.PROCEED))
        val fuel5 = Planet(Resource.FUEL, 5)
        assertEquals(125, HazardResolver.deathChancePerMille(Shuttle(crew, okafor), fuel5))
        assertTrue(resolve(crew, okafor, fuel5, beast, votes, ScriptedRandom(99, 0, 124)).injury!!.died)
        assertFalse(resolve(crew, okafor, fuel5, beast, votes, ScriptedRandom(99, 0, 125)).injury!!.died)
    }

    @Test
    fun nobodyDiesBelowFourStars() {
        val shuttle = Shuttle(listOf(okafor, vasquez), okafor)
        for (danger in 1..3) assertNull(HazardResolver.deathChancePerMille(shuttle, Planet(Resource.ORE, danger)))
    }

    @Test
    fun disobeyedWhenTheLeaderGoesAgainstTheOrder() {
        assertEquals(ReportTagKind.DISOBEYED, HazardResolver.leaderTag(lin, Order.BRING_IT_HOME, Action.ABORT))
        assertEquals(ReportTagKind.DISOBEYED, HazardResolver.leaderTag(okafor, Order.NOBODY_GETS_HURT, Action.PUSH_DEEPER))
        assertEquals(ReportTagKind.ACTED_AGAINST_TYPE, HazardResolver.leaderTag(reyes, Order.BRING_IT_HOME, Action.ABORT))
        assertNull(HazardResolver.leaderTag(okafor, Order.YOUR_CALL, Action.ABORT))
        assertNull(HazardResolver.leaderTag(lin, Order.BRING_IT_HOME, Action.PROCEED))
        assertNull(HazardResolver.leaderTag(okafor, Order.BRING_IT_HOME, Action.PUSH_DEEPER))
    }

    @Test
    fun aSoloFlightFliesAt10PercentLessAndCantProtect() {
        val fuel4 = Planet(Resource.FUEL, 4)
        val r = resolve(listOf(okafor), okafor, fuel4, beast, mapOf("Okafor" to vote(Action.PROCEED)), ScriptedRandom(0))
        assertEquals(55, r.safetyChance)
        assertFailsWith<IllegalArgumentException> {
            resolve(listOf(okafor), okafor, fuel4, beast, mapOf("Okafor" to vote(Action.PROCEED, "Lin")), ScriptedRandom(0))
        }
    }

    @Test
    fun everyCrewMemberAboardVotesAndNoOneProtectsThemselves() {
        val crew = listOf(okafor, lin)
        val fuel3 = Planet(Resource.FUEL, 3)
        assertFailsWith<IllegalArgumentException> {
            resolve(crew, okafor, fuel3, beast, mapOf("Okafor" to vote(Action.PROCEED)), ScriptedRandom(0))
        }
        assertFailsWith<IllegalArgumentException> {
            resolve(crew, okafor, fuel3, beast, mapOf("Okafor" to vote(Action.PROCEED), "Lin" to vote(Action.PROCEED), "Reyes" to vote(Action.PROCEED)), ScriptedRandom(0))
        }
        assertFailsWith<IllegalArgumentException> {
            resolve(crew, okafor, fuel3, beast, mapOf("Okafor" to vote(Action.PROCEED), "Lin" to vote(Action.PROCEED, "Lin")), ScriptedRandom(0))
        }
    }

    @Test
    fun anInjuryLastsTwoHoursOfShipTimeOrOneWithTheMedbay() {
        assertEquals(120L, HazardResolver.injuryShipMinutes(medbay = false))
        assertEquals(60L, HazardResolver.injuryShipMinutes(medbay = true))
    }

    @Test
    fun theSameSeedGivesTheSameResults() {
        val crew = listOf(okafor, vasquez, lin)
        val votes = mapOf("Okafor" to vote(Action.PUSH_DEEPER), "Vasquez" to vote(Action.PUSH_DEEPER, "Lin"), "Lin" to vote(Action.ABORT))
        fun run(seed: Int): List<HazardResolution> {
            val random = Random(seed)
            return List(50) { resolve(crew, okafor, Planet(Resource.FUEL, 5), beast, votes, random) }
        }
        assertEquals(run(7), run(7))
    }

    @Test
    fun aSeededRunPassesAboutAsOftenAsTheSafetyChance() {
        val random = Random(2026)
        val crew = listOf(okafor, reyes)
        val votes = mapOf("Okafor" to vote(Action.PROCEED), "Reyes" to vote(Action.PROCEED))
        val trials = 20000
        val passes = (1..trials).count { resolve(crew, okafor, Planet(Resource.FUEL, 4), beast, votes, random).passed }
        val rate = passes.toDouble() / trials
        assertTrue(rate in 0.71..0.75, "pass rate $rate, expected about 0.73")
    }
}
```