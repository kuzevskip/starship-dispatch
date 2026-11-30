package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.OutlinedButton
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
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.rules.LossCause
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_back_in
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_cancel
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_confirm
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_confirm_rest
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_confirm_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_crew_log
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_crew_log_empty
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_fuel
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_fuel_haven
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_jump
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_jump_cost
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_lost_crew
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_lost_storm
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_new_run
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_no_run_text
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_no_run_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_ore
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_overdue
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_recall
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_report_line
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_reports
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_rest
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_rest_cost
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_returning_early
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_run_time
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_shuttle_free
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_shuttle_out
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_shuttles
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_arrives
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_holding
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_reached
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_tutorial
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_settings
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_1
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_2
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_launch
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_wait
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_won
import starshipdispatch.feature.bridge.presentation.generated.resources.hours_minutes
import starshipdispatch.feature.bridge.presentation.generated.resources.minutes_only
import starshipdispatch.feature.bridge.presentation.generated.resources.minutes_seconds
import starshipdispatch.feature.bridge.presentation.generated.resources.planet_fuel
import starshipdispatch.feature.bridge.presentation.generated.resources.planet_ore
import starshipdispatch.feature.bridge.presentation.generated.resources.seconds_only
import starshipdispatch.feature.bridge.presentation.generated.resources.tutorial_planet

@Composable
fun BridgeRoot(
    onOpenReport: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: BridgeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BridgeScreen(state = state, onAction = viewModel::onAction, onOpenReport = onOpenReport, onOpenSettings = onOpenSettings)
}

/**
 * The Bridge, home (GDD 2.3): the storm bar, fuel and ore, the tutorial's next step, shuttles home with reports to
 * read, shuttles out with countdowns and Recall, and Rest and Jump. A run that's over shows how it ended (2.13).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgeScreen(
    state: BridgeState,
    onAction: (BridgeAction) -> Unit,
    onOpenReport: (String) -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val error = state.error?.asString()
    LaunchedEffect(error) {
        if (error != null) {
            snackbar.showSnackbar(error)
            onAction(BridgeAction.OnErrorShown)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.bridge_title, state.sector)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(StarshipIcons.Settings, contentDescription = stringResource(Res.string.bridge_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        },
        bottomBar = {
            if (!state.isLoading && !state.noRun && state.end == null) {
                ShipActions(state = state, onAction = onAction)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.noRun -> NoRun(onNewRun = { onAction(BridgeAction.OnNewRunClick) }, modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.end?.let { end ->
                    item(key = "end") { RunEndCard(end, onNewRun = { onAction(BridgeAction.OnNewRunClick) }, Modifier.fillMaxWidth()) }
                }
                item(key = "status") { StatusCard(state, Modifier.fillMaxWidth()) }
                state.tutorial?.let { step ->
                    item(key = "tutorial") {
                        TutorialCard(step, onLaunch = { onAction(BridgeAction.OnTutorialClick(it)) }, Modifier.fillMaxWidth())
                    }
                }
                if (state.reports.isNotEmpty()) {
                    item(key = "reports-title") { SectionTitle(stringResource(Res.string.bridge_reports)) }
                    items(state.reports, key = { "report-${it.missionId}" }) { report ->
                        ReportWaitingCard(report, onClick = { onOpenReport(report.missionId) }, Modifier.fillMaxWidth())
                    }
                }
                item(key = "shuttles-title") { SectionTitle(stringResource(Res.string.bridge_shuttles)) }
                items(state.shuttles, key = { "shuttle-${it.missionId}" }) { shuttle ->
                    ShuttleCard(shuttle, onRecall = { onAction(BridgeAction.OnRecallClick(shuttle.missionId)) }, Modifier.fillMaxWidth())
                }
                items((state.shuttles.size + 1..state.shuttleSlots).toList(), key = { "free-$it" }) { slot ->
                    Text(
                        stringResource(Res.string.bridge_shuttle_free, slot),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
    if (state.confirmRest) {
        AlertDialog(
            onDismissRequest = { onAction(BridgeAction.OnDismissConfirm) },
            title = { Text(stringResource(Res.string.bridge_confirm_title)) },
            text = { Text(stringResource(Res.string.bridge_confirm_rest)) },
            confirmButton = { TextButton(onClick = { onAction(BridgeAction.OnConfirmRest) }) { Text(stringResource(Res.string.bridge_confirm)) } },
            dismissButton = { TextButton(onClick = { onAction(BridgeAction.OnDismissConfirm) }) { Text(stringResource(Res.string.bridge_cancel)) } },
        )
    }
}

/** Ship minutes as "2h 40m" or "15m" (time away, injuries, Rest cost, run time). */
@Composable
internal fun minutes(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) stringResource(Res.string.hours_minutes, h.toInt(), m.toInt()) else stringResource(Res.string.minutes_only, m.toInt())
}

