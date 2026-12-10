package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.designsystem.PlanetSurface
import com.pumpkincoding.starshipdispatch.core.designsystem.planetHorizon
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components.UpgradesSheet
import androidx.compose.material3.Badge
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AssistChip
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_ship_upgrades
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_upgrade
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_ore_upgrades
import com.pumpkincoding.starshipdispatch.core.designsystem.metalPanel
import androidx.compose.ui.graphics.Color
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
import androidx.compose.material3.ButtonDefaults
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
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.coachMarkTarget
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components.FuelGauge
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components.JumpOverlay
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components.RunEndScreen
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components.ShuttleTrack
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components.StormGauge
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_new
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_filed_cargo
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_filed_nothing
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_report
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_jump
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_jump_haven
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_pick
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_pick_more
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_wait
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_next_deep
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_open_scan
import starshipdispatch.feature.bridge.presentation.generated.resources.resource_fuel_lower
import starshipdispatch.feature.bridge.presentation.generated.resources.resource_ore_lower
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_back_in
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_cancel
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_confirm
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_confirm_rest
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_confirm_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_fuel
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_fuel_haven
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_jump
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_jump_cost
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_new_run
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_no_run_text
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_no_run_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_overdue
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_recall
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_report_line
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_reports
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_rest
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_rest_cost
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_returning_early
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_shuttle_free
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_shuttle_out
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_shuttles
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_arrives
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_holding
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_label
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_reached
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_storm_tutorial
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_title
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_settings
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_1
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_2
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_launch
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_tutorial_wait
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
    onOpenScan: () -> Unit = {},
    viewModel: BridgeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BridgeScreen(
        state = state,
        onAction = viewModel::onAction,
        onOpenReport = onOpenReport,
        onOpenSettings = onOpenSettings,
        onOpenScan = onOpenScan,
    )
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
    onOpenScan: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val error = state.error?.asString()
    LaunchedEffect(error) {
        if (error != null) {
            snackbar.showSnackbar(error)
            onAction(BridgeAction.OnErrorShown)
        }
    }
    val filed = state.filed?.let { filedMessage(it) }
    LaunchedEffect(filed) {
        if (filed != null) {
            // Shown first, then cleared: clearing first would restart this effect and cancel the message.
            snackbar.showSnackbar(filed)
            onAction(BridgeAction.OnFiledShown)
        }
    }
    Box(Modifier.fillMaxSize()) {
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
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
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
        // Transparent: the app's space backdrop shows through (GDD v1.5 2.3).
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.noRun -> NoRun(onNewRun = { onAction(BridgeAction.OnNewRunClick) }, modifier = Modifier.padding(padding))
            state.end != null && state.jumpingTo == null -> RunEndScreen(
                end = state.end,
                onNewRun = { onAction(BridgeAction.OnNewRunClick) },
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.tutorial?.let { step ->
                    item(key = "tutorial") {
                        TutorialCard(
                            step,
                            onLaunch = { onAction(BridgeAction.OnTutorialClick(it)) },
                            Modifier.fillMaxWidth().coachMarkTarget(CoachTargets.BRIDGE_NEXT),
                        )
                    }
                }
                state.nextStep?.let { next ->
                    item(key = "next") {
                        NextStepCard(
                            next = next,
                            jumpEnabled = state.jumpEnabled && !state.isBusy,
                            upgradeReady = state.upgradeReady,
                            onOpenScan = onOpenScan,
                            onJump = { onAction(BridgeAction.OnJumpClick) },
                            onUpgrades = { onAction(BridgeAction.OnUpgradesClick) },
                            modifier = Modifier.fillMaxWidth().coachMarkTarget(CoachTargets.BRIDGE_NEXT),
                        )
                    }
                }
                item(key = "status") {
                    StatusCard(state, onUpgradesClick = { onAction(BridgeAction.OnUpgradesClick) }, Modifier.fillMaxWidth())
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
    if (state.showUpgrades) {
        UpgradesSheet(
            ore = state.ore,
            upgrades = state.upgrades,
            busy = state.isBusy,
            onBuy = { onAction(BridgeAction.OnBuyUpgrade(it)) },
            onDismiss = { onAction(BridgeAction.OnDismissUpgrades) },
        )
    }
    state.jumpingTo?.let { sector ->
        JumpOverlay(toSector = sector, onFinished = { onAction(BridgeAction.OnJumpAnimationDone) })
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

/**
 * The storm bar, fuel and ore (2.3): the storm closing in on Wayfarer (red and pulsing within the hour), and fuel
 * filling toward the next jump.
 */
@Composable
private fun StatusCard(state: BridgeState, onUpgradesClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.metalPanel(MaterialTheme.colorScheme.surfaceContainer), colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.coachMarkTarget(CoachTargets.BRIDGE_STORM), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val storm = state.storm
                val (text, urgent) = when (storm) {
                    StormUi.Reached -> stringResource(Res.string.bridge_storm_reached) to true
                    StormUi.HoldingForTutorial -> stringResource(Res.string.bridge_storm_tutorial) to false
                    is StormUi.Approaching -> stringResource(Res.string.bridge_storm_arrives, duration(storm.secondsLeft)) to
                        (storm.secondsLeft < STORM_WARNING_SECONDS)
                }
                val holding = storm is StormUi.HoldingForTutorial || (storm is StormUi.Approaching && storm.holding)
                Text(
                    stringResource(Res.string.bridge_storm_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                StormGauge(proximity = storm.proximity(), urgent = urgent && !holding, frozen = holding)
                if (storm is StormUi.Approaching && storm.holding) {
                    Text(stringResource(Res.string.bridge_storm_holding), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.coachMarkTarget(CoachTargets.BRIDGE_FUEL), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(StarshipIcons.Fuel, null, Modifier.size(18.dp), MaterialTheme.colorScheme.tertiary)
                    val jump = state.fuelToJump
                    Text(
                        jump?.let { stringResource(Res.string.bridge_fuel, state.fuel, it) } ?: stringResource(Res.string.bridge_fuel_haven, state.fuel),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (jump != null && state.fuel >= jump) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (jump != null && state.fuel >= jump) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    OreChip(
                        ore = state.ore,
                        upgradeReady = state.upgradeReady,
                        onClick = onUpgradesClick,
                        modifier = Modifier.coachMarkTarget(CoachTargets.BRIDGE_ORE),
                    )
                }
                state.fuelToJump?.let { jump -> FuelGauge(fraction = if (jump > 0) state.fuel.toFloat() / jump else 1f) }
            }
        }
    }
}

/** The tutorial's next scripted mission (2.2, A.9). */
@Composable
private fun TutorialCard(step: TutorialStepUi, onLaunch: (TutorialMission) -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.metalPanel(MaterialTheme.colorScheme.tertiaryContainer), colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface)) {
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

/** Ore, and the way to spend it: tapping opens the ship upgrades (2.12). An amber dot when it pays for one. */
@Composable
private fun OreChip(ore: Int, upgradeReady: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    AssistChip(
        onClick = onClick,
        modifier = modifier,
        label = { Text(stringResource(Res.string.bridge_ore_upgrades, ore)) },
        leadingIcon = { Icon(StarshipIcons.Ore, null, Modifier.size(16.dp), colors.secondary) },
        trailingIcon = if (upgradeReady) {
            { Badge(containerColor = colors.tertiary) }
        } else {
            null
        },
        colors = AssistChipDefaults.assistChipColors(labelColor = colors.onSurface),
        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = if (upgradeReady) colors.tertiary else colors.outline),
    )
}

/** A hazard's category icon in its colour (as in the report's headers). Decorative: the report names it. */
@Composable
private fun HazardIcon(category: HazardCategory, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (icon, tint) = when (category) {
        HazardCategory.STRUCTURAL -> StarshipIcons.Structural to colors.secondary
        HazardCategory.FAUNA -> StarshipIcons.Fauna to colors.error
        HazardCategory.ENVIRONMENTAL -> StarshipIcons.Environmental to colors.primary
        HazardCategory.OPPORTUNITY -> StarshipIcons.Opportunity to colors.tertiary
    }
    Icon(icon, contentDescription = null, tint = tint, modifier = modifier.size(18.dp))
}

/** "Report filed · +30 fuel", or "nothing brought back". */
@Composable
private fun filedMessage(cargo: Map<Resource, Int>): String {
    val (resource, amount) = cargo.entries.firstOrNull { it.value > 0 }?.toPair() ?: return stringResource(Res.string.bridge_filed_nothing)
    val name = stringResource(if (resource == Resource.ORE) Res.string.resource_ore_lower else Res.string.resource_fuel_lower)
    return stringResource(Res.string.bridge_filed_cargo, amount, name)
}

/** What to do next (GDD v1.5 2.3), with a button when there's one thing to press. */
@Composable
private fun NextStepCard(
    next: NextStepUi,
    jumpEnabled: Boolean,
    upgradeReady: Boolean,
    onOpenScan: () -> Unit,
    onJump: () -> Unit,
    onUpgrades: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Card(modifier = modifier.metalPanel(colors.tertiaryContainer), colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.bridge_next_title), style = MaterialTheme.typography.labelLarge, color = colors.onTertiaryContainer)
            Text(
                when (next) {
                    NextStepUi.ReadReport -> stringResource(Res.string.bridge_next_report)
                    is NextStepUi.Jump -> if (next.toSector >= 5) stringResource(Res.string.bridge_next_jump_haven) else stringResource(Res.string.bridge_next_jump, next.toSector)
                    is NextStepUi.PickPlanet -> stringResource(if (next.shuttlesOut == 0) Res.string.bridge_next_pick else Res.string.bridge_next_pick_more)
                    NextStepUi.WaitForShuttles -> stringResource(Res.string.bridge_next_wait)
                    NextStepUi.DeepScan -> stringResource(Res.string.bridge_next_deep)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onTertiaryContainer,
            )
            when (next) {
                is NextStepUi.PickPlanet, NextStepUi.DeepScan -> Button(
                    onClick = onOpenScan,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                ) { Text(stringResource(Res.string.bridge_open_scan), fontWeight = FontWeight.SemiBold) }
                is NextStepUi.Jump -> Button(
                    onClick = onJump,
                    enabled = jumpEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                ) { Text(stringResource(Res.string.bridge_jump), fontWeight = FontWeight.SemiBold) }
                NextStepUi.ReadReport, NextStepUi.WaitForShuttles -> Unit
            }
            if (upgradeReady && next != NextStepUi.ReadReport) {
                // What ore is for (2.12): said whenever it pays for a module.
                Text(stringResource(Res.string.bridge_next_upgrade), style = MaterialTheme.typography.bodySmall, color = colors.onTertiaryContainer)
                OutlinedButton(onClick = onUpgrades, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.bridge_ship_upgrades), color = colors.tertiary)
                }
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
    // Over the planet it flies to: its horizon across the bottom, in its resource's colour.
    val planetColor = when {
        shuttle.destination.tutorialNumber != null -> MaterialTheme.colorScheme.secondary
        shuttle.destination.resource == Resource.ORE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }
    Card(modifier = modifier.metalPanel(MaterialTheme.colorScheme.surfaceContainer).planetHorizon(planetColor, PlanetSurface.HAZY, seed = shuttle.slot), colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(Res.string.bridge_shuttle_out, shuttle.slot, destination(shuttle.destination)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                // What they face down there, in order.
                shuttle.destination.hazards.forEach { HazardIcon(it) }
            }
            Text(shuttle.crew.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ShuttleTrack(
                position = shuttle.position,
                outbound = shuttle.outbound,
                planetColor = planetColor,
                returningEarly = shuttle.returningEarly,
                modifier = Modifier.padding(vertical = 4.dp),
            )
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
    Card(onClick = onClick, modifier = modifier.metalPanel(MaterialTheme.colorScheme.primaryContainer), colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val cargo = report.cargo.entries.joinToString(", ") { (r, n) -> "$n ${r.name.lowercase()}" }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = MaterialTheme.colorScheme.tertiary, shape = MaterialTheme.shapes.extraSmall) {
                    Text(
                        stringResource(Res.string.bridge_new),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(report.crew.joinToString(", "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Text(stringResource(Res.string.bridge_report_line, cargo), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Rest (with its storm cost) and Jump (with its fuel cost), 2.3. */
@Composable
private fun ShipActions(state: BridgeState, onAction: (BridgeAction) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).coachMarkTarget(CoachTargets.BRIDGE_ACTIONS),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
            ShuttleUi("m-5", 1, listOf("Reyes", "Vasquez"), DestinationUi(Resource.FUEL, 2, null), 742, returningEarly = false, canRecall = true, position = 0.6f),
            ShuttleUi("m-6", 2, listOf("Okafor", "Lin"), DestinationUi(Resource.ORE, 4, null), 215, returningEarly = true, canRecall = false, position = 0.3f, outbound = false),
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
        end = RunEndUi(true, null, 1270, 3, 1, listOf("Okafor" to "Okafor: lost Reyes at the swarm nest after pushing deeper.", "Lin" to null)),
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

@Preview(name = "Lost to the storm")
@Composable
private fun BridgeStormPreview() = StarshipTheme {
    BridgeScreen(BridgePreviewData.won.copy(storm = StormUi.Reached, end = RunEndUi(false, com.pumpkincoding.starshipdispatch.core.domain.rules.LossCause.STORM, 0, 4, 0, emptyList())), {}, {})
}

@Preview(name = "Jumping")
@Composable
private fun BridgeJumpPreview() = StarshipTheme { BridgeScreen(BridgePreviewData.playing.copy(shuttles = emptyList(), jumpingTo = 3), {}, {}) }

@Preview(name = "Light")
@Composable
private fun BridgeLightPreview() = StarshipTheme(darkTheme = false) { BridgeScreen(BridgePreviewData.playing, {}, {}) }
