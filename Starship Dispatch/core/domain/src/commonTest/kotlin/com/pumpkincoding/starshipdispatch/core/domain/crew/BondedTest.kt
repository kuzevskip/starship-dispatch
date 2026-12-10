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