/** Ship seconds as "2h 40m", "4m 12s" or "35s" (countdowns). */
@Composable
internal fun duration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return when {
        h > 0 -> stringResource(Res.string.hours_minutes, h.toInt(), m.toInt())
        m > 0 -> stringResource(Res.string.minutes_seconds, m.toInt(), s.toInt())
        else -> stringResource(Res.string.seconds_only, s.toInt())
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun NoRun(onNewRun: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(StarshipIcons.Bridge, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(48.dp))
        Text(stringResource(Res.string.bridge_no_run_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(stringResource(Res.string.bridge_no_run_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onNewRun, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.bridge_new_run)) }
    }
}

/** The storm bar, fuel and ore (2.3). The storm turns red within an hour of the ship. */
@Composable
private fun StatusCard(state: BridgeState, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val storm = state.storm
            val (text, urgent) = when (storm) {
                StormUi.Reached -> stringResource(Res.string.bridge_storm_reached) to true
                StormUi.HoldingForTutorial -> stringResource(Res.string.bridge_storm_tutorial) to false
                is StormUi.Approaching -> {
                    val arrives = stringResource(Res.string.bridge_storm_arrives, duration(storm.secondsLeft))
                    (if (storm.holding) "$arrives\n${stringResource(Res.string.bridge_storm_holding)}" else arrives) to (storm.secondsLeft < 3600)
                }
            }
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(StarshipIcons.Fuel, null, Modifier.size(18.dp), MaterialTheme.colorScheme.tertiary)
                Text(
                    state.fuelToJump?.let { stringResource(Res.string.bridge_fuel, state.fuel, it) } ?: stringResource(Res.string.bridge_fuel_haven, state.fuel),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(StarshipIcons.Ore, null, Modifier.size(18.dp), MaterialTheme.colorScheme.secondary)
                Text(stringResource(Res.string.bridge_ore, state.ore), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** The tutorial's next scripted mission (2.2, A.9). */
@Composable
private fun TutorialCard(step: TutorialStepUi, onLaunch: (TutorialMission) -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.bridge_tutorial), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
            val mission = step.mission
            if (mission != null) {
                Text(
                    stringResource(if (mission == TutorialMission.FIRST) Res.string.bridge_tutorial_1 else Res.string.bridge_tutorial_2),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Button(onClick = { onLaunch(mission) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.bridge_tutorial_launch, mission.ordinal + 1))
                }
            } else if (step.waitingForReport) {
                Text(stringResource(Res.string.bridge_tutorial_wait, step.reportNumber), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }
}

@Composable
private fun destination(d: DestinationUi): String = when {
    d.tutorialNumber != null -> stringResource(Res.string.tutorial_planet, d.tutorialNumber)
    d.resource == Resource.ORE -> stringResource(Res.string.planet_ore, d.danger)
    else -> stringResource(Res.string.planet_fuel, d.danger)
}

@Composable
private fun ShuttleCard(shuttle: ShuttleUi, onRecall: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(Res.string.bridge_shuttle_out, shuttle.slot, destination(shuttle.destination)),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(shuttle.crew.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (shuttle.returningEarly) {
                Text(
                    stringResource(Res.string.bridge_returning_early, shuttle.slot),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (shuttle.secondsLeft > 0) stringResource(Res.string.bridge_back_in, duration(shuttle.secondsLeft)) else stringResource(Res.string.bridge_overdue),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (shuttle.canRecall) {
                    OutlinedButton(onClick = onRecall) { Text(stringResource(Res.string.bridge_recall)) }
                }
            }
        }
    }
}

@Composable
private fun ReportWaitingCard(report: ReportWaitingUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val cargo = report.cargo.entries.joinToString(", ") { (r, n) -> "$n ${r.name.lowercase()}" }
            Text(report.crew.joinToString(", "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(Res.string.bridge_report_line, cargo), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Rest (with its storm cost) and Jump (with its fuel cost), 2.3. */
@Composable
private fun ShipActions(state: BridgeState, onAction: (BridgeAction) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { onAction(BridgeAction.OnRestClick) },
                enabled = state.restEnabled && !state.isBusy,
                modifier = Modifier.weight(1f),
            ) {
                val cost = state.restMinutes?.let { " · " + stringResource(Res.string.bridge_rest_cost, minutes(it)) } ?: ""
                Text(stringResource(Res.string.bridge_rest) + cost)
            }
            Button(
                onClick = { onAction(BridgeAction.OnJumpClick) },
                enabled = state.jumpEnabled && !state.isBusy,
                modifier = Modifier.weight(1f),
            ) {
                val cost = state.fuelToJump?.let { " · " + stringResource(Res.string.bridge_jump_cost, it) } ?: ""
                Text(stringResource(Res.string.bridge_jump) + cost)
            }
        }
    }
}

/** How the run ended (2.13): the outcome, ship time, crew alive and lost, the Crew Log, and New Run. */
@Composable
private fun RunEndCard(end: RunEndUi, onNewRun: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(
                    when {
                        end.won -> Res.string.bridge_won
                        end.lossCause == LossCause.STORM -> Res.string.bridge_lost_storm
                        else -> Res.string.bridge_lost_crew
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (end.won) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            )
            if (end.won) {
                Text(
                    stringResource(Res.string.bridge_run_time, minutes(end.shipMinutes), end.crewAlive, end.crewLost),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(stringResource(Res.string.bridge_crew_log), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            end.crewLog.forEach { (name, line) ->
                Text(
                    if (line != null) "$name: $line" else stringResource(Res.string.bridge_crew_log_empty, name),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(onClick = onNewRun, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.bridge_new_run)) }
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

internal object BridgePreviewData {
    val playing = BridgeState(
        isLoading = false,
        sector = 2,
        storm = StormUi.Approaching(secondsLeft = 9600, holding = false),
        fuel = 110,
        fuelToJump = 150,
        ore = 60,
        shuttles = listOf(
            ShuttleUi("m-5", 1, listOf("Reyes", "Vasquez"), DestinationUi(Resource.FUEL, 2, null), 742, returningEarly = false, canRecall = true),
            ShuttleUi("m-6", 2, listOf("Okafor", "Lin"), DestinationUi(Resource.ORE, 4, null), 215, returningEarly = true, canRecall = false),
        ),
        reports = listOf(ReportWaitingUi("m-4", listOf("Lin", "Okafor"), mapOf(Resource.ORE to 0), null)),
        restEnabled = false,
        restMinutes = 80,
        jumpEnabled = false,
    )
    val tutorial = BridgeState(
        isLoading = false,
        sector = 1,
        storm = StormUi.HoldingForTutorial,
        fuelToJump = 125,
        tutorial = TutorialStepUi(TutorialMission.FIRST, waitingForReport = false),
    )
    val won = playing.copy(
        shuttles = emptyList(), reports = emptyList(),
        end = RunEndUi(true, null, 1270, 3, 1, listOf("Okafor" to "lost Reyes at the swarm nest after pushing deeper.", "Lin" to null)),
    )
}

@Preview(name = "Playing")
@Composable
private fun BridgePreview() = StarshipTheme { BridgeScreen(BridgePreviewData.playing, {}, {}) }

@Preview(name = "Tutorial")
@Composable
private fun BridgeTutorialPreview() = StarshipTheme { BridgeScreen(BridgePreviewData.tutorial, {}, {}) }

@Preview(name = "No run")
@Composable
private fun BridgeNoRunPreview() = StarshipTheme { BridgeScreen(BridgeState(isLoading = false, noRun = true), {}, {}) }

@Preview(name = "Won")
@Composable
private fun BridgeWonPreview() = StarshipTheme { BridgeScreen(BridgePreviewData.won, {}, {}) }

@Preview(name = "Light")
@Composable
private fun BridgeLightPreview() = StarshipTheme(darkTheme = false) { BridgeScreen(BridgePreviewData.playing, {}, {}) }
