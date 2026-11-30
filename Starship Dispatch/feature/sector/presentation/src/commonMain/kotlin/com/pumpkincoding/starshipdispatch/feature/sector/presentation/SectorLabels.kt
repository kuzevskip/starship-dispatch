package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.pumpkincoding.starshipdispatch.core.designsystem.PortraitClass
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import org.jetbrains.compose.resources.StringResource
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.category_environmental
import starshipdispatch.feature.sector.presentation.generated.resources.category_fauna
import starshipdispatch.feature.sector.presentation.generated.resources.category_opportunity
import starshipdispatch.feature.sector.presentation.generated.resources.category_structural
import starshipdispatch.feature.sector.presentation.generated.resources.class_engineer
import starshipdispatch.feature.sector.presentation.generated.resources.class_medic
import starshipdispatch.feature.sector.presentation.generated.resources.class_pilot
import starshipdispatch.feature.sector.presentation.generated.resources.class_soldier
import starshipdispatch.feature.sector.presentation.generated.resources.order_bring_it_home
import starshipdispatch.feature.sector.presentation.generated.resources.order_bring_it_home_meaning
import starshipdispatch.feature.sector.presentation.generated.resources.order_nobody_gets_hurt
import starshipdispatch.feature.sector.presentation.generated.resources.order_nobody_gets_hurt_meaning
import starshipdispatch.feature.sector.presentation.generated.resources.order_your_call
import starshipdispatch.feature.sector.presentation.generated.resources.order_your_call_meaning
import starshipdispatch.feature.sector.presentation.generated.resources.resource_fuel
import starshipdispatch.feature.sector.presentation.generated.resources.resource_ore
import starshipdispatch.feature.sector.presentation.generated.resources.trait_cautious
import starshipdispatch.feature.sector.presentation.generated.resources.trait_greedy
import starshipdispatch.feature.sector.presentation.generated.resources.trait_loyal
import starshipdispatch.feature.sector.presentation.generated.resources.trait_reckless

internal val Resource.label: StringResource
    get() = when (this) {
        Resource.FUEL -> Res.string.resource_fuel
        Resource.ORE -> Res.string.resource_ore
    }

internal val Resource.icon: Painter
    @Composable get() = when (this) {
        Resource.FUEL -> StarshipIcons.Fuel
        Resource.ORE -> StarshipIcons.Ore
    }

internal val HazardCategory.label: StringResource
    get() = when (this) {
        HazardCategory.STRUCTURAL -> Res.string.category_structural
        HazardCategory.FAUNA -> Res.string.category_fauna
        HazardCategory.ENVIRONMENTAL -> Res.string.category_environmental
        HazardCategory.OPPORTUNITY -> Res.string.category_opportunity
    }

internal val HazardCategory.icon: Painter
    @Composable get() = when (this) {
        HazardCategory.STRUCTURAL -> StarshipIcons.Structural
        HazardCategory.FAUNA -> StarshipIcons.Fauna
        HazardCategory.ENVIRONMENTAL -> StarshipIcons.Environmental
        HazardCategory.OPPORTUNITY -> StarshipIcons.Opportunity
    }

/** The portrait's class detail (GDD v1.5 2.6 Portraits). */
internal val CrewClass.portrait: PortraitClass
    get() = when (this) {
        CrewClass.PILOT -> PortraitClass.PILOT
        CrewClass.SOLDIER -> PortraitClass.SOLDIER
        CrewClass.ENGINEER -> PortraitClass.ENGINEER
        CrewClass.MEDIC -> PortraitClass.MEDIC
    }

internal val CrewClass.label: StringResource
    get() = when (this) {
        CrewClass.PILOT -> Res.string.class_pilot
        CrewClass.SOLDIER -> Res.string.class_soldier
        CrewClass.ENGINEER -> Res.string.class_engineer
        CrewClass.MEDIC -> Res.string.class_medic
    }

internal val CrewClass.icon: Painter
    @Composable get() = when (this) {
        CrewClass.PILOT -> StarshipIcons.Pilot
        CrewClass.SOLDIER -> StarshipIcons.Soldier
        CrewClass.ENGINEER -> StarshipIcons.Engineer
        CrewClass.MEDIC -> StarshipIcons.Medic
    }

internal val Trait.label: StringResource
    get() = when (this) {
        Trait.RECKLESS -> Res.string.trait_reckless
        Trait.CAUTIOUS -> Res.string.trait_cautious
        Trait.GREEDY -> Res.string.trait_greedy
        Trait.LOYAL -> Res.string.trait_loyal
    }

internal val Trait.icon: Painter
    @Composable get() = when (this) {
        Trait.RECKLESS -> StarshipIcons.Reckless
        Trait.CAUTIOUS -> StarshipIcons.Cautious
        Trait.GREEDY -> StarshipIcons.Greedy
        Trait.LOYAL -> StarshipIcons.Loyal
    }

/** An order's name and its meaning (GDD 2.8). */
internal val Order.label: StringResource
    get() = when (this) {
        Order.BRING_IT_HOME -> Res.string.order_bring_it_home
        Order.NOBODY_GETS_HURT -> Res.string.order_nobody_gets_hurt
        Order.YOUR_CALL -> Res.string.order_your_call
    }

internal val Order.meaning: StringResource
    get() = when (this) {
        Order.BRING_IT_HOME -> Res.string.order_bring_it_home_meaning
        Order.NOBODY_GETS_HURT -> Res.string.order_nobody_gets_hurt_meaning
        Order.YOUR_CALL -> Res.string.order_your_call_meaning
    }
