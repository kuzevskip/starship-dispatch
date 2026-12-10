package com.pumpkincoding.starshipdispatch

import com.pumpkincoding.starshipdispatch.core.designsystem.SpaceBackdrop
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.composeapp.generated.resources.Res
import starshipdispatch.composeapp.generated.resources.app_title

/**
 * The splash (GDD v1.5 2.2, 2.3): the title mark with STARSHIP DISPATCH under it, on steel grey. The mark is
 * drawn at the Android system splash's icon size (288dp for the 108-unit grid), so when the system splash hands
 * over, the mark stays put and the name appears under it.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SpaceBackdrop()
        Image(
            painter = StarshipIcons.TitleMark,
            contentDescription = null,   // the name below says it
            modifier = Modifier.size(288.dp).align(Alignment.Center),
        )
        Text(
            text = stringResource(Res.string.app_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 4.sp,
            color = MaterialTheme.colorScheme.onBackground,
            // Just under the mark, which ends at 78/108 of the 288dp box (about 64dp below its centre).
            modifier = Modifier.align(Alignment.Center).offset(y = 92.dp),
        )
    }
}

@Preview(name = "Splash")
@Composable
private fun SplashScreenPreview() = StarshipTheme { SplashScreen() }

@Preview(name = "Splash, small", widthDp = 320, heightDp = 480)
@Composable
private fun SplashScreenSmallPreview() = StarshipTheme { SplashScreen() }
