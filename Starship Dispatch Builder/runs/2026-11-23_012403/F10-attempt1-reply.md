# F10, attempt 1: reply

## Summary

Built the `CrewDecider` interface (GDD 3.5) and its rules implementation `RulesCrewDecider`. They take a `CrewDecisionRequest`, which carries the B.1 contents as domain types and computes `allowedActions` with CrewRules, so both deciders receive the same allowed actions. They return a `CrewDecision` shaped like B.3/B.4 (`action`, `protect`, `reason`). The rules version votes with `CrewRules.fallbackVote`, which includes the strong-memory reactions, so a crew member's story stays consistent during an outage. It takes its reason from injected `FallbackQuotes`, keyed by crew member, action and the memory that drove the vote. Tests cover the B.2→B.4/B.5 worked example (Okafor aborts protecting Vasquez with "Not losing another one. Not like Reyes.", Vasquez pushes with "We need every drop.") and memory fading. They also cover request invariants and an exhaustive check that every rules decision is accepted by its request. The fallback wrapper and the AI on/off setting are not part of this feature's types and are left for the Crew Agent feature.

## Questions for the developer

- 3.5/4.9: The fallback quotes are 'one for each crew member's actions and memory types'. When two strong memories of the same type apply at once (e.g. two dead crewmates at Structural hazards), which memory's quote is used? The code quotes the most recent one.
- 3.5/4.9: What does the rules version say when the content has no quote for a crew member's action or memory type (e.g. the content loop escalated it)? Should `reason` be empty, or use a generic line?
- B.1: `missionSoFar.earlierHazards` holds 'earlier hazards and their results', but B.2 only shows an empty list. What does a result contain: only the decision (as in B.5), or also the check outcome, injuries and cargo gained? The code currently carries the hazard and the decision.
- A.4/A.5: Who decides the Bonded crewmate a Loyal crew member protects in the fallback vote when two Bonded crewmates are aboard? The request takes it as an input (`bondedCrewmate`).
- 3.5: Should a crew member injured on the ship who is the deciding crew member themself count toward `injuredOnShip` (the Cautious trigger 'a crewmate injured on the ship')? The code treats any name in `injuredOnShip` as a trigger.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecider.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable

/**
 * Where every crew vote comes from. GDD 3.5 "How the AI layer is attached".
 *
 * Two implementations: the rules version ([RulesCrewDecider]) and the Crew Agent. Both receive the same
 * [CrewDecisionRequest], with the same [CrewDecisionRequest.allowedActions], and return the same [CrewDecision],
 * so the rules engine works identically with either.
 */
interface CrewDecider {
    suspend fun decide(request: CrewDecisionRequest): CrewDecision
}

/**
 * One crew member's vote at a hazard. Field names and shapes follow the Crew Agent output schema (GDD B.3)
 * and reply (B.4): `action`, `protect` (a crewmate's name or null) and `reason` (the quote shown in the report, B.5).
 */
