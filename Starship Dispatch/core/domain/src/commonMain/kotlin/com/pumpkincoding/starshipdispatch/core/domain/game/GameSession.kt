package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.rules.UpgradeError
import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.RulesCrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.DeepScan
import com.pumpkincoding.starshipdispatch.core.domain.rules.GeneratedPlanet
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardCycle
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardSelectionCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.Jump
import com.pumpkincoding.starshipdispatch.core.domain.rules.MissionLaunch
import com.pumpkincoding.starshipdispatch.core.domain.rules.MissionResolver
import com.pumpkincoding.starshipdispatch.core.domain.rules.MissionReturn
import com.pumpkincoding.starshipdispatch.core.domain.rules.Recall
import com.pumpkincoding.starshipdispatch.core.domain.rules.RecallError
import com.pumpkincoding.starshipdispatch.core.domain.rules.Rest
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.SealedMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.SectorGenerator
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClockError
import com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarning
import com.pumpkincoding.starshipdispatch.core.domain.rules.TimeSkipError
import com.pumpkincoding.starshipdispatch.core.domain.rules.Tutorial
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialLaunchError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.random.Random

/** Why a player action was refused (GDD v1.5 F37). Each wraps the rule that refused it. */
sealed interface GameError : Error {
    /** The run is over (won or lost): nothing more can be done (A.9, 2.13). */
    data object RunOver : GameError

    data class PlanetNotOffered(val planetId: String) : GameError
    data class PlanetVisited(val planetId: String) : GameError

    /** A shuttle carries 1 to 3 crew (2.9). */
    data class CrewCount(val count: Int) : GameError
    data object LeaderNotAboard : GameError

    /** Not in the crew, already flying, or injured (2.3 Dispatch). */
    data class CrewUnavailable(val name: String) : GameError

    /** Two crew members in Distrust refuse to fly together (A.4). */
    data object CrewInDistrust : GameError

    /** Every shuttle is out (2.12: 2 at the start). */
    data object NoShuttleFree : GameError

    data class Tutorial(val reason: TutorialLaunchError) : GameError
    data class Storm(val reason: com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarningError) : GameError
    data class Recall(val reason: RecallError) : GameError
    data class TimeSkip(val reason: TimeSkipError) : GameError
    data class Jump(val reason: ShipClockError) : GameError
    data class NoSuchMission(val missionId: String) : GameError
    data class Upgrade(val reason: UpgradeError) : GameError
}

/**
 * The game session: one run's state and every player action, with launch → seal → return as ship time passes.
 * GDD v1.5 F37 (2.1, 2.4, 2.9, 2.10, A.9, 4.6 stages 1-2 and 9-10).
 *
 * Pure functions over [RunState], so the same code runs on the phone now and on the server later (4.5). Every
 * action first brings the run up to date with [tick]; real time is given as epoch milliseconds, and
 * [timeScale] (1 in play) lets a debug build speed it up.
 *
 * Crew decisions come from the rules version (3.5) through [FallbackQuotes]; memory lines fill the report (4.9).
 */
