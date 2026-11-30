# F22, attempt 1: reply

## Summary

Added `Tutorial` (rules package) with `TutorialMission`, `TutorialProgress`, `TutorialLockedAction` and `TutorialLaunchError`. It seals GDD 2.2's two scripted missions with fixed outcomes as `SealedMission`s on two 2-minute 1★ planets (A.9). Mission 1 is Okafor pushing with Reyes for 30 fuel, back after 2.5 minutes. Mission 2 is Okafor aborting at the cave-in with "Not again. Not like Tomas.", tagged Acted against type for Tomas and back after 1 minute. Votes come from the rules version using the crew's memories, and `MissionReturn` applies the sealed missions as usual. A.9's locks are in place until both missions are collected: Deep Scan, Rest, Recall, upgrades and jumping are locked, the storm holds, and only the tutorial missions can be launched.

## Questions for the developer

- 2.2/A.9: the first tutorial mission's hazard isn't named. It must be Fauna or Environmental: an Opportunity push would bring 40 fuel, not 30, and a Structural one would trigger Okafor's Tomas memory. It is currently a parameter; which hazard is it?
- 2.2: no Captain's Order is given for the second tutorial mission (Okafor and Lin at the cave-in). It is currently a parameter; which order is used?
- 2.2: the tutorial gives only Okafor's cave-in quote. Reyes's and Lin's votes and quotes, and Okafor's mission-1 quote, are not given; they currently come from the rules version (A.5) and the fallback quotes. Is that intended?
- A.9 vs 2.5: tutorial missions take 2 minutes, while a 1★ planet's planned duration is 10 minutes. The A.8 multipliers were applied to 2 minutes: 2.5 minutes for the push, 1 minute for the abort. Is that right?
- 2.5/A.8: the second tutorial mission aborts at its first hazard, so by rule its planet stays available. Should the tutorial ore planet stay on offer after the tutorial, or leave with the tutorial?
- 2.2/A.5: under the fallback rules, Okafor's death-memory abort protects Lin. Lin is then shielded and gets PROTECTED_BY and OVERRULED_BY memories, plus a +1 relationship score toward Okafor. Is that intended for the tutorial?
- A.9: must the second tutorial mission wait until the first is collected, or can both be launched at once with the two shuttles? Okafor flies both, so they can't be simultaneous in practice; no order is enforced now.
- A.9: the tutorial's fixed outcomes still report the A.1 safety chance for the push (87%), although the pass is scripted. Should the report omit it?

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Tutorial.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.RulesCrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import kotlinx.serialization.Serializable

/** The two scripted tutorial missions, in the order GDD 2.2 lists them. */
@Serializable
enum class TutorialMission {
    /** Okafor leads Reyes to a 1-star fuel planet with "Bring it home" and pushes deeper (2.2). */
    FIRST,

    /** Okafor leads Lin to a 1-star ore planet and aborts at a cave-in, remembering Tomas (2.2). */
    SECOND,
}

/**
 * Which tutorial missions have been launched and collected. GDD A.9, 2.2.
 *
 * A mission is collected when its shuttle has returned and its result was applied. The tutorial is over once both
 * are collected.
 */
@Serializable
data class TutorialProgress(
    val launched: Set<TutorialMission> = emptySet(),
    val collected: Set<TutorialMission> = emptySet(),
) {
    init {
        require(launched.containsAll(collected)) { "Only a launched mission can be collected, had $collected of $launched" }
    }

    /** Both tutorial missions are collected (A.9). */
    val isComplete: Boolean get() = collected.containsAll(TutorialMission.entries)

    fun launch(mission: TutorialMission): TutorialProgress {
        require(mission !in launched) { "Tutorial mission $mission was already launched" }
        return copy(launched = launched + mission)
    }

    fun collect(mission: TutorialMission): TutorialProgress {
        require(mission in launched) { "Tutorial mission $mission wasn't launched" }
        require(mission !in collected) { "Tutorial mission $mission was already collected" }
        return copy(collected = collected + mission)
    }
}

