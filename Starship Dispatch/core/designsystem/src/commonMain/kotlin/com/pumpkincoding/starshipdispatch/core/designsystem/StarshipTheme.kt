package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * The Starship Dispatch theme. `tertiary` is the amber accent, kept for what the player must notice: strong
 * memories that can change how a crew member acts (GDD 2.6, 2.3).
 */
private val DarkColors = darkColorScheme(
    primary = SignalBlue,
    onPrimary = Steel900,
    primaryContainer = SignalBlueContainer,
    onPrimaryContainer = Steel100,
    secondary = Steel300,
    onSecondary = Steel900,
    secondaryContainer = Steel700,
    onSecondaryContainer = Steel100,
    tertiary = Amber,
    onTertiary = Steel900,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberContainerLight,
    background = Steel900,
    onBackground = Steel100,
    surface = Steel850,
    onSurface = Steel100,
    surfaceVariant = Steel700,
    onSurfaceVariant = Steel300,
    surfaceContainer = Steel800,
    surfaceContainerHigh = Steel700,
    outline = Steel600,
    outlineVariant = Steel700,
    error = Rust,
)

private val LightColors = lightColorScheme(
    primary = SignalBlueDark,
    onPrimary = Steel50,
    primaryContainer = SignalBlueContainerLight,
    onPrimaryContainer = Steel900,
    secondary = Steel600,
    onSecondary = Steel50,
    secondaryContainer = Steel200,
    onSecondaryContainer = Steel900,
    tertiary = AmberDark,
    onTertiary = Steel50,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberContainer,
    background = Steel50,
    onBackground = Steel900,
    surface = Steel50,
    onSurface = Steel900,
    surfaceVariant = Steel100,
    onSurfaceVariant = Steel600,
    surfaceContainer = Steel100,
    surfaceContainerHigh = Steel200,
    outline = Steel400,
    outlineVariant = Steel200,
    error = RustDark,
)

/** Dark by default, whatever the device setting: the game's look. The light scheme exists for previews and contrast checks. */
@Composable
fun StarshipTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