class GameSession(
    private val quotes: FallbackQuotes,
    private val memoryLines: MemoryLines? = null,
    private val timeScale: Long = 1,
) {
    init {
        require(timeScale >= 1) { "Time can only be sped up, was $timeScale" }
    }

    // --- A new run ------------------------------------------------------------------------------------------

    /** A new run: the starting crew with Okafor's backstory (2.6), Sector 1's planets, and the tutorial ahead (A.9). */
    fun newRun(seed: Long, nowEpochMillis: Long): RunState {
        val crew = StartingCrew.all.map { CrewRecord(it, CrewMemoryLog.starting(it)) }
        val start = RunState(seed = seed, updatedAtEpochMillis = nowEpochMillis, crew = crew, planets = emptyList())
        val (random, drawn) = start.nextRandom()
        val sector = SectorGenerator.generateSector(1, start.selectionCrew(), random)
        return drawn.copy(planets = offered(1, sector.planets), hazardCycle = sector.hazardCycle)
    }

    // --- Time -----------------------------------------------------------------------------------------------

    /**
     * Brings [state] up to [nowEpochMillis]: ship time runs one-for-one with real time (times [timeScale]) while at
     * least one shuttle is out, and shuttles that are due return in order (2.9, 2.10, A.9). With every shuttle home,
     * time passes without moving ship time. Nothing moves once the run is over.
     */
    fun tick(state: RunState, nowEpochMillis: Long): RunState {
        val elapsed = (nowEpochMillis - state.updatedAtEpochMillis) / MILLIS_PER_SECOND
        if (elapsed <= 0) return returnDue(state)
        var s = state.copy(updatedAtEpochMillis = state.updatedAtEpochMillis + elapsed * MILLIS_PER_SECOND)
        var remaining = elapsed * timeScale
        while (remaining > 0 && s.shuttles.isNotEmpty() && !isOver(s)) {
            val next = s.shuttles.minBy { it.returnsAtShipSeconds }
            val step = minOf(remaining, next.returnsAtShipSeconds - s.shipSeconds).coerceAtLeast(0)
            s = s.runShipTime(step)
            remaining -= step
            if (!isOver(s) && s.shipSeconds >= next.returnsAtShipSeconds) s = returnShuttle(s, next)
        }
        return returnDue(s)
    }

    /** Returns every shuttle already due (a recall can make one due at once, A.9), earliest first. */
    private fun returnDue(state: RunState): RunState {
        var s = state
        while (!isOver(s)) {
            val due = s.shuttles.filter { it.returnsAtShipSeconds <= s.shipSeconds }.minByOrNull { it.returnsAtShipSeconds }
                ?: break
            s = returnShuttle(s, due)
        }
        return s
    }

    // --- Launch (2.9, 4.6 stages 1-9) -------------------------------------------------------------------------

    /**
     * Launches a shuttle to [planetId] with [crew], led by [leader], under [order]. The whole mission is worked out
     * now and sealed (2.9). A launch that could outlast the storm needs [confirmed] (A.9).
     */
    fun launch(
        state: RunState,
        nowEpochMillis: Long,
        planetId: String,
        crew: List<String>,
        leader: String,
        order: Order,
        confirmed: Boolean = false,
    ): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        Tutorial.launchBlockedBy(s.tutorial, null)?.let { return Result.Error(GameError.Tutorial(it)) }
        val offered = s.planet(planetId) ?: return Result.Error(GameError.PlanetNotOffered(planetId))
        if (offered.visited) return Result.Error(GameError.PlanetVisited(planetId))
        crewError(s, crew, leader)?.let { return Result.Error(it) }
        StormWarning.checkLaunch(
            secondsUntilArrival = s.secondsUntilStorm(),
            planet = offered.generated.planet,
            tutorialComplete = s.tutorial.isComplete,
            confirmed = confirmed,
        )?.let { return Result.Error(GameError.Storm(it)) }

        val members = crew.map { s.crewRecord(it)!!.member }
        val launch = MissionLaunch(
            shuttle = Shuttle(members, members.first { it.name == leader }),
            planet = offered.generated.planet,
            hazards = offered.generated.hazards,
            order = order,
            sector = s.clock.sector,
            ship = s.shipStatus(),
            relationships = s.relationships,
            memories = crew.associateWith { s.crewRecord(it)!!.memories },
            // The Fuel Refinery counts if it was bought before the launch (A.8).
            fuelRefinery = s.upgrades.fuelRefinery,
        )
        val (random, drawn) = s.nextRandom()
        val decider = RulesCrewDecider(quotes)
        val sealed = MissionResolver.resolveWith(launch, random) { decider.vote(it) }
        return Result.Success(
            drawn.launched(sealed, planetId = planetId, tutorialMission = null)
                .copy(planets = drawn.planets.map { if (it.id == planetId) it.copy(visited = true) else it }),
        )
    }

    /** Launches tutorial mission [mission] (2.2, A.9): its crew, planet, hazard and order are scripted. */
    fun launchTutorial(state: RunState, nowEpochMillis: Long, mission: TutorialMission): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        Tutorial.launchBlockedBy(s.tutorial, mission)?.let { return Result.Error(GameError.Tutorial(it)) }
        val shuttle = Tutorial.shuttle(mission)
        crewError(s, shuttle.crew.map { it.name }, shuttle.leader.name)?.let { return Result.Error(it) }
        val memories = shuttle.crew.associate { it.name to s.crewRecord(it.name)!!.memories }
        val sealed = when (mission) {
            TutorialMission.FIRST -> Tutorial.firstMission(
                ship = s.shipStatus(), quotes = quotes, relationships = s.relationships, memories = memories,
            )
            TutorialMission.SECOND -> Tutorial.secondMission(
                ship = s.shipStatus(), quotes = quotes, relationships = s.relationships, memories = memories,
            )
        }
        val launched = s.launched(sealed, planetId = null, tutorialMission = mission)
        return Result.Success(launched.copy(tutorial = launched.tutorial.launch(mission)))
    }

    // --- Other actions (2.4) ---------------------------------------------------------------------------------

    /** Recalls the shuttle on [missionId]: it turns back as if the crew aborted at their next hazard (A.9). */
    fun recall(state: RunState, nowEpochMillis: Long, missionId: String): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        val out = s.shuttle(missionId) ?: return Result.Error(GameError.NoSuchMission(missionId))
        val recallAt = s.shipSeconds - out.launchedAtShipSeconds
        return when (val result = Recall.recall(out.mission, recallAt, s.tutorial.isComplete)) {
            is Result.Error -> Result.Error(GameError.Recall(result.error))
            is Result.Success -> Result.Success(
                returnDue(s.copy(shuttles = s.shuttles.map { if (it.missionId == missionId) it.copy(mission = result.data) else it })),
            )
        }
    }

    /** Collects a returned mission's report (2.4); collecting both tutorial reports ends the tutorial (A.9). */
    fun collect(state: RunState, nowEpochMillis: Long, missionId: String): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        val pending = s.reports.firstOrNull { it.missionId == missionId }
            ?: return Result.Error(GameError.NoSuchMission(missionId))
        var next = s.copy(reports = s.reports - pending)
        pending.tutorialMission?.let { mission ->
            val progress = next.tutorial.collect(mission)
            next = next.copy(
                tutorial = progress,
                clock = if (progress.isComplete && !next.clock.tutorialComplete) next.clock.tutorialCompleted() else next.clock,
            )
        }
        return Result.Success(next)
    }

    /** Deep Scan: 2 more planets, 1 hour of ship time at once (2.4, A.6, A.9). */
    fun deepScan(state: RunState, nowEpochMillis: Long, confirmed: Boolean = false): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        val (random, drawn) = s.nextRandom()
        var cycle: HazardCycle = s.hazardCycle
        val result = DeepScan.scan(
            clock = s.clock,
            shuttlesOut = s.shuttles.size,
            confirmed = confirmed,
            injuries = s.injuries,
            relationships = s.relationships,
        ) {
            val scanned = SectorGenerator.deepScan(s.clock.sector, s.hazardCycle, s.selectionCrew(), random)
            cycle = scanned.hazardCycle
            scanned.planets
        }
        return when (result) {
            is Result.Error -> Result.Error(GameError.TimeSkip(result.error))
            is Result.Success -> Result.Success(
                drawn.copy(
                    clock = result.data.clock,
                    injuries = result.data.injuries,
                    relationships = result.data.relationships,
                    planets = drawn.planets + offered(drawn.clock.sector, result.data.planets, firstNumber = drawn.planets.size + 1),
                    hazardCycle = cycle,
                ),
            )
        }
    }

    /** Rest: ship time jumps to the next recovery (2.4, A.9). */
    fun rest(state: RunState, nowEpochMillis: Long, confirmed: Boolean = false): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        return when (val result = Rest.rest(s.clock, s.shuttles.size, s.injuries, confirmed, s.relationships)) {
            is Result.Error -> Result.Error(GameError.TimeSkip(result.error))
            is Result.Success -> Result.Success(
                s.copy(clock = result.data.clock, injuries = result.data.injuries, relationships = result.data.relationships),
            )
        }
    }

    /**
     * Jumps to the next sector (2.10, A.9): pays the fuel, eases every relationship one step (A.4, v1.5 A.9) and
     * offers the new sector's planets. Unvisited planets are left behind.
     */
    fun jump(state: RunState, nowEpochMillis: Long): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        return when (val result = Jump.jump(s.clock, s.shuttles.size, s.fuel, s.ore)) {
            is Result.Error -> Result.Error(GameError.Jump(result.error))
            is Result.Success -> {
                val outcome = result.data
                val jumped = s.copy(
                    clock = outcome.clock,
                    fuel = outcome.fuelLeft,
                    ore = outcome.oreLeft,
                    relationships = s.relationships.afterJump(),
                    planets = emptyList(),
                    hazardCycle = HazardCycle(),
                )
                if (PlanetsBySector.hasPlanets(outcome.sector)) {
                    val (random, drawn) = jumped.nextRandom()
                    val sector = SectorGenerator.generateSector(outcome.sector, drawn.selectionCrew(), random)
                    Result.Success(drawn.copy(planets = offered(outcome.sector, sector.planets), hazardCycle = sector.hazardCycle))
                } else {
                    Result.Success(jumped)
                }
            }
        }
    }

    /**
     * Buys [upgrade] with ore (2.12). Any time after the tutorial while the run goes on, shuttles out or not (GDD v1.5
     * 2.12): buying takes no ship time. A Shuttle Bay bought with 2 shuttles out frees a third at once.
     */
    fun buyUpgrade(state: RunState, nowEpochMillis: Long, upgrade: Upgrade): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        return when (val result = s.upgrades.buy(upgrade, s.ore, s.tutorial.isComplete)) {
            is Result.Error -> Result.Error(GameError.Upgrade(result.error))
            is Result.Success -> Result.Success(s.copy(upgrades = result.data.upgrades, ore = result.data.oreLeft))
        }
    }

    // --- How the run stands (2.13) ---------------------------------------------------------------------------

    /** Whether the run is over: the storm has reached the ship, the crew are lost, or the ship reached Sector 5. */
    fun isOver(state: RunState): Boolean = end(state) != null

    /** How the run ended, or `null` while it goes on (2.13). */
    fun end(state: RunState): RunEnd? = RunEnd.evaluate(
        roster = CrewRoster(state.clock.sector, state.crew),
        shipMinutes = state.clock.shipMinutes,
        stormReachedShip = state.clock.stormHasReachedShip,
        crewLost = state.crewLost,
        memoryLines = memoryLines,
    )

    // --- Internals -------------------------------------------------------------------------------------------

    private fun crewError(s: RunState, crew: List<String>, leader: String): GameError? {
        if (crew.size !in 1..MAX_CREW || crew.toSet().size != crew.size) return GameError.CrewCount(crew.size)
        if (leader !in crew) return GameError.LeaderNotAboard
        crew.firstOrNull { it !in s.crew.map { r -> r.member.name } || it in s.crewOut || it in s.injuries }
            ?.let { return GameError.CrewUnavailable(it) }
        if (!s.relationships.canFlyTogether(crew)) return GameError.CrewInDistrust
        if (s.shuttles.size >= s.upgrades.shuttleSlots) return GameError.NoShuttleFree
        return null
    }

    private fun RunState.launched(sealed: SealedMission, planetId: String?, tutorialMission: TutorialMission?): RunState {
        val id = "m-${missionsLaunched + 1}"
        return copy(
            shuttles = shuttles + ShuttleOut(id, planetId, tutorialMission, shipSeconds, sealed),
            missionsLaunched = missionsLaunched + 1,
        )
    }

    /** Applies a shuttle's sealed result at its return (4.6 stage 10, 2.9). */
    private fun returnShuttle(s: RunState, out: ShuttleOut): RunState {
        val returned = MissionReturn.apply(
            missionId = out.missionId,
            mission = out.mission,
            relationships = s.relationships,
            memoryLines = memoryLines,
            memories = out.crew.associateWith { s.crewRecord(it)!!.memories },
            // The Medbay counts if it's on the ship when the shuttle returns (A.3): injuries already healing keep their time.
            medbay = s.upgrades.medbay,
        )
        val died = returned.died.toSet()
        val crew = s.crew
            .filter { it.member.name !in died }
            .map { record -> returned.memories[record.member.name]?.let { record.copy(memories = it) } ?: record }
        val stillAvailable = returned.planetStillAvailable
        return s.copy(
            fuel = s.fuel + if (returned.resource == Resource.FUEL) returned.cargo else 0,
            ore = s.ore + if (returned.resource == Resource.ORE) returned.cargo else 0,
            crew = crew,
            crewLost = s.crewLost + returned.died,
            relationships = returned.relationships,
            injuries = (s.injuries - died) + returned.injured,
            clock = s.clock.delayStorm(returned.stormDelayMinutes),
            shuttles = s.shuttles - out,
            planets = s.planets.map { if (it.id == out.planetId) it.copy(visited = !stillAvailable) else it },
            reports = s.reports + PendingReport(out.missionId, returned.report, out.tutorialMission),
        )
    }

    private fun offered(sector: Int, planets: List<GeneratedPlanet>, firstNumber: Int = 1): List<OfferedPlanet> =
        planets.mapIndexed { i, p -> OfferedPlanet("s$sector-p${firstNumber + i}", p) }

    companion object {
        const val MILLIS_PER_SECOND = 1000L

        /** A shuttle carries 1 to 3 crew (2.9). */
        const val MAX_CREW = 3

        /** Shuttles at once at the start (2.12; the Shuttle Bay, F28, adds one). */
        const val SHUTTLE_SLOTS = 2
    }
}

