package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.rules.DeepScan
import com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClockError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.scan_deep_scan_shuttles_out
import starshipdispatch.feature.sector.presentation.generated.resources.scan_deep_scan_tutorial
import starshipdispatch.feature.sector.presentation.generated.resources.scan_run_over

/** The Scan screen's view of [run] (GDD 2.3, 2.5, A.6, A.9). */
fun ScanState.withRun(run: RunState): ScanState {
    val blocked = DeepScan.blockedBy(run.clock, run.shuttles.size)
    return copy(
        isLoading = false,
        noRun = false,
        sector = run.clock.sector,
        planets = run.planets.map { offered ->
            val planet = offered.generated.planet
            PlanetUi(
                id = offered.id,
                resource = planet.resource,
                reward = PlanetTable.reward(planet),
                danger = planet.danger,
                plannedMinutes = PlanetTable.plannedMinutes(planet),
                firstHazard = offered.generated.firstHazard.category,
                hazardCount = offered.generated.hazards.size,
                visited = offered.visited,
            )
        },
        locked = !run.tutorial.isComplete,
        tutorialStep = run.tutorialStep(),
        deepScanEnabled = blocked == null,
        deepScanBlockedReason = blocked?.toUiText(),
    )
}

/**
 * The tutorial's next step (GDD 2.2, A.9): a waiting report first, then a shuttle out, then the next mission to
 * launch. `null` once both missions are collected.
 */
internal fun RunState.tutorialStep(): TutorialStepUi? {
    if (tutorial.isComplete) return null
    fun TutorialMission.number() = ordinal + 1
    reports.firstNotNullOfOrNull { it.tutorialMission }?.let { return TutorialStepUi.Report(it.number()) }
    shuttles.firstNotNullOfOrNull { it.tutorialMission }?.let { return TutorialStepUi.Out(it.number()) }
    val next = TutorialMission.entries.firstOrNull { it !in tutorial.launched } ?: return null
    return TutorialStepUi.Launch(next.number())
}

fun ShipClockError.toUiText(): UiText = UiText.Resource(
    when (this) {
        ShipClockError.ShuttlesOut -> Res.string.scan_deep_scan_shuttles_out
        ShipClockError.TutorialNotFinished -> Res.string.scan_deep_scan_tutorial
        else -> Res.string.scan_run_over
    }
)
