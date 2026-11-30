# F14, attempt 1: reply

## Summary

Added MissionResolver (rules package) with MissionLaunch, SealedVote, SealedHazard and SealedMission: at launch it collects every crew member's vote per hazard through a CrewDecider (or a plain vote function), resolves each hazard with HazardResolver, stops after an Abort, a failed check or the last hazard, and seals cargo, exact return time, each part's start/end seconds, the turn-back time and the beacon's storm delay (GDD 2.9, A.8, 4.6 stages 3-9). MissionResolverTest covers all five A.8 worked examples, the 112.5-minute 5-star case, Engineer and Fuel Refinery bonuses, leader decides, mission-so-far inputs, early ends, sealed deaths, Bonded inputs and seeded determinism.

## Questions for the developer

- 2.9/A.8/4.6: When exactly do the crew 'turn back' (the moment the Bridge countdown changes)? A.8 says 'not at launch', but 4.6 says each hazard is decided at the end of its part of the trip, which for an aborted part (half time) is the return itself. The code uses the start of the part where the mission ended (the moment the crew reach that hazard), which is 0 (launch) for a turn-back at the first hazard. Which moment is intended?
- 2.9/A.8: Does a failed check at the last hazard count as turning back early (a turn-back time and `returnedEarly: true`)? The return time is the same as passing it; the code treats it as not early, while a failed check before the last hazard is early.
- 2.9/A.8: What does the Bridge countdown show before the turn-back (planned duration, or the time with pushes already decided)? The sealed result keeps each part's start and end seconds so either can be built.
- A.5/A.4: A Loyal crew member with two Bonded crewmates aboard protects which one in the rules version? The code passes the first in shuttle crew order.
- 4.6 stages 5-7: CrewDecider returns only a CrewDecision, so a mission can't record which votes came from the fallback rules (needed for `usedFallback` and the 'Comms static' icon). Should the decider report a fallback flag per vote?

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolver.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.EarlierHazard
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import kotlin.random.Random

/**
 * Everything fixed at launch that the whole mission is worked out from. GDD 2.9, A.8, 4.6 stages 1-2.
 *
 * Only applied state is used (4.6 stage 2): memories, relationships and the ship as they stand at launch. Results
 * of this mission (or sealed results of other missions) never change them while the mission is worked out.
 * A shuttle's bonuses are fixed at launch (A.8): the Engineer counts at every hazard because [shuttle] is the
 * launch crew, and [fuelRefinery] says whether the Fuel Refinery was bought before the launch.
 *
 * @param hazards the planet's hazards, in the order the crew meet them; one per hazard of the planet (2.5).
 * @param sector the current sector, which decides whether a memory is still strong (A.7).
 * @param ship the ship's situation at launch (`ship`, B.1).
 * @param memories each crew member's memories by name; a crew member without an entry has none.
 */
data class MissionLaunch(
    val shuttle: Shuttle,
    val planet: Planet,
    val hazards: List<Hazard>,
    val order: Order,
    val sector: Int,
    val ship: ShipStatus,
    val relationships: Relationships = Relationships(),
    val memories: Map<String, CrewMemoryLog> = emptyMap(),
    val fuelRefinery: Boolean = false,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
        require(hazards.size == PlanetTable.hazardCount(planet)) {
            "A ${planet.danger}-star mission meets ${PlanetTable.hazardCount(planet)} hazards, had ${hazards.size}"
        }
        val names = shuttle.crew.map { it.name }
        memories.keys.forEach { require(it in names) { "Memories of $it, who isn't aboard" } }
    }

    /** [name]'s memories at launch. */
    fun memoriesOf(name: String): CrewMemoryLog = memories[name] ?: CrewMemoryLog()
}

/** One crew member's vote at a hazard, as sealed (4.6 stages 5-7). */
data class SealedVote(
    val crew: String,
    val decision: CrewDecision,
)

