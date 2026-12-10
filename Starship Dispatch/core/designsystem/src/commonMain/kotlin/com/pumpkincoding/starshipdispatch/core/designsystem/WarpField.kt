package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import kotlin.math.max
import kotlin.random.Random

/** Nearest a star gets before it has flown past and is sent back to the far end. */
private const val NEAR = 0.04f

/** Depth units per second at speed 1. */
private const val DEPTH_PER_SECOND = 0.35f

/** Stars in 3D, flying towards the viewer: x and y in -1..1, z the depth (1 far, [NEAR] near). */
private class WarpStars(count: Int, seed: Int) {
    private val random = Random(seed)
    val x = FloatArray(count)
    val y = FloatArray(count)
    val z = FloatArray(count)

    init {
        for (i in 0 until count) respawn(i, depth = NEAR + random.nextFloat() * (1f - NEAR))
    }

    fun respawn(i: Int, depth: Float = 1f) {
        x[i] = random.nextFloat() * 2f - 1f
        y[i] = random.nextFloat() * 2f - 1f
        z[i] = depth
    }

    fun advance(dz: Float) {
        for (i in z.indices) {
            z[i] -= dz
            if (z[i] < NEAR) respawn(i)
        }
    }
}

/**
 * Space seen from behind a moving ship: stars come out of a vanishing point at [focus] (fractions of the width and
 * height) and stream past. [speed] (read every frame, so animating it doesn't recompose) sets how fast: about 0.2 is
 * cruising, 5 and up is the jump, where the stars become long streaks.
 */
@Composable
fun WarpField(
    speed: () -> Float,
    modifier: Modifier = Modifier,
    focus: Offset = Offset(0.5f, 0.42f),
    starCount: Int = 220,
    seed: Int = 11,
) {
    val stars = remember(starCount, seed) { WarpStars(starCount, seed) }
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(stars) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val seconds = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    stars.advance(speed().coerceAtLeast(0f) * DEPTH_PER_SECOND * seconds)
                }
                last = now
                frame.longValue = now
            }
        }
    }
    val color = MaterialTheme.colorScheme.onBackground
    Canvas(modifier.fillMaxSize()) {
        frame.longValue // redraw every frame
        val s = speed().coerceAtLeast(0f)
        val origin = Offset(size.width * focus.x, size.height * focus.y)
        val scale = max(size.width, size.height) * 0.5f
        // The streak is where the star was a moment ago: longer the faster the ship goes.
        val tail = (s * 0.035f).coerceAtMost(0.5f)
        for (i in stars.z.indices) {
            val z = stars.z[i]
            val head = Offset(origin.x + stars.x[i] / z * scale, origin.y + stars.y[i] / z * scale)
            if (head.x < -50f || head.x > size.width + 50f || head.y < -50f || head.y > size.height + 50f) continue
            val nearness = (1f - z).coerceIn(0f, 1f)
            val alpha = (0.15f + 0.85f * nearness).coerceIn(0f, 1f)
            val width = (0.6f + 2.4f * nearness) * density
            if (tail < 0.004f) {
                drawCircle(color.copy(alpha = alpha), radius = width / 2f + 0.3f * density, center = head)
            } else {
                val tz = z + tail
                val back = Offset(origin.x + stars.x[i] / tz * scale, origin.y + stars.y[i] / tz * scale)
                drawLine(color.copy(alpha = alpha), back, head, strokeWidth = width, cap = StrokeCap.Round)
            }
        }
    }
}

@Preview(name = "Warp field, cruising")
@Composable
private fun WarpCruisePreview() = StarshipTheme {
    WarpField(speed = { 0.2f }, modifier = Modifier.background(MaterialTheme.colorScheme.background))
}

@Preview(name = "Warp field, jump")
@Composable
private fun WarpJumpPreview() = StarshipTheme {
    WarpField(speed = { 6f }, modifier = Modifier.background(MaterialTheme.colorScheme.background))
}
