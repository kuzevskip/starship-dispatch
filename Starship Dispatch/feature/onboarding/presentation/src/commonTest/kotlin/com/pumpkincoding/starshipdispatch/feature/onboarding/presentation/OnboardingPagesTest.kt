package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.components.OnboardingScene
import kotlin.test.Test

/** GDD v1.5, 2.2: six pages, each with its own background illustration, in the GDD's order. */
class OnboardingPagesTest {

    @Test
    fun everyPageHasItsOwnSceneInTheGddsOrder() {
        assertThat(OnboardingPages.map { it.scene }).containsExactly(
            OnboardingScene.STORM_AND_HAVEN,
            OnboardingScene.PLANETS,
            OnboardingScene.SHUTTLE,
            OnboardingScene.VOTES,
            OnboardingScene.REPORT,
            OnboardingScene.STORM_HOLDS,
        )
    }

    @Test
    fun everyPageHasItsOwnText() {
        assertThat(OnboardingPages.map { it.title }.toSet().size).isEqualTo(OnboardingPages.size)
        assertThat(OnboardingPages.map { it.text }.toSet().size).isEqualTo(OnboardingPages.size)
    }
}
