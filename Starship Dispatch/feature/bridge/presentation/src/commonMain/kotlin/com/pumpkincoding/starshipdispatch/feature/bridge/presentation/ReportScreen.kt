package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import com.pumpkincoding.starshipdispatch.core.designsystem.HazardPattern
import com.pumpkincoding.starshipdispatch.core.designsystem.hazardPattern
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.coachMarkTarget
import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.presentation.ObserveAsEvents
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.action_abort
import starshipdispatch.feature.bridge.presentation.generated.resources.action_proceed
import starshipdispatch.feature.bridge.presentation.generated.resources.action_push_deeper
import starshipdispatch.feature.bridge.presentation.generated.resources.report_aborted
import starshipdispatch.feature.bridge.presentation.generated.resources.report_away
import starshipdispatch.feature.bridge.presentation.generated.resources.report_back
import starshipdispatch.feature.bridge.presentation.generated.resources.report_brought
import starshipdispatch.feature.bridge.presentation.generated.resources.report_decision
import starshipdispatch.feature.bridge.presentation.generated.resources.report_failed
import starshipdispatch.feature.bridge.presentation.generated.resources.report_file
import starshipdispatch.feature.bridge.presentation.generated.resources.report_filed
import starshipdispatch.feature.bridge.presentation.generated.resources.report_hazard
import starshipdispatch.feature.bridge.presentation.generated.resources.report_injured
import starshipdispatch.feature.bridge.presentation.generated.resources.report_killed
import starshipdispatch.feature.bridge.presentation.generated.resources.report_passed
import starshipdispatch.feature.bridge.presentation.generated.resources.report_protected_by
import starshipdispatch.feature.bridge.presentation.generated.resources.report_protects
import starshipdispatch.feature.bridge.presentation.generated.resources.report_recalled
import starshipdispatch.feature.bridge.presentation.generated.resources.report_relationship_less
import starshipdispatch.feature.bridge.presentation.generated.resources.report_relationship_more
import starshipdispatch.feature.bridge.presentation.generated.resources.report_relationships
import starshipdispatch.feature.bridge.presentation.generated.resources.report_returned_early
import starshipdispatch.feature.bridge.presentation.generated.resources.report_safety
import starshipdispatch.feature.bridge.presentation.generated.resources.report_storm_delay
import starshipdispatch.feature.bridge.presentation.generated.resources.report_title
import starshipdispatch.feature.bridge.presentation.generated.resources.report_will_remember
import starshipdispatch.feature.bridge.presentation.generated.resources.resource_fuel_lower
import starshipdispatch.feature.bridge.presentation.generated.resources.resource_ore_lower
import starshipdispatch.feature.bridge.presentation.generated.resources.tag_acted_against_type
import starshipdispatch.feature.bridge.presentation.generated.resources.tag_acted_against_type_unnamed
import starshipdispatch.feature.bridge.presentation.generated.resources.tag_disobeyed
import starshipdispatch.feature.bridge.presentation.generated.resources.tag_shielded

@Composable
fun ReportRoot(
    missionId: String,
    onBack: () -> Unit,
    viewModel: ReportViewModel = koinViewModel { parametersOf(missionId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            ReportEvent.Filed -> onBack()
        }
    }
    ReportScreen(state = state, onAction = viewModel::onAction, onBack = onBack)
}

