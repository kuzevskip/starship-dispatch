package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** The class detail a portrait shows (GDD v1.5 2.6 Portraits). Mirrors the four crew classes. */
enum class PortraitClass { PILOT, SOLDIER, ENGINEER, MEDIC }

/**
 * A crew member's portrait (GDD v1.5 2.6): a line drawing of a crew member in a helmet, drawn in code. The visor
 * hides the face, so the drawing invents nothing about how they look (2.14 W8); one detail shows the class. Steel
 * greys with one amber accent, the visor's glint. Decorative: the crew member's name is always beside it.
 *
 * @param dimmed draws it fainter, for crew who can't be picked right now.
 */
@Composable
fun CrewPortrait(
    crewClass: PortraitClass,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val line = if (dimmed) colors.outline else colors.onSurfaceVariant
    val back = colors.surfaceContainer
    val visor = colors.background
    val accent = if (dimmed) colors.outline else colors.tertiary
    // Behind the crew member: the dark blue of space.
    Surface(modifier = modifier, shape = CircleShape, color = colors.primaryContainer) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.minDimension / 100f   // drawn on a 100 × 100 grid
            val circle = Path().apply { addOval(Rect(0f, 0f, size.width, size.height)) }
            clipPath(circle) {
                drawPortrait(u, crewClass, line, back, visor, accent)
            }
        }
    }
}

private fun DrawScope.drawPortrait(u: Float, crewClass: PortraitClass, line: Color, back: Color, visor: Color, accent: Color) {
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    val stroke = Stroke(width = 3f * u, cap = StrokeCap.Round)

    // Shoulders: a suit collar and shoulders running out of the frame.
    val shoulders = Path().apply {
        moveTo(8f * u, 104f * u)
        cubicTo(10f * u, 82f * u, 26f * u, 74f * u, 38f * u, 72f * u)
        lineTo(62f * u, 72f * u)
        cubicTo(74f * u, 74f * u, 90f * u, 82f * u, 92f * u, 104f * u)
        close()
    }
    drawPath(shoulders, back)
    drawPath(shoulders, line, style = stroke)
    // The collar ring the helmet sits on.
    drawRoundRect(back, p(34f, 66f), Size(32f * u, 10f * u), CornerRadius(5f * u))
    drawRoundRect(line, p(34f, 66f), Size(32f * u, 10f * u), CornerRadius(5f * u), style = stroke)

    // Helmet.
    drawCircle(back, 27f * u, p(50f, 42f))
    drawCircle(line, 27f * u, p(50f, 42f), style = stroke)
    // Visor: hides the face.
    drawRoundRect(visor, p(31f, 33f), Size(38f * u, 22f * u), CornerRadius(11f * u))
    drawRoundRect(line, p(31f, 33f), Size(38f * u, 22f * u), CornerRadius(11f * u), style = stroke)
    // The one amber accent: a glint on the visor.
    drawLine(accent, p(38f, 39f), p(45f, 37f), strokeWidth = 2.5f * u, cap = StrokeCap.Round)

    when (crewClass) {
        PortraitClass.PILOT -> {
            // Headset: an ear cup and a microphone arm reaching toward the visor's corner.
            drawCircle(back, 6f * u, p(23f, 46f))
            drawCircle(line, 6f * u, p(23f, 46f), style = stroke)
            val arm = Path().apply {
                moveTo(23f * u, 52f * u)
                quadraticTo(24f * u, 62f * u, 36f * u, 61f * u)
            }
            drawPath(arm, line, style = stroke)
            drawCircle(line, 2.5f * u, p(37f, 61f))
        }
        PortraitClass.SOLDIER -> {
            // An armoured ridge over the top of the helmet, and plates on the shoulders.
            drawRoundRect(back, p(45f, 12f), Size(10f * u, 18f * u), CornerRadius(4f * u))
            drawRoundRect(line, p(45f, 12f), Size(10f * u, 18f * u), CornerRadius(4f * u), style = stroke)
            drawLine(line, p(18f, 84f), p(32f, 79f), strokeWidth = 3f * u, cap = StrokeCap.Round)
            drawLine(line, p(82f, 84f), p(68f, 79f), strokeWidth = 3f * u, cap = StrokeCap.Round)
        }
        PortraitClass.ENGINEER -> {
            // Goggles pushed up on the helmet, on a strap.
            drawLine(line, p(25f, 27f), p(75f, 27f), strokeWidth = 3f * u, cap = StrokeCap.Round)
            listOf(41f, 59f).forEach { x ->
                drawCircle(back, 7f * u, p(x, 25f))
                drawCircle(line, 7f * u, p(x, 25f), style = stroke)
            }
        }
        PortraitClass.MEDIC -> {
            // A cross on the front of the helmet.
            drawRoundRect(line, p(47f, 18f), Size(6f * u, 14f * u), CornerRadius(1.5f * u))
            drawRoundRect(line, p(43f, 22f), Size(14f * u, 6f * u), CornerRadius(1.5f * u))
        }
    }
}

// --- Previews: one per class, plus dimmed and light -----------------------------------------------

@Composable
private fun AllPortraits(dimmed: Boolean = false) {
    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PortraitClass.entries.forEach { CrewPortrait(it, Modifier.size(64.dp), dimmed) }
    }
}

@Preview(name = "Portraits")
@Composable
private fun CrewPortraitPreview() = StarshipTheme { AllPortraits() }

@Preview(name = "Portraits, dimmed")
@Composable
private fun CrewPortraitDimmedPreview() = StarshipTheme { AllPortraits(dimmed = true) }

@Preview(name = "Portraits, light")
@Composable
private fun CrewPortraitLightPreview() = StarshipTheme(darkTheme = false) { AllPortraits() }
