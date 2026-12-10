package com.pumpkincoding.starshipdispatch.core.presentation.sound

import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundEffect
import org.koin.core.module.Module
import org.koin.dsl.module
import starshipdispatch.core.presentation.generated.resources.Res

actual val soundPlatformModule: Module = module {
    single<SoundOutput> { AudioElementOutput() }
}

// Res.getUri glues the page's address to the resource path, which breaks when the page is ".../index.html" (as on
// itch.io). Resolve the "composeResources/..." part against the page's base URL instead.
private fun resolve(path: String): String = js("new URL(path, document.baseURI).href")

private fun resourceUrl(effect: SoundEffect): String {
    val uri = Res.getUri(effect.resourcePath)
    val at = uri.indexOf("composeResources/")
    return if (at >= 0) resolve(uri.substring(at)) else uri
}

private fun newAudio(url: String): JsAny = js("{ var a = new Audio(url); a.preload = 'auto'; return a; }")

// play() returns a promise that rejects when the browser hasn't allowed sound yet (no tap so far): ignore it.
private fun playAudio(audio: JsAny): Unit = js("{ audio.currentTime = 0; var p = audio.play(); if (p) p.catch(function () {}); }")

/** One preloaded <audio> element per effect, played from the start each time. */
private class AudioElementOutput : SoundOutput {
    private val audio: Map<SoundEffect, JsAny> = SoundEffect.entries.associateWith { newAudio(resourceUrl(it)) }

    override fun play(effect: SoundEffect) {
        audio[effect]?.let(::playAudio)
    }
}
