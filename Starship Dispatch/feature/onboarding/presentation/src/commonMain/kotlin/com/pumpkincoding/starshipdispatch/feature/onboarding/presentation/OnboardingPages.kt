package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.components.OnboardingScene
import org.jetbrains.compose.resources.StringResource
import starshipdispatch.feature.onboarding.presentation.generated.resources.Res
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_1_text
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_1_title
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_2_text
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_2_title
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_3_text
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_3_title
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_4_text
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_4_title
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_5_text
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_5_title
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_6_text
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_6_title

/** One onboarding page (GDD v1.5, 2.2): its text and its background illustration. */
data class OnboardingPageUi(
    val title: StringResource,
    val text: StringResource,
    val scene: OnboardingScene,
)

/** The six pages, in order (GDD v1.5, 2.2): the goal, fuel, dispatching, votes, reports and memory, ship time. */
val OnboardingPages: List<OnboardingPageUi> = listOf(
    OnboardingPageUi(Res.string.onboarding_1_title, Res.string.onboarding_1_text, OnboardingScene.STORM_AND_HAVEN),
    OnboardingPageUi(Res.string.onboarding_2_title, Res.string.onboarding_2_text, OnboardingScene.PLANETS),
    OnboardingPageUi(Res.string.onboarding_3_title, Res.string.onboarding_3_text, OnboardingScene.SHUTTLE),
    OnboardingPageUi(Res.string.onboarding_4_title, Res.string.onboarding_4_text, OnboardingScene.VOTES),
    OnboardingPageUi(Res.string.onboarding_5_title, Res.string.onboarding_5_text, OnboardingScene.REPORT),
    OnboardingPageUi(Res.string.onboarding_6_title, Res.string.onboarding_6_text, OnboardingScene.STORM_HOLDS),
)
