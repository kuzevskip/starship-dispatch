package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.Recruits
import kotlin.random.Random
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The 6 sector events. GDD 2.11, A.10.
 *
 * @param title the event's name as A.10 lists it.
 * @param recruit the recruit the event can bring aboard (E1 Kade, E2 Mira), or `null`.
 */
@Serializable
enum class SectorEvent(val title: String, val recruit: String?) {
    @SerialName("E1") DISTRESS_BEACON("Distress beacon: stranded miners", Recruits.kade.name),
    @SerialName("E2") MEDICAL_FRIGATE_WRECK("Medical frigate wreck", Recruits.mira.name),
    @SerialName("E3") ION_CURRENT("Ion current", null),
    @SerialName("E4") DERELICT_REFINERY("Derelict refinery", null),
    @SerialName("E5") PASSING_FREIGHTER("Passing freighter", null),
    @SerialName("E6") OLD_GRUDGE("Old grudge", null),
}

/**
 * One choice of a sector event, with the effects shown before choosing (2.11). Only the resource and storm effects
 * are held here; they decide whether the option is offered (A.10).
 *
 * @param choice the option's letter: A, B or C (2.11: 2-3 choices).
 * @param stormMinutes how the storm's arrival moves, in ship minutes: positive is later, negative is sooner.
 * @param fuel the change in fuel.
 * @param ore the change in ore.
 */
@Serializable
data class SectorEventOption(
    val event: SectorEvent,
    val choice: String,
    val label: String,
    val stormMinutes: Long = 0,
    val fuel: Int = 0,
    val ore: Int = 0,
) {
    init {
        require(choice in CHOICES) { "An event's choices are A, B or C, was $choice" }
    }

    companion object {
        val CHOICES: List<String> = listOf("A", "B", "C")
    }
}

/**
 * What choosing an option leaves the ship with. GDD 2.11, A.10.
 *
 * @param stormMinutes how the storm's arrival moved, in ship minutes (positive: later).
 */
data class SectorEventOutcome(
    val option: SectorEventOption,
    val fuel: Int,
    val ore: Int,
    val stormMinutes: Long,
) {
    init {
        require(fuel >= 0 && ore >= 0) { "Fuel and ore can't be negative, were $fuel and $ore" }
    }
}

/**
 * Sector events: which event is drawn on arrival, which options are offered, and E3 Ion current. GDD 2.11, A.10.
 *
 * - Three per run, on arrival in Sectors 2, 3 and 4, no repeats.
 * - **Priority:** if the crew is down to 3 or fewer, E1 or E2 is drawn while a recruit is available; if the storm
 *   is 1 sector away or closer, E3 is drawn; otherwise random among the events whose "Drawn when" holds.
 * - Options the player can't afford, or that would let the storm reach the ship, aren't offered (every event has a
 *   safe option, A.9).
 *
 * | # | Event | Drawn when |
 * |---|---|---|
 * | E1 | Distress beacon | Kade hasn't joined |
 * | E2 | Medical frigate wreck | Mira hasn't joined |
 * | E3 | Ion current | Always drawn when the storm is 1 sector away or closer |
 * | E4 | Derelict refinery | - |
 * | E5 | Passing freighter | - |
 * | E6 | Old grudge | Two crew have a score of -1 or lower toward each other |
 *
 * Random draws use [Random.nextInt] over the candidates in table order (4.6 stage 8).
 */
object SectorEvents {
    /** Events are drawn on arrival in these sectors (2.11, A.10). */
    val ARRIVAL_SECTORS: IntRange = 2..4

    /** Three per run (A.10). */
    const val EVENTS_PER_RUN = 3

    /** A crew of this many or fewer draws a recruit event while a recruit is available (2.11, A.10). */
    const val RECRUIT_PRIORITY_MAX_CREW = 3

    /** The storm advances 1 sector for every 4 hours of ship time (2.10). */
    const val STORM_SHIP_MINUTES_PER_SECTOR = 4L * 60L

    /** E3 is drawn when the storm is 1 sector away or closer (2.11, A.10). */
    const val STORM_CLOSE_SECTORS = 1L

    /** E6: a score of -1 or lower (A.10). */
    const val GRUDGE_AT_OR_BELOW = -1

    /** E3 A: the storm arrives 2h later (A.10). */
    const val ION_CURRENT_STORM_MINUTES = 2L * 60L

    /** E3 A: -40 fuel (A.10). */
    const val ION_CURRENT_FUEL = -40

    /** E3 A) Ride the current: storm 2h later; -40 fuel. */
    val rideTheCurrent = SectorEventOption(
        event = SectorEvent.ION_CURRENT,
        choice = "A",
        label = "Ride the current",
        stormMinutes = ION_CURRENT_STORM_MINUTES,
        fuel = ION_CURRENT_FUEL,
    )

    /** E3 B) Stay on course. */
    val stayOnCourse = SectorEventOption(event = SectorEvent.ION_CURRENT, choice = "B", label = "Stay on course")

    /** E3's choices, in letter order (A.10). */
    val ionCurrentOptions: List<SectorEventOption> = listOf(rideTheCurrent, stayOnCourse)

    /** Whether an event is drawn on arrival in [sector] (2.11, A.10). */
    fun drawsOnArrival(sector: Int): Boolean = sector in ARRIVAL_SECTORS

