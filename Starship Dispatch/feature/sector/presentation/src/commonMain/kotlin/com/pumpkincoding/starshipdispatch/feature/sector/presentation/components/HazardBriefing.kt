package com.pumpkincoding.starshipdispatch.feature.sector.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.icon
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.label
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.briefing_deadly
import starshipdispatch.feature.sector.presentation.generated.resources.briefing_safe
import starshipdispatch.feature.sector.presentation.generated.resources.briefing_title
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_counter_environmental
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_counter_fauna
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_counter_opportunity
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_counter_structural
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_desc_environmental
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_desc_fauna
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_desc_opportunity
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_desc_structural
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_numbered

/** Planets with this many stars or more can kill an injured crew member (GDD 2.9). */
internal const val DEADLY_DANGER = 4

/** What the hazards of this category are (GDD 2.7's examples). */
internal val HazardCategory.description: StringResource
    get() = when (this) {
        HazardCategory.STRUCTURAL -> Res.string.hazard_desc_structural
        HazardCategory.FAUNA -> Res.string.hazard_desc_fauna
        HazardCategory.ENVIRONMENTAL -> Res.string.hazard_desc_environmental
        HazardCategory.OPPORTUNITY -> Res.string.hazard_desc_opportunity
    }

/** Who handles it best (GDD 2.6, 2.7), or how an Opportunity works. */
internal val HazardCategory.counterAdvice: StringResource
    get() = when (this) {
        HazardCategory.STRUCTURAL -> Res.string.hazard_counter_structural
        HazardCategory.FAUNA -> Res.string.hazard_counter_fauna
        HazardCategory.ENVIRONMENTAL -> Res.string.hazard_counter_environmental
        HazardCategory.OPPORTUNITY -> Res.string.hazard_counter_opportunity
    }

/** Each category's colour, as in the Mission Report's hazard headers. */
@Composable
internal fun HazardCategory.tint(): Color = when (this) {
    HazardCategory.STRUCTURAL -> MaterialTheme.colorScheme.secondary
    HazardCategory.FAUNA -> MaterialTheme.colorScheme.error
    HazardCategory.ENVIRONMENTAL -> MaterialTheme.colorScheme.primary
    HazardCategory.OPPORTUNITY -> MaterialTheme.colorScheme.tertiary
}

/**
 * What's down there (GDD v1.5 2.5): each hazard in order, what it is, who counters it, and whether crew can die on
 * a planet this dangerous. On Dispatch and in the Scan card's pop-up.
 */
@Composable
internal fun HazardBriefing(hazards: List<HazardCategory>, danger: Int, modifier: Modifier = Modifier, showTitle: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showTitle) {
            Text(stringResource(Res.string.briefing_title), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        }
        hazards.forEachIndexed { i, category ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(category.icon, null, Modifier.padding(top = 2.dp).size(22.dp), category.tint())
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(Res.string.hazard_numbered, i + 1, stringResource(category.label)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(stringResource(category.description), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Text(stringResource(category.counterAdvice), style = MaterialTheme.typography.bodySmall, color = category.tint())
                }
            }
        }
        Text(
            stringResource(if (danger >= DEADLY_DANGER) Res.string.briefing_deadly else Res.string.briefing_safe),
            style = MaterialTheme.typography.labelLarge,
            color = if (danger >= DEADLY_DANGER) colors.error else colors.onSurfaceVariant,
        )
    }
}

@Preview(name = "Briefing, deadly")
@Composable
private fun BriefingDeadlyPreview() = StarshipTheme { HazardBriefing(listOf(HazardCategory.FAUNA, HazardCategory.STRUCTURAL), danger = 4) }

@Preview(name = "Briefing, one hazard")
@Composable
private fun BriefingSafePreview() = StarshipTheme { HazardBriefing(listOf(HazardCategory.OPPORTUNITY), danger = 2) }
