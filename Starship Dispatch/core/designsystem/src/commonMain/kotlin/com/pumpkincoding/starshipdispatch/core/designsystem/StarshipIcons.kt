package com.pumpkincoding.starshipdispatch.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import org.jetbrains.compose.resources.painterResource
import starshipdispatch.core.designsystem.generated.resources.Res
import starshipdispatch.core.designsystem.generated.resources.ic_back
import starshipdispatch.core.designsystem.generated.resources.ic_class_engineer
import starshipdispatch.core.designsystem.generated.resources.ic_class_medic
import starshipdispatch.core.designsystem.generated.resources.ic_class_pilot
import starshipdispatch.core.designsystem.generated.resources.ic_class_soldier
import starshipdispatch.core.designsystem.generated.resources.ic_expand
import starshipdispatch.core.designsystem.generated.resources.ic_fuel
import starshipdispatch.core.designsystem.generated.resources.ic_hazard_environmental
import starshipdispatch.core.designsystem.generated.resources.ic_hazard_fauna
import starshipdispatch.core.designsystem.generated.resources.ic_hazard_opportunity
import starshipdispatch.core.designsystem.generated.resources.ic_hazard_structural
import starshipdispatch.core.designsystem.generated.resources.ic_nav_bridge
import starshipdispatch.core.designsystem.generated.resources.ic_nav_crew
import starshipdispatch.core.designsystem.generated.resources.ic_nav_scan
import starshipdispatch.core.designsystem.generated.resources.ic_ore
import starshipdispatch.core.designsystem.generated.resources.ic_rank_1
import starshipdispatch.core.designsystem.generated.resources.ic_rank_2
import starshipdispatch.core.designsystem.generated.resources.ic_rank_3
import starshipdispatch.core.designsystem.generated.resources.ic_info
import starshipdispatch.core.designsystem.generated.resources.ic_lock
import starshipdispatch.core.designsystem.generated.resources.ic_settings
import starshipdispatch.core.designsystem.generated.resources.ic_star
import starshipdispatch.core.designsystem.generated.resources.ic_title_mark
import starshipdispatch.core.designsystem.generated.resources.ic_trait_cautious
import starshipdispatch.core.designsystem.generated.resources.ic_trait_greedy
import starshipdispatch.core.designsystem.generated.resources.ic_trait_loyal
import starshipdispatch.core.designsystem.generated.resources.ic_trait_reckless

/**
 * The game's icons: vector drawables in this module's resources, the same on Android and iOS. They are drawn in
 * white and tinted where they're used (`Icon` uses the content color).
 */
object StarshipIcons {
    // Classes (GDD 2.6)
    val Pilot: Painter @Composable get() = painterResource(Res.drawable.ic_class_pilot)
    val Soldier: Painter @Composable get() = painterResource(Res.drawable.ic_class_soldier)
    val Engineer: Painter @Composable get() = painterResource(Res.drawable.ic_class_engineer)
    val Medic: Painter @Composable get() = painterResource(Res.drawable.ic_class_medic)

    // Traits (GDD 2.6)
    val Reckless: Painter @Composable get() = painterResource(Res.drawable.ic_trait_reckless)
    val Cautious: Painter @Composable get() = painterResource(Res.drawable.ic_trait_cautious)
    val Greedy: Painter @Composable get() = painterResource(Res.drawable.ic_trait_greedy)
    val Loyal: Painter @Composable get() = painterResource(Res.drawable.ic_trait_loyal)

    /** Rank as 1 to 3 small ships (GDD 2.6); stars are kept for planet danger, chevrons for expanding. */
    @Composable
    fun rank(rank: Int): Painter = painterResource(
        when {
            rank <= 1 -> Res.drawable.ic_rank_1
            rank == 2 -> Res.drawable.ic_rank_2
            else -> Res.drawable.ic_rank_3
        }
    )

    // Resources and danger (GDD 2.5)
    val Fuel: Painter @Composable get() = painterResource(Res.drawable.ic_fuel)
    val Ore: Painter @Composable get() = painterResource(Res.drawable.ic_ore)
    val Star: Painter @Composable get() = painterResource(Res.drawable.ic_star)

    // Hazard categories (GDD 2.7)
    val Structural: Painter @Composable get() = painterResource(Res.drawable.ic_hazard_structural)
    val Fauna: Painter @Composable get() = painterResource(Res.drawable.ic_hazard_fauna)
    val Environmental: Painter @Composable get() = painterResource(Res.drawable.ic_hazard_environmental)
    val Opportunity: Painter @Composable get() = painterResource(Res.drawable.ic_hazard_opportunity)

    // The bottom bar's screens (GDD 2.3)
    val Bridge: Painter @Composable get() = painterResource(Res.drawable.ic_nav_bridge)
    val Scan: Painter @Composable get() = painterResource(Res.drawable.ic_nav_scan)
    val Crew: Painter @Composable get() = painterResource(Res.drawable.ic_nav_crew)

    /** Back: a chevron pointing left (every non-root screen needs one; iOS has no system back). */
    val Back: Painter @Composable get() = painterResource(Res.drawable.ic_back)

    /** Settings: a gear (GDD v1.5 2.3; opens from the Bridge). */
    val Settings: Painter @Composable get() = painterResource(Res.drawable.ic_settings)

    /** Lock: a padlock (a Scan planet locked by the tutorial, GDD 2.3, A.9). */
    val Lock: Painter @Composable get() = painterResource(Res.drawable.ic_lock)

    /** More information (the hazard briefing on Scan). */
    val Info: Painter @Composable get() = painterResource(Res.drawable.ic_info)

    /** The title mark, in its own colours (draw it with `Image`, not a tinted `Icon`). GDD v1.5 2.2. */
    val TitleMark: Painter @Composable get() = painterResource(Res.drawable.ic_title_mark)

    /** A chevron pointing down; rotate it half a turn for "collapse". */
    val Expand: Painter @Composable get() = painterResource(Res.drawable.ic_expand)
}