/** The actions locked until both tutorial missions are collected (A.9). */
enum class TutorialLockedAction {
    DEEP_SCAN,
    REST,
    RECALL,
    UPGRADE,
    JUMP,
}

/** Why a launch isn't allowed by the tutorial (A.9). */
sealed interface TutorialLaunchError : Error {
    /** Sector 1's planets unlock only after both tutorial missions are collected (A.9). */
    data object SectorPlanetsLocked : TutorialLaunchError

    /** Each scripted tutorial mission is flown once. */
    data object AlreadyLaunched : TutorialLaunchError
}

/**
 * The tutorial: two scripted missions with fixed outcomes, and the locks that hold until both are collected.
 * GDD 2.2 (First session), A.9 (Tutorial).
 *
 * - Two fixed 1-star planets outside Sector 1's four, 2 minutes each, with fixed outcomes (A.9).
 * - Mission 1: Okafor leads Reyes to a 1-star fuel planet with "Bring it home". Okafor pushes deeper; they bring
 *   back 30 fuel instead of 20, a little late (2.2).
 * - Mission 2: Okafor leads Lin to a 1-star ore planet. At a cave-in, Reckless Okafor votes Abort: "Not again. Not
 *   like Tomas." The report marks Acted against type, remembers Tomas (2.2).
 * - Deep Scan, Rest, Recall, upgrades and jumping are locked, and the storm doesn't move, until both missions are
 *   collected. Only the two tutorial missions can be launched until then; Sector 1's four planets unlock after.
 *   Ship time still runs, so injury timers do too; only the storm holds (A.9).
 *
 * The votes come from the rules version (3.5, [RulesCrewDecider]) with the crew's memories, which give Okafor's
 * scripted actions; Okafor's cave-in quote is the GDD's line. The outcome is fixed: no random draw is made, and a
 * hazard the leader doesn't abort is passed. The result is a [SealedMission] applied at return by [MissionReturn].
 */
object Tutorial {
    /** The tutorial is played in Sector 1. */
    const val SECTOR = 1

    /** Each tutorial mission's planned duration: 2 minutes (A.9). */
    const val PLANNED_MINUTES = 2L

    const val PLANNED_SECONDS = PLANNED_MINUTES * CargoAndTime.SECONDS_PER_MINUTE

    /** A tutorial planet meets one hazard (1-star, 2.5). */
    const val HAZARD_NUMBER = 1

    /** Okafor's quote at the cave-in (2.2). */
    const val OKAFOR_CAVE_IN_QUOTE = "Not again. Not like Tomas."

    /** Mission 1's planet: 1-star fuel (2.2). */
    val firstPlanet = Planet(Resource.FUEL, danger = 1)

    /** Mission 2's planet: 1-star ore (2.2). */
    val secondPlanet = Planet(Resource.ORE, danger = 1)

    /** Mission 1's order: "Bring it home" (2.2). */
    val firstOrder = Order.BRING_IT_HOME

    /** Mission 2's hazard: a cave-in (2.2). */
    val secondHazard: Hazard = Hazards.caveIn

    /** Okafor leads Reyes (2.2). */
    val firstShuttle = Shuttle(listOf(StartingCrew.okafor, StartingCrew.reyes), leader = StartingCrew.okafor)

    /** Okafor leads Lin (2.2). */
    val secondShuttle = Shuttle(listOf(StartingCrew.okafor, StartingCrew.lin), leader = StartingCrew.okafor)

    /** The categories at which mission 1's push brings 30 fuel and Okafor's Tomas memory doesn't apply (2.2, A.8). */
    val FIRST_HAZARD_CATEGORIES: Set<HazardCategory> = setOf(HazardCategory.FAUNA, HazardCategory.ENVIRONMENTAL)

