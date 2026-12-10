package com.pumpkincoding.starshipdispatch.core.presentation.sound

import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundPlayer
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundSettingsDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The platform's way of making a sound: SoundPool on Android, an <audio> element in the browser. */
fun interface SoundOutput {
    fun play(effect: SoundEffect)
}

/** Where each effect's file is, in this module's compose resources (made by tools/generate_sounds.py). */
internal val SoundEffect.resourcePath: String get() = "files/sfx/${name.lowercase()}.wav"

/**
 * The app's [SoundPlayer]: plays through [output] while the Settings switch is on. A player that fails is
 * ignored, since a missing sound must never stop the game.
 */
class GameSoundPlayer(
    private val output: SoundOutput,
    settings: SoundSettingsDataSource,
    scope: CoroutineScope,
) : SoundPlayer {

    private var enabled = true

    init {
        scope.launch { settings.observeEnabled().collect { enabled = it } }
    }

    override fun play(effect: SoundEffect) {
        if (!enabled) return
        try {
            output.play(effect)
        } catch (_: Throwable) {
            // No sound this time; the game goes on.
        }
    }
}
