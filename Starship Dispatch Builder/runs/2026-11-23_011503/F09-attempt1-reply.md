# F09, attempt 1: reply

## Summary

Added `CrewRules` (rules package), which covers the A.5 trait allowed actions, including Loyal's per-order sets, and the action each applying strong memory adds per A.5/3.2. It also builds the B.1 `allowedActions` list in B.2's order and computes the no-AI fallback vote with its `protect` target, including the strong-memory overrides. `CrewRulesTest` turns the B.2/B.4/B.5 Okafor–Vasquez example into a test, along with every trait, order and memory rule. A sweep test checks that a fallback vote is always allowed and that an out-of-character action only happens when a memory applies.

## Questions for the developer

- A.5: If both strong memories apply under "Bring it home" (CREWMATE_DIED says Abort, MY_DISOBEDIENCE_HURT_CREWMATE says Push deeper), which fallback vote wins? The code currently lets the crewmate-death memory win.
- A.5: "Protect the lowest-ranked crewmate aboard": when two crewmates aboard share the lowest rank, who is protected? The code currently picks the first one in the aboard list.
- A.5: "Protects any Bonded crewmate aboard": when a Loyal crew member has two Bonded crewmates aboard, who goes in the single `protect` field (B.3)? The code currently takes the chosen Bonded crewmate as a parameter.
- A.5: When MY_DISOBEDIENCE_HURT_CREWMATE changes a Loyal crew member's fallback action, do they still protect their Bonded crewmate? The code currently keeps the trait's protection, since the memory table names no protect target for this memory.
- A.5: Does "while a crewmate is injured on the ship" (Cautious) count any injured crew member on Wayfarer (B.1 `injuredOnShip` non-empty), or only ones this crew member has a relationship with? The code currently takes it as a boolean meaning any injured crew member.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRules.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait

/**
 * Crew rules: the actions a crew member may vote for and their fallback vote without AI. GDD A.5, 3.2.
 *
 * The rules set the options; the Crew Agent chooses among them (3.2). Normally only the trait's actions are
 * allowed. A strong memory that applies (A.7) adds exactly the action it justifies, so out-of-character
 * choices can only come from memories.
 *
 * | Trait | Allowed actions | Fallback vote |
 * |---|---|---|
 * | Reckless | Push deeper, Proceed | Push deeper |
 * | Cautious | Proceed, Abort | Abort on 3★+ or while a crewmate is injured on the ship; otherwise Proceed |
 * | Greedy | Push deeper, Proceed | Push deeper on 3★+ and at Opportunity hazards; otherwise Proceed |
 * | Loyal | by order (see [traitActions]) | Push deeper · Abort on 3★+, otherwise Proceed · Proceed; protects a Bonded crewmate |
 *
 * | Strong memory | Adds | Fallback vote |
 * |---|---|---|
 * | CREWMATE_DIED_AFTER_MY_DECISION | Abort | Abort, and protect the lowest-ranked crewmate aboard |
 * | MY_DISOBEDIENCE_HURT_CREWMATE | The order's action | Push deeper under "Bring it home"; Abort under "Nobody gets hurt" |
 */
object CrewRules {
    /** Cautious, Greedy and Loyal ("Nobody gets hurt") votes change on planets of this many stars or more (A.5). */
    const val HIGH_DANGER_STARS = 3

    /** A crew member's vote when no AI is used: an action and, optionally, the crewmate they protect (B.3 fields). */
    data class FallbackVote(
        val action: Action,
        val protect: String?,
    )

    /** The actions a crew member's trait allows, before any memory adds one. A Loyal's depend on the order. A.5. */
    fun traitActions(trait: Trait, order: Order): List<Action> = when (trait) {
        Trait.RECKLESS, Trait.GREEDY -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
        Trait.CAUTIOUS -> listOf(Action.PROCEED, Action.ABORT)
        Trait.LOYAL -> when (order) {
            Order.BRING_IT_HOME -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
            Order.NOBODY_GETS_HURT -> listOf(Action.PROCEED, Action.ABORT)
            Order.YOUR_CALL -> listOf(Action.PUSH_DEEPER, Action.PROCEED, Action.ABORT)
        }
    }

    /**
     * The action an order calls for: Push deeper under "Bring it home", Abort under "Nobody gets hurt",
     * none under "Your call". A.5, 3.2.
     */
    fun orderAction(order: Order): Action? = when (order) {
        Order.BRING_IT_HOME -> Action.PUSH_DEEPER
        Order.NOBODY_GETS_HURT -> Action.ABORT
        Order.YOUR_CALL -> null
    }

