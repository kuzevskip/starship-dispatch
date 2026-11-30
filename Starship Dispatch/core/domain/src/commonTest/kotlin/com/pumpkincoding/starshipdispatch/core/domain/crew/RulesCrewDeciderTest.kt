package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 3.5 The Game Without the AI Layer; B.1-B.5 worked example. */
class RulesCrewDeciderTest {
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)

    private val push = Action.PUSH_DEEPER
    private val proceed = Action.PROCEED
    private val abort = Action.ABORT
    private val none = CrewMemoryLog()

    private data class Asked(val member: String, val action: Action, val memory: CrewMemory?)

    private val asked = mutableListOf<Asked>()

    private val quotes = FallbackQuotes { member, action, memory ->
        asked += Asked(member.name, action, memory)
        when {
            memory?.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION ->
                "Not losing another one. Not like ${memory.crewmate}."
            member.name == "Vasquez" && action == Action.PUSH_DEEPER -> "We need every drop."
            else -> "${member.name} ${action.name} ${memory?.type}"
        }
    }

    private val decider = RulesCrewDecider(quotes)

    private val reyesMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 3,
        hazard = swarmNest,
        crewmate = "Reyes",
        strongThroughSector = 4,
    )

    private fun log(vararg memories: CrewMemory) = CrewMemoryLog(memories.toList())

    private fun <T> runNow(block: suspend () -> T): T {
        var outcome: kotlin.Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome = it })
        return checkNotNull(outcome) { "the decider suspended" }.getOrThrow()
    }

    private fun request(
        member: CrewMember,
        order: Order = Order.YOUR_CALL,
        danger: Int = 2,
        resource: Resource = Resource.ORE,
        hazard: Hazard = acidStorm,
        aboard: List<CrewMember> = emptyList(),
        memories: CrewMemoryLog = none,
        sector: Int = 1,
        injured: List<String> = emptyList(),
        bonded: String? = null,
        hazardNumber: Int = 1,
        earlier: List<EarlierHazard> = emptyList(),
        cargo: Int = 0,
    ) = CrewDecisionRequest(
        crewMember = member,
        isLeader = true,
        memories = memories,
        sector = sector,
        aboard = aboard.map { CrewmateAboard(it, myRelationship = 0) },
        planet = Planet(resource, danger),
        hazard = hazard,
        hazardNumber = hazardNumber,
        missionSoFar = MissionSoFar(cargo, earlier),
        order = order,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 125, stormShipHours = 6.0, injuredOnShip = injured),
        bondedCrewmate = bonded,
    )

    /** The B.2 input: Okafor leads Vasquez on a 4-star fuel planet in Sector 4. */
    private val b2 = CrewDecisionRequest(
        crewMember = okafor,
        isLeader = true,
        memories = log(reyesMemory, Backstory.okaforTomas),
        sector = 4,
        aboard = listOf(CrewmateAboard(vasquez, myRelationship = 1)),
        planet = Planet(Resource.FUEL, 4),
        hazard = territorialBeast,
        hazardNumber = 1,
        missionSoFar = MissionSoFar(cargo = 0, earlierHazards = emptyList()),
        order = Order.BRING_IT_HOME,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5, injuredOnShip = emptyList()),
    )

    @Test
    fun b2RequestCarriesTheAllowedActionsAndDerivedFields() {
        assertEquals(listOf(push, proceed, abort), b2.allowedActions)
        assertEquals(2, b2.hazardCount)
        assertEquals(60, b2.plannedMinutes)
        assertTrue(b2.counterAboard)
    }

    @Test
    fun b4TraumatizedOkaforAbortsAndProtectsVasquezWithoutAI() {
        val decision = runNow { decider.decide(b2) }
        assertEquals(CrewDecision(abort, "Vasquez", "Not losing another one. Not like Reyes."), decision)
        assertEquals(Asked("Okafor", abort, reyesMemory), asked.single())
    }

    @Test
    fun b5VasquezPushesDeeperWithTheTraitQuote() {
        val vasquezVote = b2.copy(
            crewMember = vasquez,
            isLeader = false,
            memories = none,
            aboard = listOf(CrewmateAboard(okafor, myRelationship = 0)),
        )
        assertEquals(CrewDecision(push, null, "We need every drop."), decider.vote(vasquezVote))
        assertNull(asked.single().memory)
    }

    @Test
    fun deciderWorksThroughTheInterface() {
        val asInterface: CrewDecider = decider
        assertEquals(decider.vote(b2), runNow { asInterface.decide(b2) })
    }

    @Test
    fun okaforTurnsRecklessAgainOnlyOnceTheMemoryFades() {
        val faded = b2.copy(sector = 5)
        assertEquals(listOf(push, proceed), faded.allowedActions)
        val decision = decider.vote(faded)
        assertEquals(push, decision.action)
        assertNull(decision.protect)
        assertNull(asked.single().memory)
    }

    @Test
    fun okaforsBackstoryMakesHimAbortAtAStructuralHazardInSectorOne() {
        val decision = decider.vote(
            request(okafor, hazard = caveIn, aboard = listOf(vasquez, lin), memories = CrewMemoryLog.starting(okafor)),
        )
        assertEquals(abort, decision.action)
        assertEquals("Lin", decision.protect)
        assertEquals("Not losing another one. Not like Tomas.", decision.reason)
    }

    @Test
    fun theMostRecentApplyingMemoryIsQuoted() {
        val older = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, caveIn, "Tomas")
        val newer = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 2, caveIn, "Kade")
        val decision = decider.vote(request(okafor, hazard = caveIn, aboard = listOf(lin), memories = log(older, newer), sector = 2))
        assertEquals("Not losing another one. Not like Kade.", decision.reason)
    }

    @Test
    fun disobedienceMemoryVoteIsQuotedWithThatMemory() {
        val memory = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 2, acidStorm, "Reyes")
        val decision = decider.vote(request(lin, Order.BRING_IT_HOME, danger = 3, memories = log(memory), sector = 2))
        assertEquals(push, decision.action)
        assertEquals(Asked("Lin", push, memory), asked.single())
    }

    @Test
    fun aCrewmateInjuredOnTheShipMakesACautiousCrewMemberAbort() {
        assertEquals(proceed, decider.vote(request(lin, danger = 1)).action)
        assertEquals(abort, decider.vote(request(lin, danger = 1, injured = listOf("Reyes"))).action)
    }

    @Test
    fun aLoyalCrewMemberProtectsTheBondedCrewmate() {
        val decision = decider.vote(request(reyes, aboard = listOf(okafor, lin), bonded = "Okafor"))
        assertEquals("Okafor", decision.protect)
    }

    @Test
    fun requestRejectsAHazardNumberThePlanetDoesNotHave() {
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 2, hazardNumber = 2, earlier = listOf(EarlierHazard(caveIn, proceed))) }
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 4, hazardNumber = 0) }
        request(okafor, danger = 4, hazardNumber = 2, earlier = listOf(EarlierHazard(caveIn, proceed)))
    }

    @Test
    fun requestNeedsOneEarlierHazardPerHazardBeforeThisOne() {
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 4, hazardNumber = 2) }
        assertFailsWith<IllegalArgumentException> { request(okafor, danger = 4, hazardNumber = 1, earlier = listOf(EarlierHazard(caveIn, proceed))) }
    }

    @Test
    fun requestRejectsInvalidCrewAndCargo() {
        assertFailsWith<IllegalArgumentException> { request(okafor, aboard = listOf(okafor)) }
        assertFailsWith<IllegalArgumentException> { request(reyes, aboard = listOf(lin), bonded = "Okafor") }
        assertFailsWith<IllegalArgumentException> { request(okafor, cargo = -1) }
        assertFailsWith<IllegalArgumentException> { request(okafor, sector = 0) }
    }

    @Test
    fun acceptsOnlyAllowedActionsAndCrewmatesAboard() {
        assertTrue(b2.accepts(CrewDecision(abort, "Vasquez", "x")))
        assertTrue(b2.accepts(CrewDecision(proceed, null, "x")))
        assertFalse(b2.accepts(CrewDecision(abort, "Lin", "x")))
        assertFalse(b2.copy(sector = 5).accepts(CrewDecision(abort, null, "x")))
    }

    @Test
    fun everyRulesDecisionIsAcceptedByItsRequest() {
        val died = { hazard: Hazard -> CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 1, hazard, "Z") }
        val disobeyed = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 1, acidStorm, "Z")
        for (trait in Trait.entries) for (order in Order.entries) for (danger in 1..5)
            for (category in HazardCategory.entries) for (injured in listOf(false, true))
                for (withCrewmate in listOf(false, true)) for (memoryCase in 0..3) {
                    val hazard = Hazard("H", category)
                    val member = CrewMember("X", CrewClass.MEDIC, trait, rank = 2)
                    val aboard = if (withCrewmate) listOf(CrewMember("Y", CrewClass.PILOT, Trait.LOYAL, rank = 1)) else emptyList()
                    val memories = when (memoryCase) {
                        0 -> none
                        1 -> log(died(hazard))
                        2 -> log(disobeyed)
                        else -> log(died(hazard), disobeyed)
                    }
                    val req = request(
                        member, order, danger, hazard = hazard, aboard = aboard, memories = memories,
                        injured = if (injured) listOf("W") else emptyList(),
                    )
                    val decision = decider.vote(req)
                    assertTrue(req.accepts(decision), "$trait $order $danger $category $injured $withCrewmate $memoryCase")
                }
    }
}
