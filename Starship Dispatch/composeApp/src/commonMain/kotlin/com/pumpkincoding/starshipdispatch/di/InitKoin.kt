package com.pumpkincoding.starshipdispatch.di

import com.pumpkincoding.starshipdispatch.core.data.di.coreDataModule
import com.pumpkincoding.starshipdispatch.core.presentation.sound.soundModule
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.di.bridgePresentationModule
import com.pumpkincoding.starshipdispatch.feature.settings.presentation.di.settingsPresentationModule
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.di.crewPresentationModule
import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.di.onboardingPresentationModule
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.di.sectorPresentationModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/** Starts Koin. Called once per platform: the Android Application class and the iOS app's init. */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(
            coreDataModule,
            soundModule,
            appModule,
            bridgePresentationModule,
            settingsPresentationModule,
            sectorPresentationModule,
            onboardingPresentationModule,
            crewPresentationModule,
        )
    }
}