    /**
     * The action a strong memory adds when it applies (A.5, 3.2). Normal memory types add none.
     * Call it only for memories that apply ([CrewMemory.appliesTo]).
     */
    fun actionAddedBy(memory: CrewMemory, order: Order): Action? = when (memory.type) {
        MemoryType.CREWMATE_DIED_AFTER_MY_DECISION -> Action.ABORT
        MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE -> orderAction(order)
        else -> null
    }

    /** The crew member's strong memories that apply at this hazard (A.7), given the crewmates [aboard] with them. */
    fun applyingMemories(
        memories: CrewMemoryLog,
        sector: Int,
        hazard: Hazard,
        order: Order,
        aboard: List<CrewMember>,
    ): List<CrewMemory> = memories.applying(sector, hazard, order, crewmateAboard = aboard.isNotEmpty())

    /**
     * The `allowedActions` for one vote (B.1): the trait's actions plus the action each applying strong memory
     * adds, in the order push_deeper, proceed, abort (B.2). 3.2, A.5.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param sector the current sector, which decides whether a memory is still strong.
     */
    fun allowedActions(
        member: CrewMember,
        order: Order,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
    ): List<Action> {
        requireAboard(member, aboard)
        val added = applyingMemories(memories, sector, hazard, order, aboard).mapNotNull { actionAddedBy(it, order) }
        val allowed = traitActions(member.trait, order).toSet() + added
        return Action.entries.filter { it in allowed }
    }

