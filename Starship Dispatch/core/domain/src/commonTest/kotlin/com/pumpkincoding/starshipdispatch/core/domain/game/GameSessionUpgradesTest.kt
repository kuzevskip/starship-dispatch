package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.core.domain.rules.UpgradeError
import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrades
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

/*
 * Break vectors for buying upgrades in a run (GDD 2.12, F28; v1.5 decisions: any time after the tutorial, the
 * Medbay only for injuries from shuttles returning after it's bought):
 *  - locked in the tutorial; not enough ore; bought twice; after the run is over
 *  - ore is spent exactly; the rest of the run is untouched
 *  - with shuttles out: allowed, and a Shuttle Bay bought with 2 out lets a 3rd launch at once
 *  - the Fuel Refinery counts for launches after it, not for a shuttle already out
 *  - the Medbay: injuries from a return after it take 60 minutes; ones already healing keep their time
 *  - a run saved before upgrades existed loads with none
 */
class GameSessionUpgradesTest {
    private val session = GameSession(FallbackQuotes { member, action, _ -> "${member.name}: $action" })
    private val t0 = 1_000_000_000L
    private fun at(seconds: Long) = t0 + seconds * 1000

    private fun <T> Result<T, GameError>.ok(): T = when (this) {
        is Result.Success -> data
        is Result.Error -> fail("expected success, got $error")
    }

    private fun <T> Result<T, GameError>.err(): GameError = when (this) {
        is Result.Success -> fail("expected a refusal")
        is Result.Error -> error
    }

    private fun afterTutorial(): RunState {
        var s = session.newRun(7, t0)
        s = session.launchTutorial(s, at(0), TutorialMission.FIRST).ok()
        s = session.collect(s, at(150), "m-1").ok()
        s = session.launchTutorial(s, at(200), TutorialMission.SECOND).ok()
        return session.collect(s, at(260), "m-2").ok()
    }

    private fun RunState.freeCrew(): List<String> = crew.map { it.member.name }.filter { it !in crewOut && it !in injuries }

    @Test
    fun lockedDuringTheTutorial() {
        val s = session.newRun(7, t0).copy(ore = 500)
        assertEquals(GameError.Upgrade(UpgradeError.TutorialNotComplete), session.buyUpgrade(s, at(0), Upgrade.MEDBAY).err())
    }

    @Test
    fun buyingSpendsTheOreOnceAndOnlyOnce() {
        val s = afterTutorial().copy(ore = 185)
        val bought = session.buyUpgrade(s, at(260), Upgrade.SHUTTLE_BAY).ok()
        assertEquals(85, bought.ore)
        assertEquals(Upgrades(setOf(Upgrade.SHUTTLE_BAY)), bought.upgrades)
        assertEquals(s.fuel, bought.fuel)
        assertEquals(s.crew, bought.crew)
        assertEquals(GameError.Upgrade(UpgradeError.AlreadyOwned(Upgrade.SHUTTLE_BAY)), session.buyUpgrade(bought, at(260), Upgrade.SHUTTLE_BAY).err())
        assertEquals(
            GameError.Upgrade(UpgradeError.NotEnoughOre(Upgrade.MEDBAY, 80, 0)),
            session.buyUpgrade(bought.copy(ore = 0), at(260), Upgrade.MEDBAY).err(),
        )
    }

    @Test
    fun aShuttleBayBoughtWithTwoOutLetsAThirdLaunchAtOnce() {
        var s = afterTutorial().copy(ore = 100)
        val crew = s.freeCrew()
        val planets = s.planets.filter { !it.visited }.map { it.id }
        s = session.launch(s, at(260), planets[0], listOf(crew[0]), crew[0], Order.YOUR_CALL, confirmed = true).ok()
        s = session.launch(s, at(260), planets[1], listOf(crew[1]), crew[1], Order.YOUR_CALL, confirmed = true).ok()
        assertEquals(GameError.NoShuttleFree, session.launch(s, at(260), planets[2], listOf(crew[2]), crew[2], Order.YOUR_CALL, confirmed = true).err())
        s = session.buyUpgrade(s, at(261), Upgrade.SHUTTLE_BAY).ok()      // allowed with shuttles out
        s = session.launch(s, at(261), planets[2], listOf(crew[2]), crew[2], Order.YOUR_CALL, confirmed = true).ok()
        assertEquals(3, s.shuttles.size)
    }

