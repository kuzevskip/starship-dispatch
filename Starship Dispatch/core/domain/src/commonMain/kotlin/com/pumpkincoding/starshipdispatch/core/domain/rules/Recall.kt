package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** Why a shuttle can't be recalled now. GDD A.9, 4.6. */
sealed interface RecallError : Error {
    /** Recall is locked until both tutorial missions are collected (A.9). */
    data object TutorialNotFinished : RecallError

    /** The shuttle has already been recalled. */
    data object AlreadyRecalled : RecallError

    /** The shuttle is already home: the recall moment is at or after its return. */
    data object AlreadyHome : RecallError

    /**
     * The crew have already turned back on their own (an Abort, or a failed check before the last hazard, 2.9), so
     * the shuttle is already returning.
     */
    data object AlreadyReturning : RecallError
}

/**
 * Recall. GDD A.9, 4.6, A.8.
 *
 * Each hazard is decided at the end of its part of the trip. A recall turns the shuttle back as if the crew had
 * aborted at their next hazard: decided hazards keep all their results (cargo, injuries, deaths, memories), and the
 * rest of the sealed result is discarded. The return time uses A.8's abort rules at the hazard where the shuttle
 * turns back.
 *
 * The result is a new [SealedMission] with [SealedMission.recalled] set: it lists only the decided hazards, so
 * [MissionReturn.apply] builds a report with only those hazards and `recalled: true` (B.5). It replaces the pending
 * sealed result.
 *
 * Choices the GDD leaves open (see the feature's questions):
 * - a recall at the very moment a hazard's part ends counts that hazard as decided;
 * - when A.8's abort return time is earlier than the recall moment, the shuttle is home at the recall moment;
 * - a shuttle whose crew already turned back can't be recalled ([RecallError.AlreadyReturning]).
 */
object Recall {

    /**
     * Why [mission] can't be recalled at [recallSeconds] (seconds from launch), or `null` when it can.
     *
     * @param tutorialComplete whether both tutorial missions have been collected (A.9: Recall is locked until then).
     */
    fun blockedBy(mission: SealedMission, recallSeconds: Long, tutorialComplete: Boolean): RecallError? {
        require(recallSeconds >= 0) { "A recall comes after the launch, was $recallSeconds" }
        val turnBack = mission.turnBackSeconds
        return when {
            !tutorialComplete -> RecallError.TutorialNotFinished
            mission.recalled -> RecallError.AlreadyRecalled
            recallSeconds >= mission.returnSeconds -> RecallError.AlreadyHome
            turnBack != null && recallSeconds >= turnBack -> RecallError.AlreadyReturning
            else -> null
        }
    }

    /** Whether [mission] can be recalled at [recallSeconds]. */
    fun canRecall(mission: SealedMission, recallSeconds: Long, tutorialComplete: Boolean): Boolean =
        blockedBy(mission, recallSeconds, tutorialComplete) == null

    /** The hazards decided by [recallSeconds]: each is decided at the end of its part of the trip (A.9). */
    fun decidedHazards(mission: SealedMission, recallSeconds: Long): List<SealedHazard> {
        require(recallSeconds >= 0) { "A recall comes after the launch, was $recallSeconds" }
        return mission.hazards.takeWhile { it.endSeconds <= recallSeconds }
    }

    /** The hazard where a recall at [recallSeconds] turns the shuttle back: the crew's next hazard (A.9). */
    fun turnBackHazard(mission: SealedMission, recallSeconds: Long): Hazard {
        val decided = decidedHazards(mission, recallSeconds)
        require(decided.size < mission.launch.hazards.size) { "Every hazard is decided; the shuttle is home" }
        return mission.launch.hazards[decided.size]
    }

    /**
     * Recalls [mission] at [recallSeconds] (seconds from launch). The new sealed mission keeps the decided hazards,
     * returns by A.8's abort rules at the next hazard (never before the recall moment), changes the Bridge countdown
     * at the recall moment, and keeps only the decided hazards' storm delay (2.7).
     */
    fun recall(
        mission: SealedMission,
        recallSeconds: Long,
        tutorialComplete: Boolean,
    ): Result<SealedMission, RecallError> {
        blockedBy(mission, recallSeconds, tutorialComplete)?.let { return Result.Error(it) }
        val launch = mission.launch
        val decided = decidedHazards(mission, recallSeconds)
        val turnBack = launch.hazards[decided.size]
        val steps = decided.map { it.resolution.step } + HazardStep(turnBack, Action.ABORT, passed = false)
        val abortOutcome = CargoAndTime.resolve(launch.planet, steps, launch.shuttle.crew, launch.fuelRefinery)
        val outcome = abortOutcome.copy(returnSeconds = maxOf(abortOutcome.returnSeconds, recallSeconds))
        return Result.Success(
            SealedMission(
                launch = launch,
                hazards = decided,
                outcome = outcome,
                turnBackSeconds = recallSeconds,
                stormDelayMinutes = decided.sumOf { Hazards.stormDelayMinutes(launch.planet, it.resolution.step) },
                recalled = true,
            ),
        )
    }
}
