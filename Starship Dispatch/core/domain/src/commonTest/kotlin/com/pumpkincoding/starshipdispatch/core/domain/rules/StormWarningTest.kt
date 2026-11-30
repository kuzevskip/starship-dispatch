package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StormWarningTest {
    private val fiveStar = Planet(Resource.FUEL, 5)
    private val fourStar = Planet(Resource.FUEL, 4)
    private val oneStar = Planet(Resource.ORE, 1)

    @Test
    fun confirmationTextIsThisEndsTheRun() {
        assertEquals("This ends the run.", StormWarning.MESSAGE)
    }

    @Test
    fun reachingExactlyTheArrivalIsStillSafe() {
        assertFalse(StormWarning.stormReachesShip(3600, 3600))
        assertTrue(StormWarning.stormReachesShip(3599, 3600))
        assertFalse(StormWarning.stormReachesShip(0, 0))
    }

    @Test
    fun longestReturnIsEveryHazardPushed() {
        // A.8: a 5-star mission pushed at both hazards takes 112.5 minutes.
        assertEquals(6750L, StormWarning.longestReturnSeconds(fiveStar))
        // 4 stars: 60 min, 2 hazards, 30 x 1.25 each = 75 minutes.
        assertEquals(4500L, StormWarning.longestReturnSeconds(fourStar))
        // 1 star: 10 min x 1.25 = 12.5 minutes.
        assertEquals(750L, StormWarning.longestReturnSeconds(oneStar))
    }

    @Test
    fun launchAsksWhenLongestReturnIsLaterThanArrival() {
        assertTrue(StormWarning.launchNeedsConfirmation(6749, fiveStar, tutorialComplete = true))
        assertFalse(StormWarning.launchNeedsConfirmation(6750, fiveStar, tutorialComplete = true))
        assertTrue(StormWarning.launchNeedsConfirmation(4499, fourStar, tutorialComplete = true))
        assertFalse(StormWarning.launchNeedsConfirmation(4500, fourStar, tutorialComplete = true))
    }

    @Test
    fun launchInSectorFourNearTheEighteenHourMark() {
        // Sector 4: the ship must leave within 18 hours. At 16.5 hours a 5-star launch could return at 18h22.5.
        val arrival = 18L * 3600
        val now = 16L * 3600 + 30 * 60
        assertTrue(StormWarning.launchNeedsConfirmation(arrival - now, fiveStar, tutorialComplete = true))
        // A 4-star launch returns by 17h45 at the latest: safe.
        assertFalse(StormWarning.launchNeedsConfirmation(arrival - now, fourStar, tutorialComplete = true))
    }

    @Test
    fun launchDuringTheTutorialNeverAsksBecauseTheStormHolds() {
        assertFalse(StormWarning.launchNeedsConfirmation(0, fiveStar, tutorialComplete = false))
    }

    @Test
    fun deepScanAsksOnlyWhenTheHourPassesTheArrival() {
        // Sector 4 at 17 hours: a Deep Scan to exactly 18 hours is safe.
        assertFalse(StormWarning.deepScanNeedsConfirmation(3600))
        assertTrue(StormWarning.deepScanNeedsConfirmation(3599))
    }

    @Test
    fun restAsksOnlyWhenTheNextRecoveryPassesTheArrival() {
        val injuries = mapOf("Lin" to 120L, "Reyes" to 60L)
        assertFalse(StormWarning.restNeedsConfirmation(3600, injuries))
        assertTrue(StormWarning.restNeedsConfirmation(3599, injuries))
        assertFalse(StormWarning.restNeedsConfirmation(0, emptyMap()))
    }

    @Test
    fun launchCheckNeedsConfirmationUntilConfirmed() {
        assertEquals(
            StormWarningError.NeedsConfirmation(StormWarningAction.LAUNCH),
            StormWarning.checkLaunch(100, fiveStar, tutorialComplete = true, confirmed = false),
        )
        assertNull(StormWarning.checkLaunch(100, fiveStar, tutorialComplete = true, confirmed = true))
        assertNull(StormWarning.checkLaunch(6750, fiveStar, tutorialComplete = true, confirmed = false))
    }

    @Test
    fun noLaunchOnceTheStormHasReachedTheShip() {
        assertEquals(
            StormWarningError.RunLost,
            StormWarning.checkLaunch(-1, oneStar, tutorialComplete = true, confirmed = true),
        )
        assertFailsWith<IllegalArgumentException> {
            StormWarning.launchNeedsConfirmation(-1, oneStar, tutorialComplete = true)
        }
    }
}
