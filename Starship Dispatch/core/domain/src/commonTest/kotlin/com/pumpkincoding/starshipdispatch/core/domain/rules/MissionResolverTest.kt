package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.EarlierHazard
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.RulesCrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 2.9, A.8 (worked examples), 4.6 stages 3-9. */
class MissionResolverTest {

    private val ship = ShipStatus(fuel = 100, fuelNeededToJump = 125, stormShipHours = 6.0)

    private fun launch(
        crew: List<CrewMember>,
        planet: Planet,
        hazards: List<Hazard>,
        leader: CrewMember = crew.first(),
        relationships: Relationships = Relationships(),
        fuelRefinery: Boolean = false,
    ) = MissionLaunch(
        shuttle = Shuttle(crew, leader),
        planet = planet,
        hazards = hazards,
        order = Order.YOUR_CALL,
        sector = 1,
        ship = ship,
        relationships = relationships,
        fuelRefinery = fuelRefinery,
    )

    /** Everyone votes the action listed for the hazard's number, protecting no one. */
    private fun everyone(vararg actions: Action): (CrewDecisionRequest) -> CrewDecision =
        { CrewDecision(actions[it.hazardNumber - 1], null, "Copy that.") }

    /** Hands out scripted rolls for nextInt(until), the only draw HazardResolver makes. */
    private class ScriptedRandom(vararg rolls: Int) : Random() {
        private val queue = ArrayDeque(rolls.toList())
        val left: Int get() = queue.size
        override fun nextBits(bitCount: Int): Int = error("Only nextInt(until) is scripted")
        override fun nextInt(until: Int): Int {
            val roll = queue.removeFirstOrNull() ?: error("No roll scripted for nextInt($until)")
            require(roll in 0 until until) { "Roll $roll is outside 0 until $until" }
            return roll
        }
    }

    private fun <T> runSuspend(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(Continuation<T>(EmptyCoroutineContext) { outcome = it })
        return outcome!!.getOrThrow()
    }

    private val quotes = FallbackQuotes { _, action, _ -> "Fallback ${action.name}" }

    // --- A.8 worked examples ---

    @Test
    fun abortedAtTheFirstHazardOfAFourStarFuelPlanetReturnsInFifteenMinutes() {
        val random = ScriptedRandom()
        val sealed = MissionResolver.resolveWith(
            launch(listOf(lin, reyes), Planet(Resource.FUEL, 4), listOf(Hazards.territorialBeast, Hazards.caveIn)),
            random,
            everyone(Action.ABORT, Action.ABORT),
        )
        assertEquals(0, sealed.cargo)
        assertEquals(900L, sealed.returnSeconds)
        assertEquals(15, sealed.minutesAway)
        assertTrue(sealed.planetStillAvailable)
        assertEquals(1, sealed.hazards.size)
        assertEquals(450L, sealed.turnBackSeconds)   // halfway through the 15-minute part (GDD v1.5 2.9)
        assertEquals(0, random.left)
    }

