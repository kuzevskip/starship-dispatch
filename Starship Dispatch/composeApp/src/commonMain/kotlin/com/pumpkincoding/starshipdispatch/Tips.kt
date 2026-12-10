package com.pumpkincoding.starshipdispatch

import starshipdispatch.composeapp.generated.resources.tip_bridge_ore_title
import starshipdispatch.composeapp.generated.resources.tip_bridge_ore
import androidx.compose.runtime.Composable
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachStep
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.composeapp.generated.resources.Res
import starshipdispatch.composeapp.generated.resources.tip_bridge_actions
import starshipdispatch.composeapp.generated.resources.tip_bridge_actions_title
import starshipdispatch.composeapp.generated.resources.tip_bridge_fuel
import starshipdispatch.composeapp.generated.resources.tip_bridge_fuel_title
import starshipdispatch.composeapp.generated.resources.tip_bridge_nav
import starshipdispatch.composeapp.generated.resources.tip_bridge_nav_title
import starshipdispatch.composeapp.generated.resources.tip_bridge_next
import starshipdispatch.composeapp.generated.resources.tip_bridge_next_title
import starshipdispatch.composeapp.generated.resources.tip_bridge_storm
import starshipdispatch.composeapp.generated.resources.tip_bridge_storm_title
import starshipdispatch.composeapp.generated.resources.tip_crew_card
import starshipdispatch.composeapp.generated.resources.tip_crew_card_title
import starshipdispatch.composeapp.generated.resources.tip_dispatch_crew
import starshipdispatch.composeapp.generated.resources.tip_dispatch_crew_title
import starshipdispatch.composeapp.generated.resources.tip_dispatch_launch
import starshipdispatch.composeapp.generated.resources.tip_dispatch_launch_title
import starshipdispatch.composeapp.generated.resources.tip_dispatch_orders
import starshipdispatch.composeapp.generated.resources.tip_dispatch_orders_title
import starshipdispatch.composeapp.generated.resources.tip_report_file
import starshipdispatch.composeapp.generated.resources.tip_report_file_title
import starshipdispatch.composeapp.generated.resources.tip_report_hazard
import starshipdispatch.composeapp.generated.resources.tip_report_hazard_title
import starshipdispatch.composeapp.generated.resources.tip_scan_deep
import starshipdispatch.composeapp.generated.resources.tip_scan_deep_title
import starshipdispatch.composeapp.generated.resources.tip_scan_planet
import starshipdispatch.composeapp.generated.resources.tip_scan_planet_title

/** One tip before its text is loaded. */
internal data class TipDef(val target: String, val title: StringResource, val text: StringResource)

/**
 * The first-visit tips of each screen (GDD v1.5 2.2), by tip-set ID. A set starts once its first element is on
 * screen; a later step whose element isn't there (no shuttle out, say) is left out.
 */
internal val tipSets: Map<String, List<TipDef>> = mapOf(
    "bridge" to listOf(
        TipDef(CoachTargets.BRIDGE_STORM, Res.string.tip_bridge_storm_title, Res.string.tip_bridge_storm),
        TipDef(CoachTargets.BRIDGE_FUEL, Res.string.tip_bridge_fuel_title, Res.string.tip_bridge_fuel),
        TipDef(CoachTargets.BRIDGE_ORE, Res.string.tip_bridge_ore_title, Res.string.tip_bridge_ore),
        TipDef(CoachTargets.BRIDGE_NEXT, Res.string.tip_bridge_next_title, Res.string.tip_bridge_next),
        TipDef(CoachTargets.BRIDGE_ACTIONS, Res.string.tip_bridge_actions_title, Res.string.tip_bridge_actions),
        TipDef(CoachTargets.NAV_BAR, Res.string.tip_bridge_nav_title, Res.string.tip_bridge_nav),
    ),
    "scan" to listOf(
        TipDef(CoachTargets.SCAN_PLANET, Res.string.tip_scan_planet_title, Res.string.tip_scan_planet),
        TipDef(CoachTargets.SCAN_DEEP, Res.string.tip_scan_deep_title, Res.string.tip_scan_deep),
    ),
    "dispatch" to listOf(
        TipDef(CoachTargets.DISPATCH_CREW, Res.string.tip_dispatch_crew_title, Res.string.tip_dispatch_crew),
        TipDef(CoachTargets.DISPATCH_ORDERS, Res.string.tip_dispatch_orders_title, Res.string.tip_dispatch_orders),
        TipDef(CoachTargets.DISPATCH_LAUNCH, Res.string.tip_dispatch_launch_title, Res.string.tip_dispatch_launch),
    ),
    "report" to listOf(
        TipDef(CoachTargets.REPORT_HAZARD, Res.string.tip_report_hazard_title, Res.string.tip_report_hazard),
        TipDef(CoachTargets.REPORT_FILE, Res.string.tip_report_file_title, Res.string.tip_report_file),
    ),
    "crew" to listOf(
        TipDef(CoachTargets.CREW_CARD, Res.string.tip_crew_card_title, Res.string.tip_crew_card),
    ),
)

@Composable
internal fun List<TipDef>.toSteps(): List<CoachStep> = map { CoachStep(it.target, stringResource(it.title), stringResource(it.text)) }
