package com.pumpkincoding.starshipdispatch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.di.initKoin
import kotlinx.browser.document
import org.koin.dsl.module

/**
 * The web build's ship time runs 60× faster, like Android debug builds: a 10-minute mission takes 10 seconds, so a
 * visitor can play a whole sector in one sitting.
 */
private const val WEB_TIME_SCALE = 60L

/** The game is laid out for a phone; on a wide screen it stays a phone-width column in the middle. */
private val MAX_WIDTH = 480.dp

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin { modules(module { single { GameSettings(timeScale = WEB_TIME_SCALE) } }) }
    // index.html shows a loading line while the game downloads; the game draws its own splash from here.
    document.getElementById("loading")?.remove()
    ComposeViewport(document.body!!) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0C0E)), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.fillMaxHeight().widthIn(max = MAX_WIDTH).fillMaxWidth()) { App() }
        }
    }
}
