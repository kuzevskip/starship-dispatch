package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GDD A.1 Safety Check. The first three tests are the worked examples in A.1. */
class SafetyCheckTest {
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val richVein = Hazard("Rich deep vein", HazardCategory.OPPORTUNITY)

    @Test
    fun a1Example1_okaforAndLin_threeStars_noPilot() {
        val shuttle = Shuttle(listOf(okafor, lin), leader = okafor)
        val planet = Planet(Resource.ORE, danger = 3)
        assertEquals(53, SafetyCheck.chance(shuttle, planet, acidStorm, Action.PROCEED))
        assertEquals(43, SafetyCheck.chance(shuttle, planet, acidStorm, Action.PUSH_DEEPER))
    }

    @Test
    fun a1Example2_okaforAndVasquez_fourStars_counterAboard_noPilot() {
        val shuttle = Shuttle(listOf(okafor, vasquez), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(65, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED))
        assertEquals(55, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PUSH_DEEPER))
    }

    @Test
    fun a1Example3_okaforAndReyes_fourStars_pilotAboard() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(73, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED))
        assertEquals(63, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PUSH_DEEPER))
    }

    @Test
    fun bondedPairAddsFive() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(78, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED, bondedPairAboard = true))
    }

    @Test
    fun soloFlightCostsTen() {
        // Vasquez alone (Rank 2), 2★, Cave-in (Engineer counters), no Pilot: 70 + 20 + 10 − 24 − 10 = 66
        val shuttle = Shuttle(listOf(vasquez), leader = vasquez)
        assertEquals(66, SafetyCheck.chance(shuttle, Planet(Resource.ORE, danger = 2), caveIn, Action.PROCEED))
    }

    @Test
    fun limitedTo10Through95() {
        // Lin alone (Rank 1), 5★, no counter, no Pilot, pushing: 70 + 5 − 48 − 10 − 10 = 7 → 10
        val low = SafetyCheck.chance(Shuttle(listOf(lin), leader = lin), Planet(Resource.ORE, 5), acidStorm, Action.PUSH_DEEPER)
        assertEquals(10, low)
        // Okafor leads Reyes, 1★, Fauna, Bonded: 70 + 20 + 15 + 5 − 8 = 102 → 95
        val high = SafetyCheck.chance(
            Shuttle(listOf(okafor, reyes), leader = okafor), Planet(Resource.FUEL, 1), territorialBeast, Action.PROCEED,
            bondedPairAboard = true,
        )
        assertEquals(95, high)
    }

    @Test
    fun abortNeverNeedsACheck() {
        val shuttle = Shuttle(listOf(okafor, lin), leader = okafor)
        assertNull(SafetyCheck.chance(shuttle, Planet(Resource.ORE, 3), acidStorm, Action.ABORT))
    }

    @Test
    fun opportunity_proceedHasNoCheck_pushDeeperHasNormalCheck() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.ORE, danger = 3)
        assertNull(SafetyCheck.chance(shuttle, planet, richVein, Action.PROCEED))
        // No one counters Opportunity: 70 + 15 − 24 − 10 = 51
        assertEquals(51, SafetyCheck.chance(shuttle, planet, richVein, Action.PUSH_DEEPER))
    }
}
