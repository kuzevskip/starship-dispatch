package com.pumpkincoding.starshipdispatch.feature.sector.presentation.components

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
) {
    Card(
        onClick = onClick,
        enabled = enabled && !planet.visited,
        modifier = modifier.alpha(if (planet.visited) 0.45f else 1f),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painter = planet.resource.icon,
                    contentDescription = null,
                    tint = if (planet.resource == Resource.FUEL) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "${stringResource(planet.resource.label)} · ${planet.reward}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                DangerStars(danger = planet.danger)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painter = planet.firstHazard.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = listOf(
                        stringResource(planet.firstHazard.label),
                        stringResource(if (planet.hazardCount == 1) Res.string.scan_one_hazard else Res.string.scan_two_hazards),
                        stringResource(Res.string.scan_minutes, planet.plannedMinutes),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            }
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
    firstHazard = HazardCategory.STRUCTURAL, hazardCount = 2, visited = false,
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
            planet = samplePlanet.copy(resource = Resource.ORE, reward = 30, danger = 1, plannedMinutes = 10, hazardCount = 1, firstHazard = HazardCategory.FAUNA),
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
