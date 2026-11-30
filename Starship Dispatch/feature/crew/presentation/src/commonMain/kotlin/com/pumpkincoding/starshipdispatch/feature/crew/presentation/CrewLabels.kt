package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.pumpkincoding.starshipdispatch.core.designsystem.PortraitClass
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import org.jetbrains.compose.resources.StringResource
import starshipdispatch.feature.crew.presentation.generated.resources.Res
import starshipdispatch.feature.crew.presentation.generated.resources.class_engineer
import starshipdispatch.feature.crew.presentation.generated.resources.class_engineer_desc
import starshipdispatch.feature.crew.presentation.generated.resources.class_medic
import starshipdispatch.feature.crew.presentation.generated.resources.class_medic_desc
import starshipdispatch.feature.crew.presentation.generated.resources.class_pilot
import starshipdispatch.feature.crew.presentation.generated.resources.class_pilot_desc
import starshipdispatch.feature.crew.presentation.generated.resources.class_soldier
import starshipdispatch.feature.crew.presentation.generated.resources.class_soldier_desc
import starshipdispatch.feature.crew.presentation.generated.resources.trait_cautious
import starshipdispatch.feature.crew.presentation.generated.resources.trait_cautious_desc
import starshipdispatch.feature.crew.presentation.generated.resources.trait_greedy
import starshipdispatch.feature.crew.presentation.generated.resources.trait_greedy_desc
import starshipdispatch.feature.crew.presentation.generated.resources.trait_loyal
import starshipdispatch.feature.crew.presentation.generated.resources.trait_loyal_desc
import starshipdispatch.feature.crew.presentation.generated.resources.trait_reckless
import starshipdispatch.feature.crew.presentation.generated.resources.trait_reckless_desc

/** The portrait's class detail (GDD v1.5 2.6 Portraits). */
internal val CrewClass.portrait: PortraitClass
    get() = when (this) {
        CrewClass.PILOT -> PortraitClass.PILOT
        CrewClass.SOLDIER -> PortraitClass.SOLDIER
        CrewClass.ENGINEER -> PortraitClass.ENGINEER
        CrewClass.MEDIC -> PortraitClass.MEDIC
    }

/** A class's or trait's name and what it means (GDD 2.6's tables), for its icon and pop-up. */
internal data class CrewAttributeLabel(val name: StringResource, val description: StringResource)

internal fun CrewClass.label(): CrewAttributeLabel = when (this) {
    CrewClass.PILOT -> CrewAttributeLabel(Res.string.class_pilot, Res.string.class_pilot_desc)
    CrewClass.SOLDIER -> CrewAttributeLabel(Res.string.class_soldier, Res.string.class_soldier_desc)
    CrewClass.ENGINEER -> CrewAttributeLabel(Res.string.class_engineer, Res.string.class_engineer_desc)
    CrewClass.MEDIC -> CrewAttributeLabel(Res.string.class_medic, Res.string.class_medic_desc)
}

internal fun Trait.label(): CrewAttributeLabel = when (this) {
    Trait.RECKLESS -> CrewAttributeLabel(Res.string.trait_reckless, Res.string.trait_reckless_desc)
    Trait.CAUTIOUS -> CrewAttributeLabel(Res.string.trait_cautious, Res.string.trait_cautious_desc)
    Trait.GREEDY -> CrewAttributeLabel(Res.string.trait_greedy, Res.string.trait_greedy_desc)
    Trait.LOYAL -> CrewAttributeLabel(Res.string.trait_loyal, Res.string.trait_loyal_desc)
}

internal val CrewClass.icon: Painter
    @Composable get() = when (this) {
        CrewClass.PILOT -> StarshipIcons.Pilot
        CrewClass.SOLDIER -> StarshipIcons.Soldier
        CrewClass.ENGINEER -> StarshipIcons.Engineer
        CrewClass.MEDIC -> StarshipIcons.Medic
    }

internal val Trait.icon: Painter
    @Composable get() = when (this) {
        Trait.RECKLESS -> StarshipIcons.Reckless
        Trait.CAUTIOUS -> StarshipIcons.Cautious
        Trait.GREEDY -> StarshipIcons.Greedy
        Trait.LOYAL -> StarshipIcons.Loyal
    }