    @Test
    fun pushedAndFailedAtTheFirstHazardOfAThreeStarOrePlanetReturnsInTwentyFiveMinutes() {
        val random = ScriptedRandom(FAIL, 1)
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.ORE, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            random,
            everyone(Action.PUSH_DEEPER, Action.PUSH_DEEPER),
        )
        assertEquals(0, sealed.cargo)
        assertEquals(1500L, sealed.returnSeconds)
        assertEquals(25, sealed.minutesAway)
        assertEquals(1, sealed.hazards.size)
        assertEquals(listOf(HazardInjury("Vasquez")), sealed.injuries)
        assertFalse(sealed.planetStillAvailable)
        assertEquals(750L, sealed.turnBackSeconds)
        assertEquals(0, random.left)
    }

    @Test
    fun proceededPastBothHazardsOfAThreeStarFuelPlanetBringsNinety() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            ScriptedRandom(PASS, PASS),
            everyone(Action.PROCEED, Action.PROCEED),
        )
        assertEquals(listOf(45, 45), sealed.hazards.map { it.resolution.cargo })
        assertEquals(90, sealed.cargo)
        assertEquals(2400L, sealed.returnSeconds)
        assertEquals(40, sealed.minutesAway)
        assertNull(sealed.turnBackSeconds)
        assertFalse(sealed.endedEarly)
        assertFalse(sealed.planetStillAvailable)
    }

    @Test
    fun pushedPastBothHazardsOfAThreeStarFuelPlanetBrings134InFiftyMinutes() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            ScriptedRandom(PASS, PASS),
            everyone(Action.PUSH_DEEPER, Action.PUSH_DEEPER),
        )
        assertEquals(listOf(67, 67), sealed.hazards.map { it.resolution.cargo })
        assertEquals(134, sealed.cargo)
        assertEquals(3000L, sealed.returnSeconds)
        assertEquals(50, sealed.minutesAway)
        assertEquals(listOf(0L to 1500L, 1500L to 3000L), sealed.hazards.map { it.startSeconds to it.endSeconds })
    }

    @Test
    fun pushedPastAnOpportunityHazardOfATwoStarOrePlanetBrings120() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, reyes), Planet(Resource.ORE, 2), listOf(Hazards.richDeepVein)),
            ScriptedRandom(PASS),
            everyone(Action.PUSH_DEEPER),
        )
        assertEquals(120, sealed.cargo)
        assertEquals(1500L, sealed.returnSeconds)
        assertEquals(25, sealed.minutesAway)
    }

    @Test
    fun aFiveStarMissionPushedAtBothHazardsTakes112AndAHalfMinutes() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 5), listOf(Hazards.acidStorm, Hazards.radiationSpike)),
            ScriptedRandom(PASS, PASS),
            everyone(Action.PUSH_DEEPER, Action.PUSH_DEEPER),
        )
        assertEquals(6750L, sealed.returnSeconds)
        assertEquals(113, sealed.minutesAway)
        assertEquals(360, sealed.cargo)
    }

    // --- Bonuses fixed at launch ---

    @Test
    fun anEngineerAddsTwentyPercentOreAtEveryHazard() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.ORE, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            ScriptedRandom(PASS, PASS),
            everyone(Action.PROCEED, Action.PROCEED),
        )
        assertEquals(listOf(80, 80), sealed.hazards.map { it.resolution.cargo })
        assertEquals(160, sealed.cargo)
    }

    @Test
    fun theFuelRefineryBoughtBeforeLaunchAddsTwentyPercentFuel() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest), fuelRefinery = true),
            ScriptedRandom(PASS, PASS),
            everyone(Action.PROCEED, Action.PROCEED),
        )
        assertEquals(108, sealed.cargo)
    }

    // --- Votes and the mission so far ---

    @Test
    fun theLeadersVoteIsWhatHappens() {
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            ScriptedRandom(PASS, PASS),
        ) { request ->
            val push = request.crewMember == vasquez && request.hazardNumber == 1
            CrewDecision(if (push) Action.PUSH_DEEPER else Action.PROCEED, null, "Copy that.")
        }
        val first = sealed.hazards.first()
        assertEquals(listOf("Okafor", "Vasquez"), first.votes.map { it.crew })
        assertEquals(Action.PROCEED, first.resolution.decision)
        assertEquals("Okafor", first.resolution.decidedBy)
        assertEquals(listOf("Vasquez"), first.resolution.overruled)
        assertEquals(45, first.resolution.cargo)
    }

    @Test
    fun everyVoteSeesTheCrewAboardAndTheMissionSoFar() {
        val requests = mutableListOf<CrewDecisionRequest>()
        val relationships = Relationships(mapOf("Okafor" to mapOf("Vasquez" to 1)))
        MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest), relationships = relationships),
            ScriptedRandom(PASS, PASS),
        ) {
            requests += it
            CrewDecision(Action.PROCEED, null, "On it.")
        }
        assertEquals(listOf("Okafor", "Vasquez", "Okafor", "Vasquez"), requests.map { it.crewMember.name })
        assertEquals(listOf(true, false, true, false), requests.map { it.isLeader })
        assertEquals(listOf(1, 1, 2, 2), requests.map { it.hazardNumber })
        assertEquals(MissionSoFar(), requests[0].missionSoFar)
        assertEquals(MissionSoFar(45, listOf(EarlierHazard(Hazards.caveIn, Action.PROCEED))), requests[2].missionSoFar)
        assertEquals(listOf(CrewmateAboard(vasquez, 1)), requests[0].aboard)
        assertEquals(listOf(CrewmateAboard(okafor, 0)), requests[1].aboard)
    }

    @Test
    fun anAbortEndsTheMissionAndTheCrewTurnBackAtThatHazard() {
        var votes = 0
        val vote = everyone(Action.PROCEED, Action.ABORT)
        val sealed = MissionResolver.resolveWith(
            launch(listOf(lin, reyes), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            ScriptedRandom(PASS),
        ) {
            votes++
            vote(it)
        }
        assertEquals(4, votes)
        assertEquals(45, sealed.cargo)
        assertEquals(1800L, sealed.returnSeconds)
        assertEquals(1500L, sealed.turnBackSeconds)   // halfway through the aborted part, 1200 to 1800
        assertTrue(sealed.endedEarly)
        assertFalse(sealed.planetStillAvailable)
        assertEquals(1200L to 1800L, sealed.hazards[1].startSeconds to sealed.hazards[1].endSeconds)
    }

    @Test
    fun aMissionStopsAfterAFailedCheckWithoutAskingForMoreVotes() {
        var votes = 0
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            ScriptedRandom(FAIL, 0),
        ) {
            votes++
            CrewDecision(Action.PROCEED, null, "Steady.")
        }
        assertEquals(2, votes)
        assertEquals(1, sealed.hazards.size)
        assertEquals(1200L, sealed.returnSeconds)
        assertEquals(600L, sealed.turnBackSeconds)
    }

    @Test
    fun aFailedCheckAtTheLastHazardKeepsEarlierCargoAndIsNoTurnBack() {
        val random = ScriptedRandom(PASS, FAIL, 0)
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
            random,
            everyone(Action.PROCEED, Action.PROCEED),
        )
        assertEquals(45, sealed.cargo)
        assertEquals(2400L, sealed.returnSeconds)
        assertNull(sealed.turnBackSeconds)
        assertEquals(listOf(HazardInjury("Okafor")), sealed.injuries)
        assertEquals(0, random.left)
    }

    @Test
    fun aDeathOnAFourStarPlanetIsSealedWithTheMission() {
        val random = ScriptedRandom(FAIL, 0, 0)
        val sealed = MissionResolver.resolveWith(
            launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 4), listOf(Hazards.caveIn, Hazards.swarmNest)),
            random,
            everyone(Action.PROCEED, Action.PROCEED),
        )
        assertEquals(listOf(HazardInjury("Okafor", died = true)), sealed.injuries)
        assertEquals(0, random.left)
    }

    @Test
    fun gettingPastTheStormTrackingBeaconDelaysTheStormButAbortingDoesNot() {
        val passed = MissionResolver.resolveWith(
            launch(listOf(okafor, reyes), Planet(Resource.FUEL, 2), listOf(Hazards.stormTrackingBeacon)),
            ScriptedRandom(),
            everyone(Action.PROCEED),
        )
        assertEquals(10L, passed.stormDelayMinutes)
        val aborted = MissionResolver.resolveWith(
            launch(listOf(lin, reyes), Planet(Resource.FUEL, 2), listOf(Hazards.stormTrackingBeacon)),
            ScriptedRandom(),
            everyone(Action.ABORT),
        )
        assertEquals(0L, aborted.stormDelayMinutes)
    }

    @Test
    fun aLoyalCrewMemberIsToldTheirBondedCrewmateAndABondedPairIsSafer() {
        val bonded = Relationships(mapOf("Reyes" to mapOf("Lin" to 2), "Lin" to mapOf("Reyes" to 2)))
        val requests = mutableListOf<CrewDecisionRequest>()
        val together = MissionResolver.resolveWith(
            launch(listOf(reyes, lin), Planet(Resource.FUEL, 1), listOf(Hazards.caveIn), relationships = bonded),
            ScriptedRandom(PASS),
        ) {
            requests += it
            CrewDecision(Action.PROCEED, null, "Together.")
        }
        assertEquals(listOf("Lin", null), requests.map { it.bondedCrewmate })
        assertEquals(77, together.hazards.single().resolution.safetyChance)

        val strangers = MissionResolver.resolveWith(
            launch(listOf(reyes, lin), Planet(Resource.FUEL, 1), listOf(Hazards.caveIn)),
            ScriptedRandom(PASS),
            everyone(Action.PROCEED),
        )
        assertEquals(72, strangers.hazards.single().resolution.safetyChance)
    }

    @Test
    fun aVoteOutsideTheAllowedActionsIsRefused() {
        assertFailsWith<IllegalStateException> {
            MissionResolver.resolveWith(
                launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest)),
                ScriptedRandom(),
                everyone(Action.ABORT, Action.ABORT),
            )
        }
    }

    // --- Determinism and the deciders ---

    @Test
    fun theSameSeedSealsTheSameMission() {
        val launch = launch(listOf(okafor, vasquez, lin), Planet(Resource.ORE, 4), listOf(Hazards.caveIn, Hazards.acidStorm))
        val rules = RulesCrewDecider(quotes)
        assertEquals(
            MissionResolver.resolveWith(launch, Random(42), rules::vote),
            MissionResolver.resolveWith(launch, Random(42), rules::vote),
        )
    }

    @Test
    fun theCrewDeciderPathSealsTheSameMissionAsTheDirectPath() {
        val launch = launch(listOf(okafor, vasquez), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.swarmNest))
        val rules = RulesCrewDecider(quotes)
        val viaDecider = runSuspend { MissionResolver.resolve(launch, rules, Random(7)) }
        assertEquals(MissionResolver.resolveWith(launch, Random(7), rules::vote), viaDecider)
    }

    // --- Launch checks ---

    @Test
    fun aLaunchNeedsOneHazardForEachOfThePlanetsHazards() {
        assertFailsWith<IllegalArgumentException> {
            launch(listOf(okafor), Planet(Resource.FUEL, 3), listOf(Hazards.caveIn))
        }
        assertFailsWith<IllegalArgumentException> {
            launch(listOf(okafor), Planet(Resource.FUEL, 1), listOf(Hazards.caveIn, Hazards.swarmNest))
        }
    }

    @Test
    fun memoriesBelongToCrewAboard() {
        assertFailsWith<IllegalArgumentException> {
            MissionLaunch(
                shuttle = Shuttle(listOf(okafor), okafor),
                planet = Planet(Resource.FUEL, 1),
                hazards = listOf(Hazards.caveIn),
                order = Order.YOUR_CALL,
                sector = 1,
                ship = ship,
                memories = mapOf("Lin" to CrewMemoryLog()),
            )
        }
    }

    private companion object {
        /** Passes any check (chances are 10-95). */
        const val PASS = 0

        /** Fails any check (chances are at most 95). */
        const val FAIL = 99
    }

    @Test
    fun aLoyalCrewMemberWithTwoBondedCrewmatesProtectsTheLowerRankedOne() {
        // GDD A.5: Okafor (Rank 3) was picked before Vasquez (Rank 2), but Reyes protects Vasquez.
        val bonded = Relationships(
            mapOf(
                "Reyes" to mapOf("Okafor" to 2, "Vasquez" to 2),
                "Okafor" to mapOf("Reyes" to 2),
                "Vasquez" to mapOf("Reyes" to 2),
            ),
        )
        val requests = mutableListOf<CrewDecisionRequest>()
        MissionResolver.resolveWith(
            launch(listOf(reyes, okafor, vasquez), Planet(Resource.FUEL, 1), listOf(Hazards.caveIn), relationships = bonded),
            ScriptedRandom(PASS),
        ) {
            requests += it
            CrewDecision(Action.PROCEED, null, "Together.")
        }
        assertEquals("Vasquez", requests.first { it.crewMember == reyes }.bondedCrewmate)
    }
}
