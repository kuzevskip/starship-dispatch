package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import com.pumpkincoding.starshipdispatch.core.domain.content.CrewLines
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable
import com.pumpkincoding.starshipdispatch.core.domain.rules.SafetyCheck
import com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarning

/** What the player has picked so far. [selected] keeps the order they were picked in (A.5: ties go to the first). */
data class DispatchChoice(
    val selected: List<String> = emptyList(),
    val leader: String? = null,
    val order: Order? = null,
)

/** Deaths are possible on 4-5 star planets (A.3). */
private const val DEADLY_STARS = 4

/** The leader shown: the player's pick if still aboard, otherwise the highest rank, the first picked on a tie (2.3). */
fun DispatchChoice.effectiveLeader(run: RunState): String? =
    leader?.takeIf { it in selected }
        ?: selected.mapNotNull { run.crewRecord(it)?.member }.maxByOrNull { it.rank }?.name

/** The Dispatch screen for [planetId] in [run], given the player's [choice] (GDD 2.3 Dispatch, A.1, A.4, A.9). */
fun DispatchState.derive(run: RunState, planetId: String, choice: DispatchChoice, lines: CrewLines?): DispatchState {
    val offered = run.planet(planetId)?.takeIf { !it.visited }
        ?: return copy(isLoading = false, planetMissing = true, planet = null, crew = emptyList(), canLaunch = false)
    val planet = offered.generated.planet
    val firstHazard = offered.generated.firstHazard
    val leader = choice.effectiveLeader(run)

    val crew = run.crew.map { record ->
        val name = record.member.name
        val unavailable = when {
            name in run.crewOut -> CrewUnavailable.Flying
            name in run.injuries -> CrewUnavailable.Injured(run.injuries.getValue(name), inMedbay = run.upgrades.medbay)
            name !in choice.selected -> choice.selected
                .firstOrNull { run.relationships.refuseToFlyTogether(name, it) }
                ?.let { other -> CrewUnavailable.Distrust(other, lines?.refusal(record.member, other)) }
            else -> null
        }
        CrewChoiceUi(
            name = name,
            initial = name.take(1),
            crewClass = record.member.crewClass,
            trait = record.member.trait,
            rank = record.member.rank,
            selected = name in choice.selected,
            isLeader = name == leader,
            unavailable = unavailable,
            counters = record.member.crewClass.counters?.takeIf { c -> offered.generated.hazards.any { it.category == c } },
        )
    }

    // Safety at the first hazard, assuming the leader's usual action (2.3).
    var safety: Int? = null
    var noCheck = false
    val members = choice.selected.mapNotNull { run.crewRecord(it)?.member }
    val leaderMember = members.firstOrNull { it.name == leader }
    if (leaderMember != null && choice.order != null) {
        val usual = CrewRules.fallbackVote(
            member = leaderMember,
            order = choice.order,
            planet = planet,
            hazard = firstHazard,
            aboard = members.filter { it.name != leaderMember.name },
            memories = run.crewRecord(leaderMember.name)!!.memories,
            sector = run.clock.sector,
            crewInjuredOnShip = run.injuries.isNotEmpty(),
        ).action
        safety = SafetyCheck.chance(
            shuttle = Shuttle(members, leaderMember),
            planet = planet,
            hazard = firstHazard,
            action = usual,
            bondedPairAboard = run.relationships.bondedPairAboard(choice.selected),
        )
        noCheck = safety == null
    }

    val shuttlesFree = run.upgrades.shuttleSlots - run.shuttles.size
    return copy(
        isLoading = false,
        planetMissing = false,
        planet = PlanetUi(
            id = offered.id,
            resource = planet.resource,
            reward = PlanetTable.reward(planet),
            danger = planet.danger,
            plannedMinutes = PlanetTable.plannedMinutes(planet),
            hazards = offered.generated.hazards.map { it.category },
            visited = false,
        ),
        crew = crew,
        order = choice.order,
        safetyPercent = safety,
        noCheckAtFirstHazard = noCheck,
        crewCanDie = planet.danger >= DEADLY_STARS,
        stormWarning = StormWarning.launchNeedsConfirmation(run.clock, planet, run.tutorial.isComplete),
        shuttlesFree = shuttlesFree,
        canLaunch = choice.selected.isNotEmpty() && leader != null && choice.order != null && shuttlesFree > 0 &&
            run.tutorial.isComplete,
    )
}