    @Test
    fun theRefineryCountsForLaunchesAfterItOnly() {
        val base = afterTutorial().copy(ore = 80)
        val fuelPlanet = base.planets.first { !it.visited && it.generated.planet.resource == Resource.FUEL }.id
        val pilot = base.freeCrew().first()
        val without = session.launch(base, at(260), fuelPlanet, listOf(pilot), pilot, Order.YOUR_CALL, confirmed = true).ok()
        val refinery = session.buyUpgrade(base, at(260), Upgrade.FUEL_REFINERY).ok()
        val with = session.launch(refinery, at(260), fuelPlanet, listOf(pilot), pilot, Order.YOUR_CALL, confirmed = true).ok()
        assertEquals(false, without.shuttles.single().mission.launch.fuelRefinery)
        assertEquals(true, with.shuttles.single().mission.launch.fuelRefinery)
        // Bought while the first shuttle is out: that shuttle was launched without it.
        val boughtLate = session.buyUpgrade(without.copy(ore = 80), at(261), Upgrade.FUEL_REFINERY).ok()
        assertEquals(false, boughtLate.shuttles.single().mission.launch.fuelRefinery)
    }

    @Test
    fun theMedbayShortensInjuriesFromLaterReturnsOnly() {
        // Find a seeded run whose first mission comes back with an injury.
        for (seed in 1L..200L) {
            var s = afterTutorial().copy(seed = seed, ore = 80)
            val planet = s.planets.filter { !it.visited }.maxBy { it.generated.planet.danger }.id
            val crew = s.freeCrew().take(2)
            s = session.launch(s, at(260), planet, crew, crew.first(), Order.BRING_IT_HOME, confirmed = true).ok()
            val withMedbay = session.buyUpgrade(s, at(261), Upgrade.MEDBAY).ok()
            val returned = session.tick(withMedbay, at(260 + 6 * 3600))
            val injury = returned.reports.singleOrNull()?.report?.injuries?.firstOrNull { !it.died } ?: continue
            assertEquals(60L, injury.recoversInShipMinutes)
            // An injury that was already healing before the purchase keeps its time.
            val healing = afterTutorial().copy(ore = 80, injuries = mapOf("Lin" to 120L))
            assertEquals(mapOf("Lin" to 120L), session.buyUpgrade(healing, at(260), Upgrade.MEDBAY).ok().injuries)
            return
        }
        fail("no seed gave an injury")
    }

    @Test
    fun injuredCrewShowAsInTheMedbayOnceItIsBought() {
        val hurt = afterTutorial().copy(ore = 80, injuries = mapOf("Lin" to 90L))
        assertEquals(CrewStatus.Injured(90, inMedbay = false), hurt.crewStatus["Lin"])
        val withMedbay = session.buyUpgrade(hurt, at(260), Upgrade.MEDBAY).ok()
        assertEquals(CrewStatus.Injured(90, inMedbay = true), withMedbay.crewStatus["Lin"])
    }

    @Test
    fun aRunSavedBeforeUpgradesLoadsWithNone() {
        val json = ContractJson.json
        val saved = json.encodeToJsonElement(RunState.serializer(), afterTutorial()).jsonObject
        assertTrue("upgrades" in saved)
        val old = JsonObject(saved - "upgrades")
        val loaded = json.decodeFromJsonElement(RunState.serializer(), old)
        assertEquals(Upgrades(), loaded.upgrades)
        assertIs<RunState>(loaded)
    }
}
