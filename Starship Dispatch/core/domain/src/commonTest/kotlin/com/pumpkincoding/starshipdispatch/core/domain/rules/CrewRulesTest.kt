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