/**
 * One hazard the mission reached, as sealed: the votes in shuttle crew order, the result, and when its part of the
 * trip runs, in exact seconds from launch (A.8).
 *
 * @param number which hazard of the mission this is, from 1.
 */
data class SealedHazard(
    val number: Int,
    val votes: List<SealedVote>,
    val resolution: HazardResolution,
    val startSeconds: Long,
    val endSeconds: Long,
) {
    init {
        require(number >= 1) { "Hazard numbers start at 1, was $number" }
        require(startSeconds in 0..endSeconds) { "A part of the trip runs forward: $startSeconds to $endSeconds" }
    }

    val hazard: Hazard get() = resolution.hazard
}

/**
 * The whole mission, worked out at launch and kept sealed until the shuttle returns. GDD 2.9, A.8, 4.6 stage 9.
 *
 * Cargo, injuries, deaths, memories and relationship changes take effect at return (2.9, stage 10); this only
 * holds them.
 *
 * @param outcome cargo, exact return time and whether the planet stays available (A.8).
 * @param turnBackSeconds when the crew turned back early, in seconds from launch: the moment the Bridge
 *   countdown changes to the real return time (2.9, A.8). `null` when the crew went through every hazard.
 * @param stormDelayMinutes the storm-tracking beacon's delay, applied at return (2.7, B.5).
 */
data class SealedMission(
    val launch: MissionLaunch,
    val hazards: List<SealedHazard>,
    val outcome: MissionOutcome,
    val turnBackSeconds: Long?,
    val stormDelayMinutes: Long,
) {
    init {
        require(hazards.isNotEmpty()) { "A mission reaches at least one hazard" }
        require(hazards.size <= launch.hazards.size) { "At most ${launch.hazards.size} hazards, had ${hazards.size}" }
        require(hazards.last().endSeconds == outcome.returnSeconds) { "The last part of the trip ends at the return" }
        require(turnBackSeconds == null || turnBackSeconds in 0..outcome.returnSeconds) {
            "The crew turn back between launch and return, was $turnBackSeconds"
        }
        require(stormDelayMinutes >= 0) { "A storm delay can't be negative, was $stormDelayMinutes" }
    }

    val cargo: Int get() = outcome.cargo
    val returnSeconds: Long get() = outcome.returnSeconds

    /** The report's `minutesAway` (B.5), rounded up. */
    val minutesAway: Int get() = outcome.minutesAway

    val planetStillAvailable: Boolean get() = outcome.planetStillAvailable

    /** Whether the crew turned back before going through every hazard. */
    val endedEarly: Boolean get() = turnBackSeconds != null

    /** The injuries (and deaths) of the mission, applied at return (A.3). */
    val injuries: List<HazardInjury> get() = hazards.mapNotNull { it.resolution.injury }
}

/**
 * Works out a whole mission at launch, hazard by hazard (GDD 2.9, A.8, 4.6 stages 3-9):
 * every crew member votes (stages 3-7, through a [CrewDecider]), the hazard is resolved ([HazardResolver],
 * stage 8), and the mission ends after an Abort, a failed check, or the last hazard (A.8). The result is sealed
 * with its return time and, when the crew turned back early, the turn-back time (stage 9).
 *
 * Return times keep exact seconds (A.8). Each hazard's part of the trip runs from the return time of the hazards
 * before it to the return time including it.
 *
 * The turn-back time is the start of the part where the mission ended (the moment the crew reach the hazard they
 * turn back at). The mission is turned back when it ends with an Abort, or with a failed check before its last
 * hazard; a failed check at the last hazard returns at the planned point of the route, so it isn't a turn-back.
 */
object MissionResolver {

    /** Works out and seals the mission described by [launch], with votes from [decider]. */
    suspend fun resolve(launch: MissionLaunch, decider: CrewDecider, random: Random): SealedMission =
        seal(launch, random) { decider.decide(it) }

