package com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.WarpField
import com.pumpkincoding.starshipdispatch.core.designsystem.drawShip
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.JUMP_ANIMATION_MILLIS
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_jump_haven
import starshipdispatch.feature.bridge.presentation.generated.resources.bridge_jump_to

/** Sector 5 is Haven (GDD 2.10: the last jump leaves Sector 4). */
private const val HAVEN_SECTOR = 5

/** Where the stars come from and where the ship flies off to, as fractions of the screen. */
private val FOCUS = Offset(0.5f, 0.38f)

// The jump's timeline, in milliseconds (the jump sound follows it: tools/generate_sounds.py).
private const val CRUISE_MS = 600
private const val CHARGE_MS = 1300
private const val FLASH_IN_MS = 120
private const val FLASH_OUT_MS = 380
private const val FADE_OUT_MS = 300
private val ARRIVE_MS = (JUMP_ANIMATION_MILLIS - CRUISE_MS - CHARGE_MS - FLASH_IN_MS - FADE_OUT_MS).toInt()

/**
 * The jump (GDD 2.10), seen from behind Wayfarer. It cruises with the stars drifting past, then the engines flare and
 * it speeds away, shrinking towards the vanishing point as the stars become streaks; a flash; then the stars slow,
 * the ship comes back into view in the new sector, and its name appears. Covers the screen and swallows taps while
 * it plays; calls [onFinished] after [JUMP_ANIMATION_MILLIS].
 */
@Composable
internal fun JumpOverlay(
    toSector: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val speed = remember { Animatable(0.25f) }
    val shipScale = remember { Animatable(1f) }
    val shipTravel = remember { Animatable(0f) }   // 0 at its cruising spot, 1 at the vanishing point
    val thrust = remember { Animatable(0.35f) }
    val flash = remember { Animatable(0f) }
    val label = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(toSector) {
        coroutineScope {
            // Cruise.
            delay(CRUISE_MS.toLong())
            // Charge and leap: faster and faster, the ship pulling away into the distance.
            launch { speed.animateTo(9f, tween(CHARGE_MS, easing = FastOutLinearInEasing)) }
            launch { thrust.animateTo(1.8f, tween(CHARGE_MS, easing = FastOutLinearInEasing)) }
            launch { shipTravel.animateTo(1f, tween(CHARGE_MS, easing = FastOutLinearInEasing)) }
            shipScale.animateTo(0.04f, tween(CHARGE_MS, easing = FastOutLinearInEasing))
            // The flash.
            flash.animateTo(1f, tween(FLASH_IN_MS))
            launch { flash.animateTo(0f, tween(FLASH_OUT_MS, easing = LinearOutSlowInEasing)) }
            // Arrival: the stars slow, the ship comes back into view, the sector's name.
            launch { speed.animateTo(0.2f, tween(ARRIVE_MS, easing = LinearOutSlowInEasing)) }
            launch { thrust.animateTo(0.3f, tween(ARRIVE_MS, easing = LinearOutSlowInEasing)) }
            launch { shipTravel.animateTo(0.15f, tween(ARRIVE_MS, easing = FastOutSlowInEasing)) }
            launch { label.animateTo(1f, tween(500, delayMillis = 200)) }
            shipScale.animateTo(0.75f, tween(ARRIVE_MS, easing = FastOutSlowInEasing))
            fade.animateTo(0f, tween(FADE_OUT_MS, easing = LinearEasing))
        }
        finished()
    }
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(colors.background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        WarpField(speed = { speed.value }, focus = FOCUS)
        Canvas(Modifier.fillMaxSize()) {
            val cruise = Offset(size.width / 2, size.height * 0.62f)
            val focus = Offset(size.width * FOCUS.x, size.height * FOCUS.y)
            val t = shipTravel.value
            drawShip(
                center = cruise + (focus - cruise) * t,
                length = 64f * density * shipScale.value,
                hull = colors.onBackground,
                angleDegrees = -90f,
                flame = colors.tertiary,
                thrust = thrust.value,
            )
            drawRect(colors.onBackground, alpha = flash.value * 0.85f)
        }
        Text(
            text = if (toSector >= HAVEN_SECTOR) stringResource(Res.string.bridge_jump_haven) else stringResource(Res.string.bridge_jump_to, toSector),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.tertiary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    alpha = label.value
                    translationY = -120.dp.toPx() + (1f - label.value) * 16.dp.toPx()
                },
        )
    }
}

@Preview(name = "Jump to Sector 3")
@Composable
private fun JumpPreview() = StarshipTheme { JumpOverlay(toSector = 3, onFinished = {}) }

@Preview(name = "Jump to Haven")
@Composable
private fun JumpHavenPreview() = StarshipTheme { JumpOverlay(toSector = 5, onFinished = {}) }
