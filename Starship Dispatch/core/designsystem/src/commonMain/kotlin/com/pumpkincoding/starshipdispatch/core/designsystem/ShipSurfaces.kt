package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * What the screens sit on: deep space with a faint nebula and slowly twinkling stars, in the theme's background
 * colour. Drawn once behind the whole app; the screens themselves are transparent.
 */
@Composable
fun SpaceBackdrop(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxSize()
            .background(colors.background)
            .drawWithCache {
                val blue = Brush.radialGradient(
                    listOf(colors.primary.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.2f),
                    radius = size.maxDimension * 0.6f,
                )
                val amber = Brush.radialGradient(
                    listOf(colors.tertiary.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(size.width * 0.95f, size.height * 0.75f),
                    radius = size.maxDimension * 0.55f,
                )
                val rust = Brush.radialGradient(
                    listOf(colors.error.copy(alpha = 0.04f), Color.Transparent),
                    center = Offset(size.width * 0.4f, size.height * 1.05f),
                    radius = size.maxDimension * 0.5f,
                )
                onDrawBehind {
                    drawRect(blue)
                    drawRect(amber)
                    drawRect(rust)
                }
            },
    ) {
        Starfield(Modifier.fillMaxSize(), starCount = 90, seed = 3)
    }
}

/**
 * A worn console panel behind a card: brushed-metal shading in [tint] (slightly see-through, so space shows), a lit
 * top edge, a dark bottom edge and four small bolts. Use it on a Card whose own container colour is transparent.
 */
fun Modifier.metalPanel(tint: Color, shape: Shape = RoundedCornerShape(12.dp), bolts: Boolean = true): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        val light = lerp(tint, Color.White, 0.06f)
        val dark = lerp(tint, Color.Black, 0.22f)
        val body = Brush.verticalGradient(listOf(light, tint, dark))
        // Faint horizontal brush strokes, fixed per panel size so they don't flicker.
        val random = Random(size.width.toInt() * 31 + size.height.toInt())
        val strokes = List(14) { random.nextFloat() to random.nextFloat() }
        val edge = 1.dp.toPx()
        val boltRadius = 2.dp.toPx()
        val inset = 9.dp.toPx()
        onDrawWithContent {
            clipPath(path) {
                drawRect(body, alpha = 0.93f)
                strokes.forEach { (y, a) ->
                    drawRect(
                        Color.White,
                        topLeft = Offset(0f, y * size.height),
                        size = Size(size.width, edge * 0.6f),
                        alpha = 0.012f + a * 0.02f,
                    )
                }
                drawRect(Color.White, size = Size(size.width, edge), alpha = 0.10f)
                drawRect(Color.Black, topLeft = Offset(0f, size.height - edge), size = Size(size.width, edge), alpha = 0.35f)
            }
            drawPath(path, Color.White, alpha = 0.06f, style = Stroke(edge))
            drawContent()
            if (bolts && size.width > inset * 6 && size.height > inset * 4) {
                listOf(
                    Offset(inset, inset), Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset),
                ).forEach { c ->
                    drawCircle(Color.Black, boltRadius, c, alpha = 0.35f)
                    drawCircle(lerp(tint, Color.White, 0.25f), boltRadius * 0.7f, c - Offset(0.3f, 0.3f), alpha = 0.8f)
                }
            }
        }
    }

/** A planet's surface, from its first hazard (Scan cards): rock fractures, burrows, haze bands, or a glint of salvage. */
enum class PlanetSurface { CRACKED, BURROWED, HAZY, GLINTING }

/**
 * A small drawn planet: [color] for its resource, bigger with [danger] (1–5), with a lit side, a shadowed side and
 * the [surface] its hazard suggests. Decorative.
 */
