package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrades
import com.pumpkincoding.starshipdispatch.core.domain.contract.MissionReport
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.rules.GeneratedPlanet
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardCycle
import com.pumpkincoding.starshipdispatch.core.domain.rules.SealedMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClock
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialProgress
import kotlinx.serialization.Serializable

/**
 * A planet on offer in the current sector (GDD 2.5, A.6). [visited] planets can't be visited again; a planet whose
 * mission was aborted at its first hazard is offered again when the shuttle returns.
 */
@Serializable
data class OfferedPlanet(
    val id: String,
    val generated: GeneratedPlanet,
    val visited: Boolean = false,
)

/**
 * A shuttle that is out (GDD 2.9): its mission was worked out at launch and stays sealed until it returns
 * (4.6 stage 9). [planetId] is `null` for a tutorial mission, which flies to a fixed planet (A.9).
 *
 * @param launchedAtShipSeconds the ship time of the launch, in seconds.
 */
@Serializable
data class ShuttleOut(
    val missionId: String,
    val planetId: String?,
    val tutorialMission: TutorialMission? = null,
    val launchedAtShipSeconds: Long,
    val mission: SealedMission,
) {
    init {
        require((planetId == null) == (tutorialMission != null)) { "A shuttle flies to a sector planet or a tutorial one" }
        require(launchedAtShipSeconds >= 0) { "Ship time can't be negative, was $launchedAtShipSeconds" }
    }

    /** When the shuttle is home, in ship seconds. */
    val returnsAtShipSeconds: Long get() = launchedAtShipSeconds + mission.returnSeconds

    /** When the Bridge countdown changes because the crew turned back, in ship seconds (2.9), or `null`. */
    val turnsBackAtShipSeconds: Long? get() = mission.turnBackSeconds?.let { launchedAtShipSeconds + it }

    /** Who is aboard. */
    val crew: List<String> get() = mission.launch.shuttle.crew.map { it.name }
}

/** A returned mission whose report the player hasn't collected yet (GDD 2.4 Collect). Its results are applied. */
@Serializable
data class PendingReport(
    val missionId: String,
    val report: MissionReport,
    val tutorialMission: TutorialMission? = null,
)

/**
 * One run of Starship Dispatch, as saved between app launches (GDD v1.5 F37; 2.1, 2.9, 2.10, A.9).
 *
 * Ship time is kept in whole minutes by [clock] plus [shipSecondsRemainder] (0 to 59), because mission times are
 * exact seconds (A.8).
 *
 * @param seed the run's random seed; every random draw is derived from it and [randomDraws], so a saved run plays
 *   on exactly as it would have.
 * @param updatedAtEpochMillis the real time this state was last brought up to date (only whole seconds are used).
 * @param crew the living crew and their memories, in the starting order.
 * @param injuries each injured living crew member's ship minutes until recovery (A.3).
 * @param planets the current sector's planets, in offer order (Deep Scan planets after the first four).
 */
@Serializable
data class RunState(
    val seed: Long,
    val randomDraws: Long = 0,
    val updatedAtEpochMillis: Long,
    val clock: ShipClock = ShipClock(),
    val shipSecondsRemainder: Int = 0,
    val fuel: Int = 0,
    val ore: Int = 0,
    /** The modules bought with ore (2.12); none at the start. A save from before upgrades reads as none. */
    val upgrades: Upgrades = Upgrades(),
    val crew: List<CrewRecord>,
    val crewLost: List<String> = emptyList(),
    val relationships: Relationships = Relationships(),
    val injuries: Map<String, Long> = emptyMap(),
    val tutorial: TutorialProgress = TutorialProgress(),
    val planets: List<OfferedPlanet>,
    val hazardCycle: HazardCycle = HazardCycle(),
    val shuttles: List<ShuttleOut> = emptyList(),
    val reports: List<PendingReport> = emptyList(),
    val missionsLaunched: Int = 0,
) {
    init {
        require(shipSecondsRemainder in 0..59) { "Seconds past the minute are 0 to 59, was $shipSecondsRemainder" }
        require(fuel >= 0 && ore >= 0) { "Fuel and ore can't be negative, were $fuel and $ore" }
        val names = crew.map { it.member.name }
        require(names.toSet().size == names.size) { "A crew member is listed once" }
        require(crewLost.none { it in names }) { "A crew member is either alive or lost" }
        injuries.forEach { (name, minutes) ->
            require(name in names) { "Injured $name isn't among the living crew" }
            require(minutes > 0) { "$name's recovery must be in the future, was $minutes" }
        }
        val aboard = shuttles.flatMap { it.crew }
        require(aboard.toSet().size == aboard.size) { "A crew member flies in one shuttle at a time" }
        require(planets.map { it.id }.toSet().size == planets.size) { "Planet IDs are unique" }
    }

    /** All ship time so far, in seconds. */
    val shipSeconds: Long get() = clock.shipMinutes * SECONDS_PER_MINUTE + shipSecondsRemainder

    /** The crew members flying right now. */
    val crewOut: Set<String> get() = shuttles.flatMap { it.crew }.toSet()

    fun crewRecord(name: String): CrewRecord? = crew.firstOrNull { it.member.name == name }

    fun planet(id: String): OfferedPlanet? = planets.firstOrNull { it.id == id }

    fun shuttle(missionId: String): ShuttleOut? = shuttles.firstOrNull { it.missionId == missionId }

    /** The shuttles out, in launch order: the Bridge shows them as Shuttle 1, 2, … (GDD 2.3). */
    val shuttlesInLaunchOrder: List<ShuttleOut>
        get() = shuttles.sortedBy { it.missionId.removePrefix("m-").toIntOrNull() ?: 0 }

    /** Who is injured or out on a shuttle (GDD v1.5 2.3 Crew); a crew member flying is listed by their shuttle. */
    val crewStatus: Map<String, CrewStatus>
        get() = injuries.mapValues { (_, minutes) -> CrewStatus.Injured(minutes, inMedbay = upgrades.medbay) as CrewStatus } +
            shuttlesInLaunchOrder.flatMapIndexed { i, out -> out.crew.map { it to CrewStatus.OnShuttle(i + 1) } }

    companion object {
        const val SECONDS_PER_MINUTE = 60L
    }
}
