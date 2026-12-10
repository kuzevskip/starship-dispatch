package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.game.ShuttleOut
import com.pumpkincoding.starshipdispatch.core.domain.rules.Jump
import com.pumpkincoding.starshipdispatch.core.domain.rules.Rest
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission

private const val SECONDS_PER_MINUTE = 60L
private const val MILLIS_PER_SECOND = 1000L

/**
 * Ship seconds that have passed since [run] was last brought up to date, at [nowEpochMillis]: ship time runs only
 * while a shuttle is out (2.10), [timeScale] times faster in a debug build. Capped at the next shuttle's return,
 * since the repository applies returns.
 */
fun shipSecondsSince(run: RunState, nowEpochMillis: Long, timeScale: Long): Long {
    if (run.shuttles.isEmpty()) return 0
    val real = ((nowEpochMillis - run.updatedAtEpochMillis) / MILLIS_PER_SECOND).coerceAtLeast(0)
    val nextReturn = run.shuttles.minOf { it.returnsAtShipSeconds } - run.shipSeconds
    return (real * timeScale).coerceAtMost(nextReturn.coerceAtLeast(0))
}

/** The Bridge for [run] at [nowEpochMillis] (GDD 2.3, 2.10, 2.13, A.9). [end] comes from the repository. */
fun BridgeState.derive(run: RunState, nowEpochMillis: Long, timeScale: Long, end: RunEnd?): BridgeState {
    val elapsed = shipSecondsSince(run, nowEpochMillis, timeScale)
    val shipNow = run.shipSeconds + elapsed
    val clock = run.clock
    val storm = when {
        clock.stormHasReachedShip -> StormUi.Reached
        !clock.tutorialComplete -> StormUi.HoldingForTutorial
        else -> StormUi.Approaching(
            secondsLeft = (clock.stormMinutesLeft * SECONDS_PER_MINUTE - run.shipSecondsRemainder - elapsed).coerceAtLeast(0),
            holding = run.shuttles.isEmpty(),
        )
    }
    val tutorial = when {
        run.tutorial.isComplete -> null
        TutorialMission.FIRST !in run.tutorial.launched -> TutorialStepUi(TutorialMission.FIRST, waitingForReport = false)
        TutorialMission.FIRST !in run.tutorial.collected -> TutorialStepUi(null, waitingForReport = TutorialMission.FIRST !in run.shuttles.mapNotNull { it.tutorialMission })
        TutorialMission.SECOND !in run.tutorial.launched -> TutorialStepUi(TutorialMission.SECOND, waitingForReport = false)
        else -> TutorialStepUi(null, waitingForReport = TutorialMission.SECOND !in run.shuttles.mapNotNull { it.tutorialMission }, reportNumber = 2)
    }
    val over = end != null
    val jumpEnabled = !over && Jump.blockedBy(clock, run.shuttles.size, run.fuel) == null
    return copy(
        isLoading = false,
        noRun = false,
        sector = clock.sector,
        storm = storm,
        fuel = run.fuel,
        fuelToJump = clock.fuelNeededToJump,
        ore = run.ore,
        shuttleSlots = run.upgrades.shuttleSlots,
        upgrades = Upgrade.entries.map { u ->
            UpgradeUi(
                upgrade = u,
                owned = run.upgrades.has(u),
                canBuy = !over && run.upgrades.blockedBy(u, run.ore, run.tutorial.isComplete) == null,
                lockedByTutorial = !run.tutorial.isComplete,
            )
        },
        upgradeReady = !over && run.upgrades.affordable(run.ore, run.tutorial.isComplete).isNotEmpty(),
        shuttles = run.shuttlesInLaunchOrder.mapIndexed { i, out ->
            out.toUi(slot = i + 1, run = run, shipNow = shipNow)
        },
        reports = run.reports.map { pending ->
            ReportWaitingUi(
                missionId = pending.missionId,
                crew = pending.report.hazards.firstOrNull()?.votes?.map { it.crew } ?: emptyList(),
                cargo = pending.report.cargo,
                tutorialNumber = pending.tutorialMission?.let { it.ordinal + 1 },
            )
        },
        tutorial = tutorial.takeIf { !over },
        restEnabled = !over && Rest.blockedBy(clock, run.shuttles.size, run.injuries) == null,
        restMinutes = Rest.minutesToNextRecovery(run.injuries),
        jumpEnabled = jumpEnabled,
        end = end?.toUi(),
        nextStep = if (over || !run.tutorial.isComplete) null else nextStep(run, jumpEnabled),
    )
}

/** The Bridge's next-step card (GDD v1.5 2.3): reports first, then the jump, then a planet, then waiting. */
private fun nextStep(run: RunState, jumpEnabled: Boolean): NextStepUi {
    val free = run.shuttles.size < run.upgrades.shuttleSlots
    val planetsLeft = run.planets.any { !it.visited }
    return when {
        run.reports.isNotEmpty() -> NextStepUi.ReadReport
        jumpEnabled -> NextStepUi.Jump(run.clock.sector + 1)
        free && planetsLeft -> NextStepUi.PickPlanet(run.shuttles.size)
        free && run.shuttles.isEmpty() -> NextStepUi.DeepScan
        else -> NextStepUi.WaitForShuttles
    }
}

private fun ShuttleOut.toUi(slot: Int, run: RunState, shipNow: Long): ShuttleUi {
    val planet = mission.launch.planet
    val turnBack = turnsBackAtShipSeconds
    val returning = turnBack != null && shipNow >= turnBack
    val (position, outbound) = tripPosition(shipNow - launchedAtShipSeconds, mission.returnSeconds, mission.turnBackSeconds)
    return ShuttleUi(
        missionId = missionId,
        slot = slot,
        crew = crew,
        destination = DestinationUi(
            planet.resource.takeIf { tutorialMission == null },
            planet.danger,
            tutorialMission?.let { it.ordinal + 1 },
            hazards = mission.launch.hazards.map { it.category },
        ),
        secondsLeft = (returnsAtShipSeconds - shipNow).coerceAtLeast(0),
        returningEarly = returning,
        canRecall = run.tutorial.isComplete && !returning && !mission.recalled,
        position = position,
        outbound = outbound,
    )
}

/**
 * Where a shuttle is, [elapsed] ship seconds into a trip of [total]: out to the planet, then home. It turns for home
 * halfway, or at [turnsBackAt] when the crew turned back. Returns the position (0 at the ship, 1 at the planet)
 * and whether it's still flying out.
 */
fun tripPosition(elapsed: Long, total: Long, turnsBackAt: Long?): Pair<Float, Boolean> {
    if (total <= 0) return 0f to false
    val t = elapsed.coerceIn(0, total).toFloat()
    val turn = (turnsBackAt?.takeIf { it in 1 until total } ?: (total / 2).coerceAtLeast(1)).toFloat()
    return if (t < turn) (t / turn) to true else ((total - t) / (total - turn)).coerceIn(0f, 1f) to false
}

private fun RunEnd.toUi(): RunEndUi = when (this) {
    is RunEnd.Won -> RunEndUi(true, null, shipMinutes, crewAlive.size, crewLost.size, crewLog.entries.map { it.crew to it.line })
    is RunEnd.Lost -> RunEndUi(false, cause, 0, crewLog.entries.size, 0, crewLog.entries.map { it.crew to it.line })
}

/** Whether any shuttle is due, so the repository should bring the run up to date. */
fun BridgeState.anyShuttleDue(): Boolean = shuttles.any { it.secondsLeft == 0L }
