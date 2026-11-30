package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.di

import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.OnboardingViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val onboardingPresentationModule = module {
    viewModelOf(::OnboardingViewModel)
}
