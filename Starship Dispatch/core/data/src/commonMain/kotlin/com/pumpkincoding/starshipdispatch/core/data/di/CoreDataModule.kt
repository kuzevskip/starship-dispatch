package com.pumpkincoding.starshipdispatch.core.data.di

import com.pumpkincoding.starshipdispatch.core.data.content.BundledGameContentDataSource
import com.pumpkincoding.starshipdispatch.core.data.content.BundledMemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.data.crew.RunCrewDataSource
import com.pumpkincoding.starshipdispatch.core.data.game.DataStoreRunDataSource
import com.pumpkincoding.starshipdispatch.core.data.game.OfflineGameRepository
import com.pumpkincoding.starshipdispatch.core.data.game.SystemGameClock
import com.pumpkincoding.starshipdispatch.core.data.onboarding.DataStoreOnboardingStatusDataSource
import com.pumpkincoding.starshipdispatch.core.data.onboarding.DataStoreTipsDataSource
import com.pumpkincoding.starshipdispatch.core.data.sound.DataStoreSoundSettingsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.core.domain.game.RunLocalDataSource
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.OnboardingStatusDataSource
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.TipsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundSettingsDataSource
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Provides the DataStore<Preferences>, built with each platform's file path. */
expect val coreDataPlatformModule: Module

val coreDataModule = module {
    includes(coreDataPlatformModule)

    // The Crew screen shows the current run's crew (GDD v1.5 F37).
    singleOf(::RunCrewDataSource) { bind<CrewDataSource>() }
    // Lambda form: the constructor's default argument is the bundled file.
    single<MemoryLinesDataSource> { BundledMemoryLinesDataSource() }
    singleOf(::DataStoreOnboardingStatusDataSource) { bind<OnboardingStatusDataSource>() }
    singleOf(::DataStoreSoundSettingsDataSource) { bind<SoundSettingsDataSource>() }
    singleOf(::DataStoreTipsDataSource) { bind<TipsDataSource>() }

    // The game session on this device (GDD v1.5 4.5, F37).
    single<GameContentDataSource> { BundledGameContentDataSource() }
    singleOf(::DataStoreRunDataSource) { bind<RunLocalDataSource>() }
    single<GameClock> { SystemGameClock() }
    // Lambda form: GameSettings is optional (a debug build provides a faster time scale).
    single<GameRepository> {
        OfflineGameRepository(get(), get(), get(), get(), getOrNull<GameSettings>() ?: GameSettings())
    }
}