@Composable
fun PlanetGlyph(color: Color, danger: Int, surface: PlanetSurface, modifier: Modifier = Modifier, seed: Int = 0) {
    val glow = MaterialTheme.colorScheme.tertiary
    val shadow = MaterialTheme.colorScheme.background
    Canvas(modifier) {
        val r = size.minDimension / 2f * (0.55f + 0.09f * danger.coerceIn(1, 5))
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(color.copy(alpha = 0.18f), r * 1.25f, c)
        drawCircle(
            Brush.radialGradient(listOf(lerp(color, Color.White, 0.35f), color, lerp(color, Color.Black, 0.55f)), c - Offset(r * 0.4f, r * 0.4f), r * 1.6f),
            r,
            c,
        )
        val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
        clipPath(clip) { drawSurface(surface, c, r, color, glow, seed) }
        // The night side.
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, shadow.copy(alpha = 0.7f)), c - Offset(r * 0.5f, r * 0.5f), r * 2.1f), r, c)
        if (danger >= 4) {
            // Big, dangerous worlds get a ring.
            drawOval(
                color.copy(alpha = 0.5f),
                topLeft = Offset(c.x - r * 1.5f, c.y - r * 0.35f),
                size = Size(r * 3f, r * 0.7f),
                style = Stroke(1.5f * density),
            )
        }
    }
}

private fun DrawScope.drawSurface(surface: PlanetSurface, c: Offset, r: Float, color: Color, glow: Color, seed: Int) {
    val random = Random(seed + surface.ordinal * 101)
    val dark = lerp(color, Color.Black, 0.45f)
    when (surface) {
        PlanetSurface.CRACKED -> repeat(4) {
            val a = random.nextFloat() * 2 * PI.toFloat()
            var p = c + Offset(cos(a), sin(a)) * r * random.nextFloat() * 0.6f
            repeat(3) {
                val b = a + (random.nextFloat() - 0.5f) * 1.4f
                val q = p + Offset(cos(b), sin(b)) * r * 0.35f
                drawLine(dark, p, q, strokeWidth = 1.2f * density)
                p = q
            }
        }
        PlanetSurface.BURROWED -> repeat(6) {
            val p = c + Offset(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f) * r * 1.5f
            drawCircle(dark, r * (0.07f + random.nextFloat() * 0.08f), p)
        }
        PlanetSurface.HAZY -> repeat(4) { i ->
            val y = c.y - r + (i + 0.6f) * r * 0.48f
            drawRect(lerp(color, Color.White, 0.3f), Offset(c.x - r, y), Size(r * 2, r * 0.12f), alpha = 0.35f)
        }
        PlanetSurface.GLINTING -> {
            val p = c + Offset(r * 0.25f, -r * 0.2f)
            drawLine(glow, p - Offset(r * 0.28f, 0f), p + Offset(r * 0.28f, 0f), strokeWidth = 1.2f * density)
            drawLine(glow, p - Offset(0f, r * 0.28f), p + Offset(0f, r * 0.28f), strokeWidth = 1.2f * density)
            drawCircle(glow, r * 0.06f, p)
        }
    }
}

/** The faint pattern behind a hazard's header in the Mission Report, by its category. */
enum class HazardPattern { ROCK, CLAWS, RADIATION, CRATE }

/** Draws [pattern] across this element in [color], faintly. Decorative. */
fun Modifier.hazardPattern(pattern: HazardPattern, color: Color): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val stroke = 1.5.dp.toPx()
    onDrawBehind {
        when (pattern) {
            HazardPattern.ROCK -> {
                // Fracture lines across the banner.
                var x = -h
                while (x < w) {
                    drawLine(color, Offset(x, h), Offset(x + h * 0.6f, h * 0.45f), stroke, alpha = 0.18f)
                    drawLine(color, Offset(x + h * 0.6f, h * 0.45f), Offset(x + h * 1.1f, 0f), stroke, alpha = 0.18f)
                    x += h * 1.3f
                }
            }
            HazardPattern.CLAWS -> {
                var x = w * 0.72f
                while (x < w) {
                    for (i in 0 until 3) {
                        val dx = x + i * 7.dp.toPx()
                        drawLine(color, Offset(dx, h * 0.15f), Offset(dx + h * 0.35f, h * 0.85f), stroke * 1.4f, alpha = 0.25f)
                    }
                    x += h * 1.6f
                }
            }
            HazardPattern.RADIATION -> {
                val c = Offset(w * 0.9f, h * 0.5f)
                for (i in 1..6) {
                    drawCircle(color, h * 0.35f * i, c, alpha = 0.25f - i * 0.03f, style = Stroke(stroke))
                }
            }
            HazardPattern.CRATE -> {
                val s = h * 0.55f
                var x = w * 0.74f
                while (x < w) {
                    drawRect(color, Offset(x, (h - s) / 2), Size(s, s), alpha = 0.2f, style = Stroke(stroke))
                    drawLine(color, Offset(x, (h - s) / 2), Offset(x + s, (h + s) / 2), stroke, alpha = 0.2f)
                    x += s * 1.6f
                }
            }
        }
    }
}