/** Sectors that offer planets: 1 to 4 (2.5, A.6); Sector 5 is Haven. */
internal object PlanetsBySector {
    fun hasPlanets(sector: Int): Boolean =
        com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable.dangerRange(sector) != null && Jump.fuelCost(sector) != null
}

/** Ship time runs for [seconds] (2.10, A.9): the clock, injury timers and relationship easing follow it. */
internal fun RunState.runShipTime(seconds: Long): RunState {
    if (seconds <= 0) return this
    val before = shipSeconds
    val after = before + seconds
    val minutesCrossed = after / RunState.SECONDS_PER_MINUTE - before / RunState.SECONDS_PER_MINUTE
    val clockAfter = clock.advance(minutesCrossed, shuttles.size)
    return copy(
        clock = clockAfter,
        shipSecondsRemainder = (after % RunState.SECONDS_PER_MINUTE).toInt(),
        injuries = injuries.mapValues { it.value - minutesCrossed }.filterValues { it > 0 },
        relationships = relationships.easeForShipTime(clock.shipMinutes, clockAfter.shipMinutes),
    )
}

/** A fresh random generator for one draw, derived from the run's seed (so saved runs replay exactly). */
internal fun RunState.nextRandom(): Pair<Random, RunState> =
    Random(seed xor (randomDraws * 0x9E3779B97F4A7C15uL.toLong())) to copy(randomDraws = randomDraws + 1)

/** What the hazard selection needs to know about the crew (A.6 rules 2 and 3). */
internal fun RunState.selectionCrew(): HazardSelectionCrew =
    HazardSelectionCrew(crew = crew, injured = injuries.keys, relationships = relationships)

/** The ship's situation for a crew decision (B.1 `ship`). */
internal fun RunState.shipStatus(): ShipStatus = ShipStatus(
    fuel = fuel,
    fuelNeededToJump = clock.fuelNeededToJump,
    stormShipHours = clock.stormShipHours,
    injuredOnShip = injuries.keys.toList(),
)

/** Exact seconds before the storm reaches the ship; negative once it has. */
internal fun RunState.secondsUntilStorm(): Long =
    clock.stormMinutesLeft * RunState.SECONDS_PER_MINUTE - if (clock.tutorialComplete) shipSecondsRemainder else 0
