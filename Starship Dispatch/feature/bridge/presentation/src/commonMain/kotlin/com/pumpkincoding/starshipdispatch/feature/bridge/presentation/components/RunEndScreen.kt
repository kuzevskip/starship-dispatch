package com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.Starfield
import com.pumpkincoding.starshipdispatch.core.designsystem.drawShip
import com.pumpkincoding.starshipdispatch.core.domain.rules.LossCause
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.RunEndUi
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.minutes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_crew_log
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_crew_log_empty
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_lost_crew
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_lost_storm
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_new_run
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_run_time
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_won
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class Ending { HAVEN, STORM, CREW_LOST }

private val RunEndUi.ending: Ending
    get() = when {
        won -> Ending.HAVEN
        lossCause == LossCause.STORM -> Ending.STORM
        else -> Ending.CREW_LOST
    }

/**
 * How the run ended (GDD 2.13), full screen: a picture of the ending over the stars (Haven ahead; the storm
 * closing over Wayfarer; Wayfarer drifting with nobody aboard), the outcome, ship time and crew for a win, the
 * Crew Log, and New run. It fades and rises in.
 */
@Composable
internal fun RunEndScreen(
    end: RunEndUi,
    onNewRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val enter = remember { Animatable(0f) }
    val picture = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { picture.animateTo(1f, tween(1400)) }
        enter.animateTo(1f, tween(700, delayMillis = 500))
    }
    val ending = end.ending
    val accent = if (end.won) colors.tertiary else colors.error
    Box(modifier.fillMaxSize().background(colors.background)) {
        Starfield(Modifier.graphicsLayer { alpha = picture.value })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EndingPicture(
                ending = ending,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .graphicsLayer {
                        alpha = picture.value
                        scaleX = 0.92f + 0.08f * picture.value
                        scaleY = 0.92f + 0.08f * picture.value
                    },
            )
            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 24.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    stringResource(
                        when (ending) {
                            Ending.HAVEN -> Res.string.bridge_won
                            Ending.STORM -> Res.string.bridge_lost_storm
                            Ending.CREW_LOST -> Res.string.bridge_lost_crew
                        },
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                if (end.won) {
                    Text(
                        stringResource(Res.string.bridge_run_time, minutes(end.shipMinutes), end.crewAlive, end.crewLost),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer.copy(alpha = 0.92f)),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.bridge_crew_log), style = MaterialTheme.typography.labelLarge, color = accent)
                        end.crewLog.forEach { (name, line) ->
                            Text(
                                // The line already reads "<Name>: <text>" (GDD 2.13, RunEnd.CrewLogEntry).
                                line ?: stringResource(Res.string.bridge_crew_log_empty, name),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                Button(
                    onClick = onNewRun,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                ) {
                    Text(stringResource(Res.string.bridge_new_run), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** The ending's picture, animated. */
@Composable
private fun EndingPicture(ending: Ending, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val time = rememberInfiniteTransition(label = "ending").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "ending-time",
    )
    val hull = colors.onBackground
    val amber = colors.tertiary
    val rust = colors.error
    val blue = colors.primary
    val dim = colors.outline
    val space = colors.background
    Canvas(modifier.clipToBounds()) {
        val t = time.value
        when (ending) {
            Ending.HAVEN -> drawHaven(t, planet = blue, glow = amber, hull = hull, space = space)
            Ending.STORM -> drawStorm(t, storm = rust, edge = amber, hull = hull)
            Ending.CREW_LOST -> drawDrifting(t, hull = dim, light = rust)
        }
    }
}

/** Haven: a large world rising at the bottom, lit amber at its rim, with Wayfarer flying in toward it. */
private fun DrawScope.drawHaven(t: Float, planet: Color, glow: Color, hull: Color, space: Color) {
    val r = size.width * 0.62f
    val c = Offset(size.width / 2, size.height + r * 0.45f)
    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.45f), Color.Transparent), c, r * 1.35f), r * 1.35f, c)
    drawCircle(Brush.verticalGradient(listOf(planet, planet.copy(alpha = 0.35f)), startY = c.y - r, endY = c.y + r * 0.2f), r, c)
    drawCircle(glow.copy(alpha = 0.8f), r, c, style = Stroke(2.5f * density))
    // The planet fades into space at the bottom, so the picture has no hard edge above the title.
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, space), startY = size.height * 0.7f, endY = size.height))
    // A thin moon.
    drawCircle(hull.copy(alpha = 0.55f), size.width * 0.03f, Offset(size.width * 0.82f, size.height * 0.2f))
    // Wayfarer, bobbing slightly as it descends toward the planet.
    val bob = sin(t * 2 * PI.toFloat() * 3) * size.height * 0.012f
    drawShip(
        center = Offset(size.width * 0.5f, size.height * 0.36f + bob),
        length = size.width * 0.16f,
        hull = hull,
        angleDegrees = 90f,
        flame = glow,
        thrust = 0.5f,
    )
}

