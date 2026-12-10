package com.pumpkincoding.starshipdispatch.core.presentation.sound

import org.koin.core.module.Module
import org.koin.dsl.module

// iOS has no player yet (it can't be built or heard from the Linux sandbox): the game is silent there.
actual val soundPlatformModule: Module = module {
    single<SoundOutput> { SoundOutput { } }
}
