package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.coachMarkTarget
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.components.PlanetCard
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.scan_cancel
import starshipdispatch.feature.sector.presentation.generated.resources.scan_confirm
import starshipdispatch.feature.sector.presentation.generated.resources.scan_confirm_text
import starshipdispatch.feature.sector.presentation.generated.resources.scan_confirm_title
import starshipdispatch.feature.sector.presentation.generated.resources.scan_deep_scan
import starshipdispatch.feature.sector.presentation.generated.resources.scan_deep_scan_cost
import starshipdispatch.feature.sector.presentation.generated.resources.scan_deep_scan_tutorial
import starshipdispatch.feature.sector.presentation.generated.resources.scan_go_to_bridge
import starshipdispatch.feature.sector.presentation.generated.resources.scan_tutorial_launch
import starshipdispatch.feature.sector.presentation.generated.resources.scan_tutorial_out
import starshipdispatch.feature.sector.presentation.generated.resources.scan_tutorial_report
import starshipdispatch.feature.sector.presentation.generated.resources.scan_tutorial_title
import starshipdispatch.feature.sector.presentation.generated.resources.scan_tutorial_unlock
import starshipdispatch.feature.sector.presentation.generated.resources.scan_no_run
import starshipdispatch.feature.sector.presentation.generated.resources.scan_title

@Composable
fun ScanRoot(
    onPlanetClick: (String) -> Unit,
    onGoToBridge: () -> Unit,
    viewModel: ScanViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScanScreen(state = state, onAction = viewModel::onAction, onPlanetClick = onPlanetClick, onGoToBridge = onGoToBridge)
}

/**
 * The Scan screen (GDD 2.3): the sector's planet cards, and Deep Scan with its storm cost. During the tutorial a card
 * names the next step and leads to the Bridge, and each planet shows a lock (A.9).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    state: ScanState,
    onAction: (ScanAction) -> Unit,
    onPlanetClick: (String) -> Unit,
    onGoToBridge: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val error = state.error?.asString()
    LaunchedEffect(error) {
        if (error != null) {
            snackbar.showSnackbar(error)
            onAction(ScanAction.OnErrorShown)
        }
    }
    val notice = state.notice?.asString()
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice)
            onAction(ScanAction.OnNoticeShown)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.scan_title, state.sector)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            if (!state.isLoading && !state.noRun) {
                DeepScanBar(
                    enabled = state.deepScanEnabled && !state.isScanning,
                    blockedReason = state.deepScanBlockedReason,
                    onClick = { onAction(ScanAction.OnDeepScanClick) },
                    modifier = Modifier.coachMarkTarget(CoachTargets.SCAN_DEEP),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        // Transparent: the app's space backdrop shows through (GDD v1.5 2.3).
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.noRun -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.scan_no_run), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.locked) {
                    item(key = "tutorial") {
                        TutorialCard(step = state.tutorialStep, onGoToBridge = onGoToBridge, modifier = Modifier.fillMaxWidth())
                    }
                }
                items(items = state.planets, key = { it.id }) { planet ->
                    PlanetCard(
                        planet = planet,
                        locked = state.locked,
                        onClick = {
                            if (state.locked) onAction(ScanAction.OnLockedPlanetClick) else onPlanetClick(planet.id)
                        },
                        modifier = Modifier.fillMaxWidth().then(
                            if (planet.id == state.planets.first().id) Modifier.coachMarkTarget(CoachTargets.SCAN_PLANET) else Modifier,
                        ),
                    )
                }
            }
        }
    }
    if (state.confirmDeepScan) {
        AlertDialog(
            onDismissRequest = { onAction(ScanAction.OnDismissConfirm) },
            title = { Text(stringResource(Res.string.scan_confirm_title)) },
            text = { Text(stringResource(Res.string.scan_confirm_text)) },
            confirmButton = {
                TextButton(onClick = { onAction(ScanAction.OnConfirmDeepScan) }) { Text(stringResource(Res.string.scan_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { onAction(ScanAction.OnDismissConfirm) }) { Text(stringResource(Res.string.scan_cancel)) }
            },
        )
    }
}

/** The tutorial's next step, why the planets are locked, and a way to the Bridge, where the tutorial is flown. */
@Composable
private fun TutorialCard(step: TutorialStepUi?, onGoToBridge: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (step != null) {
                Text(
                    text = stringResource(Res.string.scan_tutorial_title, step.mission),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        when (step) {
                            is TutorialStepUi.Launch -> Res.string.scan_tutorial_launch
                            is TutorialStepUi.Out -> Res.string.scan_tutorial_out
                            is TutorialStepUi.Report -> Res.string.scan_tutorial_report
                        },
                        step.mission,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(text = stringResource(Res.string.scan_tutorial_unlock), style = MaterialTheme.typography.bodySmall)
            Button(onClick = onGoToBridge, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.scan_go_to_bridge))
            }
        }
    }
}

/** Deep Scan with its storm cost (2.3: "+1h storm"), or why it can't be used right now. */
@Composable
private fun DeepScanBar(enabled: Boolean, blockedReason: UiText?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.scan_deep_scan))
                    Text("·")
                    Text(stringResource(Res.string.scan_deep_scan_cost))
                }
            }
            blockedReason?.let {
                Text(
                    text = it.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

internal object ScanPreviewData {
    val planets = listOf(
        PlanetUi("s1-p1", Resource.FUEL, 90, 3, 40, listOf(HazardCategory.STRUCTURAL, HazardCategory.FAUNA), visited = false),
        PlanetUi("s1-p2", Resource.ORE, 30, 1, 10, listOf(HazardCategory.FAUNA), visited = true),
        PlanetUi("s1-p3", Resource.FUEL, 40, 2, 20, listOf(HazardCategory.ENVIRONMENTAL), visited = false),
        PlanetUi("s1-p4", Resource.FUEL, 90, 3, 40, listOf(HazardCategory.OPPORTUNITY, HazardCategory.FAUNA), visited = false),
    )
    val ready = ScanState(isLoading = false, sector = 1, planets = planets, deepScanEnabled = true)
}

@Preview(name = "Sector 1")
@Composable
private fun ScanScreenPreview() {
    StarshipTheme { ScanScreen(state = ScanPreviewData.ready, onAction = {}, onPlanetClick = {}, onGoToBridge = {}) }
}

@Preview(name = "Locked by the tutorial")
@Composable
private fun ScanScreenLockedPreview() {
    StarshipTheme {
        ScanScreen(
            state = ScanPreviewData.ready.copy(
                locked = true,
                tutorialStep = TutorialStepUi.Launch(mission = 1),
                deepScanEnabled = false,
                deepScanBlockedReason = UiText.Resource(Res.string.scan_deep_scan_tutorial),
            ),
            onAction = {},
            onPlanetClick = {},
            onGoToBridge = {},
        )
    }
}

@Preview(name = "Confirm Deep Scan")
@Composable
private fun ScanScreenConfirmPreview() {
    StarshipTheme { ScanScreen(state = ScanPreviewData.ready.copy(confirmDeepScan = true), onAction = {}, onPlanetClick = {}, onGoToBridge = {}) }
}

@Preview(name = "No run")
@Composable
private fun ScanScreenNoRunPreview() {
    StarshipTheme { ScanScreen(state = ScanState(isLoading = false, noRun = true), onAction = {}, onPlanetClick = {}, onGoToBridge = {}) }
}

@Preview(name = "Light")
@Composable
private fun ScanScreenLightPreview() {
    StarshipTheme(darkTheme = false) { ScanScreen(state = ScanPreviewData.ready, onAction = {}, onPlanetClick = {}, onGoToBridge = {}) }
}
