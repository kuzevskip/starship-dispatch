package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import androidx.compose.runtime.Stable
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.presentation.UiText

/** Why a crew member can't be picked right now (GDD 2.3 Dispatch). */
sealed interface CrewUnavailable {
    /** Flying another mission. */
    data object Flying : CrewUnavailable

    /** Injured, recovering for [minutesLeft] more ship minutes ("grayed out with a timer"), in the Medbay if it's bought. */
    data class Injured(val minutesLeft: Long, val inMedbay: Boolean = false) : CrewUnavailable

    /** In Distrust with someone already picked; [refusal] is their line ("I'm not flying with him."). */
    data class Distrust(val with: String, val refusal: String?) : CrewUnavailable
}

/** One crew member on the Dispatch screen. */
data class CrewChoiceUi(
    val name: String,
    val initial: String,
    val crewClass: CrewClass,
    val trait: Trait,
    val rank: Int,
    val selected: Boolean,
    val isLeader: Boolean,
    val unavailable: CrewUnavailable?,
    /** The planet's hazard category this crew member's class counters (GDD 2.6, 2.7), if any: tagged on the card. */
    val counters: HazardCategory? = null,
)

@Stable
data class DispatchState(
    val isLoading: Boolean = true,
    /** The planet is gone (visited, or the sector changed): there is nothing to dispatch to. */
    val planetMissing: Boolean = false,
    val planet: PlanetUi? = null,
    val crew: List<CrewChoiceUi> = emptyList(),
    val order: Order? = null,
    /** The A.1 chance at the first hazard, assuming the leader's usual action; `null` with no check or no choice yet. */
    val safetyPercent: Int? = null,
    /** The first hazard has no check under the leader's usual action (proceeding at an Opportunity hazard). */
    val noCheckAtFirstHazard: Boolean = false,
    /** 4-5 star planets: "2 hazards · crew can die" (2.3). */
    val crewCanDie: Boolean = false,
    /** The mission could outlast the storm: Launch asks "This ends the run." (A.9). */
    val stormWarning: Boolean = false,
    val shuttlesFree: Int = 0,
    val canLaunch: Boolean = false,
    val confirmLaunch: Boolean = false,
    val isLaunching: Boolean = false,
    val error: UiText? = null,
)

sealed interface DispatchAction {
    data class OnCrewClick(val name: String) : DispatchAction
    data class OnLeaderClick(val name: String) : DispatchAction
    data class OnOrderClick(val order: Order) : DispatchAction
    data object OnLaunchClick : DispatchAction
    data object OnConfirmLaunch : DispatchAction
    data object OnDismissConfirm : DispatchAction
    data object OnErrorShown : DispatchAction
}

sealed interface DispatchEvent {
    /** The shuttle launched: leave Dispatch. */
    data object Launched : DispatchEvent
}