@Serializable
data class CrewDecision(
    val action: Action,
    val protect: String?,
    val reason: String,
)
```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecisionRequest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable

/** A crewmate aboard the shuttle and the deciding crew member's relationship score toward them (`aboard`, B.1). */
data class CrewmateAboard(
    val member: CrewMember,
    val myRelationship: Int,
)

/** A hazard already met on this mission and the crew's decision there (`missionSoFar.earlierHazards`, B.1, B.5). */
data class EarlierHazard(
    val hazard: Hazard,
    val decision: Action,
)

/** What has already happened on the mission (`missionSoFar`, B.1). */
data class MissionSoFar(
    val cargo: Int = 0,
    val earlierHazards: List<EarlierHazard> = emptyList(),
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
    }
}

/** The ship's situation (`ship`, B.1): urgency, and a Cautious crew member's trigger (A.5). */
data class ShipStatus(
    val fuel: Int,
    val fuelNeededToJump: Int?,
    val stormShipHours: Double,
    val injuredOnShip: List<String> = emptyList(),
) {
    init {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
        require(fuelNeededToJump == null || fuelNeededToJump > 0) { "Jump fuel must be positive, was $fuelNeededToJump" }
    }
}

/**
 * Everything a [CrewDecider] receives for one vote. GDD 3.5, B.1.
 *
 * It carries the B.1 contents as domain types; the Crew Agent turns them into the B.1 JSON. [allowedActions]
 * is computed here by the crew rules (A.5, 3.2), so both deciders receive the same allowed actions.
 *
 * @param sector the current sector, which decides whether a memory is still strong (A.7).
 * @param aboard the other crew members on the shuttle, not including [crewMember].
 * @param hazardNumber which hazard of the mission this is, from 1 (`hazard.number`, B.1).
 * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects in the rules version, if any
 *   (A.4 decides who is Bonded). Must be one of [aboard].
 */
data class CrewDecisionRequest(
    val crewMember: CrewMember,
    val isLeader: Boolean,
    val memories: CrewMemoryLog,
    val sector: Int,
    val aboard: List<CrewmateAboard>,
    val planet: Planet,
    val hazard: Hazard,
    val hazardNumber: Int,
    val missionSoFar: MissionSoFar,
    val order: Order,
    val ship: ShipStatus,
    val bondedCrewmate: String? = null,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
        require(hazardNumber in 1..PlanetTable.hazardCount(planet)) {
            "Hazard number must be 1 to ${PlanetTable.hazardCount(planet)} on a ${planet.danger}-star planet, was $hazardNumber"
        }
        require(missionSoFar.earlierHazards.size == hazardNumber - 1) {
            "Hazard $hazardNumber comes after ${hazardNumber - 1} earlier hazards, had ${missionSoFar.earlierHazards.size}"
        }
        require(bondedCrewmate == null || aboard.any { it.member.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
    }

    /** The crewmates aboard as crew members. */
    val aboardMembers: List<CrewMember> get() = aboard.map { it.member }

    /** The actions the rules allow for this vote (`allowedActions`, B.1; A.5, 3.2). Also validates [aboard]. */
    val allowedActions: List<Action> =
        CrewRules.allowedActions(crewMember, order, hazard, aboard.map { it.member }, memories, sector)

    /** How many hazards this mission meets (`hazard.of`, B.1; 2.5). */
    val hazardCount: Int get() = PlanetTable.hazardCount(planet)

    /** The mission's planned duration (`planet.plannedMinutes`, B.1; 2.5). */
    val plannedMinutes: Int get() = PlanetTable.plannedMinutes(planet)

    /** Whether a crew member of the hazard's counter class is aboard, this one included (`counterAboard`, B.1; 2.7). */
    val counterAboard: Boolean
        get() = (aboardMembers + crewMember).any { it.crewClass.counters == hazard.category }

    /** Whether [decision] fits this vote: an allowed action, and a protected crewmate who is aboard (B.1, B.3). */
    fun accepts(decision: CrewDecision): Boolean =
        decision.action in allowedActions &&
            (decision.protect == null || aboard.any { it.member.name == decision.protect })
}
```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDecider.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules

/**
 * The fixed quotes of the version without AI: one for each crew member's actions and memory types, written with
 * the content tools (GDD 3.5, 4.9). The game loads them from content; this module only asks for one.
 */
fun interface FallbackQuotes {
    /**
     * The quote for [crewMember] voting [action].
     *
     * @param memory the strong memory that drove the vote (A.5), or null when the trait decided.
     */
    fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String
}

/**
 * The rules version of [CrewDecider]: the trait's usual choice, plus one fixed reaction for each strong memory
 * when it applies (A.5, via [CrewRules.fallbackVote]), with a fixed quote. GDD 3.5.
 *
 * Because it reacts to strong memories too, a crew member's story stays consistent during an AI outage.
 * It is the first playable build, the Balance Simulator's engine, and the fallback when the AI is unavailable.
 */
class RulesCrewDecider(private val quotes: FallbackQuotes) : CrewDecider {

    override suspend fun decide(request: CrewDecisionRequest): CrewDecision = vote(request)

    /** The same decision as [decide], without suspending (for the Balance Simulator, 4.8). */
    fun vote(request: CrewDecisionRequest): CrewDecision {
        val aboard = request.aboardMembers
        val fallback = CrewRules.fallbackVote(
            member = request.crewMember,
            order = request.order,
            planet = request.planet,
            hazard = request.hazard,
            aboard = aboard,
            memories = request.memories,
            sector = request.sector,
            crewInjuredOnShip = request.ship.injuredOnShip.isNotEmpty(),
            bondedCrewmate = request.bondedCrewmate,
        )
        val reason = quotes.quote(request.crewMember, fallback.action, drivingMemory(request))
        val decision = CrewDecision(fallback.action, fallback.protect, reason)
        check(request.accepts(decision)) { "The rules vote $decision is outside ${request.allowedActions}" }
        return decision
    }

    /**
     * The strong memory that decides the fallback vote, in A.5's priority: CREWMATE_DIED_AFTER_MY_DECISION first,
     * then MY_DISOBEDIENCE_HURT_CREWMATE. When several of the same type apply, the most recent one is quoted.
     */
    private fun drivingMemory(request: CrewDecisionRequest): CrewMemory? {
        val applying = CrewRules.applyingMemories(
            request.memories, request.sector, request.hazard, request.order, request.aboardMembers,
        )
        return applying.lastOrNull { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }
            ?: applying.lastOrNull { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDeciderTest.kt

```kotlin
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
```