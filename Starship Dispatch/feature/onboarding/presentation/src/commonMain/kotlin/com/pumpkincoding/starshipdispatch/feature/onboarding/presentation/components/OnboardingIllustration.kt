package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The background scene of one onboarding page (GDD v1.5, 2.2). */
enum class OnboardingScene {
    /** Page 1: the storm behind the ship, a dotted path to Haven. */
    STORM_AND_HAVEN,

    /** Page 2: five planets, growing from 1★ to 5★. */
    PLANETS,

    /** Page 3: a shuttle dropping to a planet with three crew. */
    SHUTTLE,

    /** Page 4: a path splitting three ways at a hazard. */
    VOTES,

    /** Page 5: a report card with one quote marked. */
    REPORT,

    /** Page 6: the ship with every shuttle docked; the storm and the clock stopped. */
    STORM_HOLDS,
}

/**
 * Simple line art behind an onboarding page's text: steel greys with one amber accent, drawn in code so it is
 * crisp at any size and the same on Android and iOS. Decorative only, so it has no content description.
 *
 * The scene is drawn on a 300 × 200 grid, scaled to fit the space it's given and centered in it.
 */
@Composable
fun OnboardingIllustration(
    scene: OnboardingScene,
    modifier: Modifier = Modifier,
) {
    val colors = SceneColors(
        line = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
        faint = MaterialTheme.colorScheme.outline,
        accent = MaterialTheme.colorScheme.tertiary,
    )
    Canvas(modifier = modifier) {
        val grid = Grid(size)
        when (scene) {
            OnboardingScene.STORM_AND_HAVEN -> drawStormAndHaven(grid, colors)
            OnboardingScene.PLANETS -> drawPlanets(grid, colors)
            OnboardingScene.SHUTTLE -> drawShuttle(grid, colors)
            OnboardingScene.VOTES -> drawVotes(grid, colors)
            OnboardingScene.REPORT -> drawReport(grid, colors)
            OnboardingScene.STORM_HOLDS -> drawStormHolds(grid, colors)
        }
    }
}

private class SceneColors(val line: Color, val faint: Color, val accent: Color)

/** Maps the 300 × 200 drawing grid onto the canvas: as large as fits, centered. */
private class Grid(size: Size) {
    private val unit = minOf(size.width / WIDTH, size.height / HEIGHT)
    private val left = (size.width - WIDTH * unit) / 2
    private val top = (size.height - HEIGHT * unit) / 2

    fun x(v: Float) = left + v * unit
    fun y(v: Float) = top + v * unit
    fun p(x: Float, y: Float) = Offset(x(x), y(y))
    fun len(v: Float) = v * unit

    private companion object {
        const val WIDTH = 300f
        const val HEIGHT = 200f
    }
}

private fun DrawScope.stroke(g: Grid, width: Float = 1.6f, dashed: Boolean = false) = Stroke(
    width = g.len(width),
    cap = StrokeCap.Round,
    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(g.len(2f), g.len(5f))) else null,
)

// --- Shared shapes ---------------------------------------------------------------------------------

/** The storm: a loose spiral of arcs around [center]. */
private fun DrawScope.storm(g: Grid, c: SceneColors, center: Offset, radius: Float, color: Color = c.faint) {
    for (i in 0 until 4) {
        val r = g.len(radius * (1f - i * 0.22f))
        drawArc(
            color = color,
            startAngle = -60f + i * 70f,
            sweepAngle = 230f,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2, r * 2),
            style = stroke(g, width = 2f),
        )
    }
}

/** Wayfarer: a wedge pointing right, centered at [at], [length] long on the grid. */
private fun DrawScope.ship(g: Grid, c: SceneColors, at: Offset, length: Float) {
    val l = g.len(length)
    val path = Path().apply {
        moveTo(at.x + l / 2, at.y)
        lineTo(at.x - l / 2, at.y - l * 0.28f)
        lineTo(at.x - l * 0.32f, at.y)
        lineTo(at.x - l / 2, at.y + l * 0.28f)
        close()
    }
    drawPath(path, c.line, style = stroke(g, width = 2f))
}

/** A shuttle: a small capsule, centered at [at]. */
private fun DrawScope.shuttle(g: Grid, color: Color, at: Offset, width: Float = 16f, height: Float = 9f) {
    val w = g.len(width)
    val h = g.len(height)
    drawRoundRect(
        color = color,
        topLeft = Offset(at.x - w / 2, at.y - h / 2),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2),
        style = stroke(g, width = 1.8f),
    )
}

