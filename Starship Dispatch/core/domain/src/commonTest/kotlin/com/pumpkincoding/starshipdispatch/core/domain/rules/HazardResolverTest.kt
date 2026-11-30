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
        assertNull(HazardResolver.leaderTag(lin, Order.YOUR_CALL, Action.ABORT))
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

    @Test
    fun aMemoryDrivenDecisionIsActedAgainstTypeWhateverTheOrder() {
        // GDD v1.5 A.2, 2.2 tutorial mission 2: Reckless Okafor aborts because of Tomas.
        listOf(Order.YOUR_CALL, Order.NOBODY_GETS_HURT, Order.BRING_IT_HOME).forEach { order ->
            assertEquals(ReportTagKind.ACTED_AGAINST_TYPE, HazardResolver.leaderTag(okafor, order, Action.ABORT), "order=$order")
        }
        // Within the trait: no tag unless the order is broken.
        assertNull(HazardResolver.leaderTag(okafor, Order.YOUR_CALL, Action.PUSH_DEEPER))
        assertEquals(ReportTagKind.DISOBEYED, HazardResolver.leaderTag(okafor, Order.NOBODY_GETS_HURT, Action.PUSH_DEEPER))
    }
}