    /** Whether the storm is 1 sector away or closer, given the ship minutes until it reaches the ship (2.10, A.10). */
    fun stormIsClose(stormMinutesLeft: Long): Boolean =
        stormMinutesLeft <= STORM_CLOSE_SECTORS * STORM_SHIP_MINUTES_PER_SECTOR

    /** Whether two crew among [crew] hold a score of -1 or lower toward each other (E6, A.10). */
    fun hasGrudge(crew: List<String>, relationships: Relationships): Boolean {
        val names = crew.distinct()
        return names.withIndex().any { (i, a) ->
            names.drop(i + 1).any { b ->
                relationships.score(a, b) <= GRUDGE_AT_OR_BELOW || relationships.score(b, a) <= GRUDGE_AT_OR_BELOW
            }
        }
    }

    /** Whether [event]'s "Drawn when" condition holds (A.10). E3, E4 and E5 can always be drawn at random. */
    fun isEligible(
        event: SectorEvent,
        crew: List<String>,
        recruitsJoined: Set<String>,
        relationships: Relationships,
    ): Boolean = when (event) {
        SectorEvent.DISTRESS_BEACON, SectorEvent.MEDICAL_FRIGATE_WRECK -> event.recruit !in recruitsJoined
        SectorEvent.ION_CURRENT, SectorEvent.DERELICT_REFINERY, SectorEvent.PASSING_FREIGHTER -> true
        SectorEvent.OLD_GRUDGE -> hasGrudge(crew, relationships)
    }

    /**
     * Draws the event for arrival in [sector] (2.11, A.10).
     *
     * @param crew the living crew's names.
     * @param recruitsJoined the recruits who have joined this run (alive or not).
     * @param stormMinutesLeft ship minutes until the storm reaches the ship, on arrival.
     * @param alreadyDrawn the events drawn earlier this run; none repeats.
     */
    fun draw(
        sector: Int,
        crew: List<String>,
        recruitsJoined: Set<String>,
        stormMinutesLeft: Long,
        relationships: Relationships,
        alreadyDrawn: Set<SectorEvent>,
        random: Random,
    ): SectorEvent {
        require(drawsOnArrival(sector)) { "Events are drawn on arrival in Sectors $ARRIVAL_SECTORS, not $sector" }
        require(alreadyDrawn.size < EVENTS_PER_RUN) { "$EVENTS_PER_RUN events per run, already had ${alreadyDrawn.size}" }
        require(stormMinutesLeft >= 0) { "The storm has reached the ship: no more events" }
        require(crew.toSet().size == crew.size) { "A crew member is listed once" }
        require(crew.size <= Recruits.MAX_CREW) { "At most ${Recruits.MAX_CREW} crew, had ${crew.size}" }
        val recruitNames = Recruits.all.map { it.name }
        crew.filter { it in recruitNames }.forEach {
            require(it in recruitsJoined) { "$it is aboard, so they have joined" }
        }

        val undrawn = SectorEvent.entries.filter { it !in alreadyDrawn }
        if (crew.size <= RECRUIT_PRIORITY_MAX_CREW) {
            val recruitEvents = undrawn.filter { it.recruit != null && it.recruit !in recruitsJoined }
            if (recruitEvents.isNotEmpty()) return recruitEvents[random.nextInt(recruitEvents.size)]
        }
        if (stormIsClose(stormMinutesLeft) && SectorEvent.ION_CURRENT in undrawn) return SectorEvent.ION_CURRENT
        val eligible = undrawn.filter { isEligible(it, crew, recruitsJoined, relationships) }
        check(eligible.isNotEmpty()) { "No event can be drawn: already drew $alreadyDrawn" }
        return eligible[random.nextInt(eligible.size)]
    }

    /**
     * Whether [option] is offered: the player can afford it, and it doesn't let the storm reach the ship. The storm
     * reaches the ship only once ship time passes its arrival, so arriving exactly now is still safe (A.9, A.10).
     */
    fun isOffered(option: SectorEventOption, fuel: Int, ore: Int, stormMinutesLeft: Long): Boolean =
        fuel + option.fuel >= 0 && ore + option.ore >= 0 && stormMinutesLeft + option.stormMinutes >= 0

    /** The options of [options] that are offered (A.10). Every event has a safe option (A.9). */
    fun offered(options: List<SectorEventOption>, fuel: Int, ore: Int, stormMinutesLeft: Long): List<SectorEventOption> {
        require(fuel >= 0 && ore >= 0) { "Fuel and ore can't be negative, were $fuel and $ore" }
        val result = options.filter { isOffered(it, fuel, ore, stormMinutesLeft) }
        check(result.isNotEmpty()) { "Every event has a safe option" }
        return result
    }

    /** E3's offered options (A.10): Ride the current needs 40 fuel; Stay on course is always offered. */
    fun ionCurrentOffered(fuel: Int, ore: Int, stormMinutesLeft: Long): List<SectorEventOption> =
        offered(ionCurrentOptions, fuel, ore, stormMinutesLeft)

    /** Applies [option]'s resource effects and reports its storm effect (2.11). It must be offered. */
    fun choose(option: SectorEventOption, fuel: Int, ore: Int, stormMinutesLeft: Long): SectorEventOutcome {
        require(isOffered(option, fuel, ore, stormMinutesLeft)) { "${option.event} ${option.choice} isn't offered" }
        return SectorEventOutcome(option, fuel + option.fuel, ore + option.ore, option.stormMinutes)
    }
}
