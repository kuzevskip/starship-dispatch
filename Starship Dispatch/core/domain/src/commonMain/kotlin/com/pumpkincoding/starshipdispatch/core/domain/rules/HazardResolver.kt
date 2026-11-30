package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Protection
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * The injury of a failed check. GDD A.3, A.2 Protect.
 *
 * @param injured the crew member who took the injury.
 * @param protectedCrew the crew member the injury struck first, when a protector ([injured]) took it instead.
 * @param died whether the injured crew member died (4-5 stars only, A.3).
 */
@Serializable
data class HazardInjury(
    val injured: String,
    val protectedCrew: String? = null,
    val died: Boolean = false,
) {
    init {
        require(protectedCrew != injured) { "A crew member can't protect themselves (A.2)" }
    }

    /** The protection that happened, for the relationship changes ("Protected by them", A.4). */
    val protection: Protection? get() = protectedCrew?.let { Protection(protectedCrew = it, protector = injured) }
}

/**
 * What happened at one hazard. GDD A.2, A.3, 2.9.
 *
 * @param decision the leader's vote, which is the decision (A.2).
 * @param decidedBy the leader's name.
 * @param safetyChance the A.1 chance of passing in percent, or `null` when no check was made (Abort, or
 *   proceeding at an Opportunity hazard).
 * @param passed whether the crew got past the hazard; an Abort never passes.
 * @param cargo this hazard's cargo (A.8); 0 unless passed.
 * @param injury the injury of a failed check (A.3); `null` otherwise.
 * @param shielded the crewmate the leader protected while aborting (A.2).
 * @param leaderTag [ReportTagKind.ACTED_AGAINST_TYPE] when a strong memory drove the decision, otherwise
 *   [ReportTagKind.DISOBEYED] when it went against the order (GDD v1.5 A.2); `null` otherwise.
 * @param overruled the crewmates whose vote differed from the decision, in shuttle order.
 */
@Serializable
data class HazardResolution(
    val hazard: Hazard,
    val decision: Action,
    val decidedBy: String,
    val safetyChance: Int?,
    val passed: Boolean,
    val cargo: Int,
    val injury: HazardInjury?,
    val shielded: String?,
    val leaderTag: ReportTagKind?,
    val overruled: List<String>,
) {
    init {
        require(decision != Action.ABORT || (!passed && safetyChance == null && injury == null)) {
            "An Abort has no check, passes nothing and injures no one (A.2)"
        }
        require(passed || decision == Action.ABORT || injury != null) { "A failed check injures one crew member (A.3)" }
        require(injury == null || !passed) { "Only a failed check injures (A.3)" }
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(passed || cargo == 0) { "A hazard that wasn't passed brings no cargo (A.3)" }
        require(shielded == null || decision == Action.ABORT) { "Only an Abort shields (A.2)" }
        require(shielded != decidedBy) { "The leader can't shield themselves" }
        require(leaderTag == null || leaderTag != ReportTagKind.SHIELDED) { "The leader's tag is Disobeyed or Acted against type" }
    }

    /** Whether the check failed (as opposed to an Abort). */
    val failedCheck: Boolean get() = !passed && decision != Action.ABORT

    /** The mission ends after an Abort or a failed check (A.2, A.3); after the last hazard the caller ends it too. */
    val endsMission: Boolean get() = !passed

    /** This hazard as a step for cargo and return time (A.8). */
    val step: HazardStep get() = HazardStep(hazard, decision, passed)
}

/**
 * Resolves one hazard: the leader's decision, the safety check, protect and shield, injury and death.
 * GDD A.2, A.3, 2.9.
 *
 * Random draws, in this order, all with [Random.nextInt] (GDD 4.6 stage 8, seeded in tests):
 * 1. the safety check, `nextInt(100) < chance`, only when the decision needs a check (A.1);
 * 2. on a failure, the crew member struck, `nextInt(crew size)` over the shuttle's crew in order;
 * 3. on 4-5 stars, whether the injured crew member dies, `nextInt(1000) < chance in per mille`.
 */
object HazardResolver {
    /** The safety check rolls a whole percent. */
    const val CHECK_ROLL = 100

    /** Deaths are possible on 4-5 star planets only (A.3). */
    const val DEATH_MIN_STARS = 4

    const val PER_MILLE = 1000

    /** 25% chance that the injured crew member dies (A.3). */
    const val DEATH_CHANCE_PER_MILLE = 250

    /** 12.5% with a Medic aboard (A.3, 2.6). */
    const val DEATH_CHANCE_WITH_MEDIC_PER_MILLE = 125

    /** An injury takes 2 hours of ship time (A.3). */
    const val INJURY_SHIP_MINUTES = 120L

    /** 1 hour with the Medbay (A.3, 2.12). */
    const val INJURY_WITH_MEDBAY_SHIP_MINUTES = 60L

