package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val radius: Float, val brightness: Float, val phase: Float)

/**
 * A field of stars that twinkle slowly. [warp] (read in the draw phase, so animating it doesn't recompose) stretches
 * them into streaks running out from the centre: 0 is still space, 1 is the jump at full speed.
 */
@Composable
fun Starfield(
    modifier: Modifier = Modifier,
    starCount: Int = 110,
    seed: Int = 7,
    warp: () -> Float = { 0f },
) {
    val stars = remember(starCount, seed) {
        val random = Random(seed)
        List(starCount) {
            Star(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radius = 0.6f + random.nextFloat() * random.nextFloat() * 1.8f,
                brightness = 0.35f + random.nextFloat() * 0.65f,
                phase = random.nextFloat() * 2f * PI.toFloat(),
            )
        }
    }
    val twinkle = rememberInfiniteTransition(label = "twinkle").animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "twinkle-phase",
    )
    val starColor = MaterialTheme.colorScheme.onBackground
    Canvas(modifier.fillMaxSize()) {
        val w = warp().coerceAtLeast(0f)
        val center = Offset(size.width / 2, size.height / 2)
        val t = twinkle.value
        stars.forEach { star ->
            val p = Offset(star.x * size.width, star.y * size.height)
            val glow = star.brightness * (0.75f + 0.25f * sin(t + star.phase))
            val color = starColor.copy(alpha = glow.coerceIn(0f, 1f))
            if (w < 0.02f) {
                drawCircle(color, radius = star.radius * density, center = p)
            } else {
                // Streaks: further out and brighter stars stretch more, as if the ship were rushing past them.
                val away = p - center
                val end = p + away * (w * 0.9f * (0.4f + star.brightness))
                drawLine(color, p, end, strokeWidth = star.radius * density * (1f + w), cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * Wayfarer seen from above: a pointed hull with two engine stubs, [length] long, pointing along [angleDegrees]
 * (0 = right). With [thrust] above 0 the engines show a flame that long, relative to the hull.
 */
fun DrawScope.drawShip(
    center: Offset,
    length: Float,
    hull: Color,
    angleDegrees: Float = 0f,
    flame: Color = Color.Transparent,
    thrust: Float = 0f,
) {
    rotate(angleDegrees, pivot = center) {
        val l = length
        val x = center.x
        val y = center.y
        if (thrust > 0f) {
            val flamePath = Path().apply {
                moveTo(x - l * 0.38f, y - l * 0.16f)
                lineTo(x - l * (0.38f + 0.55f * thrust), y)
                lineTo(x - l * 0.38f, y + l * 0.16f)
                close()
            }
            drawPath(flamePath, flame)
        }
        val body = Path().apply {
            moveTo(x + l * 0.5f, y)
            lineTo(x - l * 0.1f, y - l * 0.2f)
            lineTo(x - l * 0.42f, y - l * 0.3f)
            lineTo(x - l * 0.36f, y - l * 0.08f)
            lineTo(x - l * 0.42f, y)
            lineTo(x - l * 0.36f, y + l * 0.08f)
            lineTo(x - l * 0.42f, y + l * 0.3f)
            lineTo(x - l * 0.1f, y + l * 0.2f)
            close()
        }
        drawPath(body, hull)
    }
}

@Preview(name = "Starfield")
@Composable
private fun StarfieldPreview() = StarshipTheme {
    Starfield(Modifier.background(MaterialTheme.colorScheme.background))
}

@Preview(name = "Starfield, warp")
@Composable
private fun StarfieldWarpPreview() = StarshipTheme {
    Starfield(Modifier.background(MaterialTheme.colorScheme.background), warp = { 0.8f })
}
