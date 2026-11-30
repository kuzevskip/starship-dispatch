package com.pumpkincoding.starshipdispatch.core.domain.rules.events

import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.crew.RelationshipState
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventsE4E6Test {
    private val crew = listOf("Reyes", "Okafor", "Lin", "Vasquez")

    // --- E4 ---

    @Test
    fun refineryOffersAllThreeOptions() {
        assertEquals(
            listOf(DerelictRefineryOption.RESTART, DerelictRefineryOption.STRIP, DerelictRefineryOption.IGNORE),
            SectorEventsE4E6.refineryOptions(),
        )
    }

    @Test
    fun restartingTheRefineryGives60FuelAndInjuresACrewMember() {
        val result = SectorEventsE4E6.refinery(DerelictRefineryOption.RESTART, crew, medbay = false, random = Random(7))
        assertEquals(60, result.fuelChange)
        assertEquals(0, result.oreChange)
        assertEquals(0L, result.stormSoonerMinutes)
        val injury = assertNotNull(result.injury)
        assertTrue(injury.crew in crew)
        assertEquals(120L, injury.recoversInShipMinutes)
    }

    @Test
    fun refineryInjuryLastsOneHourWithTheMedbay() {
        val result = SectorEventsE4E6.refinery(DerelictRefineryOption.RESTART, listOf("Lin"), medbay = true, random = Random(1))
        assertEquals(EventInjury("Lin", 60L), result.injury)
    }

    @Test
    fun refineryInjuryIsDrawnWithTheSeededRandom() {
        val expected = crew[Random(42).nextInt(crew.size)]
        val result = SectorEventsE4E6.refinery(DerelictRefineryOption.RESTART, crew, random = Random(42))
        assertEquals(expected, result.injury?.crew)
    }

    @Test
    fun restartingNeedsCrew() {
        assertFailsWith<IllegalArgumentException> {
            SectorEventsE4E6.refinery(DerelictRefineryOption.RESTART, emptyList(), random = Random(1))
        }
    }

    @Test
    fun strippingTheRefineryGives60Ore() {
        val result = SectorEventsE4E6.refinery(DerelictRefineryOption.STRIP)
        assertEquals(60, result.oreChange)
        assertEquals(0, result.fuelChange)
        assertNull(result.injury)
    }

    @Test
    fun ignoringTheRefineryDoesNothing() {
        assertEquals(SectorEventResult(), SectorEventsE4E6.refinery(DerelictRefineryOption.IGNORE))
    }

    // --- E5 ---

    @Test
    fun freighterOffersBothTradesWhenAffordable() {
        assertEquals(
            listOf(PassingFreighterOption.ORE_FOR_FUEL, PassingFreighterOption.FUEL_FOR_ORE, PassingFreighterOption.DECLINE),
            SectorEventsE4E6.freighterOptions(fuel = 40, ore = 60),
        )
    }

    @Test
    fun freighterHidesTradesThePlayerCantAfford() {
        assertEquals(
            listOf(PassingFreighterOption.FUEL_FOR_ORE, PassingFreighterOption.DECLINE),
            SectorEventsE4E6.freighterOptions(fuel = 40, ore = 59),
        )
        assertEquals(
            listOf(PassingFreighterOption.ORE_FOR_FUEL, PassingFreighterOption.DECLINE),
            SectorEventsE4E6.freighterOptions(fuel = 39, ore = 60),
        )
        assertEquals(listOf(PassingFreighterOption.DECLINE), SectorEventsE4E6.freighterOptions(fuel = 0, ore = 0))
    }

    @Test
    fun trading60OreGives40Fuel() {
        val result = SectorEventsE4E6.freighter(PassingFreighterOption.ORE_FOR_FUEL, fuel = 0, ore = 60)
        assertEquals(40, result.fuelChange)
        assertEquals(-60, result.oreChange)
    }

    @Test
    fun trading40FuelGives80Ore() {
        val result = SectorEventsE4E6.freighter(PassingFreighterOption.FUEL_FOR_ORE, fuel = 40, ore = 0)
        assertEquals(-40, result.fuelChange)
        assertEquals(80, result.oreChange)
    }

    @Test
    fun decliningTheFreighterDoesNothing() {
        assertEquals(SectorEventResult(), SectorEventsE4E6.freighter(PassingFreighterOption.DECLINE, fuel = 0, ore = 0))
    }

    @Test
    fun anUnaffordableTradeIsRefused() {
        assertFailsWith<IllegalArgumentException> {
            SectorEventsE4E6.freighter(PassingFreighterOption.ORE_FOR_FUEL, fuel = 100, ore = 59)
        }
        assertFailsWith<IllegalArgumentException> {
            SectorEventsE4E6.freighter(PassingFreighterOption.FUEL_FOR_ORE, fuel = 39, ore = 100)
        }
    }

    // --- E6 ---

    private val grudge = Relationships(
        mapOf("Okafor" to mapOf("Lin" to -2), "Lin" to mapOf("Okafor" to -1)),
    )

    @Test
    fun holdingAHearingRaisesBothScoresAndBringsTheStorm1hSooner() {
        val result = SectorEventsE4E6.grudge(OldGrudgeOption.HOLD_HEARING, "Okafor", "Lin", grudge, secondsUntilStorm = 4 * 3600L)
        assertEquals(60L, result.stormSoonerMinutes)
        assertEquals(
            listOf(RelationshipChange("Okafor", "Lin", 1), RelationshipChange("Lin", "Okafor", 1)),
            result.relationshipChanges,
        )
        val after = result.applyTo(grudge)
        assertEquals(-1, after.score("Okafor", "Lin"))
        assertEquals(0, after.score("Lin", "Okafor"))
        assertEquals(RelationshipState.DISTRUST, grudge.state("Okafor", "Lin"))
        assertEquals(RelationshipState.STRAINED, after.state("Okafor", "Lin"))
    }

    @Test
    fun hearingIsOfferedOnlyWhenTheStormStaysAway() {
        assertEquals(
            listOf(OldGrudgeOption.HOLD_HEARING, OldGrudgeOption.LET_IT_GO),
            SectorEventsE4E6.grudgeOptions(secondsUntilStorm = 3600L),
        )
        assertEquals(listOf(OldGrudgeOption.LET_IT_GO), SectorEventsE4E6.grudgeOptions(secondsUntilStorm = 3599L))
    }

    @Test
    fun hearingIsRefusedWhenTheStormWouldReachTheShip() {
        assertFailsWith<IllegalArgumentException> {
            SectorEventsE4E6.grudge(OldGrudgeOption.HOLD_HEARING, "Okafor", "Lin", grudge, secondsUntilStorm = 1800L)
        }
    }

    @Test
    fun lettingItGoDoesNothing() {
        val result = SectorEventsE4E6.grudge(OldGrudgeOption.LET_IT_GO, "Okafor", "Lin", grudge, secondsUntilStorm = 0L)
        assertEquals(SectorEventResult(), result)
        assertEquals(grudge, result.applyTo(grudge))
    }

    @Test
    fun aHearingNeedsAGrudge() {
        assertFailsWith<IllegalArgumentException> {
            SectorEventsE4E6.grudge(OldGrudgeOption.HOLD_HEARING, "Reyes", "Lin", grudge, secondsUntilStorm = 36000L)
        }
    }
}
