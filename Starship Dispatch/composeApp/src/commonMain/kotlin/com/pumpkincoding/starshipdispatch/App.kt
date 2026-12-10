package com.pumpkincoding.starshipdispatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachMarkOverlay
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachMarkState
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import com.pumpkincoding.starshipdispatch.core.designsystem.LocalCoachMarks
import com.pumpkincoding.starshipdispatch.core.designsystem.SpaceBackdrop
import androidx.compose.ui.graphics.Color
import com.pumpkincoding.starshipdispatch.core.designsystem.coachMarkTarget
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.ReportRoute
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.CrewRoute
import com.pumpkincoding.starshipdispatch.feature.sector.presentation.DispatchRoute
import kotlinx.coroutines.delay
import starshipdispatch.composeapp.generated.resources.nav_reports_waiting
import starshipdispatch.composeapp.generated.resources.tip_done
import starshipdispatch.composeapp.generated.resources.tip_next
import starshipdispatch.composeapp.generated.resources.tip_skip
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
    shell: AppShellViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shellState by shell.state.collectAsStateWithLifecycle()
    val coachMarks = remember { CoachMarkState() }
    StarshipTheme {
        CompositionLocalProvider(LocalCoachMarks provides coachMarks) {
            if (state.isSplashShowing) {
                // The system splash (Android) or launch screen (iOS) hands over to this one, which adds the name.
                SplashScreen()
                return@CompositionLocalProvider
            }
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val destination = backStack?.destination
            val showBar = destination != null && tabs.any { tab -> destination.hierarchy.any { it.hasRoute(tab.routeClass) } }
            val tipsId = when {
                destination == null -> null
                destination.hasRoute(BridgeRoute::class) -> "bridge"
                destination.hasRoute(ScanRoute::class) -> "scan"
                destination.hasRoute(DispatchRoute::class) -> "dispatch"
                destination.hasRoute(ReportRoute::class) -> "report"
                destination.hasRoute(CrewRoute::class) -> "crew"
                else -> null
            }
            // A screen's tips start once its first element is laid out, after a moment for the rest to settle.
            val anchor = tipsId?.let { tipSets[it]?.firstOrNull()?.target }
            val anchorShown = anchor != null && coachMarks.has(anchor)
            LaunchedEffect(tipsId, anchorShown, shellState.seenTips) {
                if (tipsId != null && anchorShown) {
                    delay(TIPS_DELAY_MILLIS)
                    shell.onAction(AppShellAction.OnTipsReady(tipsId))
                }
            }
            // Leaving a screen (system back) while its tips show counts as skipping them.
            LaunchedEffect(tipsId) {
                if (shellState.activeTips != null && shellState.activeTips != tipsId) shell.onAction(AppShellAction.OnSkipTips)
            }
            Box(Modifier.fillMaxSize()) {
                // Space behind every screen; the screens are transparent (GDD v1.5 2.3).
                SpaceBackdrop()
                Scaffold(
                    bottomBar = {
                        if (showBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.coachMarkTarget(CoachTargets.NAV_BAR),
                            ) {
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
                                        icon = {
                                            val waiting = shellState.reportsWaiting
                                            if (tab.route == BridgeRoute && waiting > 0) {
                                                // Reports waiting: a count on the Bridge tab, seen from any screen (GDD v1.5 2.3).
                                                val description = stringResource(Res.string.nav_reports_waiting, waiting)
                                                BadgedBox(badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                                        modifier = Modifier.semantics { contentDescription = description },
                                                    ) { Text(waiting.toString()) }
                                                }) { Icon(tab.icon(), contentDescription = null) }
                                            } else {
                                                Icon(tab.icon(), contentDescription = null)
                                            }
                                        },
                                        label = { Text(stringResource(tab.label)) },
                                    )
                                }
                            }
                        }
                    },
                    containerColor = Color.Transparent,
                ) { padding ->
                    // Only the bottom (the bar) is applied here, so only the bottom is consumed. Consuming all of `padding`
                    // also marked the status bar and camera cutout as handled, and every screen's top bar drew under them
                    // on Android's edge-to-edge (unclickable on a Pixel 9).
                    val applied = PaddingValues(bottom = padding.calculateBottomPadding())
                    NavHost(
                        navController = navController,
                        startDestination = if (state.showOnboarding) OnboardingGraphRoute else BridgeRoute,
                        modifier = Modifier.padding(applied).consumeWindowInsets(applied),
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
                        bridgeGraph(
                            navController,
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onOpenScan = {
                                // The next-step card: the same as the Scan tab.
                                navController.navigate(ScanRoute) {
                                    popUpTo(BridgeRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                        settingsGraph(
                            onBack = { navController.popBackStack() },
                            onReplayOnboarding = { navController.navigate(OnboardingGraphRoute) },
                            onShowTipsAgain = { shell.onAction(AppShellAction.OnShowTipsAgain) },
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
                val active = shellState.activeTips
                if (active != null && active == tipsId) {
                    // The steps whose elements are on screen when the tips start (a later one may be missing: no shuttle out).
                    val defs = remember(active) { tipSets[active].orEmpty().filter { coachMarks.has(it.target) } }
                    CoachMarkOverlay(
                        steps = defs.toSteps(),
                        stepIndex = shellState.tipStep,
                        nextLabel = stringResource(Res.string.tip_next),
                        doneLabel = stringResource(Res.string.tip_done),
                        skipLabel = stringResource(Res.string.tip_skip),
                        onNext = { shell.onAction(AppShellAction.OnTipNext(wasLast = shellState.tipStep >= defs.lastIndex)) },
                        onSkip = { shell.onAction(AppShellAction.OnSkipTips) },
                    )
                }
            }
        }
    }
}

private const val TIPS_DELAY_MILLIS = 600L