/** A five-pointed star of outer radius [r] (grid units). */
private fun DrawScope.star(g: Grid, color: Color, at: Offset, r: Float) {
    val outer = g.len(r)
    val inner = outer * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outer else inner
        val angle = -PI / 2 + i * PI / 5
        val point = Offset(at.x + (radius * cos(angle)).toFloat(), at.y + (radius * sin(angle)).toFloat())
        if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    drawPath(path, color, style = Fill)
}

// --- Scenes ----------------------------------------------------------------------------------------

private fun DrawScope.drawStormAndHaven(g: Grid, c: SceneColors) {
    storm(g, c, g.p(48f, 100f), radius = 58f)
    ship(g, c, g.p(132f, 100f), length = 34f)
    // A dotted course to Haven.
    drawLine(c.line, g.p(158f, 100f), g.p(236f, 100f), strokeWidth = g.len(1.6f),
        cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(g.len(1f), g.len(7f))))
    // Haven: the refuge, the one thing in amber.
    drawCircle(c.accent, radius = g.len(13f), center = g.p(258f, 100f), style = stroke(g, width = 2f))
    drawCircle(c.accent.copy(alpha = 0.35f), radius = g.len(22f), center = g.p(258f, 100f), style = stroke(g, width = 1.2f))
    drawCircle(c.accent, radius = g.len(3f), center = g.p(258f, 100f))
}

private fun DrawScope.drawPlanets(g: Grid, c: SceneColors) {
    val radii = listOf(9f, 12f, 16f, 20f, 25f)
    var x = 34f
    radii.forEachIndexed { i, r ->
        val center = g.p(x, 92f)
        val color = if (i == radii.lastIndex) c.accent else c.line
        drawCircle(color, radius = g.len(r), center = center, style = stroke(g, width = 1.8f))
        // Danger stars under each planet: 1 to 5.
        val stars = i + 1
        val spacing = 11f
        val start = x - (stars - 1) * spacing / 2
        repeat(stars) { s -> star(g, color, g.p(start + s * spacing, 92f + r + 16f), r = 4.5f) }
        x += r + 22f + radii.getOrElse(i + 1) { 0f }
    }
}

private fun DrawScope.drawShuttle(g: Grid, c: SceneColors) {
    // The planet's curve along the bottom.
    drawArc(
        color = c.line,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = g.p(20f, 150f),
        size = Size(g.len(260f), g.len(170f)),
        style = stroke(g, width = 2f),
    )
    ship(g, c, g.p(60f, 38f), length = 30f)
    // The descent from the ship to the surface.
    val descent = Path().apply {
        moveTo(g.x(78f), g.y(46f))
        quadraticTo(g.x(150f), g.y(60f), g.x(190f), g.y(150f))
    }
    drawPath(descent, c.faint, style = stroke(g, width = 1.4f, dashed = true))
    shuttle(g, c.line, g.p(150f, 86f), width = 22f, height = 12f)
    // Three crew aboard; the leader in amber.
    drawCircle(c.accent, radius = g.len(3.2f), center = g.p(170f, 76f))
    drawCircle(c.line, radius = g.len(3.2f), center = g.p(180f, 76f))
    drawCircle(c.line, radius = g.len(3.2f), center = g.p(190f, 76f))
}

private fun DrawScope.drawVotes(g: Grid, c: SceneColors) {
    val fork = g.p(150f, 120f)
    // The way in.
    drawLine(c.line, g.p(150f, 190f), fork, strokeWidth = g.len(2f), cap = StrokeCap.Round)
    // The hazard: a warning triangle at the fork.
    val hazard = Path().apply {
        moveTo(g.x(150f), g.y(98f))
        lineTo(g.x(138f), g.y(118f))
        lineTo(g.x(162f), g.y(118f))
        close()
    }
    drawPath(hazard, c.line, style = stroke(g, width = 1.8f))
    drawLine(c.line, g.p(150f, 105f), g.p(150f, 111f), strokeWidth = g.len(1.8f), cap = StrokeCap.Round)
    // Push deeper: further in (dashed, not taken).
    val deeper = Path().apply {
        moveTo(g.x(140f), g.y(112f))
        cubicTo(g.x(110f), g.y(90f), g.x(90f), g.y(50f), g.x(80f), g.y(14f))
    }
    drawPath(deeper, c.faint, style = stroke(g, width = 1.6f, dashed = true))
    // Proceed: straight on; the leader's call, in amber.
    drawLine(c.accent, g.p(150f, 96f), g.p(150f, 18f), strokeWidth = g.len(2.2f), cap = StrokeCap.Round)
    drawLine(c.accent, g.p(150f, 14f), g.p(143f, 24f), strokeWidth = g.len(2.2f), cap = StrokeCap.Round)
    drawLine(c.accent, g.p(150f, 14f), g.p(157f, 24f), strokeWidth = g.len(2.2f), cap = StrokeCap.Round)
    // Abort: a turn back home (dashed, not taken).
    val abort = Path().apply {
        moveTo(g.x(160f), g.y(112f))
        cubicTo(g.x(200f), g.y(90f), g.x(240f), g.y(110f), g.x(230f), g.y(160f))
    }
    drawPath(abort, c.faint, style = stroke(g, width = 1.6f, dashed = true))
    // The crew on their way in: three votes, the leader's in amber.
    drawCircle(c.line, radius = g.len(3.2f), center = g.p(136f, 160f))
    drawCircle(c.accent, radius = g.len(3.2f), center = g.p(150f, 160f))
    drawCircle(c.line, radius = g.len(3.2f), center = g.p(164f, 160f))
}