    fun planet(mission: TutorialMission): Planet = when (mission) {
        TutorialMission.FIRST -> firstPlanet
        TutorialMission.SECOND -> secondPlanet
    }

    fun shuttle(mission: TutorialMission): Shuttle = when (mission) {
        TutorialMission.FIRST -> firstShuttle
        TutorialMission.SECOND -> secondShuttle
    }

    /** Deep Scan, Rest, Recall, upgrades and jumping are locked until both missions are collected (A.9). */
    fun isLocked(progress: TutorialProgress, action: TutorialLockedAction): Boolean = !progress.isComplete

    /** The storm doesn't move until both missions are collected (A.9). Ship time still runs. */
    fun stormMoves(progress: TutorialProgress): Boolean = progress.isComplete

    /** Sector 1's four planets unlock after both missions are collected (A.9). */
    fun sectorPlanetsUnlocked(progress: TutorialProgress): Boolean = progress.isComplete

    /**
     * Why a launch is refused by the tutorial, or `null` when the tutorial allows it (A.9).
     *
     * @param mission the tutorial mission to launch, or `null` for one of the sector's planets.
     */
    fun launchBlockedBy(progress: TutorialProgress, mission: TutorialMission?): TutorialLaunchError? = when {
        mission == null -> if (progress.isComplete) null else TutorialLaunchError.SectorPlanetsLocked
        mission in progress.launched -> TutorialLaunchError.AlreadyLaunched
        else -> null
    }

    /** The starting crew's memories (Okafor's backstory, 2.6). */
    fun startingMemories(): Map<String, CrewMemoryLog> =
        StartingCrew.all.associate { it.name to CrewMemoryLog.starting(it) }

    /**
     * Mission 1, sealed: Okafor pushes deeper and the crew get past the hazard; 30 fuel, back after 2.5 minutes.
     *
     * @param hazard the hazard met; the GDD doesn't name it, but it must be Fauna or Environmental (pushing at an
     *   Opportunity hazard would double the share, and a Structural one would bring back Okafor's Tomas memory).
     */
    fun firstMission(
        hazard: Hazard,
        ship: ShipStatus,
        quotes: FallbackQuotes,
        relationships: Relationships = Relationships(),
        memories: Map<String, CrewMemoryLog> = startingMemories(),
    ): SealedMission {
        require(hazard.category in FIRST_HAZARD_CATEGORIES) {
            "Mission 1's hazard must be Fauna or Environmental, was ${hazard.category}"
        }
        return seal(
            shuttle = firstShuttle,
            planet = firstPlanet,
            hazard = hazard,
            order = firstOrder,
            ship = ship,
            quotes = quotes,
            relationships = relationships,
            memories = memories,
            scriptedAction = Action.PUSH_DEEPER,
            scriptedQuote = null,
        )
    }

    /**
     * Mission 2, sealed: Okafor aborts at the cave-in, remembering Tomas; nothing brought back, home after 1 minute.
     *
     * @param order the Captain's Order; the GDD doesn't give one for this mission.
     */
    fun secondMission(
        order: Order,
        ship: ShipStatus,
        quotes: FallbackQuotes,
        relationships: Relationships = Relationships(),
        memories: Map<String, CrewMemoryLog> = startingMemories(),
    ): SealedMission = seal(
        shuttle = secondShuttle,
        planet = secondPlanet,
        hazard = secondHazard,
        order = order,
        ship = ship,
        quotes = quotes,
        relationships = relationships,
        memories = memories,
        scriptedAction = Action.ABORT,
        scriptedQuote = OKAFOR_CAVE_IN_QUOTE,
    )

    /** Return time in exact seconds of a 2-minute mission whose one hazard ended with [action] (A.8 multipliers). */
    fun returnSeconds(action: Action): Long {
        val percent = CargoAndTime.returnTimePercent(action).toLong()
        val base = CargoAndTime.BASE_PERCENT.toLong()
        return (PLANNED_SECONDS * percent + base - 1) / base
    }

