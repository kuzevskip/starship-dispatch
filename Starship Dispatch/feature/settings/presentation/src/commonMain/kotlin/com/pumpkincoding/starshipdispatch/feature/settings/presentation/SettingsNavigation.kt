package com.pumpkincoding.starshipdispatch.feature.settings.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

/**
 * Settings (GDD v1.5 2.3). Where replaying onboarding and an abandoned run lead is the app's call, and so is
 * [onShowTipsAgain] (the tips live in the app shell).
 */
fun NavGraphBuilder.settingsGraph(
    onBack: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onRunAbandoned: () -> Unit,
    onShowTipsAgain: () -> Unit = {},
) {
    composable<SettingsRoute> {
        SettingsRoot(
            onBack = onBack,
            onReplayOnboarding = onReplayOnboarding,
            onRunAbandoned = onRunAbandoned,
            onShowTipsAgain = onShowTipsAgain,
        )
    }
}
