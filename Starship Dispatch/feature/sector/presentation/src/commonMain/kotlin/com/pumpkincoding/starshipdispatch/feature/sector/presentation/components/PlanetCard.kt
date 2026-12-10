package com.pumpkincoding.starshipdispatch.feature.sector.presentation.components

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import starshipdispatch.feature.sector.presentation.generated.resources.hazard_info
import starshipdispatch.feature.sector.presentation.generated.resources.briefing_title
import starshipdispatch.feature.sector.presentation.generated.resources.hazards_then
import com.pumpkincoding.starshipdispatch.core.designsystem.planetHorizon
import androidx.compose.ui.graphics.Color
import com.pumpkincoding.starshipdispatch.core.designsystem.PlanetSurface
import com.pumpkincoding.starshipdispatch.core.designsystem.PlanetGlyph
import com.pumpkincoding.starshipdispatch.core.designsystem.metalPanel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.PlanetUi
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.icon
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.label
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.scan_danger
import starshipdispatch.feature.sector.presentation.generated.resources.scan_locked_label
import starshipdispatch.feature.sector.presentation.generated.resources.scan_minutes
import starshipdispatch.feature.sector.presentation.generated.resources.scan_one_hazard
import starshipdispatch.feature.sector.presentation.generated.resources.scan_two_hazards
import starshipdispatch.feature.sector.presentation.generated.resources.scan_visited

/**
 * A planet card (GDD 2.3 Scan): resource and listed reward, danger stars, planned duration, and the first hazard's
 * category (2.5: the second is revealed in the report). Visited planets are grayed out and can't be opened. A planet
 * [locked] by the tutorial (A.9) shows a lock and stays tappable, so the screen can say why it won't open.
 */
@Composable
internal fun PlanetCard(
    planet: PlanetUi,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** `false` for a card that only shows the planet, as on Dispatch. */
    enabled: Boolean = true,
    /** The ⓘ button with the hazard briefing; off on Dispatch, which shows the briefing itself. */
    showInfo: Boolean = true,
) {
    val planetColor = if (planet.resource == Resource.FUEL) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val surface = when (planet.firstHazard) {
        HazardCategory.STRUCTURAL -> PlanetSurface.CRACKED
        HazardCategory.FAUNA -> PlanetSurface.BURROWED
        HazardCategory.ENVIRONMENTAL -> PlanetSurface.HAZY
        HazardCategory.OPPORTUNITY -> PlanetSurface.GLINTING
    }
    Card(
        onClick = onClick,
        enabled = enabled && !planet.visited,
        modifier = modifier
            .alpha(if (planet.visited) 0.45f else 1f)
            .metalPanel(MaterialTheme.colorScheme.surfaceContainer, bolts = false)
            // Seen from orbit: the planet's horizon across the bottom of the card.
            .planetHorizon(planetColor, surface, seed = planet.id.hashCode()),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
            // The planet itself, drawn: its resource's colour, bigger with danger, its surface from the first hazard.
            PlanetGlyph(
                color = planetColor,
                danger = planet.danger,
                surface = surface,
                seed = planet.id.hashCode(),
                modifier = Modifier.size(56.dp),
            )
            Column(modifier = Modifier.weight(1f).padding(start = 6.dp, top = 16.dp, bottom = 16.dp, end = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        painter = planet.resource.icon,
                        contentDescription = null,
                        tint = planetColor,
                    )
                    Text(
                        text = "${stringResource(planet.resource.label)} · ${planet.reward}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (planet.visited) {
                        Text(
                            text = stringResource(Res.string.scan_visited),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (locked) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                painter = StarshipIcons.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(Res.string.scan_locked_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    DangerStars(danger = planet.danger)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Every hazard, in order (GDD v1.5 2.5): "Fauna → Structural".
                    planet.hazards.forEach { category ->
                        Icon(
                            painter = category.icon,
                            contentDescription = null,
                            tint = category.tint(),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    val names = planet.hazards.map { stringResource(it.label) }
                    Text(
                        text = listOf(
                            if (names.size >= 2) stringResource(Res.string.hazards_then, names[0], names[1]) else names.first(),
                            stringResource(Res.string.scan_minutes, planet.plannedMinutes),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (showInfo) HazardInfoButton(planet)
                }
            }
        }
    }
}

/**
 * The ⓘ on a planet card: a pop-up with the hazard briefing (what each hazard is, who counters it, whether crew can
 * die). Tapping it doesn't open Dispatch. Whether the pop-up shows is Compose-internal UI state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HazardInfoButton(planet: PlanetUi, modifier: Modifier = Modifier) {
    val state = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            RichTooltip(
                title = { Text(stringResource(Res.string.briefing_title)) },
                colors = TooltipDefaults.richTooltipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                HazardBriefing(planet.hazards, planet.danger, showTitle = false, modifier = Modifier.padding(vertical = 4.dp))
            }
        },
        state = state,
        modifier = modifier,
    ) {
        IconButton(onClick = { scope.launch { state.show() } }) {
            Icon(StarshipIcons.Info, contentDescription = stringResource(Res.string.hazard_info), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Danger as 1-5 stars (2.5), read out as "3 of 5 stars". */
@Composable
private fun DangerStars(danger: Int, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.scan_danger, danger)
    Row(modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        repeat(5) { i ->
            Icon(
                painter = StarshipIcons.Star,
                contentDescription = null,
                tint = if (i < danger) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

// --- Previews: one per distinct state -------------------------------------------------------------

private val samplePlanet = PlanetUi(
    id = "s1-p1", resource = Resource.FUEL, reward = 90, danger = 3, plannedMinutes = 40,
    hazards = listOf(HazardCategory.STRUCTURAL, HazardCategory.FAUNA), visited = false,
)

@Preview(name = "Fuel, 3 stars")
@Composable
private fun PlanetCardPreview() {
    StarshipTheme { PlanetCard(planet = samplePlanet, locked = false, onClick = {}) }
}

@Preview(name = "Ore, 1 star, one hazard")
@Composable
private fun PlanetCardOrePreview() {
    StarshipTheme {
        PlanetCard(
            planet = samplePlanet.copy(resource = Resource.ORE, reward = 30, danger = 1, plannedMinutes = 10, hazards = listOf(HazardCategory.FAUNA)),
            locked = false,
            onClick = {},
        )
    }
}

@Preview(name = "Locked by the tutorial")
@Composable
private fun PlanetCardLockedPreview() {
    StarshipTheme { PlanetCard(planet = samplePlanet, locked = true, onClick = {}) }
}

@Preview(name = "Visited")
@Composable
private fun PlanetCardVisitedPreview() {
    StarshipTheme { PlanetCard(planet = samplePlanet.copy(visited = true), locked = false, onClick = {}) }
}

@Preview(name = "Light")
@Composable
private fun PlanetCardLightPreview() {
    StarshipTheme(darkTheme = false) { PlanetCard(planet = samplePlanet, locked = false, onClick = {}) }
}
