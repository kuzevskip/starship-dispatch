package com.pumpkincoding.starshipdispatch.feature.sector.presentation.di

import com.pumpkincoding.starshipdispatch.feature.sector.presentation.DispatchViewModel
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.ScanViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val sectorPresentationModule = module {
    viewModelOf(::ScanViewModel)
    // Lambda form: the planet ID comes from the route, passed as a parameter.
    viewModel { (planetId: String) -> DispatchViewModel(planetId, get(), get(), get()) }
}
