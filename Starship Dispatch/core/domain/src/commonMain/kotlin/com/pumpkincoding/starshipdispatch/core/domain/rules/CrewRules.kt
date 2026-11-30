package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait

/**
 * Crew rules: the actions a crew member may vote for and their fallback vote without AI. GDD A.5, 3.2.
 *
 * The rules set the options; the Crew Agent chooses among them (3.2). Normally only the trait's actions are
 * allowed. A strong memory that applies (A.7) adds exactly the action it justifies, so out-of-character
 * choices can only come from memories.
 *
 * | Trait | Allowed actions | Fallback vote |
 * |---|---|---|
 * | Reckless | Push deeper, Proceed | Push deeper |
 * | Cautious | Proceed, Abort | Abort on 3★+ or while a crewmate is injured on the ship; otherwise Proceed |
 * | Greedy | Push deeper, Proceed | Push deeper on 3★+ and at Opportunity hazards; otherwise Proceed |
 * | Loyal | by order (see [traitActions]) | Push deeper · Abort on 3★+, otherwise Proceed · Proceed; protects a Bonded crewmate |
 *
 * | Strong memory | Adds | Fallback vote |
 * |---|---|---|
 * | CREWMATE_DIED_AFTER_MY_DECISION | Abort | Abort, and protect the lowest-ranked crewmate aboard |
 * | MY_DISOBEDIENCE_HURT_CREWMATE | The order's action | Push deeper under "Bring it home"; Abort under "Nobody gets hurt" |
 */
object CrewRules {
    /** Cautious, Greedy and Loyal ("Nobody gets hurt") votes change on planets of this many stars or more (A.5). */
    const val HIGH_DANGER_STARS = 3

    /** A crew member's vote when no AI is used: an action and, optionally, the crewmate they protect (B.3 fields). */
    data class FallbackVote(
        val action: Action,
        val protect: String?,
    )

    /** The actions a crew member's trait allows, before any memory adds one. A Loyal's depend on the order. A.5. */
    fun traitActions(trait: Trait, order: Order): List<Action> = when (trait) {
        Trait.RECKLESS, Trait.GREEDY -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
        Trait.CAUTIOUS -> listOf(Action.PROCEED, Action.ABORT)
        Trait.LOYAL -> when (order) {
            Order.BRING_IT_HOME -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
            Order.NOBODY_GETS_HURT -> listOf(Action.PROCEED, Action.ABORT)
            Order.YOUR_CALL -> listOf(Action.PUSH_DEEPER, Action.PROCEED, Action.ABORT)
        }
    }

    /**
     * The action an order calls for: Push deeper under "Bring it home", Abort under "Nobody gets hurt",
     * none under "Your call". A.5, 3.2.
     */
    fun orderAction(order: Order): Action? = when (order) {
        Order.BRING_IT_HOME -> Action.PUSH_DEEPER
        Order.NOBODY_GETS_HURT -> Action.ABORT
        Order.YOUR_CALL -> null
    }

    /**
     * The action a strong memory adds when it applies (A.5, 3.2). Normal memory types add none.
     * Call it only for memories that apply ([CrewMemory.appliesTo]).
     */
    fun actionAddedBy(memory: CrewMemory, order: Order): Action? = when (memory.type) {
        MemoryType.CREWMATE_DIED_AFTER_MY_DECISION -> Action.ABORT
        MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE -> orderAction(order)
        else -> null
    }

    /** The crew member's strong memories that apply at this hazard (A.7), given the crewmates [aboard] with them. */
    fun applyingMemories(
        memories: CrewMemoryLog,
        sector: Int,
        hazard: Hazard,
        order: Order,
        aboard: List<CrewMember>,
    ): List<CrewMemory> = memories.applying(sector, hazard, order, crewmateAboard = aboard.isNotEmpty())

    /**
     * The `allowedActions` for one vote (B.1): the trait's actions plus the action each applying strong memory
     * adds, in the order push_deeper, proceed, abort (B.2). 3.2, A.5.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param sector the current sector, which decides whether a memory is still strong.
     */
    fun allowedActions(
        member: CrewMember,
        order: Order,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
    ): List<Action> {
        requireAboard(member, aboard)
        val added = applyingMemories(memories, sector, hazard, order, aboard).mapNotNull { actionAddedBy(it, order) }
        val allowed = traitActions(member.trait, order).toSet() + added
        return Action.entries.filter { it in allowed }
    }

    /**
     * The vote a crew member casts without AI. A.5.
     *
     * An applying CREWMATE_DIED_AFTER_MY_DECISION memory turns the vote to Abort and protects the lowest-ranked
     * crewmate aboard (the first of them in [aboard] order on a tie). Otherwise an applying
     * MY_DISOBEDIENCE_HURT_CREWMATE memory turns the vote to the order's action. Otherwise the trait decides.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param crewInjuredOnShip whether a crewmate is injured on the ship (`injuredOnShip` in B.1), a Cautious trigger.
     * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects, if any (A.4 decides who is
     *   Bonded). Must be one of [aboard].
     */
    fun fallbackVote(
        member: CrewMember,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String? = null,
    ): FallbackVote {
        requireAboard(member, aboard)
        require(bondedCrewmate == null || aboard.any { it.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
        val applying = applyingMemories(memories, sector, hazard, order, aboard)

        if (applying.any { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }) {
            return FallbackVote(Action.ABORT, protect = aboard.minByOrNull { it.rank }?.name)
        }

        val traitVote = traitFallback(member.trait, order, planet, hazard, crewInjuredOnShip, bondedCrewmate)
        if (applying.any { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }) {
            orderAction(order)?.let { return traitVote.copy(action = it) }
        }
        return traitVote
    }

    /** The trait's usual choice (A.5). */
    private fun traitFallback(
        trait: Trait,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String?,
    ): FallbackVote {
        val highDanger = planet.danger >= HIGH_DANGER_STARS
        return when (trait) {
            Trait.RECKLESS -> FallbackVote(Action.PUSH_DEEPER, null)
            Trait.CAUTIOUS ->
                FallbackVote(if (highDanger || crewInjuredOnShip) Action.ABORT else Action.PROCEED, null)
            Trait.GREEDY -> FallbackVote(
                if (highDanger || hazard.category == HazardCategory.OPPORTUNITY) Action.PUSH_DEEPER else Action.PROCEED,
                null,
            )
            Trait.LOYAL -> {
                val action = when (order) {
                    Order.BRING_IT_HOME -> Action.PUSH_DEEPER
                    Order.NOBODY_GETS_HURT -> if (highDanger) Action.ABORT else Action.PROCEED
                    Order.YOUR_CALL -> Action.PROCEED
                }
                FallbackVote(action, bondedCrewmate)
            }
        }
    }

    private fun requireAboard(member: CrewMember, aboard: List<CrewMember>) {
        require(aboard.none { it.name == member.name }) { "aboard lists the other crew members, not ${member.name}" }
        require(aboard.size <= 2) { "A shuttle carries at most 3 crew, so at most 2 crewmates, had ${aboard.size}" }
        require(aboard.map { it.name }.toSet().size == aboard.size) { "A crew member can't be aboard twice" }
    }
}
