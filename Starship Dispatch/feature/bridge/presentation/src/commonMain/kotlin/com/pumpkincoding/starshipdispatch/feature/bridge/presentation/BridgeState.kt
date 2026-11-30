package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.compose.runtime.Stable
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.rules.LossCause
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.presentation.UiText

/** The storm bar (GDD 2.3, 2.10). */
sealed interface StormUi {
    /** Ship seconds until the storm reaches the ship; [holding] when no shuttle is out, so it isn't moving. */
    data class Approaching(val secondsLeft: Long, val holding: Boolean) : StormUi
    data object HoldingForTutorial : StormUi
    data object Reached : StormUi
}

/** Where a shuttle went: a sector planet, or a tutorial mission. */
data class DestinationUi(val resource: Resource?, val danger: Int, val tutorialNumber: Int?)

/** A shuttle that's out (GDD 2.3: shuttle slots with countdowns and Recall). */
data class ShuttleUi(
    val missionId: String,
    val slot: Int,
    val crew: List<String>,
    val destination: DestinationUi,
    /** Ship seconds until it's home; 0 when it's due. */
    val secondsLeft: Long,
    /** The crew turned back (2.9): "Shuttle 2 is returning early". */
    val returningEarly: Boolean,
    val canRecall: Boolean,
)

/** A shuttle that's home, its report not yet read (2.4 Collect): who flew, and what they brought back. */
data class ReportWaitingUi(val missionId: String, val crew: List<String>, val cargo: Map<Resource, Int>, val tutorialNumber: Int?)

/**
 * The tutorial's next step on the Bridge (2.2, A.9): which mission can launch now, or why none can.
 * [reportNumber] is the tutorial mission (1 or 2) whose report is waiting, when [waitingForReport].
 */
data class TutorialStepUi(val mission: TutorialMission?, val waitingForReport: Boolean, val reportNumber: Int = 1)

/** The end of the run (2.13). */
data class RunEndUi(
    val won: Boolean,
    val lossCause: LossCause?,
    val shipMinutes: Long,
    val crewAlive: Int,
    val crewLost: Int,
    /** Each crew member's Crew Log line; `null` when they have none. */
    val crewLog: List<Pair<String, String?>>,
)

@Stable
data class BridgeState(
    val isLoading: Boolean = true,
    val noRun: Boolean = false,
    val sector: Int = 1,
    val storm: StormUi = StormUi.HoldingForTutorial,
    val fuel: Int = 0,
    /** Fuel needed for the next jump; `null` at Haven. */
    val fuelToJump: Int? = null,
    val ore: Int = 0,
    val shuttleSlots: Int = 2,
    val shuttles: List<ShuttleUi> = emptyList(),
    val reports: List<ReportWaitingUi> = emptyList(),
    val tutorial: TutorialStepUi? = null,
    val restEnabled: Boolean = false,
    /** Ship minutes a Rest would skip (2.3: "Rest shows its storm cost"); `null` with nobody injured. */
    val restMinutes: Long? = null,
    val jumpEnabled: Boolean = false,
    val end: RunEndUi? = null,
    val confirmRest: Boolean = false,
    val isBusy: Boolean = false,
    val error: UiText? = null,
)

sealed interface BridgeAction {
    data object OnNewRunClick : BridgeAction
    data class OnTutorialClick(val mission: TutorialMission) : BridgeAction
    data class OnRecallClick(val missionId: String) : BridgeAction
    data object OnRestClick : BridgeAction
    data object OnConfirmRest : BridgeAction
    data object OnDismissConfirm : BridgeAction
    data object OnJumpClick : BridgeAction
    data object OnErrorShown : BridgeAction
}