/**
 * The Mission Report (GDD 2.3): each hazard with every vote and quote, the leader's decision and the tags; then
 * cargo, time away, injuries and deaths, relationship changes, and a line for each strong memory formed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    state: ReportState,
    onAction: (ReportAction) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.report_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(StarshipIcons.Back, contentDescription = stringResource(Res.string.report_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            if (!state.isLoading && !state.filed) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Button(
                        onClick = { onAction(ReportAction.OnFileClick) },
                        enabled = !state.isFiling,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).coachMarkTarget(CoachTargets.REPORT_FILE),
                    ) { Text(stringResource(Res.string.report_file)) }
                }
            }
        },
        // Transparent: the app's space backdrop shows through (GDD v1.5 2.3).
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.filed -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.report_filed), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "summary") { Summary(state) }
                items(state.hazards, key = { "hazard-${it.number}" }) {
                    HazardCard(it, Modifier.fillMaxWidth().then(if (it.number == 1) Modifier.coachMarkTarget(CoachTargets.REPORT_HAZARD) else Modifier))
                }
                if (state.injuries.isNotEmpty()) {
                    item(key = "injuries") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.injuries.forEach { InjuryLine(it) }
                        }
                    }
                }
                if (state.newMemories.isNotEmpty()) {
                    items(state.newMemories, key = { "memory-${it.crew}" }) { NewMemoryCard(it, Modifier.fillMaxWidth()) }
                }
                if (state.relationshipChanges.isNotEmpty()) {
                    item(key = "relationships") { Relationships(state.relationshipChanges) }
                }
            }
        }
    }
}

@Composable
private fun actionName(action: Action): String = stringResource(
    when (action) {
        Action.PUSH_DEEPER -> Res.string.action_push_deeper
        Action.PROCEED -> Res.string.action_proceed
        Action.ABORT -> Res.string.action_abort
    },
)

@Composable
private fun Summary(state: ReportState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val flags = listOfNotNull(
            stringResource(Res.string.report_recalled).takeIf { state.recalled },
            stringResource(Res.string.report_returned_early).takeIf { state.returnedEarly && !state.recalled },
        )
        Text(
            (listOf(stringResource(Res.string.report_away, minutes(state.minutesAway.toLong()))) + flags).joinToString(" · "),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        state.cargo.forEach { (resource, amount) ->
            Text(
                stringResource(
                    Res.string.report_brought,
                    amount,
                    stringResource(if (resource == Resource.FUEL) Res.string.resource_fuel_lower else Res.string.resource_ore_lower),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (state.stormDelayMinutes > 0) {
            Text(stringResource(Res.string.report_storm_delay, minutes(state.stormDelayMinutes.toLong())), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

/** The hazard's header: its category's colour, icon and a faint pattern (rock, claws, radiation, crates). */
@Composable
private fun HazardBanner(h: HazardReportUi, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (tint, pattern, icon) = when (h.category) {
        HazardCategory.STRUCTURAL -> Triple(colors.secondary, HazardPattern.ROCK, StarshipIcons.Structural)
        HazardCategory.FAUNA -> Triple(colors.error, HazardPattern.CLAWS, StarshipIcons.Fauna)
        HazardCategory.ENVIRONMENTAL -> Triple(colors.primary, HazardPattern.RADIATION, StarshipIcons.Environmental)
        HazardCategory.OPPORTUNITY -> Triple(colors.tertiary, HazardPattern.CRATE, StarshipIcons.Opportunity)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0.08f))))
            .hazardPattern(pattern, tint)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(stringResource(Res.string.report_hazard, h.number, h.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HazardCard(h: HazardReportUi, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.metalPanel(MaterialTheme.colorScheme.surfaceContainer, bolts = false),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        HazardBanner(h)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            h.setup?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            h.votes.forEach { vote ->
                Column {
                    val protects = vote.protect?.let { ", " + stringResource(Res.string.report_protects, it) } ?: ""
                    Text("${vote.crew}: ${actionName(vote.action)}$protects", style = MaterialTheme.typography.labelLarge)
                    Text("“${vote.quote}”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                }
            }
            h.tags.forEach { TagLine(it) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.report_decision, h.decidedBy, actionName(h.decision)),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                h.safetyChance?.let {
                    Text(stringResource(Res.string.report_safety, it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                when (h.result) {
                    HazardResult.PASSED -> stringResource(Res.string.report_passed, h.cargo)
                    HazardResult.FAILED -> stringResource(Res.string.report_failed)
                    HazardResult.ABORTED -> stringResource(Res.string.report_aborted)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (h.result == HazardResult.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            h.outcome?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** A tag (2.8, A.2). Acted against type is the moment the game is built around (1.1), so it's in amber. */
@Composable
private fun TagLine(tag: TagUi) {
    val text = when (tag.kind) {
        ReportTagKind.DISOBEYED -> stringResource(Res.string.tag_disobeyed, tag.crew)
        ReportTagKind.ACTED_AGAINST_TYPE -> tag.memoryOf?.let { stringResource(Res.string.tag_acted_against_type, tag.crew, it) }
            ?: stringResource(Res.string.tag_acted_against_type_unnamed, tag.crew)
        ReportTagKind.SHIELDED -> stringResource(Res.string.tag_shielded, tag.crew)
    }
    Surface(
        color = if (tag.kind == ReportTagKind.ACTED_AGAINST_TYPE) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (tag.kind == ReportTagKind.ACTED_AGAINST_TYPE) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
private fun InjuryLine(injury: InjuryUi) {
    val main = if (injury.died) {
        stringResource(Res.string.report_killed, injury.crew)
    } else {
        stringResource(Res.string.report_injured, injury.crew, minutes(injury.recoversInShipMinutes ?: 0))
    }
    val protected = injury.protectedCrew?.let { " " + stringResource(Res.string.report_protected_by, it) } ?: ""
    Text(main + protected, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun NewMemoryCard(memory: NewMemoryUi, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.report_will_remember, memory.crew), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            memory.line?.let { Text("“$it”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onTertiaryContainer) }
        }
    }
}

@Composable
private fun Relationships(changes: List<RelationshipChangeUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(Res.string.report_relationships), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        changes.forEach {
            // "Okafor → Reyes: trusts more (+1)": what the number means, for a first-time player.
            val text = if (it.change > 0) {
                stringResource(Res.string.report_relationship_more, it.from, it.to, "+${it.change}")
            } else {
                stringResource(Res.string.report_relationship_less, it.from, it.to, "−${-it.change}")
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

/** Preview data; the hazard lines and quotes are the shipped content (content/hazard-text.json, crew-lines.json). */
internal object ReportPreviewData {
    /** The key moment (1.1, B.5): Okafor aborts at the territorial beast and protects Vasquez. */
    val keyMoment = ReportState(
        isLoading = false,
        minutesAway = 15,
        returnedEarly = true,
        cargo = mapOf(Resource.FUEL to 0),
        hazards = listOf(
            HazardReportUi(
                number = 1, name = "Territorial beast", category = HazardCategory.FAUNA,
                setup = "A huge animal stands in the path, scraping the ground. Its head is lowered, and a deep growl carries across the clearing.",
                votes = listOf(
                    VoteUi("Vasquez", Action.PUSH_DEEPER, "Bigger haul if we lean in. Worth the extra minutes.", null),
                    VoteUi("Okafor", Action.ABORT, "Turn us around. I won't lose anyone else the way I lost Reyes.", "Vasquez"),
                ),
                decision = Action.ABORT, decidedBy = "Okafor", result = HazardResult.ABORTED, safetyChance = null, cargo = 0,
                outcome = "The crew backed away from the growling animal, gave up its ground and returned to the shuttle.",
                tags = listOf(TagUi("Okafor", ReportTagKind.ACTED_AGAINST_TYPE, "Reyes"), TagUi("Vasquez", ReportTagKind.SHIELDED, null)),
            ),
        ),
        relationshipChanges = listOf(RelationshipChangeUi("Vasquez", "Okafor", 1)),
    )
    val death = keyMoment.copy(
        returnedEarly = false,
        minutesAway = 75,
        hazards = listOf(
            HazardReportUi(
                number = 1, name = "Swarm nest", category = HazardCategory.FAUNA,
                setup = "A papery mound clings to the rock ahead. A dark cloud hangs over it, and a steady drone fills the air.",
                votes = listOf(
                    VoteUi("Okafor", Action.PUSH_DEEPER, "Push through. Keep moving.", null),
                    VoteUi("Reyes", Action.PUSH_DEEPER, "You said bring it home, Captain. Taking us further in.", null),
                ),
                decision = Action.PUSH_DEEPER, decidedBy = "Okafor", result = HazardResult.FAILED, safetyChance = 55, cargo = 0,
                outcome = "The nest burst into a roaring cloud. Reyes was swarmed and stung, and the crew ran for the shuttle.",
                tags = emptyList(),
            ),
        ),
        injuries = listOf(InjuryUi("Reyes", died = true, recoversInShipMinutes = null, protectedCrew = null)),
        newMemories = listOf(NewMemoryUi("Okafor", "Reyes died at the swarm nest. I pushed us deeper.")),
        relationshipChanges = emptyList(),
    )
}

@Preview(name = "Acted against type")
@Composable
private fun ReportKeyMomentPreview() = StarshipTheme { ReportScreen(ReportPreviewData.keyMoment, {}, {}) }

@Preview(name = "A death and a new strong memory")
@Composable
private fun ReportDeathPreview() = StarshipTheme { ReportScreen(ReportPreviewData.death, {}, {}) }

@Preview(name = "Filed")
@Composable
private fun ReportFiledPreview() = StarshipTheme { ReportScreen(ReportState(isLoading = false, filed = true), {}, {}) }

@Preview(name = "Light")
@Composable
private fun ReportLightPreview() = StarshipTheme(darkTheme = false) { ReportScreen(ReportPreviewData.keyMoment, {}, {}) }
