package com.pumpkincoding.starshipdispatch.core.presentation.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import starshipdispatch.core.presentation.generated.resources.Res
import java.io.File
import java.util.concurrent.ConcurrentHashMap

actual val soundPlatformModule: Module = module {
    single<SoundOutput> { SoundPoolOutput(androidContext()) }
}

/**
 * SoundPool, loaded once in the background: each WAV is copied from the app's resources into the cache folder,
 * since SoundPool reads files, not byte arrays. A sound asked for before it has loaded is skipped.
 */
private class SoundPoolOutput(context: Context) : SoundOutput {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = ConcurrentHashMap<SoundEffect, Int>()

    init {
        val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            SoundEffect.entries.forEach { effect ->
                runCatching {
                    val file = File(dir, effect.resourcePath.substringAfterLast('/'))
                    file.writeBytes(Res.readBytes(effect.resourcePath))
                    ids[effect] = pool.load(file.path, 1)
                }
            }
        }
    }

    override fun play(effect: SoundEffect) {
        val id = ids[effect] ?: return
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }
}