/**
 * A card seen from orbit over its planet: the planet's horizon curves across the bottom in [color], with a lit rim,
 * a faint glow above it and the [surface] its hazard suggests. Clipped to [shape]; drawn under the content.
 */
fun Modifier.planetHorizon(
    color: Color,
    surface: PlanetSurface,
    shape: Shape = RoundedCornerShape(12.dp),
    seed: Int = 0,
): Modifier = drawWithCache {
    val clip = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val radius = size.width * 1.1f
    // The horizon's highest point sits low on the right, under the text, so it never crosses a line of it.
    val centre = Offset(size.width * 0.78f, size.height * 0.9f + radius)
    val ground = Brush.verticalGradient(
        listOf(lerp(color, Color.Black, 0.35f), lerp(color, Color.Black, 0.75f)),
        startY = centre.y - radius,
        endY = size.height,
    )
    val glow = Brush.verticalGradient(
        listOf(Color.Transparent, color.copy(alpha = 0.22f)),
        startY = size.height * 0.25f,
        endY = centre.y - radius,
    )
    val haze = Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = 0.10f)))
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(centre, radius)) }
    onDrawBehind {
        clipPath(clip) {
            drawRect(haze)
            drawRect(glow)
            drawPath(disc, ground, alpha = 0.55f)
            clipPath(disc) { drawSurface(surface, Offset(size.width * 0.7f, centre.y - radius + size.height * 0.12f), size.height * 0.45f, color, color, seed) }
            drawCircle(lerp(color, Color.White, 0.3f), radius, centre, alpha = 0.35f, style = Stroke(1.dp.toPx()))
        }
    }
}

/** The pattern of a crew member's class, behind their card: flight lines, armour plates, a blueprint, a heartbeat. */
enum class ClassPattern { PILOT, SOLDIER, ENGINEER, MEDIC }