    private fun seal(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        order: Order,
        ship: ShipStatus,
        quotes: FallbackQuotes,
        relationships: Relationships,
        memories: Map<String, CrewMemoryLog>,
        scriptedAction: Action,
        scriptedQuote: String?,
    ): SealedMission {
        val names = shuttle.crew.map { it.name }
        val launch = MissionLaunch(
            shuttle = shuttle,
            planet = planet,
            hazards = listOf(hazard),
            order = order,
            sector = SECTOR,
            ship = ship,
            relationships = relationships,
            memories = memories.filterKeys { it in names },
            fuelRefinery = false,
        )
        val leader = shuttle.leader
        val decider = RulesCrewDecider(quotes)
        val votes = shuttle.crew.map { member ->
            var decision = decider.vote(request(launch, member, hazard))
            if (member.name == leader.name) {
                require(decision.action == scriptedAction) {
                    "The script has ${leader.name} vote $scriptedAction, but his memories give ${decision.action}"
                }
                if (scriptedQuote != null) decision = decision.copy(reason = scriptedQuote)
            }
            SealedVote(member.name, decision)
        }
        val leaderVote = votes.first { it.crew == leader.name }.decision
        val action = leaderVote.action
        val aborted = action == Action.ABORT
        val chance = SafetyCheck.chance(shuttle, planet, hazard, action, relationships.bondedPairAboard(names))
        val cargo = if (aborted) 0 else CargoAndTime.hazardCargo(planet, hazard, action, shuttle.crew, fuelRefinery = false)
        val resolution = HazardResolution(
            hazard = hazard,
            decision = action,
            decidedBy = leader.name,
            safetyChance = chance,
            passed = !aborted,
            cargo = cargo,
            injury = null,
            shielded = if (aborted) leaderVote.protect else null,
            leaderTag = HazardResolver.leaderTag(leader, order, action),
            overruled = votes.filter { it.crew != leader.name && it.decision.action != action }.map { it.crew },
        )
        val end = returnSeconds(action)
        val outcome = MissionOutcome(
            resource = planet.resource,
            cargo = cargo,
            returnSeconds = end,
            planetStillAvailable = CargoAndTime.planetStillAvailable(listOf(resolution.step)),
        )
        return SealedMission(
            launch = launch,
            hazards = listOf(SealedHazard(HAZARD_NUMBER, votes, resolution, startSeconds = 0L, endSeconds = end)),
            outcome = outcome,
            // An Abort turns back halfway through the part of the trip (2.9); the last hazard passed returns on time.
            turnBackSeconds = if (aborted) end / 2 else null,
            // No storm-tracking beacon in the tutorial, and the storm holds anyway (2.7, A.9).
            stormDelayMinutes = 0L,
        )
    }