    /**
     * Resolves [hazard] for [shuttle] on [planet] under [order].
     *
     * @param votes every crew member's vote, by name: exactly the shuttle's crew. A vote may protect a crewmate
     *   aboard, never the voter (so no one protects on a solo flight, A.2).
     * @param fuelRefinery whether the Fuel Refinery was bought before the launch (A.8).
     * @param bondedPairAboard whether a Bonded pair is aboard (A.1, A.4).
     */
    fun resolve(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        order: Order,
        votes: Map<String, CrewDecision>,
        fuelRefinery: Boolean,
        random: Random,
        bondedPairAboard: Boolean = false,
    ): HazardResolution {
        requireVotes(shuttle, votes)
        val leader = shuttle.leader
        val leaderVote = votes.getValue(leader.name)
        val decision = leaderVote.action
        val overruled = shuttle.crew
            .filter { it.name != leader.name && votes.getValue(it.name).action != decision }
            .map { it.name }
        val tag = leaderTag(leader, order, decision)
        val chance = SafetyCheck.chance(shuttle, planet, hazard, decision, bondedPairAboard)

        if (decision == Action.ABORT) {
            return HazardResolution(
                hazard = hazard,
                decision = decision,
                decidedBy = leader.name,
                safetyChance = null,
                passed = false,
                cargo = 0,
                injury = null,
                shielded = leaderVote.protect,
                leaderTag = tag,
                overruled = overruled,
            )
        }

        val passed = chance == null || random.nextInt(CHECK_ROLL) < chance
        val cargo = if (passed) CargoAndTime.hazardCargo(planet, hazard, decision, shuttle.crew, fuelRefinery) else 0
        val injury = if (passed) null else injure(shuttle, planet, votes, random)
        return HazardResolution(
            hazard = hazard,
            decision = decision,
            decidedBy = leader.name,
            safetyChance = chance,
            passed = passed,
            cargo = cargo,
            injury = injury,
            shielded = null,
            leaderTag = tag,
            overruled = overruled,
        )
    }

    /**
     * Who protects whom: protected name to protector name (A.2). If several protect the same person, the highest
     * rank does; on a tie, the first of them in the shuttle's crew order.
     */
    fun protectors(shuttle: Shuttle, votes: Map<String, CrewDecision>): Map<String, String> {
        requireVotes(shuttle, votes)
        return shuttle.crew
            .filter { votes.getValue(it.name).protect != null }
            .groupBy { votes.getValue(it.name).protect!! }
            .mapValues { (_, protectors) -> protectors.maxBy { it.rank }.name }
    }

    /** The decision goes against the order: Abort under "Bring it home", Push deeper under "Nobody gets hurt" (A.2). */
    fun disobeys(order: Order, decision: Action): Boolean = when (order) {
        Order.BRING_IT_HOME -> decision == Action.ABORT
        Order.NOBODY_GETS_HURT -> decision == Action.PUSH_DEEPER
        Order.YOUR_CALL -> false
    }

    /**
     * The leader's tag (GDD v1.5 A.2): Acted against type whenever a strong memory drove the decision, whatever
     * the order; otherwise Disobeyed when the decision goes against the order. A memory drove it when the leader's
     * trait doesn't allow that action (A.5: only memories add actions, and the vote check keeps votes within the
     * allowed actions).
     */
    fun leaderTag(leader: CrewMember, order: Order, decision: Action): ReportTagKind? = when {
        decision !in CrewRules.traitActions(leader.trait, order) -> ReportTagKind.ACTED_AGAINST_TYPE
        disobeys(order, decision) -> ReportTagKind.DISOBEYED
        else -> null
    }

    /** The chance that an injured crew member dies, in per mille, or `null` below 4 stars (A.3). */
    fun deathChancePerMille(shuttle: Shuttle, planet: Planet): Int? = when {
        planet.danger < DEATH_MIN_STARS -> null
        shuttle.hasClass(CrewClass.MEDIC) -> DEATH_CHANCE_WITH_MEDIC_PER_MILLE
        else -> DEATH_CHANCE_PER_MILLE
    }

    /** How long an injury lasts in ship time, from the shuttle's return (A.3). */
    fun injuryShipMinutes(medbay: Boolean): Long = if (medbay) INJURY_WITH_MEDBAY_SHIP_MINUTES else INJURY_SHIP_MINUTES

    private fun injure(shuttle: Shuttle, planet: Planet, votes: Map<String, CrewDecision>, random: Random): HazardInjury {
        val struck = shuttle.crew[random.nextInt(shuttle.crew.size)].name
        val protector = protectors(shuttle, votes)[struck]
        val injured = protector ?: struck
        val died = deathChancePerMille(shuttle, planet)?.let { random.nextInt(PER_MILLE) < it } ?: false
        return HazardInjury(injured = injured, protectedCrew = if (protector != null) struck else null, died = died)
    }

    private fun requireVotes(shuttle: Shuttle, votes: Map<String, CrewDecision>) {
        val names = shuttle.crew.map { it.name }
        require(votes.keys == names.toSet()) { "Every crew member aboard votes once: expected $names, had ${votes.keys}" }
        votes.forEach { (voter, vote) ->
            val protect = vote.protect ?: return@forEach
            require(protect != voter) { "$voter can't protect themselves (A.2)" }
            require(protect in names) { "$voter protects $protect, who isn't aboard" }
        }
    }
}
