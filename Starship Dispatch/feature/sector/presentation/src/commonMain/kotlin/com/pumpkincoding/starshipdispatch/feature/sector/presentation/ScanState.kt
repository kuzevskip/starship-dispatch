package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import androidx.compose.runtime.Stable
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.presentation.UiText

/** A planet card (GDD 2.3 Scan): resource and reward, danger, planned duration, the first hazard's category. */
data class PlanetUi(
    val id: String,
    val resource: Resource,
    val reward: Int,
    val danger: Int,
    val plannedMinutes: Int,
    /** Every hazard's category, in the order the crew meet them (GDD v1.5 2.5: all shown up front). */
    val hazards: List<HazardCategory>,
    val visited: Boolean,
) {
    val firstHazard: HazardCategory get() = hazards.first()
    val hazardCount: Int get() = hazards.size
}

/**
 * Where the player is in the tutorial, shown on Scan while the sector's planets are locked (GDD 2.2, 2.3, A.9).
 * [mission] is 1 or 2.
 */
sealed interface TutorialStepUi {
    val mission: Int

    /** The mission can be launched from the Bridge. */
    data class Launch(override val mission: Int) : TutorialStepUi

    /** The mission's shuttle is out. */
    data class Out(override val mission: Int) : TutorialStepUi

    /** The mission is home and its report is waiting on the Bridge. */
    data class Report(override val mission: Int) : TutorialStepUi
}

@Stable
data class ScanState(
    val isLoading: Boolean = true,
    /** No run yet: start one from the Bridge. */
    val noRun: Boolean = false,
    val sector: Int = 1,
    val planets: List<PlanetUi> = emptyList(),
    /** The sector's planets are locked until both tutorial missions are collected (A.9). */
    val locked: Boolean = false,
    /** The tutorial's next step while [locked], or `null` once the tutorial is done. */
    val tutorialStep: TutorialStepUi? = null,
    val deepScanEnabled: Boolean = false,
    /** Why Deep Scan is unavailable, or `null` when it is available. */
    val deepScanBlockedReason: UiText? = null,
    /** Deep Scan would let the storm reach the ship: ask "This ends the run." first (A.9). */
    val confirmDeepScan: Boolean = false,
    val isScanning: Boolean = false,
    val error: UiText? = null,
    /** A short message for the snackbar, such as why a locked planet can't be opened; cleared once shown. */
    val notice: UiText? = null,
)

sealed interface ScanAction {
    data object OnDeepScanClick : ScanAction
    data object OnConfirmDeepScan : ScanAction
    data object OnDismissConfirm : ScanAction
    data object OnErrorShown : ScanAction
    /** A planet locked by the tutorial was tapped. */
    data object OnLockedPlanetClick : ScanAction
    data object OnNoticeShown : ScanAction
}