    /**
     * The vote a crew member casts without AI. A.5.
     *
     * An applying CREWMATE_DIED_AFTER_MY_DECISION memory turns the vote to Abort and protects the lowest-ranked
     * crewmate aboard (the first of them in [aboard] order on a tie). Otherwise an applying
     * MY_DISOBEDIENCE_HURT_CREWMATE memory turns the vote to the order's action. Otherwise the trait decides.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param crewInjuredOnShip whether a crewmate is injured on the ship (`injuredOnShip` in B.1), a Cautious trigger.
     * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects, if any (A.4 decides who is
     *   Bonded). Must be one of [aboard].
     */
    fun fallbackVote(
        member: CrewMember,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String? = null,
    ): FallbackVote {
        requireAboard(member, aboard)
        require(bondedCrewmate == null || aboard.any { it.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
        val applying = applyingMemories(memories, sector, hazard, order, aboard)

        if (applying.any { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }) {
            return FallbackVote(Action.ABORT, protect = aboard.minByOrNull { it.rank }?.name)
        }

        val traitVote = traitFallback(member.trait, order, planet, hazard, crewInjuredOnShip, bondedCrewmate)
        if (applying.any { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }) {
            orderAction(order)?.let { return traitVote.copy(action = it) }
        }
        return traitVote
    }

    /** The trait's usual choice (A.5). */
    private fun traitFallback(
        trait: Trait,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String?,
    ): FallbackVote {
        val highDanger = planet.danger >= HIGH_DANGER_STARS
        return when (trait) {
            Trait.RECKLESS -> FallbackVote(Action.PUSH_DEEPER, null)
            Trait.CAUTIOUS ->
                FallbackVote(if (highDanger || crewInjuredOnShip) Action.ABORT else Action.PROCEED, null)
            Trait.GREEDY -> FallbackVote(
                if (highDanger || hazard.category == HazardCategory.OPPORTUNITY) Action.PUSH_DEEPER else Action.PROCEED,
                null,
            )
            Trait.LOYAL -> {
                val action = when (order) {
                    Order.BRING_IT_HOME -> Action.PUSH_DEEPER
                    Order.NOBODY_GETS_HURT -> if (highDanger) Action.ABORT else Action.PROCEED
                    Order.YOUR_CALL -> Action.PROCEED
                }
                FallbackVote(action, bondedCrewmate)
            }
        }
    }

    private fun requireAboard(member: CrewMember, aboard: List<CrewMember>) {
        require(aboard.none { it.name == member.name }) { "aboard lists the other crew members, not ${member.name}" }
        require(aboard.size <= 2) { "A shuttle carries at most 3 crew, so at most 2 crewmates, had ${aboard.size}" }
        require(aboard.map { it.name }.toSet().size == aboard.size) { "A crew member can't be aboard twice" }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRulesTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** GDD A.5 Crew Rules, 3.2 Crew Agent (allowed actions), B.2 example. */
class CrewRulesTest {
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val richVein = Hazard("Rich deep vein", HazardCategory.OPPORTUNITY)

    private val push = Action.PUSH_DEEPER
    private val proceed = Action.PROCEED
    private val abort = Action.ABORT
    private val none = CrewMemoryLog()

    private fun planet(danger: Int) = Planet(Resource.ORE, danger)

    private fun allowed(
        member: CrewMember,
        order: Order = Order.YOUR_CALL,
        hazard: Hazard = acidStorm,
        aboard: List<CrewMember> = emptyList(),
        memories: CrewMemoryLog = none,
        sector: Int = 1,
    ) = CrewRules.allowedActions(member, order, hazard, aboard, memories, sector)

    private fun fallback(
        member: CrewMember,
        order: Order = Order.YOUR_CALL,
        danger: Int = 2,
        hazard: Hazard = acidStorm,
        aboard: List<CrewMember> = emptyList(),
        memories: CrewMemoryLog = none,
        sector: Int = 1,
        injured: Boolean = false,
        bonded: String? = null,
    ) = CrewRules.fallbackVote(member, order, planet(danger), hazard, aboard, memories, sector, injured, bonded)

    private fun died(sector: Int, hazard: Hazard, crewmate: String) =
        CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, sector, hazard, crewmate)

    private fun disobeyed(sector: Int) =
        CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, sector, acidStorm, "Lin")

    private fun log(vararg memories: CrewMemory) = CrewMemoryLog(memories.toList())

    // --- Allowed actions by trait (A.5) ---

    @Test
    fun recklessMayPushDeeperOrProceedButNotAbort() {
        for (order in Order.entries) assertEquals(listOf(push, proceed), allowed(okafor, order))
    }

    @Test
    fun cautiousMayProceedOrAbort() {
        for (order in Order.entries) assertEquals(listOf(proceed, abort), allowed(lin, order))
    }

    @Test
    fun greedyMayPushDeeperOrProceed() {
        for (order in Order.entries) assertEquals(listOf(push, proceed), allowed(vasquez, order))
    }

    @Test
    fun loyalActionsFollowTheOrder() {
        assertEquals(listOf(push, proceed), allowed(reyes, Order.BRING_IT_HOME))
        assertEquals(listOf(proceed, abort), allowed(reyes, Order.NOBODY_GETS_HURT))
        assertEquals(listOf(push, proceed, abort), allowed(reyes, Order.YOUR_CALL))
    }

    // --- Actions strong memories add (A.5, 3.2) ---

    @Test
    fun b2ExampleOkaforsMemoryOfReyesAddsAbort() {
        val reyesMemory = CrewMemory(
            type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
            sector = 3,
            hazard = swarmNest,
            crewmate = "Reyes",
            strongThroughSector = 4,
        )
        val memories = log(reyesMemory, Backstory.okaforTomas)
        val actions = allowed(okafor, Order.BRING_IT_HOME, territorialBeast, listOf(vasquez), memories, sector = 4)
        assertEquals(listOf(push, proceed, abort), actions)

        // B.4: Okafor aborts and protects Vasquez; B.5: Vasquez's vote is push_deeper on the 4-star fuel planet.
        val fuelPlanet = Planet(Resource.FUEL, 4)
        assertEquals(
            CrewRules.FallbackVote(abort, "Vasquez"),
            CrewRules.fallbackVote(okafor, Order.BRING_IT_HOME, fuelPlanet, territorialBeast, listOf(vasquez), memories, 4, false),
        )
        assertEquals(
            CrewRules.FallbackVote(push, null),
            CrewRules.fallbackVote(vasquez, Order.BRING_IT_HOME, fuelPlanet, territorialBeast, listOf(okafor), none, 4, false),
        )
    }

    @Test
    fun b2ExampleFadedBackstoryAddsNothingAtAStructuralHazard() {
        val memories = log(died(3, swarmNest, "Reyes"), Backstory.okaforTomas)
        assertEquals(listOf(push, proceed), allowed(okafor, Order.BRING_IT_HOME, caveIn, listOf(vasquez), memories, sector = 4))
    }

    @Test
    fun okaforsBackstoryAddsAbortAtStructuralHazardsInSectorsOneAndTwo() {
        val memories = CrewMemoryLog.starting(okafor)
        assertEquals(listOf(push, proceed, abort), allowed(okafor, hazard = caveIn, aboard = listOf(lin), memories = memories, sector = 1))
        assertEquals(listOf(push, proceed, abort), allowed(okafor, hazard = caveIn, aboard = listOf(lin), memories = memories, sector = 2))
        assertEquals(listOf(push, proceed), allowed(okafor, hazard = caveIn, aboard = listOf(lin), memories = memories, sector = 3))
    }

    @Test
    fun crewmateDiedMemoryNeedsACrewmateAboard() {
        val memories = CrewMemoryLog.starting(okafor)
        assertEquals(listOf(push, proceed), allowed(okafor, hazard = caveIn, aboard = emptyList(), memories = memories))
    }

    @Test
    fun crewmateDiedMemoryNeedsTheSameHazardCategory() {
        val memories = CrewMemoryLog.starting(okafor)
        assertEquals(listOf(push, proceed), allowed(okafor, hazard = swarmNest, aboard = listOf(lin), memories = memories))
    }

    @Test
    fun disobedienceMemoryAddsTheOrdersAction() {
        val memories = log(disobeyed(2))
        assertEquals(listOf(push, proceed, abort), allowed(lin, Order.BRING_IT_HOME, memories = memories, sector = 2))
        assertEquals(listOf(push, proceed, abort), allowed(vasquez, Order.NOBODY_GETS_HURT, memories = memories, sector = 2))
        assertEquals(listOf(push, proceed, abort), allowed(okafor, Order.NOBODY_GETS_HURT, memories = memories, sector = 2))
    }

    @Test
    fun disobedienceMemoryAddsNothingUnderYourCall() {
        val memories = log(disobeyed(2))
        assertEquals(listOf(proceed, abort), allowed(lin, Order.YOUR_CALL, memories = memories, sector = 2))
        assertEquals(listOf(push, proceed), allowed(okafor, Order.YOUR_CALL, memories = memories, sector = 2))
    }

    @Test
    fun anAddedActionTheTraitAlreadyAllowsIsNotListedTwice() {
        val memories = log(died(1, caveIn, "Tomas"))
        assertEquals(listOf(proceed, abort), allowed(lin, hazard = caveIn, aboard = listOf(okafor), memories = memories))
    }

    @Test
    fun normalMemoriesNeverAddAnAction() {
        val memories = log(
            CrewMemory.formed(MemoryType.OVERRULED_BY, 1, caveIn, "Okafor"),
            CrewMemory.formed(MemoryType.HURT_BY_CREWMATE_PUSH, 1, caveIn, "Okafor"),
            CrewMemory.formed(MemoryType.INJURED_AT_HAZARD, 1, caveIn),
            CrewMemory.formed(MemoryType.PROTECTED_BY, 1, caveIn, "Reyes"),
            CrewMemory.formed(MemoryType.BIG_HAUL, 1),
        )
        for (order in Order.entries) {
            assertEquals(listOf(push, proceed), allowed(okafor, order, caveIn, listOf(lin), memories))
        }
    }

    @Test
    fun actionAddedByMatchesTheMemoryTable() {
        val diedMemory = died(1, caveIn, "Tomas")
        for (order in Order.entries) assertEquals(abort, CrewRules.actionAddedBy(diedMemory, order))
        assertEquals(push, CrewRules.actionAddedBy(disobeyed(1), Order.BRING_IT_HOME))
        assertEquals(abort, CrewRules.actionAddedBy(disobeyed(1), Order.NOBODY_GETS_HURT))
        assertEquals(null, CrewRules.actionAddedBy(disobeyed(1), Order.YOUR_CALL))
        assertEquals(null, CrewRules.actionAddedBy(CrewMemory.formed(MemoryType.BIG_HAUL, 1), Order.BRING_IT_HOME))
    }

    // --- Fallback votes by trait (A.5) ---

    @Test
    fun recklessFallbackIsPushDeeper() {
        for (danger in 1..5) assertEquals(CrewRules.FallbackVote(push, null), fallback(okafor, danger = danger))
    }

    @Test
    fun cautiousAbortsOnThreeStarsOrMore() {
        assertEquals(proceed, fallback(lin, danger = 1).action)
        assertEquals(proceed, fallback(lin, danger = 2).action)
        assertEquals(abort, fallback(lin, danger = 3).action)
        assertEquals(abort, fallback(lin, danger = 5).action)
    }

    @Test
    fun cautiousAbortsWhileACrewmateIsInjuredOnTheShip() {
        assertEquals(abort, fallback(lin, danger = 1, injured = true).action)
    }

    @Test
    fun greedyPushesOnThreeStarsOrMoreAndAtOpportunities() {
        assertEquals(proceed, fallback(vasquez, danger = 2).action)
        assertEquals(push, fallback(vasquez, danger = 3).action)
        assertEquals(push, fallback(vasquez, danger = 1, hazard = richVein).action)
    }

    @Test
    fun loyalFallbackFollowsTheOrder() {
        assertEquals(push, fallback(reyes, Order.BRING_IT_HOME, danger = 1).action)
        assertEquals(proceed, fallback(reyes, Order.NOBODY_GETS_HURT, danger = 2).action)
        assertEquals(abort, fallback(reyes, Order.NOBODY_GETS_HURT, danger = 3).action)
        assertEquals(proceed, fallback(reyes, Order.YOUR_CALL, danger = 5).action)
    }

    @Test
    fun loyalProtectsABondedCrewmateAboard() {
        assertEquals("Okafor", fallback(reyes, aboard = listOf(okafor, lin), bonded = "Okafor").protect)
        assertEquals(null, fallback(reyes, aboard = listOf(okafor, lin)).protect)
    }

    @Test
    fun aBondedCrewmateMustBeAboard() {
        assertFailsWith<IllegalArgumentException> { fallback(reyes, aboard = listOf(lin), bonded = "Okafor") }
    }

    // --- Fallback votes with strong memories (A.5) ---

    @Test
    fun crewmateDiedFallbackAbortsAndProtectsTheLowestRanked() {
        val vote = fallback(okafor, hazard = caveIn, aboard = listOf(vasquez, lin), memories = CrewMemoryLog.starting(okafor))
        assertEquals(CrewRules.FallbackVote(abort, "Lin"), vote)
    }

    @Test
    fun crewmateDiedFallbackOverridesALoyalsBondedProtection() {
        val memories = log(died(1, caveIn, "Tomas"))
        val vote = fallback(reyes, Order.BRING_IT_HOME, hazard = caveIn, aboard = listOf(vasquez, lin), memories = memories, bonded = "Vasquez")
        assertEquals(CrewRules.FallbackVote(abort, "Lin"), vote)
    }

    @Test
    fun disobedienceFallbackFollowsTheOrder() {
        val memories = log(disobeyed(2))
        assertEquals(push, fallback(lin, Order.BRING_IT_HOME, danger = 5, memories = memories, sector = 2).action)
        assertEquals(abort, fallback(okafor, Order.NOBODY_GETS_HURT, memories = memories, sector = 2).action)
        assertEquals(push, fallback(okafor, Order.YOUR_CALL, memories = memories, sector = 2).action)
    }

    @Test
    fun fadedMemoryLeavesTheTraitFallback() {
        val memories = log(disobeyed(1))
        assertEquals(abort, fallback(lin, Order.BRING_IT_HOME, danger = 5, memories = memories, sector = 3).action)
        assertEquals(push, fallback(okafor, hazard = caveIn, aboard = listOf(lin), memories = CrewMemoryLog.starting(okafor), sector = 3).action)
    }

    @Test
    fun aboardMustNotListTheCrewMemberThemself() {
        assertFailsWith<IllegalArgumentException> { allowed(okafor, aboard = listOf(okafor)) }
        assertFailsWith<IllegalArgumentException> { allowed(okafor, aboard = listOf(lin, vasquez, reyes)) }
    }

    // --- Every fallback vote is allowed; out-of-character actions only come from memories (3.2) ---

    @Test
    fun fallbackIsAlwaysAllowedAndOutOfCharacterOnlyWithAMemory() {
        val categories = HazardCategory.entries
        for (trait in Trait.entries) for (order in Order.entries) for (danger in 1..5) for (category in categories)
            for (injured in listOf(false, true)) for (withCrewmate in listOf(false, true)) for (memoryCase in 0..3) {
                val hazard = Hazard("H", category)
                val member = CrewMember("X", CrewClass.MEDIC, trait, rank = 2)
                val aboard = if (withCrewmate) listOf(CrewMember("Y", CrewClass.PILOT, Trait.LOYAL, rank = 1)) else emptyList()
                val memories = when (memoryCase) {
                    0 -> none
                    1 -> log(died(1, hazard, "Z"))
                    2 -> log(disobeyed(1))
                    else -> log(died(1, hazard, "Z"), disobeyed(1))
                }
                val context = "$trait $order ${danger}★ $category injured=$injured crewmate=$withCrewmate memories=$memoryCase"
                val actions = CrewRules.allowedActions(member, order, hazard, aboard, memories, 1)
                val vote = CrewRules.fallbackVote(member, order, Planet(Resource.FUEL, danger), hazard, aboard, memories, 1, injured)
                assertTrue(vote.action in actions, context)
                val applying = CrewRules.applyingMemories(memories, 1, hazard, order, aboard)
                if (applying.isEmpty()) {
                    assertEquals(CrewRules.traitActions(trait, order), actions, context)
                }
                if (vote.action !in CrewRules.traitActions(trait, order)) {
                    assertTrue(applying.isNotEmpty(), context)
                }
            }
    }
}
```