/** The storm: rust and amber bands wheeling round Wayfarer, closing in. */
private fun DrawScope.drawStorm(t: Float, storm: Color, edge: Color, hull: Color) {
    val c = Offset(size.width / 2, size.height / 2)
    val maxR = size.minDimension * 0.47f
    for (i in 0 until 7) {
        val frac = i / 7f
        val r = maxR * (1f - frac * 0.75f)
        val spin = (t * 360f * (if (i % 2 == 0) 1f else -1.4f)) + i * 47f
        rotate(spin, c) {
            drawArc(
                color = if (i % 3 == 0) edge else storm,
                startAngle = 0f,
                sweepAngle = 200f + 40f * sin(t * 2 * PI.toFloat() + i),
                useCenter = false,
                topLeft = Offset(c.x - r, c.y - r),
                size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                alpha = 0.25f + 0.5f * frac,
                style = Stroke(width = (6f + 10f * frac) * density),
            )
        }
    }
    // Lightning, now and then.
    val strike = (t * 9f) % 1f
    if (strike < 0.06f) {
        val a = t * 2 * PI.toFloat() * 3
        val from = c + Offset(cos(a), sin(a)) * maxR
        val mid = c + Offset(cos(a + 0.3f), sin(a + 0.3f)) * maxR * 0.55f
        drawLine(edge, from, mid, strokeWidth = 2.5f * density)
        drawLine(edge, mid, c + Offset(cos(a - 0.2f), sin(a - 0.2f)) * maxR * 0.25f, strokeWidth = 2f * density)
    }
    drawShip(c, size.minDimension * 0.15f, hull, angleDegrees = -90f + sin(t * 2 * PI.toFloat() * 5) * 6f)
}

/** Nobody aboard: Wayfarer turning slowly, engines dark, one warning light blinking. */
private fun DrawScope.drawDrifting(t: Float, hull: Color, light: Color) {
    val c = Offset(size.width / 2, size.height / 2)
    val angle = t * 360f
    drawShip(c, size.minDimension * 0.3f, hull, angleDegrees = angle)
    if ((t * 24f) % 1f < 0.5f) {
        val a = angle * PI.toFloat() / 180f
        drawCircle(light, 3.5f * density, c + Offset(cos(a), sin(a)) * size.minDimension * 0.06f)
    }
}

// --- Previews -----------------------------------------------------------------------------------

private val sampleLog = listOf("Okafor" to "Okafor: lost Reyes at the swarm nest after pushing deeper.", "Lin" to null)

@Preview(name = "Won", heightDp = 800)
@Composable
private fun WonPreview() = StarshipTheme { RunEndScreen(RunEndUi(true, null, 1270, 3, 1, sampleLog), {}) }

@Preview(name = "Lost to the storm", heightDp = 800)
@Composable
private fun StormPreview() = StarshipTheme { RunEndScreen(RunEndUi(false, LossCause.STORM, 0, 4, 0, sampleLog), {}) }

@Preview(name = "Crew lost", heightDp = 800)
@Composable
private fun CrewLostPreview() = StarshipTheme { RunEndScreen(RunEndUi(false, LossCause.CREW_LOST, 0, 4, 0, sampleLog), {}) }
