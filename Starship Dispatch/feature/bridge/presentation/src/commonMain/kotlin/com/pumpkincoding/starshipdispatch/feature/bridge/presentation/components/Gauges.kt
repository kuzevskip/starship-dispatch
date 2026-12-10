package com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.drawShip

/**
 * The storm bar (GDD 2.3): the storm (amber to rust) closing in from the left on Wayfarer at the right end.
 * [proximity] is 0 (far away) to 1 (at the ship). [urgent] makes the storm's edge pulse; [frozen] greys it while
 * the storm holds (no shuttle out, or the tutorial).
 */
@Composable
internal fun StormGauge(
    proximity: Float,
    urgent: Boolean,
    frozen: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val fill by animateFloatAsState(proximity.coerceIn(0f, 1f), tween(900), label = "storm-fill")
    val pulse = rememberInfiniteTransition(label = "storm-pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "storm-pulse-alpha",
    )
    val track = colors.surfaceVariant
    val calm = colors.tertiary
    val danger = colors.error
    val hull = colors.onSurface
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val shipRoom = size.height * 1.3f
        val barHeight = size.height * 0.45f
        val top = (size.height - barHeight) / 2
        val barWidth = size.width - shipRoom
        val radius = CornerRadius(barHeight / 2)
        drawRoundRect(track, Offset(0f, top), Size(barWidth, barHeight), radius)
        val filled = barWidth * fill
        if (filled > 0f) {
            val alpha = when {
                frozen -> 0.45f
                urgent -> pulse.value
                else -> 1f
            }
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(calm, danger), startX = 0f, endX = barWidth),
                topLeft = Offset(0f, top),
                size = Size(filled, barHeight),
                cornerRadius = radius,
                alpha = alpha,
            )
        }
        drawShip(
            center = Offset(size.width - shipRoom / 2, size.height / 2),
            length = size.height * 1.05f,
            hull = if (fill >= 1f) danger else hull,
        )
    }
}

/** Fuel toward the next jump: an amber bar that fills to the jump's cost. */
@Composable
internal fun FuelGauge(fraction: Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val fill by animateFloatAsState(if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f), tween(700), label = "fuel-fill")
    val track = colors.surfaceVariant
    val amber = colors.tertiary
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        if (fill > 0f) {
            drawRoundRect(amber, size = Size(size.width * fill, size.height), cornerRadius = radius, alpha = if (fill >= 1f) 1f else 0.8f)
        }
    }
}

/**
 * A shuttle's trip: Wayfarer on the left, the planet on the right in its resource's colour, and the shuttle
 * between them, flying out and then home. [position] is 0 at the ship and 1 at the planet; it glides between the
 * once-a-second updates. [returningEarly] draws the route amber.
 */
@Composable
internal fun ShuttleTrack(
    position: Float,
    outbound: Boolean,
    planetColor: Color,
    returningEarly: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val glide by animateFloatAsState(position.coerceIn(0f, 1f), tween(1000, easing = LinearEasing), label = "shuttle-glide")
    val flicker = rememberInfiniteTransition(label = "engine").animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(180, easing = LinearEasing), RepeatMode.Reverse),
        label = "engine-flicker",
    )
    val route = if (returningEarly) colors.tertiary else colors.outline
    val hull = colors.onSurface
    val ship = colors.secondary
    val flame = colors.tertiary
    Canvas(modifier.fillMaxWidth().height(30.dp)) {
        val mid = size.height / 2
        val planetRadius = size.height * 0.38f
        val start = size.height * 0.6f
        val end = size.width - planetRadius - 2f
        drawLine(
            route,
            Offset(start, mid),
            Offset(end - planetRadius, mid),
            strokeWidth = 1.5f * density,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 5f * density)),
        )
        // Wayfarer, docked on the left.
        drawShip(Offset(start * 0.6f, mid), size.height * 0.8f, ship)
        // The planet, with a faint ring of atmosphere.
        drawCircle(planetColor.copy(alpha = 0.25f), planetRadius * 1.35f, Offset(end, mid))
        drawCircle(planetColor, planetRadius, Offset(end, mid))
        drawCircle(hull.copy(alpha = 0.15f), planetRadius, Offset(end, mid), style = Stroke(1f * density))
        // The shuttle.
        val x = start + (end - planetRadius * 1.6f - start) * glide
        drawShip(
            center = Offset(x, mid),
            length = size.height * 0.75f,
            hull = hull,
            angleDegrees = if (outbound) 0f else 180f,
            flame = flame,
            thrust = 0.6f * flicker.value,
        )
    }
}

// --- Previews -----------------------------------------------------------------------------------

@Preview(name = "Storm gauge, far")
@Composable
private fun StormFarPreview() = StarshipTheme { Column(Modifier.padding(16.dp)) { StormGauge(0.25f, urgent = false, frozen = false) } }

@Preview(name = "Storm gauge, holding")
@Composable
private fun StormHoldingPreview() = StarshipTheme { Column(Modifier.padding(16.dp)) { StormGauge(0.5f, urgent = false, frozen = true) } }

@Preview(name = "Storm gauge, urgent")
@Composable
private fun StormUrgentPreview() = StarshipTheme { Column(Modifier.padding(16.dp)) { StormGauge(0.9f, urgent = true, frozen = false) } }

@Preview(name = "Fuel gauge")
@Composable
private fun FuelPreview() = StarshipTheme { Column(Modifier.padding(16.dp)) { FuelGauge(0.7f) } }

@Preview(name = "Fuel gauge, full")
@Composable
private fun FuelFullPreview() = StarshipTheme { Column(Modifier.padding(16.dp)) { FuelGauge(1f) } }

@Preview(name = "Shuttle track, out")
@Composable
private fun TrackOutPreview() = StarshipTheme {
    Column(Modifier.padding(16.dp)) { ShuttleTrack(0.4f, outbound = true, planetColor = MaterialTheme.colorScheme.tertiary, returningEarly = false) }
}

@Preview(name = "Shuttle track, returning early")
@Composable
private fun TrackBackPreview() = StarshipTheme {
    Column(Modifier.padding(16.dp)) { ShuttleTrack(0.7f, outbound = false, planetColor = MaterialTheme.colorScheme.secondary, returningEarly = true) }
}
