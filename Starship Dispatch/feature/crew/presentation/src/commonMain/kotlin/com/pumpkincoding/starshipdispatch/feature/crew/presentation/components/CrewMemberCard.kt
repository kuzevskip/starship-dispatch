package com.pumpkincoding.starshipdispatch.feature.crew.presentation.components

import starshipdispatch.feature.crew.presentation.generated.resources.crew_status_in_medbay
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.designsystem.ClassPattern
import com.pumpkincoding.starshipdispatch.core.designsystem.classPattern
import com.pumpkincoding.starshipdispatch.core.designsystem.metalPanel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.CrewPortrait
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.CrewMemberUi
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.CrewPreviewData
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.MemoryLineUi
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.icon
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.label
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.portrait
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.crew.presentation.generated.resources.Res
import starshipdispatch.feature.crew.presentation.generated.resources.crew_class_label
import starshipdispatch.feature.crew.presentation.generated.resources.crew_memories_hide
import starshipdispatch.feature.crew.presentation.generated.resources.crew_memories_show
import starshipdispatch.feature.crew.presentation.generated.resources.crew_memories_strong
import starshipdispatch.feature.crew.presentation.generated.resources.crew_no_memories
import starshipdispatch.feature.crew.presentation.generated.resources.crew_rank
import starshipdispatch.feature.crew.presentation.generated.resources.crew_rank_desc
import starshipdispatch.feature.crew.presentation.generated.resources.crew_remembers
import starshipdispatch.feature.crew.presentation.generated.resources.crew_status_injured
import starshipdispatch.feature.crew.presentation.generated.resources.crew_status_on_shuttle
import starshipdispatch.feature.crew.presentation.generated.resources.crew_strong_through
import starshipdispatch.feature.crew.presentation.generated.resources.hours_minutes
import starshipdispatch.feature.crew.presentation.generated.resources.minutes_only
import starshipdispatch.feature.crew.presentation.generated.resources.crew_trait_label

/**
 * One crew member (GDD v1.5, 2.3): portrait and name; whether they're injured or out on a shuttle, also shown by
 * the card's coloured edge; class, trait and rank as icons that explain themselves in a pop-up; and
 * "What <name> remembers" in a section that opens and closes.
 */
