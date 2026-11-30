# F26, attempt 1: reply

## Summary

Built the choices and effects of sector events E4 Derelict refinery, E5 Passing freighter and E6 Old grudge (GDD A.10). Options the player can't afford, or that would let the storm reach the ship, aren't offered: the freighter's trades need 60 ore or 40 fuel, and the hearing needs at least 1 hour before the storm, since arriving exactly at the arrival time is still safe (A.9). Each choice returns a SectorEventResult (fuel/ore change, storm minutes sooner, injury, relationship changes) for the caller to apply. The existing SectorEvents.kt (F25) wasn't visible to me, so I couldn't safely extend it. To avoid name clashes, these effects live in a new object, SectorEventsE4E6, in the rules.events subpackage; merging it into SectorEvents and wiring it into GameSession is left for a follow-up.

## Questions for the developer

- A.10 E4: who can 'a random crew member' be: any living crew member, or only those not already injured? If an injured crew member is picked, does the timer restart at 120 minutes or keep the longer of the two? (The caller passes the candidate list for now.)
- A.10 E4: does the refinery injury last as long as a hazard injury (A.3: 120 ship minutes, 60 with the Medbay), and can it ever kill? (Implemented with A.3's durations and no death.)
- A.10 E6: does 'two crew have a score of −1 or lower toward each other' mean both scores are −1 or lower, or either one? (The hearing only requires that either score be −1 or lower.)
- A.10 E6: if several pairs have a grudge, which pair does the hearing apply to? (The caller passes the pair.)
- A.10: what result line does each choice show after it is made (2.11)? No text is defined for E4–E6.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/events/SectorEventsE4E6.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules.events

import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardResolver
import kotlin.random.Random

/** E4 Derelict refinery: A) Restart it, B) Strip it, C) Ignore. GDD A.10. */
enum class DerelictRefineryOption {
    /** +60 fuel; a random crew member is injured. */
    RESTART,

    /** +60 ore. */
    STRIP,

    IGNORE,
}

/** E5 Passing freighter: A) Trade 60 ore for 40 fuel, B) Trade 40 fuel for 80 ore, C) Decline. GDD A.10. */
enum class PassingFreighterOption {
    ORE_FOR_FUEL,
    FUEL_FOR_ORE,
    DECLINE,
}

/** E6 Old grudge: A) Hold a hearing, B) Let it go. GDD A.10. */
enum class OldGrudgeOption {
    /** Both scores +1; storm 1h sooner. */
    HOLD_HEARING,
    LET_IT_GO,
}

/**
 * The injury a sector event causes (E4 Restart, GDD A.10). It lasts as long as a hazard injury (A.3): 120 ship
 * minutes, or 60 with the Medbay.
 */
data class EventInjury(
    val crew: String,
    val recoversInShipMinutes: Long,
) {
    init {
        require(recoversInShipMinutes > 0) { "Recovery takes time, was $recoversInShipMinutes" }
    }
}

/**
 * What one event choice does (GDD A.10, 2.11). The caller applies it to the run: resources change by
 * [fuelChange] and [oreChange], the storm arrives [stormSoonerMinutes] ship minutes sooner, [injury] starts, and
 * [relationshipChanges] are applied with [Relationships.withChanges] (kept within -3 to +3, A.4).
 */
data class SectorEventResult(
    val fuelChange: Int = 0,
    val oreChange: Int = 0,
    val stormSoonerMinutes: Long = 0,
    val injury: EventInjury? = null,
    val relationshipChanges: List<RelationshipChange> = emptyList(),
) {
    init {
        require(stormSoonerMinutes >= 0) { "The storm can only come sooner here, was $stormSoonerMinutes" }
    }

    /** [relationships] with this result's changes applied (A.4: each score kept within -3 to +3). */
    fun applyTo(relationships: Relationships): Relationships = relationships.withChanges(relationshipChanges)

    companion object {
        val NOTHING = SectorEventResult()
    }
}

/**
 * The choices and effects of sector events E4 to E6. GDD A.10, 2.11. (E1 to E3 and the drawing rules are in
 * the rules package's SectorEvents, F25.)
 *
 * | # | Event | Choices |
 * |---|---|---|
 * | E4 | Derelict refinery | A) Restart it: +60 fuel; a random crew member is injured · B) Strip it: +60 ore · C) Ignore |
 * | E5 | Passing freighter | A) Trade 60 ore for 40 fuel · B) Trade 40 fuel for 80 ore · C) Decline |
 * | E6 | Old grudge | A) Hold a hearing: both scores +1; storm 1h sooner · B) Let it go |
 *
 * Options the player can't afford, or that would let the storm reach the ship, aren't offered (A.10). The storm
 * reaches the ship only once ship time passes its arrival, so an option that brings the arrival to exactly now is
 * still offered (A.9).
 */
object SectorEventsE4E6 {
    /** E4 Restart it: +60 fuel. */
    const val REFINERY_RESTART_FUEL = 60

    /** E4 Strip it: +60 ore. */
    const val REFINERY_STRIP_ORE = 60

    /** E5 A: trade 60 ore... */
    const val FREIGHTER_ORE_PAID = 60

    /** ...for 40 fuel. */
    const val FREIGHTER_FUEL_RECEIVED = 40

    /** E5 B: trade 40 fuel... */
    const val FREIGHTER_FUEL_PAID = 40

    /** ...for 80 ore. */
    const val FREIGHTER_ORE_RECEIVED = 80

    /** E6 Hold a hearing: both scores +1. */
    const val HEARING_SCORE_CHANGE = 1

    /** E6 Hold a hearing: storm 1h sooner. */
    const val HEARING_STORM_SOONER_MINUTES = 60L

    /** E6 Drawn when two crew have a score of -1 or lower toward each other. */
    const val GRUDGE_AT_OR_BELOW = -1

    private const val SECONDS_PER_MINUTE = 60L

    // --- E4 Derelict refinery ---------------------------------------------------------------------------------

    /** E4's options: none costs anything or moves the storm, so all are offered. */
    fun refineryOptions(): List<DerelictRefineryOption> = DerelictRefineryOption.entries.toList()

    /**
     * The effect of [option] at the derelict refinery.
     *
     * @param crew the crew members who can be injured by Restart; one of them is picked uniformly with
     *   `random.nextInt(crew.size)`. Needed only for [DerelictRefineryOption.RESTART].
     * @param medbay whether the ship has the Medbay: the injury lasts 60 ship minutes instead of 120 (A.3).
     */
    fun refinery(
        option: DerelictRefineryOption,
        crew: List<String> = emptyList(),
        medbay: Boolean = false,
        random: Random = Random.Default,
    ): SectorEventResult = when (option) {
        DerelictRefineryOption.RESTART -> {
            require(crew.isNotEmpty()) { "Restarting the refinery injures a crew member, so it needs crew" }
            require(crew.toSet().size == crew.size) { "A crew member is listed once" }
            val injured = crew[random.nextInt(crew.size)]
            SectorEventResult(
                fuelChange = REFINERY_RESTART_FUEL,
                injury = EventInjury(injured, HazardResolver.injuryShipMinutes(medbay)),
            )
        }
        DerelictRefineryOption.STRIP -> SectorEventResult(oreChange = REFINERY_STRIP_ORE)
        DerelictRefineryOption.IGNORE -> SectorEventResult.NOTHING
    }

    // --- E5 Passing freighter ---------------------------------------------------------------------------------

    /** E5's options the player can afford with [fuel] and [ore]. Decline is always offered. */
    fun freighterOptions(fuel: Int, ore: Int): List<PassingFreighterOption> {
        require(fuel >= 0 && ore >= 0) { "Fuel and ore can't be negative, were $fuel and $ore" }
        return PassingFreighterOption.entries.filter {
            when (it) {
                PassingFreighterOption.ORE_FOR_FUEL -> ore >= FREIGHTER_ORE_PAID
                PassingFreighterOption.FUEL_FOR_ORE -> fuel >= FREIGHTER_FUEL_PAID
                PassingFreighterOption.DECLINE -> true
            }
        }
    }

    /** The effect of [option] with the passing freighter; it must be one the player can afford. */
    fun freighter(option: PassingFreighterOption, fuel: Int, ore: Int): SectorEventResult {
        require(option in freighterOptions(fuel, ore)) { "$option isn't offered with $fuel fuel and $ore ore" }
        return when (option) {
            PassingFreighterOption.ORE_FOR_FUEL ->
                SectorEventResult(fuelChange = FREIGHTER_FUEL_RECEIVED, oreChange = -FREIGHTER_ORE_PAID)
            PassingFreighterOption.FUEL_FOR_ORE ->
                SectorEventResult(fuelChange = -FREIGHTER_FUEL_PAID, oreChange = FREIGHTER_ORE_RECEIVED)
            PassingFreighterOption.DECLINE -> SectorEventResult.NOTHING
        }
    }

    // --- E6 Old grudge ----------------------------------------------------------------------------------------

    /**
     * E6's options. Holding a hearing brings the storm 1h sooner, so it is offered only when the storm wouldn't
     * then have reached the ship: [secondsUntilStorm] (exact ship seconds before the storm arrives) at least 1 hour.
     */
    fun grudgeOptions(secondsUntilStorm: Long): List<OldGrudgeOption> =
        OldGrudgeOption.entries.filter {
            when (it) {
                OldGrudgeOption.HOLD_HEARING -> stormStaysAway(secondsUntilStorm, HEARING_STORM_SOONER_MINUTES)
                OldGrudgeOption.LET_IT_GO -> true
            }
        }

    /**
     * The effect of [option] for the grudge between [a] and [b].
     *
     * Hold a hearing: both scores (a toward b, b toward a) +1, and the storm arrives 1h sooner. At least one of
     * the pair's scores must be -1 or lower.
     */
    fun grudge(
        option: OldGrudgeOption,
        a: String,
        b: String,
        relationships: Relationships,
        secondsUntilStorm: Long,
    ): SectorEventResult {
        require(a != b) { "A grudge is between two crew members" }
        require(relationships.score(a, b) <= GRUDGE_AT_OR_BELOW || relationships.score(b, a) <= GRUDGE_AT_OR_BELOW) {
            "$a and $b have no grudge"
        }
        require(option in grudgeOptions(secondsUntilStorm)) { "$option isn't offered $secondsUntilStorm s before the storm" }
        return when (option) {
            OldGrudgeOption.HOLD_HEARING -> SectorEventResult(
                stormSoonerMinutes = HEARING_STORM_SOONER_MINUTES,
                relationshipChanges = listOf(
                    RelationshipChange(a, b, HEARING_SCORE_CHANGE),
                    RelationshipChange(b, a, HEARING_SCORE_CHANGE),
                ),
            )
            OldGrudgeOption.LET_IT_GO -> SectorEventResult.NOTHING
        }
    }

    /**
     * Whether the storm still hasn't reached the ship after arriving [soonerMinutes] sooner (A.9: exactly at the
     * arrival the ship is still safe).
     */
    fun stormStaysAway(secondsUntilStorm: Long, soonerMinutes: Long): Boolean =
        secondsUntilStorm - soonerMinutes * SECONDS_PER_MINUTE >= 0
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/events/EventsE4E6Test.kt

```kotlin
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
```