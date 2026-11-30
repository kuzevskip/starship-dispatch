package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable

@Serializable
data object CrewGraphRoute

@Serializable
data object CrewRoute

fun NavGraphBuilder.crewGraph() {
    navigation<CrewGraphRoute>(startDestination = CrewRoute) {
        composable<CrewRoute> {
            CrewRoot()
        }
    }
}
