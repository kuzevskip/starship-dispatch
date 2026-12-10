package com.pumpkincoding.starshipdispatch.feature.bridge.presentation.di

import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.BridgeViewModel
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.ReportViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val bridgePresentationModule = module {
    // Lambda form: GameSettings is optional (a debug build provides a faster time scale).
    viewModel { BridgeViewModel(get(), get(), getOrNull<GameSettings>() ?: GameSettings(), sound = get()) }
    // Lambda form: the mission ID comes from the route, passed as a parameter.
    viewModel { (missionId: String) -> ReportViewModel(missionId, get(), get(), get()) }
}