/** Draws [pattern] faintly over the right of the card in [tint], fading in from the left; clipped to [shape]. */
fun Modifier.classPattern(pattern: ClassPattern, tint: Color, shape: Shape = RoundedCornerShape(12.dp)): Modifier =
    drawWithCache {
        val clip = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        val wash = Brush.horizontalGradient(listOf(Color.Transparent, tint.copy(alpha = 0.16f)), startX = w * 0.3f, endX = w)
        val fade = Brush.horizontalGradient(listOf(Color.Transparent, tint), startX = w * 0.45f, endX = w)
        onDrawBehind {
            clipPath(clip) {
                drawRect(wash)
                when (pattern) {
                    ClassPattern.PILOT -> {
                        // Flight lines sweeping up and right.
                        for (i in 0 until 7) {
                            val y = h * (0.15f + i * 0.13f)
                            drawLine(fade, Offset(w * 0.45f, y + h * 0.3f), Offset(w, y - h * 0.15f), stroke, alpha = 0.35f)
                        }
                    }
                    ClassPattern.SOLDIER -> {
                        // Overlapping armour plates (hexagons).
                        val r = h * 0.2f
                        var row = 0
                        var y = r * 0.6f
                        while (y < h + r) {
                            var x = w * 0.55f + (if (row % 2 == 0) 0f else r * 0.87f)
                            while (x < w + r) {
                                val hex = Path().apply {
                                    for (k in 0..5) {
                                        val a = (PI / 3 * k + PI / 6).toFloat()
                                        val p = Offset(x + r * cos(a), y + r * sin(a))
                                        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                                    }
                                    close()
                                }
                                drawPath(hex, tint, alpha = 0.25f * ((x - w * 0.5f) / (w * 0.5f)).coerceIn(0f, 1f), style = Stroke(stroke))
                                x += r * 1.74f
                            }
                            y += r * 1.5f
                            row++
                        }
                    }
                    ClassPattern.ENGINEER -> {
                        // A blueprint grid and a cog.
                        val step = 12.dp.toPx()
                        var x = w * 0.5f
                        while (x < w) {
                            drawLine(tint, Offset(x, 0f), Offset(x, h), 1f, alpha = 0.12f * ((x - w * 0.5f) / (w * 0.5f)))
                            x += step
                        }
                        var y = 0f
                        while (y < h) {
                            drawLine(fade, Offset(w * 0.5f, y), Offset(w, y), 1f, alpha = 0.12f)
                            y += step
                        }
                        val c = Offset(w * 0.86f, h * 0.5f)
                        val r = h * 0.3f
                        drawCircle(tint, r, c, alpha = 0.3f, style = Stroke(stroke))
                        drawCircle(tint, r * 0.4f, c, alpha = 0.3f, style = Stroke(stroke))
                        for (k in 0 until 8) {
                            val a = (PI / 4 * k).toFloat()
                            drawLine(tint, c + Offset(cos(a), sin(a)) * r, c + Offset(cos(a), sin(a)) * (r * 1.25f), stroke * 2, alpha = 0.3f)
                        }
                    }
                    ClassPattern.MEDIC -> {
                        // A heartbeat line and a cross.
                        val y = h * 0.55f
                        val beat = Path().apply {
                            moveTo(w * 0.45f, y)
                            lineTo(w * 0.62f, y)
                            lineTo(w * 0.66f, y - h * 0.3f)
                            lineTo(w * 0.70f, y + h * 0.25f)
                            lineTo(w * 0.74f, y)
                            lineTo(w, y)
                        }
                        drawPath(beat, fade, alpha = 0.45f, style = Stroke(stroke))
                        val c = Offset(w * 0.88f, h * 0.3f)
                        val arm = h * 0.12f
                        drawRect(tint, Offset(c.x - arm * 0.35f, c.y - arm), Size(arm * 0.7f, arm * 2), alpha = 0.3f)
                        drawRect(tint, Offset(c.x - arm, c.y - arm * 0.35f), Size(arm * 2, arm * 0.7f), alpha = 0.3f)
                    }
                }
            }
        }
    }

// --- Previews -----------------------------------------------------------------------------------

@Preview(name = "Space backdrop", heightDp = 600)
@Composable
private fun SpacePreview() = StarshipTheme { SpaceBackdrop() }

@Preview(name = "Metal panel")
@Composable
private fun PanelPreview() = StarshipTheme {
    Box(Modifier.padding(16.dp).fillMaxWidth().height(100.dp).metalPanel(MaterialTheme.colorScheme.surfaceContainer)) {
        Text("Panel", Modifier.padding(20.dp))
    }
}

@Preview(name = "Planets")
@Composable
private fun PlanetsPreview() = StarshipTheme {
    Row(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        PlanetSurface.entries.forEachIndexed { i, s ->
            PlanetGlyph(if (i % 2 == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary, i + 2, s, Modifier.size(64.dp))
        }
    }
}

@Preview(name = "Hazard patterns")
@Composable
private fun PatternsPreview() = StarshipTheme {
    Column(Modifier.background(MaterialTheme.colorScheme.background)) {
        HazardPattern.entries.forEach {
            Box(Modifier.fillMaxWidth().height(40.dp).padding(2.dp).hazardPattern(it, MaterialTheme.colorScheme.tertiary))
        }
    }
}

@Preview(name = "Planet horizon and class patterns")
@Composable
private fun CardBackgroundsPreview() = StarshipTheme {
    Column(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        Box(Modifier.fillMaxWidth().height(80.dp).metalPanel(MaterialTheme.colorScheme.surfaceContainer).planetHorizon(MaterialTheme.colorScheme.tertiary, PlanetSurface.CRACKED))
        ClassPattern.entries.forEach {
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(70.dp).metalPanel(MaterialTheme.colorScheme.surfaceContainer).classPattern(it, MaterialTheme.colorScheme.primary))
        }
    }
}
