package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
data object BridgeRoute

@Serializable
data class ReportRoute(val missionId: String)

/**
 * The Bridge (home) and the Mission Reports opened from it (GDD 2.3); [onOpenSettings] leaves for Settings, and
 * [onOpenScan] is the next-step card's button (the same as the Scan tab).
 */
fun NavGraphBuilder.bridgeGraph(navController: NavController, onOpenSettings: () -> Unit, onOpenScan: () -> Unit = {}) {
    composable<BridgeRoute> {
        BridgeRoot(onOpenReport = { navController.navigate(ReportRoute(it)) }, onOpenSettings = onOpenSettings, onOpenScan = onOpenScan)
    }
    composable<ReportRoute> { entry ->
        val route: ReportRoute = entry.toRoute()
        ReportRoot(missionId = route.missionId, onBack = { navController.popBackStack() })
    }
}
