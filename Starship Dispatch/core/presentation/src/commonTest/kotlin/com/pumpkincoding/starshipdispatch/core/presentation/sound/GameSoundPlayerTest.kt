package com.pumpkincoding.starshipdispatch.core.presentation.sound

import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundSettingsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeSoundSettings(on: Boolean) : SoundSettingsDataSource {
    val enabled = MutableStateFlow(on)
    override fun observeEnabled() = enabled
    override suspend fun setEnabled(enabled: Boolean): EmptyResult<DataError.Local> {
        this.enabled.value = enabled
        return Result.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameSoundPlayerTest {
    @Test
    fun playsWhileSoundIsOnAndStopsWhenItIsTurnedOff() = runTest(UnconfinedTestDispatcher()) {
        val played = mutableListOf<SoundEffect>()
        val settings = FakeSoundSettings(on = true)
        val player = GameSoundPlayer({ played += it }, settings, backgroundScope)
        player.play(SoundEffect.LAUNCH)
        settings.setEnabled(false)
        player.play(SoundEffect.JUMP)
        settings.setEnabled(true)
        player.play(SoundEffect.WIN)
        assertEquals(listOf(SoundEffect.LAUNCH, SoundEffect.WIN), played)
    }

    @Test
    fun aFailingOutputDoesNotThrow() = runTest(UnconfinedTestDispatcher()) {
        val player = GameSoundPlayer({ error("no audio device") }, FakeSoundSettings(on = true), backgroundScope)
        player.play(SoundEffect.CLICK)   // no exception reaches the game
    }

    @Test
    fun everyEffectHasItsOwnFile() {
        val paths = SoundEffect.entries.map { it.resourcePath }
        assertEquals(paths.size, paths.toSet().size)
        assertEquals("files/sfx/shuttle_home.wav", SoundEffect.SHUTTLE_HOME.resourcePath)
    }
}
