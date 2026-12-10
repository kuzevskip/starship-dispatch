package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import com.pumpkincoding.starshipdispatch.feature.sector.presentation.components.HazardBriefing
import com.pumpkincoding.starshipdispatch.core.designsystem.metalPanel
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.coachMarkTarget
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.presentation.ObserveAsEvents
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.components.CrewChoiceCard
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.components.PlanetCard
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_back
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_confirm
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_confirm_text
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_confirm_title
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_crew
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_launch
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_no_check
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_no_shuttle
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_order
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_pick_more
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_planet_gone
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_safety
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_safety_hint
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_storm_warning
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_title
import starshipdispatch.feature.sector.presentation.generated.resources.scan_cancel

@Composable
fun DispatchRoot(
    planetId: String,
    onBack: () -> Unit,
    onLaunched: () -> Unit,
    viewModel: DispatchViewModel = koinViewModel { parametersOf(planetId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            DispatchEvent.Launched -> onLaunched()
        }
    }
    DispatchScreen(state = state, onAction = viewModel::onAction, onBack = onBack)
}

/**
 * The Dispatch screen (GDD 2.3): the planet, the crew to pick (1-3), a leader (highest rank by default), the
 * Captain's order (2.8), the safety at the first hazard, and Launch, with the storm warning when the mission could
 * outlast the storm (A.9).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchScreen(
    state: DispatchState,
    onAction: (DispatchAction) -> Unit,
    onBack: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val error = state.error?.asString()
    LaunchedEffect(error) {
        if (error != null) {
            snackbar.showSnackbar(error)
            onAction(DispatchAction.OnErrorShown)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.dispatch_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(StarshipIcons.Back, contentDescription = stringResource(Res.string.dispatch_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            if (!state.isLoading && !state.planetMissing) LaunchBar(state = state, onLaunch = { onAction(DispatchAction.OnLaunchClick) })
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
            state.planetMissing || state.planet == null -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.dispatch_planet_gone), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "planet") {
                    PlanetCard(planet = state.planet, locked = false, enabled = false, onClick = {}, showInfo = false, modifier = Modifier.fillMaxWidth())
                }
                item(key = "briefing") {
                    // What's down there (GDD v1.5 2.5): each hazard, who counters it, whether crew can die.
                    HazardBriefing(
                        hazards = state.planet.hazards,
                        danger = state.planet.danger,
                        modifier = Modifier.fillMaxWidth().metalPanel(MaterialTheme.colorScheme.surfaceContainer, bolts = false).padding(16.dp),
                    )
                }
                item(key = "crew-title") { SectionTitle(stringResource(Res.string.dispatch_crew)) }
                items(items = state.crew, key = { it.name }) { member ->
                    CrewChoiceCard(
                        member = member,
                        onClick = { onAction(DispatchAction.OnCrewClick(member.name)) },
                        onLeadClick = { onAction(DispatchAction.OnLeaderClick(member.name)) },
                        modifier = Modifier.fillMaxWidth().then(
                            if (member.name == state.crew.first().name) Modifier.coachMarkTarget(CoachTargets.DISPATCH_CREW) else Modifier,
                        ),
                    )
                }
                item(key = "order-title") { SectionTitle(stringResource(Res.string.dispatch_order)) }
                items(items = Order.entries, key = { it.name }) { order ->
                    OrderOption(
                        order = order,
                        selected = state.order == order,
                        onClick = { onAction(DispatchAction.OnOrderClick(order)) },
                        modifier = Modifier.fillMaxWidth().then(
                            if (order == Order.entries.first()) Modifier.coachMarkTarget(CoachTargets.DISPATCH_ORDERS) else Modifier,
                        ),
                    )
                }
                item(key = "safety") { SafetySummary(state = state, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
    if (state.confirmLaunch) {
        AlertDialog(
            onDismissRequest = { onAction(DispatchAction.OnDismissConfirm) },
            title = { Text(stringResource(Res.string.dispatch_confirm_title)) },
            text = { Text(stringResource(Res.string.dispatch_confirm_text)) },
            confirmButton = {
                TextButton(onClick = { onAction(DispatchAction.OnConfirmLaunch) }) { Text(stringResource(Res.string.dispatch_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { onAction(DispatchAction.OnDismissConfirm) }) { Text(stringResource(Res.string.scan_cancel)) }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 8.dp),
    )
}

/** One of the three Captain's orders, with what it means (2.8). */
@Composable
private fun OrderOption(order: Order, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.metalPanel(
            if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            bolts = false,
        ),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(stringResource(order.label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(order.meaning), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** The safety at the first hazard, assuming the leader's usual action (2.3, A.1). */
@Composable
private fun SafetySummary(state: DispatchState, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                state.safetyPercent != null -> {
                    Text(
                        stringResource(Res.string.dispatch_safety, state.safetyPercent),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(stringResource(Res.string.dispatch_safety_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.noCheckAtFirstHazard -> Text(stringResource(Res.string.dispatch_no_check), style = MaterialTheme.typography.bodyMedium)
                else -> Text(stringResource(Res.string.dispatch_pick_more), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LaunchBar(state: DispatchState, onLaunch: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.stormWarning) {
                Text(stringResource(Res.string.dispatch_storm_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (state.shuttlesFree <= 0) {
                Text(stringResource(Res.string.dispatch_no_shuttle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onLaunch,
                enabled = state.canLaunch && !state.isLaunching,
                modifier = Modifier.fillMaxWidth().coachMarkTarget(CoachTargets.DISPATCH_LAUNCH),
            ) {
                Text(stringResource(Res.string.dispatch_launch))
            }
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

internal object DispatchPreviewData {
    val crew = listOf(
        CrewChoiceUi("Reyes", "R", CrewClass.PILOT, Trait.LOYAL, 2, selected = true, isLeader = false, unavailable = null),
        CrewChoiceUi("Okafor", "O", CrewClass.SOLDIER, Trait.RECKLESS, 3, selected = true, isLeader = true, unavailable = null),
        CrewChoiceUi("Lin", "L", CrewClass.MEDIC, Trait.CAUTIOUS, 1, selected = false, isLeader = false,
            unavailable = CrewUnavailable.Distrust("Okafor", "I can't share a shuttle with Okafor. What if it goes wrong?")),
        CrewChoiceUi("Vasquez", "V", CrewClass.ENGINEER, Trait.GREEDY, 2, selected = false, isLeader = false,
            unavailable = CrewUnavailable.Injured(80)),
    )
    val ready = DispatchState(
        isLoading = false,
        planet = ScanPreviewData.planets.first().copy(danger = 4, reward = 150, plannedMinutes = 60),
        crew = crew,
        order = Order.BRING_IT_HOME,
        safetyPercent = 63,
        crewCanDie = true,
        shuttlesFree = 2,
        canLaunch = true,
    )
}

@Preview(name = "Ready to launch")
@Composable
private fun DispatchScreenPreview() {
    StarshipTheme { DispatchScreen(state = DispatchPreviewData.ready, onAction = {}, onBack = {}) }
}

@Preview(name = "Nothing picked yet")
@Composable
private fun DispatchScreenEmptyPreview() {
    StarshipTheme {
        DispatchScreen(
            state = DispatchPreviewData.ready.copy(
                crew = DispatchPreviewData.crew.map { it.copy(selected = false, isLeader = false, unavailable = null) },
                order = null, safetyPercent = null, canLaunch = false, crewCanDie = false,
            ),
            onAction = {},
            onBack = {},
        )
    }
}

@Preview(name = "Storm warning")
@Composable
private fun DispatchScreenStormPreview() {
    StarshipTheme { DispatchScreen(state = DispatchPreviewData.ready.copy(stormWarning = true, confirmLaunch = true), onAction = {}, onBack = {}) }
}

@Preview(name = "Light")
@Composable
private fun DispatchScreenLightPreview() {
    StarshipTheme(darkTheme = false) { DispatchScreen(state = DispatchPreviewData.ready, onAction = {}, onBack = {}) }
}