    private fun request(launch: MissionLaunch, member: CrewMember, hazard: Hazard): CrewDecisionRequest {
        val others = launch.shuttle.crew.filter { it.name != member.name }
        val bonded = if (member.trait == Trait.LOYAL) {
            val bondedNames = launch.relationships.bondedCrewmates(member.name, others.map { it.name })
            others.filter { it.name in bondedNames }.minByOrNull { it.rank }?.name
        } else {
            null
        }
        return CrewDecisionRequest(
            crewMember = member,
            isLeader = member.name == launch.shuttle.leader.name,
            memories = launch.memoriesOf(member.name),
            sector = launch.sector,
            aboard = others.map { CrewmateAboard(it, launch.relationships.score(member.name, it.name)) },
            planet = launch.planet,
            hazard = hazard,
            hazardNumber = HAZARD_NUMBER,
            missionSoFar = MissionSoFar(),
            order = launch.order,
            ship = launch.ship,
            bondedCrewmate = bonded,
        )
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/TutorialTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTag
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorialTest {
    private val quotes = FallbackQuotes { member, action, _ -> "${member.name} $action" }
    private val ship = ShipStatus(fuel = 0, fuelNeededToJump = 125, stormShipHours = 10.0)

    private fun first() = Tutorial.firstMission(Hazards.territorialBeast, ship, quotes)
    private fun second(order: Order = Order.BRING_IT_HOME) = Tutorial.secondMission(order, ship, quotes)

    @Test
    fun tutorialPlanetsAreOneStarAndTwoMinutes() {
        assertEquals(1, Tutorial.firstPlanet.danger)
        assertEquals(Resource.FUEL, Tutorial.firstPlanet.resource)
        assertEquals(1, Tutorial.secondPlanet.danger)
        assertEquals(Resource.ORE, Tutorial.secondPlanet.resource)
        assertEquals(2L, Tutorial.PLANNED_MINUTES)
        assertEquals(120L, Tutorial.PLANNED_SECONDS)
    }

    @Test
    fun firstMissionOkaforPushesDeeperWithReyesUnderBringItHome() {
        val mission = first()
        assertEquals("Okafor", mission.launch.shuttle.leader.name)
        assertEquals(listOf("Okafor", "Reyes"), mission.launch.shuttle.crew.map { it.name })
        assertEquals(Order.BRING_IT_HOME, mission.launch.order)
        val hazard = mission.hazards.single()
        assertEquals(Action.PUSH_DEEPER, hazard.resolution.decision)
        assertTrue(hazard.resolution.passed)
        assertNull(hazard.resolution.injury)
    }

    @Test
    fun firstMissionBringsBack30FuelInsteadOf20() {
        val mission = first()
        assertEquals(30, mission.cargo)
        val report = MissionReturn.apply("t1", mission, Relationships()).report
        assertEquals(mapOf(Resource.FUEL to 30), report.cargo)
        assertEquals(HazardResult.PASSED, report.hazards.single().result)
    }

    @Test
    fun firstMissionReturnsALittleLate() {
        val mission = first()
        assertEquals(150L, mission.returnSeconds)
        assertTrue(mission.returnSeconds > Tutorial.PLANNED_SECONDS)
        assertEquals(3, mission.minutesAway)
        assertFalse(mission.endedEarly)
    }

    @Test
    fun firstMissionReportsTheSafetyChanceButAlwaysPasses() {
        // 70 + 20 (Okafor counters Fauna) + 15 (Rank 3) - 8 (1 star, Pilot aboard) - 10 (push) = 87
        val mission = first()
        assertEquals(87, mission.hazards.single().resolution.safetyChance)
    }

    @Test
    fun firstMissionBuildsTrustBetweenOkaforAndReyes() {
        val returned = MissionReturn.apply("t1", first(), Relationships())
        assertEquals(
            listOf(RelationshipChange("Okafor", "Reyes", 1), RelationshipChange("Reyes", "Okafor", 1)),
            returned.report.relationshipChanges,
        )
        assertTrue(returned.formedMemories.isEmpty())
    }

    @Test
    fun firstMissionHazardMustBeFaunaOrEnvironmental() {
        assertFailsWith<IllegalArgumentException> { Tutorial.firstMission(Hazards.caveIn, ship, quotes) }
        assertFailsWith<IllegalArgumentException> { Tutorial.firstMission(Hazards.richDeepVein, ship, quotes) }
        assertEquals(30, Tutorial.firstMission(Hazards.acidStorm, ship, quotes).cargo)
    }

    @Test
    fun secondMissionOkaforAbortsAtTheCaveInRememberingTomas() {
        val mission = second()
        assertEquals(listOf("Okafor", "Lin"), mission.launch.shuttle.crew.map { it.name })
        val hazard = mission.hazards.single()
        assertEquals(Hazards.caveIn, hazard.hazard)
        assertEquals(Action.ABORT, hazard.resolution.decision)
        val okaforVote = hazard.votes.first { it.crew == "Okafor" }.decision
        assertEquals("Not again. Not like Tomas.", okaforVote.reason)
    }

    @Test
    fun secondMissionReportMarksActedAgainstTypeRemembersTomas() {
        for (order in Order.entries) {
            val report = MissionReturn.apply("t2", second(order), Relationships()).report
            val tags = report.hazards.single().tags
            assertTrue(ReportTag("Okafor", ReportTagKind.ACTED_AGAINST_TYPE, "Tomas") in tags, "$order: $tags")
            assertTrue(tags.none { it.tag == ReportTagKind.DISOBEYED })
        }
    }

    @Test
    fun secondMissionBringsNothingAndReturnsEarly() {
        val mission = second()
        assertEquals(0, mission.cargo)
        assertEquals(60L, mission.returnSeconds)
        assertEquals(30L, mission.turnBackSeconds)
        val report = MissionReturn.apply("t2", mission, Relationships()).report
        assertTrue(report.returnedEarly)
        assertEquals(1, report.minutesAway)
        assertEquals(mapOf(Resource.ORE to 0), report.cargo)
        assertEquals(HazardResult.ABORTED, report.hazards.single().result)
    }

    @Test
    fun secondMissionNeedsOkaforsMemoryOfTomas() {
        assertFailsWith<IllegalArgumentException> {
            Tutorial.secondMission(Order.BRING_IT_HOME, ship, quotes, memories = emptyMap())
        }
    }

    @Test
    fun missionsAreFixedAndRepeatable() {
        assertEquals(first(), first())
        assertEquals(second(), second())
    }

    @Test
    fun everythingIsLockedUntilBothMissionsAreCollected() {
        var progress = TutorialProgress()
        fun allLocked() = TutorialLockedAction.entries.all { Tutorial.isLocked(progress, it) }
        assertTrue(allLocked())
        assertFalse(Tutorial.stormMoves(progress))
        progress = progress.launch(TutorialMission.FIRST).collect(TutorialMission.FIRST)
        assertTrue(allLocked())
        assertFalse(Tutorial.stormMoves(progress))
        assertFalse(Tutorial.sectorPlanetsUnlocked(progress))
        progress = progress.launch(TutorialMission.SECOND)
        assertTrue(allLocked())
        progress = progress.collect(TutorialMission.SECOND)
        assertTrue(progress.isComplete)
        assertTrue(TutorialLockedAction.entries.none { Tutorial.isLocked(progress, it) })
        assertTrue(Tutorial.stormMoves(progress))
        assertTrue(Tutorial.sectorPlanetsUnlocked(progress))
    }

    @Test
    fun onlyTutorialMissionsCanBeLaunchedUntilBothAreCollected() {
        var progress = TutorialProgress()
        assertEquals(TutorialLaunchError.SectorPlanetsLocked, Tutorial.launchBlockedBy(progress, null))
        assertNull(Tutorial.launchBlockedBy(progress, TutorialMission.FIRST))
        assertNull(Tutorial.launchBlockedBy(progress, TutorialMission.SECOND))
        progress = progress.launch(TutorialMission.FIRST)
        assertEquals(TutorialLaunchError.AlreadyLaunched, Tutorial.launchBlockedBy(progress, TutorialMission.FIRST))
        progress = progress.collect(TutorialMission.FIRST).launch(TutorialMission.SECOND).collect(TutorialMission.SECOND)
        assertNull(Tutorial.launchBlockedBy(progress, null))
    }

    @Test
    fun onlyALaunchedMissionCanBeCollected() {
        assertFailsWith<IllegalArgumentException> { TutorialProgress().collect(TutorialMission.SECOND) }
        assertFailsWith<IllegalArgumentException> {
            TutorialProgress(launched = emptySet(), collected = setOf(TutorialMission.FIRST))
        }
    }

    @Test
    fun recallIsRefusedDuringTheTutorial() {
        val mission = first()
        assertEquals(RecallError.TutorialNotFinished, Recall.blockedBy(mission, 10L, tutorialComplete = TutorialProgress().isComplete))
    }
}
```