package com.pumpkincoding.starshipdispatch.core.presentation.sound

import org.koin.core.module.Module
import org.koin.dsl.module

// The desktop target runs tests and screenshot renders only: no sound.
actual val soundPlatformModule: Module = module {
    single<SoundOutput> { SoundOutput { } }
}