private fun DrawScope.drawReport(g: Grid, c: SceneColors) {
    // The report card.
    drawRoundRect(
        color = c.line,
        topLeft = g.p(80f, 20f),
        size = Size(g.len(140f), g.len(164f)),
        cornerRadius = CornerRadius(g.len(8f)),
        style = stroke(g, width = 2f),
    )
    // Report lines.
    listOf(46f to 100f, 62f to 84f, 78f to 108f).forEach { (y, w) ->
        drawLine(c.faint, g.p(96f, y), g.p(96f + w, y), strokeWidth = g.len(3f), cap = StrokeCap.Round)
    }
    // The quote that changes everything, marked in amber.
    drawRoundRect(
        color = c.accent.copy(alpha = 0.18f),
        topLeft = g.p(90f, 98f),
        size = Size(g.len(120f), g.len(34f)),
        cornerRadius = CornerRadius(g.len(5f)),
    )
    drawLine(c.accent, g.p(90f, 100f), g.p(90f, 130f), strokeWidth = g.len(2.6f), cap = StrokeCap.Round)
    drawLine(c.accent, g.p(100f, 108f), g.p(194f, 108f), strokeWidth = g.len(3f), cap = StrokeCap.Round)
    drawLine(c.accent, g.p(100f, 121f), g.p(170f, 121f), strokeWidth = g.len(3f), cap = StrokeCap.Round)
    listOf(150f to 104f, 166f to 72f).forEach { (y, w) ->
        drawLine(c.faint, g.p(96f, y), g.p(96f + w, y), strokeWidth = g.len(3f), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawStormHolds(g: Grid, c: SceneColors) {
    storm(g, c, g.p(40f, 104f), radius = 50f, color = c.faint.copy(alpha = 0.6f))
    ship(g, c, g.p(150f, 104f), length = 70f)
    // Every shuttle docked beside the ship.
    shuttle(g, c.line, g.p(140f, 74f))
    shuttle(g, c.line, g.p(140f, 134f))
    // The clock, stopped: a pause mark in amber.
    val clock = g.p(250f, 60f)
    drawCircle(c.line, radius = g.len(24f), center = clock, style = stroke(g, width = 2f))
    drawLine(c.accent, g.p(244f, 50f), g.p(244f, 70f), strokeWidth = g.len(3.4f), cap = StrokeCap.Round)
    drawLine(c.accent, g.p(256f, 50f), g.p(256f, 70f), strokeWidth = g.len(3.4f), cap = StrokeCap.Round)
}

// --- Previews: one per scene -------------------------------------------------------------------------

@Preview(name = "Storm and Haven")
@Composable
private fun StormAndHavenPreview() = StarshipTheme { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.STORM_AND_HAVEN) }

@Preview(name = "Planets")
@Composable
private fun PlanetsPreview() = StarshipTheme { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.PLANETS) }

@Preview(name = "Shuttle")
@Composable
private fun ShuttlePreview() = StarshipTheme { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.SHUTTLE) }

@Preview(name = "Votes")
@Composable
private fun VotesPreview() = StarshipTheme { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.VOTES) }

@Preview(name = "Report")
@Composable
private fun ReportPreview() = StarshipTheme { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.REPORT) }

@Preview(name = "Storm holds")
@Composable
private fun StormHoldsPreview() = StarshipTheme { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.STORM_HOLDS) }

@Preview(name = "Light")
@Composable
private fun LightPreview() = StarshipTheme(darkTheme = false) { OnboardingIllustration(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f), scene = OnboardingScene.SHUTTLE) }
