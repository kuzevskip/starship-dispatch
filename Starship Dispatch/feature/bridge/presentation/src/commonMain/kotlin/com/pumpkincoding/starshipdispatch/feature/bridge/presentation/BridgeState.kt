package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import androidx.compose.runtime.Stable
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.rules.LossCause
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClock
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.presentation.UiText

/** The storm bar (GDD 2.3, 2.10). */
sealed interface StormUi {
    /** Ship seconds until the storm reaches the ship; [holding] when no shuttle is out, so it isn't moving. */
    data class Approaching(val secondsLeft: Long, val holding: Boolean) : StormUi
    data object HoldingForTutorial : StormUi
    data object Reached : StormUi
}

/** Ship seconds the storm bar shows: two storm-sectors (during the tutorial it sits where the storm starts). A storm further away than this leaves the bar empty. */
const val STORM_BAR_SECONDS: Long = 2 * 4 * 3600L

/** How full the storm bar is, 0 (far away) to 1 (at the ship). */
fun StormUi.proximity(): Float = when (this) {
    StormUi.Reached -> 1f
    StormUi.HoldingForTutorial -> 1f - (ShipClock.STORM_START_BEHIND_MINUTES * 60f / STORM_BAR_SECONDS)
    is StormUi.Approaching -> (1f - secondsLeft.toFloat() / STORM_BAR_SECONDS).coerceIn(0f, 1f)
}

/** Where a shuttle went: a sector planet, or a tutorial mission. */
data class DestinationUi(
    val resource: Resource?,
    val danger: Int,
    val tutorialNumber: Int?,
    /** The hazards the crew face there, in order (GDD v1.5 2.5). */
    val hazards: List<HazardCategory> = emptyList(),
)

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
    /** Where the shuttle is on its trip: 0 at the ship, 1 at the planet. */
    val position: Float = 0f,
    /** Flying out to the planet (else on its way home). */
    val outbound: Boolean = true,
)

/** A shuttle that's home, its report not yet read (2.4 Collect): who flew, and what they brought back. */
data class ReportWaitingUi(val missionId: String, val crew: List<String>, val cargo: Map<Resource, Int>, val tutorialNumber: Int?)

/**
 * The tutorial's next step on the Bridge (2.2, A.9): which mission can launch now, or why none can.
 * [reportNumber] is the tutorial mission (1 or 2) whose report is waiting, when [waitingForReport].
 */
data class TutorialStepUi(val mission: TutorialMission?, val waitingForReport: Boolean, val reportNumber: Int = 1)

/**
 * What the player should do next, shown at the top of the Bridge (GDD v1.5 2.3), or nothing when the tutorial card
 * or the run's end already says it.
 */
sealed interface NextStepUi {
    /** A report is waiting below. */
    data object ReadReport : NextStepUi
    /** There's fuel for the jump and every shuttle is home: jump into [toSector] (5 is Haven). */
    data class Jump(val toSector: Int) : NextStepUi
    /** A shuttle is free and a planet is waiting on Scan; [shuttlesOut] is how many are already away. */
    data class PickPlanet(val shuttlesOut: Int) : NextStepUi
    /** Every shuttle is away. */
    data object WaitForShuttles : NextStepUi
    /** Every planet here is visited, nobody is out, and there isn't fuel to jump: Deep Scan finds more. */
    data object DeepScan : NextStepUi
}

/** One ship upgrade in the upgrades sheet (2.12): bought, buyable now, or why not. */
data class UpgradeUi(val upgrade: Upgrade, val owned: Boolean, val canBuy: Boolean, val lockedByTutorial: Boolean)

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
    /** The jump animation is playing, into this sector (5 is Haven). */
    val jumpingTo: Int? = null,
    val nextStep: NextStepUi? = null,
    /** The three modules (2.12), and whether the ore pays for one not yet bought. */
    val upgrades: List<UpgradeUi> = emptyList(),
    val upgradeReady: Boolean = false,
    val showUpgrades: Boolean = false,
    /** A report was just filed, with what it brought back: the Bridge says so once. */
    val filed: Map<Resource, Int>? = null,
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
    data object OnJumpAnimationDone : BridgeAction
    data object OnFiledShown : BridgeAction
    data object OnUpgradesClick : BridgeAction
    data object OnDismissUpgrades : BridgeAction
    data class OnBuyUpgrade(val upgrade: Upgrade) : BridgeAction
    data object OnErrorShown : BridgeAction
}