@Composable
internal fun CrewMemberCard(
    member: CrewMemberUi,
    memoriesExpanded: Boolean,
    onMemoriesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val edge = when (member.status) {
        is CrewStatus.Injured -> colors.error
        is CrewStatus.OnShuttle -> colors.primary
        null -> Color.Transparent
    }
    Card(
        modifier = modifier.metalPanel(colors.surfaceContainer).let { m ->
            val (pattern, tint) = member.crewClass.patternTint()
            m.classPattern(pattern, tint)
        },
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = colors.onSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(edge))
            CardContent(member, memoriesExpanded, onMemoriesClick, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CardContent(
    member: CrewMemberUi,
    memoriesExpanded: Boolean,
    onMemoriesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CrewPortrait(crewClass = member.crewClass.portrait, modifier = Modifier.size(56.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                member.status?.let { StatusLine(it) }
            }
            AttributeIcons(member = member)
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp, end = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        MemoriesSection(member = member, expanded = memoriesExpanded, onHeaderClick = onMemoriesClick)
    }
}

/** Class, trait and rank, each an icon whose pop-up says what it means (2.6, A.1). */
@Composable
private fun AttributeIcons(member: CrewMemberUi, modifier: Modifier = Modifier) {
    val crewClass = member.crewClass.label()
    val trait = member.trait.label()
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        ExplainedIcon(
            icon = member.crewClass.icon,
            title = stringResource(crewClass.name),
            text = stringResource(crewClass.description),
            contentDescription = stringResource(Res.string.crew_class_label, stringResource(crewClass.name)),
        )
        ExplainedIcon(
            icon = member.trait.icon,
            title = stringResource(trait.name),
            text = stringResource(trait.description),
            contentDescription = stringResource(Res.string.crew_trait_label, stringResource(trait.name)),
        )
        val rank = stringResource(Res.string.crew_rank, member.rank)
        ExplainedIcon(
            icon = StarshipIcons.rank(member.rank),
            title = rank,
            text = stringResource(Res.string.crew_rank_desc, member.leaderSafetyBonus),
            contentDescription = rank,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * An icon button that opens a pop-up with [title] and [text]: on tap, on long press, or on hover with a mouse.
 * Whether the pop-up is showing is Compose-internal UI state, like focus, so it stays in the tooltip state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExplainedIcon(
    icon: Painter,
    title: String,
    text: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondary,
) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            RichTooltip(title = { Text(title) }) { Text(text) }
        },
        state = tooltipState,
        modifier = modifier,
    ) {
        IconButton(onClick = { scope.launch { tooltipState.show() } }) {
            Icon(painter = icon, contentDescription = contentDescription, tint = tint)
        }
    }
}

/**
 * "What <name> remembers": the header shows how many memories there are and how many are strong, so a closed
 * section still says what matters; tapping it opens or closes the lines (GDD v1.5, 2.3).
 */
@Composable
private fun MemoriesSection(
    member: CrewMemberUi,
    expanded: Boolean,
    onHeaderClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (member.memories.isEmpty()) {
            Text(
                text = stringResource(Res.string.crew_no_memories),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            return@Column
        }
        val toggleLabel = stringResource(if (expanded) Res.string.crew_memories_hide else Res.string.crew_memories_show)
        val rotation by animateFloatAsState(if (expanded) 180f else 0f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = toggleLabel, role = Role.Button, onClick = onHeaderClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // One flexible part: the title and the strong mark share the space; the chevron stays at the end.
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${stringResource(Res.string.crew_remembers, member.name)} · ${member.memories.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (member.strongMemoryCount > 0) StrongMark(count = member.strongMemoryCount)
            }
            Icon(
                painter = StarshipIcons.Expand,
                contentDescription = null,   // the row's click label says what tapping does
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp).graphicsLayer { rotationZ = rotation },
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(end = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                member.memories.forEach { memory -> MemoryLine(memory = memory) }
            }
        }
    }
}

/** "1 strong" in amber, the colour kept for strong memories (2.3). */
@Composable
private fun StrongMark(count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.tertiary,
    ) {
        Text(
            text = stringResource(Res.string.crew_memories_strong, count),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** "Injured · recovers in 1h 20m of ship time" or "Out on Shuttle 1", in the colour of the card's edge. */
@Composable
private fun StatusLine(status: CrewStatus, modifier: Modifier = Modifier) {
    val (text, color) = when (status) {
        is CrewStatus.Injured -> {
            val h = (status.minutesLeft / 60).toInt()
            val m = (status.minutesLeft % 60).toInt()
            val time = if (h > 0) stringResource(Res.string.hours_minutes, h, m) else stringResource(Res.string.minutes_only, m)
            stringResource(if (status.inMedbay) Res.string.crew_status_in_medbay else Res.string.crew_status_injured, time) to MaterialTheme.colorScheme.error
        }
        is CrewStatus.OnShuttle -> stringResource(Res.string.crew_status_on_shuttle, status.number) to MaterialTheme.colorScheme.primary
    }
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = color, modifier = modifier)
}

/** A memory line. Strong memories get the amber accent bar and say when they fade (GDD 2.3, A.7). */
@Composable
private fun MemoryLine(memory: MemoryLineUi, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Surface(
            modifier = Modifier.width(3.dp).fillMaxHeight(),
            color = if (memory.isStrong) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
        ) {}
        Column(modifier = Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = memory.text.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            memory.strongThroughSector?.let { sector ->
                Text(
                    text = stringResource(Res.string.crew_strong_through, sector),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

// --- Previews: one per distinct state -------------------------------------------------------------

@Preview(name = "Strong memory, closed")
@Composable
private fun CrewMemberCardClosedPreview() {
    StarshipTheme { CrewMemberCard(member = CrewPreviewData.okafor, memoriesExpanded = false, onMemoriesClick = {}) }
}

@Preview(name = "Strong memory, open")
@Composable
private fun CrewMemberCardOpenPreview() {
    StarshipTheme { CrewMemberCard(member = CrewPreviewData.okafor, memoriesExpanded = true, onMemoriesClick = {}) }
}

@Preview(name = "Strong memory, open, light")
@Composable
private fun CrewMemberCardOpenLightPreview() {
    StarshipTheme(darkTheme = false) {
        CrewMemberCard(member = CrewPreviewData.okafor, memoriesExpanded = true, onMemoriesClick = {})
    }
}

@Preview(name = "Injured")
@Composable
private fun CrewMemberCardInjuredPreview() {
    StarshipTheme {
        CrewMemberCard(member = CrewPreviewData.lin.copy(status = CrewStatus.Injured(80)), memoriesExpanded = false, onMemoriesClick = {})
    }
}

@Preview(name = "In the Medbay")
@Composable
private fun CrewMemberCardMedbayPreview() {
    StarshipTheme {
        CrewMemberCard(member = CrewPreviewData.lin.copy(status = CrewStatus.Injured(45, inMedbay = true)), memoriesExpanded = false, onMemoriesClick = {})
    }
}

@Preview(name = "Out on a shuttle")
@Composable
private fun CrewMemberCardOnShuttlePreview() {
    StarshipTheme {
        CrewMemberCard(member = CrewPreviewData.reyes.copy(status = CrewStatus.OnShuttle(2)), memoriesExpanded = false, onMemoriesClick = {})
    }
}

@Preview(name = "No memories")
@Composable
private fun CrewMemberCardEmptyPreview() {
    StarshipTheme { CrewMemberCard(member = CrewPreviewData.reyes, memoriesExpanded = false, onMemoriesClick = {}) }
}

@Preview(name = "Normal memories, open")
@Composable
private fun CrewMemberCardNormalPreview() {
    StarshipTheme { CrewMemberCard(member = CrewPreviewData.lin, memoriesExpanded = true, onMemoriesClick = {}) }
}

@Preview(name = "Five memories, long lines, open")
@Composable
private fun CrewMemberCardFullPreview() {
    val long = "I went against the Captain's order at the storm-tracking beacon, and Vasquez was hurt."
    StarshipTheme {
        CrewMemberCard(
            member = CrewPreviewData.okafor.copy(
                memories = listOf(
                    MemoryLineUi(UiText.DynamicString(long), strongThroughSector = 4),
                    MemoryLineUi(UiText.DynamicString("Lin protected me at the territorial beast."), null),
                    MemoryLineUi(UiText.DynamicString("We brought back a big haul."), null),
                    MemoryLineUi(UiText.DynamicString("Reyes overruled me at the acid storm."), null),
                    MemoryLineUi(UiText.DynamicString("Tomas died at the cave-in. I pushed us deeper."), 2),
                ),
            ),
            memoriesExpanded = true,
            onMemoriesClick = {},
        )
    }
}

@Preview(name = "Font scale 2x")
@Composable
private fun CrewMemberCardLargeFontPreview() {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density = density.density, fontScale = 2f)) {
        StarshipTheme { CrewMemberCard(member = CrewPreviewData.okafor, memoriesExpanded = true, onMemoriesClick = {}) }
    }
}

/** Each class's pattern and colour behind its crew card (GDD v1.5 2.3). */
@Composable
private fun CrewClass.patternTint() = when (this) {
    CrewClass.PILOT -> ClassPattern.PILOT to MaterialTheme.colorScheme.primary
    CrewClass.SOLDIER -> ClassPattern.SOLDIER to MaterialTheme.colorScheme.error
    CrewClass.ENGINEER -> ClassPattern.ENGINEER to MaterialTheme.colorScheme.tertiary
    CrewClass.MEDIC -> ClassPattern.MEDIC to MaterialTheme.colorScheme.onSurface
}
