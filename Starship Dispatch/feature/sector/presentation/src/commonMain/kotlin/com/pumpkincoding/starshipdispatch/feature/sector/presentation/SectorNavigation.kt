package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
data object ScanRoute

@Serializable
data class DispatchRoute(val planetId: String)

/**
 * The sector screens (GDD 2.3): Scan, and Dispatch for a planet picked on it. After a launch, [onLaunched] leaves the
 * sector screens (the app sends the player to the Bridge to watch the shuttle). [onGoToBridge] is Scan's tutorial
 * card button: the same as tapping the Bridge tab.
 */
fun NavGraphBuilder.sectorGraph(navController: NavController, onLaunched: () -> Unit, onGoToBridge: () -> Unit) {
    composable<ScanRoute> {
        ScanRoot(onPlanetClick = { navController.navigate(DispatchRoute(it)) }, onGoToBridge = onGoToBridge)
    }
    composable<DispatchRoute> { entry ->
        val route: DispatchRoute = entry.toRoute()
        DispatchRoot(
            planetId = route.planetId,
            onBack = { navController.popBackStack() },
            onLaunched = onLaunched,
        )
    }
}
