package com.pumpkincoding.starshipdispatch.feature.sector.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.CrewPortrait
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.CrewChoiceUi
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.CrewUnavailable
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.icon
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.label
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.portrait
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_distrust
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_flying
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_injured
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_lead
import starshipdispatch.feature.sector.presentation.generated.resources.dispatch_leader
import starshipdispatch.feature.sector.presentation.generated.resources.hours_minutes
import starshipdispatch.feature.sector.presentation.generated.resources.minutes_only
import starshipdispatch.feature.sector.presentation.generated.resources.rank

/**
 * A crew member to pick for the shuttle (GDD 2.3 Dispatch): class and trait icons, rank, and why they can't fly
 * right now (flying, injured with a timer, or refusing a crewmate in Distrust, in their own words). A picked crew
 * member can be made leader.
 */
@Composable
internal fun CrewChoiceCard(
    member: CrewChoiceUi,
    onClick: () -> Unit,
    onLeadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unavailable = member.unavailable
    Card(
        onClick = onClick,
        enabled = unavailable == null || member.selected,
        modifier = modifier.alpha(if (unavailable != null && !member.selected) 0.5f else 1f),
        border = if (member.selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CrewPortrait(crewClass = member.crewClass.portrait, modifier = Modifier.size(48.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Icon(member.crewClass.icon, stringResource(member.crewClass.label), Modifier.size(18.dp), MaterialTheme.colorScheme.secondary)
                    Icon(member.trait.icon, stringResource(member.trait.label), Modifier.size(18.dp), MaterialTheme.colorScheme.secondary)
                    Icon(StarshipIcons.rank(member.rank), stringResource(Res.string.rank, member.rank), Modifier.size(18.dp), MaterialTheme.colorScheme.primary)
                }
                unavailable?.let { StatusLine(it) }
            }
            if (member.selected) {
                FilterChip(
                    selected = member.isLeader,
                    onClick = onLeadClick,
                    label = { Text(stringResource(if (member.isLeader) Res.string.dispatch_leader else Res.string.dispatch_lead)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun StatusLine(unavailable: CrewUnavailable) {
    when (unavailable) {
        CrewUnavailable.Flying -> Text(
            stringResource(Res.string.dispatch_flying),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        is CrewUnavailable.Injured -> {
            val h = unavailable.minutesLeft / 60
            val m = unavailable.minutesLeft % 60
            val time = if (h > 0) stringResource(Res.string.hours_minutes, h.toInt(), m.toInt()) else stringResource(Res.string.minutes_only, m.toInt())
            Text(
                stringResource(Res.string.dispatch_injured, time),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        is CrewUnavailable.Distrust -> Column {
            Text(
                stringResource(Res.string.dispatch_distrust, unavailable.with),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            unavailable.refusal?.let {
                Text("“$it”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
            }
        }
    }
}

// --- Previews: one per distinct state -------------------------------------------------------------

private val okafor = CrewChoiceUi("Okafor", "O", CrewClass.SOLDIER, Trait.RECKLESS, 3, selected = false, isLeader = false, unavailable = null)

@Preview(name = "Available")
@Composable
private fun AvailablePreview() = StarshipTheme { CrewChoiceCard(okafor, {}, {}) }

@Preview(name = "Picked, leading")
@Composable
private fun LeaderPreview() = StarshipTheme { CrewChoiceCard(okafor.copy(selected = true, isLeader = true), {}, {}) }

@Preview(name = "Injured")
@Composable
private fun InjuredPreview() = StarshipTheme { CrewChoiceCard(okafor.copy(unavailable = CrewUnavailable.Injured(80)), {}, {}) }

@Preview(name = "Refuses a crewmate")
@Composable
private fun DistrustPreview() = StarshipTheme {
    CrewChoiceCard(
        okafor.copy(name = "Lin", initial = "L", crewClass = CrewClass.MEDIC, trait = Trait.CAUTIOUS, rank = 1,
            unavailable = CrewUnavailable.Distrust("Okafor", "I can't share a shuttle with Okafor. What if it goes wrong?")),
        {}, {},
    )
}
