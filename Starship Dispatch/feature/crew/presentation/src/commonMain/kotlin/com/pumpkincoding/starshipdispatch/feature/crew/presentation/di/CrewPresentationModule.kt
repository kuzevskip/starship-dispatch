package com.pumpkincoding.starshipdispatch.feature.crew.presentation.di

import com.pumpkincoding.starshipdispatch.feature.crew.presentation.CrewViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val crewPresentationModule = module {
    viewModelOf(::CrewViewModel)
}
