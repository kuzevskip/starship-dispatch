package com.pumpkincoding.starshipdispatch.core.presentation.sound

import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides each platform's [SoundOutput]. */
expect val soundPlatformModule: Module

/** The app-wide [SoundPlayer]. Needs a SoundSettingsDataSource (from coreDataModule). */
val soundModule = module {
    includes(soundPlatformModule)
    single<SoundPlayer> { GameSoundPlayer(get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default)) }
}