    /** The same as [resolve], with votes from a function that doesn't suspend (rules version, Balance Simulator). */
    fun resolveWith(
        launch: MissionLaunch,
        random: Random,
        vote: (CrewDecisionRequest) -> CrewDecision,
    ): SealedMission = seal(launch, random) { vote(it) }

    private inline fun seal(
        launch: MissionLaunch,
        random: Random,
        vote: (CrewDecisionRequest) -> CrewDecision,
    ): SealedMission {
        val shuttle = launch.shuttle
        val planet = launch.planet
        val bondedPairAboard = launch.relationships.bondedPairAboard(shuttle.crew.map { it.name })
        val sealed = mutableListOf<SealedHazard>()
        val steps = mutableListOf<HazardStep>()
        var cargo = 0

        for ((index, hazard) in launch.hazards.withIndex()) {
            val number = index + 1
            val soFar = MissionSoFar(
                cargo = cargo,
                earlierHazards = sealed.map { EarlierHazard(it.resolution.hazard, it.resolution.decision) },
            )
            val votes = shuttle.crew.map { member ->
                val request = request(launch, member, hazard, number, soFar)
                val decision = vote(request)
                check(request.accepts(decision)) {
                    "${member.name}'s vote $decision is outside ${request.allowedActions} or protects someone not aboard"
                }
                SealedVote(member.name, decision)
            }
            val resolution = HazardResolver.resolve(
                shuttle = shuttle,
                planet = planet,
                hazard = hazard,
                order = launch.order,
                votes = votes.associate { it.crew to it.decision },
                fuelRefinery = launch.fuelRefinery,
                random = random,
                bondedPairAboard = bondedPairAboard,
            )
            val start = CargoAndTime.returnSeconds(planet, steps)
            steps += resolution.step
            val end = CargoAndTime.returnSeconds(planet, steps)
            sealed += SealedHazard(number, votes, resolution, start, end)
            cargo += resolution.cargo
            if (resolution.endsMission) break
        }

        val outcome = CargoAndTime.resolve(planet, steps, shuttle.crew, launch.fuelRefinery)
        check(outcome.cargo == cargo) { "Cargo ${outcome.cargo} differs from the hazards' $cargo" }
        val last = sealed.last()
        val turnedBack = last.resolution.decision == Action.ABORT ||
            (last.resolution.failedCheck && sealed.size < launch.hazards.size)
        return SealedMission(
            launch = launch,
            hazards = sealed,
            outcome = outcome,
            turnBackSeconds = if (turnedBack) last.startSeconds else null,
            stormDelayMinutes = sealed.sumOf { Hazards.stormDelayMinutes(planet, it.resolution.step) },
        )
    }

    /** The B.1 contents for [member]'s vote at hazard [number]. */
    private fun request(
        launch: MissionLaunch,
        member: CrewMember,
        hazard: Hazard,
        number: Int,
        soFar: MissionSoFar,
    ): CrewDecisionRequest {
        val others = launch.shuttle.crew.filter { it.name != member.name }
        val bonded = if (member.trait == Trait.LOYAL) {
            launch.relationships.bondedCrewmates(member.name, others.map { it.name }).firstOrNull()
        } else {
            null
        }
        return CrewDecisionRequest(
            crewMember = member,
            isLeader = member.name == launch.shuttle.leader.name,
            memories = launch.memoriesOf(member.name),
            sector = launch.sector,
            aboard = others.map { CrewmateAboard(it, launch.relationships.score(member.name, it.name)) },
            planet = launch.planet,
            hazard = hazard,
            hazardNumber = number,
            missionSoFar = soFar,
            order = launch.order,
            ship = launch.ship,
            bondedCrewmate = bonded,
        )
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolverTest.kt

```kotlin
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
        assertEquals(0L, sealed.turnBackSeconds)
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
        assertEquals(0L, sealed.turnBackSeconds)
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
        assertEquals(1200L, sealed.turnBackSeconds)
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
        assertEquals(0L, sealed.turnBackSeconds)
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
}
```