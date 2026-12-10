package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Where the spotlight tips (GDD v1.5 2.2) can point: elements tag themselves with [coachMarkTarget], and the
 * overlay reads their bounds. One per app, provided by [LocalCoachMarks].
 */
@Stable
class CoachMarkState {
    internal val targets = mutableStateMapOf<String, Rect>()

    /** Whether an element with this key is on screen now. */
    fun has(key: String): Boolean = targets[key]?.let { it.width > 0f && it.height > 0f } == true
}

/** The app's [CoachMarkState]; screens shown outside the app (previews) get one that nothing reads. */
val LocalCoachMarks = staticCompositionLocalOf { CoachMarkState() }

/** Marks this element as a spotlight target named [key] (keys are in [CoachTargets]). */
fun Modifier.coachMarkTarget(key: String): Modifier = composed {
    val state = LocalCoachMarks.current
    DisposableEffect(state, key) { onDispose { state.targets.remove(key) } }
    onGloballyPositioned { state.targets[key] = it.boundsInWindow() }
}

/** The element keys the tips point at, shared by the screens that tag them and the app that defines the tips. */
object CoachTargets {
    const val BRIDGE_STORM = "bridge.storm"
    const val BRIDGE_FUEL = "bridge.fuel"
    const val BRIDGE_ORE = "bridge.ore"
    const val BRIDGE_NEXT = "bridge.next"
    const val BRIDGE_ACTIONS = "bridge.actions"
    const val NAV_BAR = "nav.bar"
    const val SCAN_PLANET = "scan.planet"
    const val SCAN_DEEP = "scan.deep"
    const val DISPATCH_CREW = "dispatch.crew"
    const val DISPATCH_ORDERS = "dispatch.orders"
    const val DISPATCH_LAUNCH = "dispatch.launch"
    const val REPORT_HAZARD = "report.hazard"
    const val REPORT_FILE = "report.file"
    const val CREW_CARD = "crew.card"
}

/** One tip: the element it points at ([target], or none for a centred card) and what it says. */
data class CoachStep(val target: String?, val title: String, val text: String)

/**
 * The spotlight: the screen dims except a lit outline round the current step's element, with a card saying what it
 * is and **Next** (or **Got it** on the last step) and **Skip tips**. It covers the whole screen and swallows taps,
 * so nothing behind it is pressed by mistake.
 */
@Composable
fun CoachMarkOverlay(
    steps: List<CoachStep>,
    stepIndex: Int,
    nextLabel: String,
    doneLabel: String,
    skipLabel: String,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val step = steps.getOrNull(stepIndex) ?: return
    val state = LocalCoachMarks.current
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val target: Rect? = step.target?.let { key -> state.targets[key]?.translate(-origin) }
    val appear = remember(stepIndex) { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(stepIndex) { appear.animateTo(1f, tween(250)) }
    val pulse = rememberInfiniteTransition(label = "coach-pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "coach-pulse-phase",
    )
    val scrim = colors.scrim
    val accent = colors.tertiary
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        val pad = with(density) { 6.dp.toPx() }
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(scrim, alpha = 0.72f * appear.value)
            if (target != null) {
                val hole = target.inflate(pad)
                val radius = CornerRadius(12.dp.toPx())
                drawRoundRect(Color.Transparent, hole.topLeft, hole.size, radius, blendMode = BlendMode.Clear)
                drawRoundRect(accent, hole.topLeft, hole.size, radius, style = Stroke(2.dp.toPx()), alpha = appear.value)
                val grow = pulse.value * 10.dp.toPx()
                val ring = hole.inflate(grow)
                drawRoundRect(
                    accent,
                    ring.topLeft,
                    ring.size,
                    CornerRadius(12.dp.toPx() + grow),
                    style = Stroke(2.dp.toPx()),
                    alpha = (1f - pulse.value) * 0.6f * appear.value,
                )
            }
        }
        val heightPx = with(density) { maxHeight.toPx() }
        val gap = with(density) { 16.dp.toPx() }
        // The card goes below an element in the top half of the screen, above one in the bottom half.
        val below = target == null || target.center.y < heightPx / 2
        var cardHeight by remember(stepIndex) { mutableStateOf(0) }
        val y = when {
            target == null -> (heightPx - cardHeight) / 2
            below -> target.bottom + pad + gap
            else -> target.top - pad - gap - cardHeight
        }.coerceIn(gap, (heightPx - cardHeight - gap).coerceAtLeast(gap))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .wrapContentHeight()
                .onGloballyPositioned { cardHeight = it.size.height }
                .offset { IntOffset(0, y.roundToInt()) }
                .graphicsLayer { alpha = appear.value },
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(step.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = accent)
                Text(step.text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(
                        "${stepIndex + 1} / ${steps.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    if (stepIndex < steps.lastIndex) {
                        TextButton(onClick = onSkip) { Text(skipLabel) }
                    }
                    Button(
                        onClick = onNext,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = colors.onTertiary),
                    ) {
                        Text(if (stepIndex < steps.lastIndex) nextLabel else doneLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

private val previewSteps = listOf(
    CoachStep(null, "The Bridge", "Your ship at a glance."),
    CoachStep("preview", "The storm", "It closes in only while a shuttle is out."),
)

@Preview(name = "Coach mark, centred")
@Composable
private fun CoachCentredPreview() = StarshipTheme {
    Box(Modifier.fillMaxSize()) { CoachMarkOverlay(previewSteps, 0, "Next", "Got it", "Skip tips", {}, {}) }
}

@Preview(name = "Coach mark, last step")
@Composable
private fun CoachLastPreview() = StarshipTheme {
    Box(Modifier.fillMaxSize()) { CoachMarkOverlay(previewSteps, 1, "Next", "Got it", "Skip tips", {}, {}) }
}
