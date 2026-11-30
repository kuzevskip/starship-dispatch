package com.pumpkincoding.starshipdispatch

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.BridgeRoute
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.bridgeGraph
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.CrewGraphRoute
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.crewGraph
import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.OnboardingGraphRoute
import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.onboardingGraph
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.ScanRoute
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.sectorGraph
import com.pumpkincoding.starshipdispatch.feature.settings.presentation.SettingsRoute
import com.pumpkincoding.starshipdispatch.feature.settings.presentation.settingsGraph
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.composeapp.generated.resources.Res
import starshipdispatch.composeapp.generated.resources.nav_bridge
import starshipdispatch.composeapp.generated.resources.nav_crew
import starshipdispatch.composeapp.generated.resources.nav_scan
import kotlin.reflect.KClass

/** A bottom-bar destination (GDD 2.3): the Bridge (home), Scan and Crew. */
private data class Tab(val route: Any, val routeClass: KClass<*>, val label: StringResource, val icon: @Composable () -> Painter)

private val tabs = listOf(
    Tab(BridgeRoute, BridgeRoute::class, Res.string.nav_bridge) { StarshipIcons.Bridge },
    Tab(ScanRoute, ScanRoute::class, Res.string.nav_scan) { StarshipIcons.Scan },
    Tab(CrewGraphRoute, CrewGraphRoute::class, Res.string.nav_crew) { StarshipIcons.Crew },
)

/**
 * The app. On first launch it starts with onboarding, which ends on the Bridge (GDD v1.5, 2.2); otherwise it starts
 * on the Bridge, home (2.3). A bottom bar switches between the Bridge, Scan and Crew; Dispatch (from Scan) and the
 * Mission Report (from the Bridge) open on top, without it.
 */
@Composable
fun App(
    viewModel: MainViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StarshipTheme {
        if (state.isSplashShowing) {
            // The system splash (Android) or launch screen (iOS) hands over to this one, which adds the name.
            SplashScreen()
            return@StarshipTheme
        }
        val navController = rememberNavController()
        val backStack by navController.currentBackStackEntryAsState()
        val destination = backStack?.destination
        val showBar = destination != null && tabs.any { tab -> destination.hierarchy.any { it.hasRoute(tab.routeClass) } }
        Scaffold(
            bottomBar = {
                if (showBar) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        // The Bridge is always the root once onboarding is done.
                                        popUpTo(BridgeRoute) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon(), contentDescription = null) },
                                label = { Text(stringResource(tab.label)) },
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = if (state.showOnboarding) OnboardingGraphRoute else BridgeRoute,
                modifier = Modifier.padding(bottom = padding.calculateBottomPadding()).consumeWindowInsets(padding),
            ) {
                onboardingGraph(
                    onFinished = {
                        // Replayed from Settings (the Bridge is under it): back there. First launch: on to the Bridge.
                        val replayed = runCatching { navController.getBackStackEntry(BridgeRoute) }.isSuccess
                        if (replayed) {
                            navController.popBackStack(OnboardingGraphRoute, inclusive = true)
                        } else {
                            navController.navigate(BridgeRoute) {
                                popUpTo(OnboardingGraphRoute) { inclusive = true }
                            }
                        }
                    },
                )
                bridgeGraph(navController, onOpenSettings = { navController.navigate(SettingsRoute) })
                settingsGraph(
                    onBack = { navController.popBackStack() },
                    onReplayOnboarding = { navController.navigate(OnboardingGraphRoute) },
                    onRunAbandoned = {
                        // The Bridge offers a new run (2.3 Settings).
                        navController.navigate(BridgeRoute) {
                            popUpTo(BridgeRoute)
                            launchSingleTop = true
                        }
                    },
                )
                sectorGraph(
                    navController = navController,
                    onLaunched = {
                        // Back to the Bridge to watch the shuttle (2.3).
                        navController.navigate(BridgeRoute) {
                            popUpTo(BridgeRoute)
                            launchSingleTop = true
                        }
                    },
                    onGoToBridge = {
                        // Scan's tutorial card: the same as the Bridge tab.
                        navController.navigate(BridgeRoute) {
                            popUpTo(BridgeRoute) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
                crewGraph()
            }
        }
    }
}
