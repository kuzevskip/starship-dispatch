package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingGraphRoute

@Serializable
data object OnboardingRoute

/** [onFinished] leaves onboarding; the app decides where to (the Bridge, or back to Settings after a replay; GDD v1.5 2.2, 2.3). */
fun NavGraphBuilder.onboardingGraph(onFinished: () -> Unit) {
    navigation<OnboardingGraphRoute>(startDestination = OnboardingRoute) {
        composable<OnboardingRoute> {
            OnboardingRoot(onFinished = onFinished)
        }
    }
}
