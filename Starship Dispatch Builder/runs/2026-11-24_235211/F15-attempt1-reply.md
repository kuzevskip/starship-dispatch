# F15, attempt 1: reply

## Summary

Added `MissionReturn` (rules), which applies a sealed mission at return (4.6 stage 10). It forms memories from the decision actually carried out (3.3, A.7: death after a push, disobedience with a hurt crewmate, overruled, hurt by push, injured, protected/shielded, big haul) and applies them with the 5-memory limit. It applies A.4 relationship changes, removes the dead from the table and reports only the change actually applied. It also builds the B.5 MissionReport with injuries and deaths, Medbay recovery, the Disobeyed, Acted against type (with memoryOf) and Shielded tags, and new strong memories with their Crew screen lines. Tests reproduce the B.5 key-moment report and the swarm-nest injuries/newStrongMemories JSON exactly, and cover each memory and relationship rule.

## Questions for the developer

- A.7: does MY_DISOBEDIENCE_HURT_CREWMATE require the injury at the same hazard where the leader was marked Disobeyed, or any injury later on the mission (e.g. pushed at hazard 1 under "Nobody gets hurt", then a failed proceed at hazard 2)? Implemented: same hazard only.
- 3.3/A.7: an overruled crew member hurt by the push gets both OVERRULED_BY and HURT_BY_CREWMATE_PUSH (implemented). In what order are a mission's memories added, which matters for the 5-memory limit? Implemented: hazard by hazard, crew in shuttle order, types in A.7 table order, BIG_HAUL last.
- A.7 BIG_HAUL: is the 1.5x listed share compared with the cargo including the Engineer and Fuel Refinery bonuses (implemented), and which hazard does the memory record (implemented: none)?
- A.7: when a Disobeyed push injures a crewmate who then dies, does the leader get both strong memories (implemented) or only the death memory?
- A.3: is the Medbay checked at the shuttle's return (implemented) or at launch?
- A.4/B.5: when a crew member dies, are relationship changes toward or from them left out of the report? Implemented: yes, because their scores leave the table.

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturn.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.contract.MissionReport
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportHazard
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportInjury
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportMemory
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTag
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportVote
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionRelationshipEvents
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource

/** A memory formed on a mission, for crew member [crew] (GDD 3.3, A.7). */
data class FormedMemory(
    val crew: String,
    val memory: CrewMemory,
)

/**
 * What a returned mission changes, once applied (pipeline stage 10, GDD 4.6, 2.9): the report for the app and the
 * new applied state.
 *
 * @param memories the memories of every living crew member who was aboard, with this mission's memories added.
 * @param relationships every relationship score after the mission (dead crew members removed, A.4).
 * @param injured each living injured crew member and their recovery time in ship minutes, from the return (A.3).
 * @param died the crew members who died on the mission (A.3).
 * @param formedMemories every memory formed, in the order they were added (A.7).
 */
data class ReturnedMission(
    val report: MissionReport,
    val resource: Resource,
    val cargo: Int,
    val memories: Map<String, CrewMemoryLog>,
    val relationships: Relationships,
    val injured: Map<String, Long>,
    val died: List<String>,
    val stormDelayMinutes: Long,
    val planetStillAvailable: Boolean,
    val formedMemories: List<FormedMemory>,
)

/**
 * Applies a sealed mission when its shuttle returns (GDD 4.6 stage 10, 2.9): cargo, injuries, deaths, memories
 * (3.3, A.7) and relationship changes (A.4) become active, and the [MissionReport] (B.5) is built with its
 * Disobeyed, Acted against type and Shielded tags (A.2) and its memory lines.
 *
 * Memories follow the decision actually carried out (3.3), hazard by hazard; for each hazard, the crew are taken in
 * shuttle order and each crew member's memories in the order of A.7's table. A Big haul memory is added last.
 */
object MissionReturn {
    /** A Big haul is possible on 4-5 star planets (A.7). */
    const val BIG_HAUL_MIN_STARS = 4

    /** A Big haul brings back at least 1.5x (150%) the planet's listed share (A.7). */
    const val BIG_HAUL_SHARE_PERCENT = 150

    private const val PERCENT = 100

    /**
     * Applies [mission] at return.
     *
     * @param relationships the applied relationships at the moment of return (4.6 stage 2: applied state only).
     * @param medbay whether the ship has the Medbay at return: injuries then take 1 hour instead of 2 (A.3).
     * @param memoryLines the Crew screen lines for the report's new strong memories (4.9); `null` gives no line.
     * @param usedFallback whether any vote of the mission was made by the fallback rules (3.5, 4.6).
     * @param memories the crew's memories at return; by default the ones at launch.
     */
    fun apply(
        missionId: String,
        mission: SealedMission,
        relationships: Relationships,
        medbay: Boolean = false,
        memoryLines: MemoryLines? = null,
        usedFallback: Boolean = false,
        memories: Map<String, CrewMemoryLog> = mission.launch.memories,
    ): ReturnedMission {
        val launch = mission.launch
        val sector = launch.sector
        val crew = launch.shuttle.crew.map { it.name }
        val dead = deaths(mission)

        // Memories (3.3, A.7)
        val formed = formedMemories(mission)
        val logs = linkedMapOf<String, CrewMemoryLog>()
        crew.filter { it !in dead }.forEach { logs[it] = memories[it] ?: CrewMemoryLog() }
        formed.forEach { f -> logs[f.crew] = logs.getValue(f.crew).add(f.memory, sector) }

        // Relationships (A.4)
        val changes = Relationships.missionChanges(relationshipEvents(mission))
        var after = relationships.withChanges(changes)
        dead.forEach { after = after.withoutCrewMember(it) }
        val applied = changes
            .filter { it.from !in dead && it.to !in dead }
            .mapNotNull { c ->
                val delta = after.score(c.from, c.to) - relationships.score(c.from, c.to)
                if (delta == 0) null else RelationshipChange(c.from, c.to, delta)
            }

        // Injuries and deaths (A.3)
        val recovery = HazardResolver.injuryShipMinutes(medbay)
        val reportInjuries = mission.hazards.mapNotNull { sealed ->
            val injury = sealed.resolution.injury ?: return@mapNotNull null
            ReportInjury(
                crew = injury.injured,
                hazard = sealed.hazard.name,
                protectedCrew = injury.protectedCrew,
                died = injury.died,
                recoversInShipMinutes = if (injury.died) null else recovery,
            )
        }
        val injured = reportInjuries.filter { !it.died }.associate { it.crew to recovery }

        val report = MissionReport(
            missionId = missionId,
            returnedEarly = mission.endedEarly,
            recalled = false,
            minutesAway = mission.minutesAway,
            stormDelayMinutes = mission.stormDelayMinutes.toInt(),
            hazards = mission.hazards.map { reportHazard(launch, it) },
            cargo = mapOf(launch.planet.resource to mission.cargo),
            planetStillAvailable = mission.planetStillAvailable,
            relationshipChanges = applied,
            injuries = reportInjuries,
            newStrongMemories = formed
                .filter { it.memory.type.formsStrong }
                .map { ReportMemory(it.crew, it.memory, memoryLines?.crewScreen(it.memory)) },
            usedFallback = usedFallback,
        )

        return ReturnedMission(
            report = report,
            resource = launch.planet.resource,
            cargo = mission.cargo,
            memories = logs,
            relationships = after,
            injured = injured,
            died = dead,
            stormDelayMinutes = mission.stormDelayMinutes,
            planetStillAvailable = mission.planetStillAvailable,
            formedMemories = formed,
        )
    }

    /** The crew members who died on [mission] (A.3). */
    fun deaths(mission: SealedMission): List<String> = mission.injuries.filter { it.died }.map { it.injured }

    /** Whether bringing back [cargo] from [planet] is a Big haul: 4-5 stars and at least 1.5x the listed share (A.7). */
    fun bigHaul(planet: Planet, cargo: Int): Boolean =
        planet.danger >= BIG_HAUL_MIN_STARS &&
            cargo.toLong() * PERCENT >= CargoAndTime.share(planet).toLong() * BIG_HAUL_SHARE_PERCENT

    /**
     * The memories the mission forms (GDD 3.3, A.7), for living crew members only, in the order they are added.
     */
    fun formedMemories(mission: SealedMission): List<FormedMemory> {
        val launch = mission.launch
        val sector = launch.sector
        val leader = launch.shuttle.leader.name
        val dead = deaths(mission).toSet()
        val living = launch.shuttle.crew.map { it.name }.filter { it !in dead }
        val result = mutableListOf<FormedMemory>()

        for (sealed in mission.hazards) {
            val r = sealed.resolution
            val hazard = r.hazard
            val votes = sealed.votes.associate { it.crew to it.decision.action }
            val injury = r.injury
            val pushed = r.decision == Action.PUSH_DEEPER
            for (name in living) {
                fun add(type: MemoryType, crewmate: String?) {
                    result += FormedMemory(name, CrewMemory.formed(type, sector, hazard, crewmate))
                }
                val votedForDecision = name == leader || votes[name] == r.decision
                val overruled = name in r.overruled
                val hurt = injury?.injured == name

                if (pushed && votedForDecision && injury != null && injury.died && injury.injured != name) {
                    add(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, injury.injured)
                }
                if (name == leader && r.leaderTag == ReportTagKind.DISOBEYED && injury != null && injury.injured != name) {
                    add(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, injury.injured)
                }
                if (hurt && pushed && overruled) add(MemoryType.HURT_BY_CREWMATE_PUSH, leader)
                if (overruled) add(MemoryType.OVERRULED_BY, leader)
                if (hurt && !(pushed && overruled)) add(MemoryType.INJURED_AT_HAZARD, null)
                if (injury?.protectedCrew == name) add(MemoryType.PROTECTED_BY, injury.injured)
                if (r.shielded == name) add(MemoryType.PROTECTED_BY, leader)
            }
        }

        if (bigHaul(launch.planet, mission.cargo)) {
            living.forEach { result += FormedMemory(it, CrewMemory.formed(MemoryType.BIG_HAUL, sector)) }
        }
        return result
    }

    /** The A.4 events of [mission]. */
    fun relationshipEvents(mission: SealedMission): MissionRelationshipEvents {
        val launch = mission.launch
        val resolutions = mission.hazards.map { it.resolution }
        return MissionRelationshipEvents(
            crew = launch.shuttle.crew.map { it.name },
            leader = launch.shuttle.leader.name,
            hazardPassed = resolutions.any { it.passed },
            anyInjury = resolutions.any { it.injury != null },
            protections = resolutions.mapNotNull { it.injury?.protection },
            shielded = resolutions.mapNotNull { it.shielded },
            overruledOnFailedCalls = resolutions.filter { it.failedCheck }.flatMap { it.overruled },
            injuredAfterPushAgainstVote = resolutions
                .filter { it.decision == Action.PUSH_DEEPER }
                .mapNotNull { r -> r.injury?.injured?.takeIf { it in r.overruled } },
        )
    }

    private fun reportHazard(launch: MissionLaunch, sealed: SealedHazard): ReportHazard {
        val r = sealed.resolution
        val result = when {
            r.passed -> HazardResult.PASSED
            r.decision == Action.ABORT -> HazardResult.ABORTED
            else -> HazardResult.FAILED
        }
        return ReportHazard(
            name = r.hazard.name,
            category = r.hazard.category,
            votes = sealed.votes.map { ReportVote(it.crew, it.decision.action, it.decision.reason, it.decision.protect) },
            decision = r.decision,
            decidedBy = r.decidedBy,
            result = result,
            safetyChance = r.safetyChance,
            cargo = r.cargo,
            tags = tags(launch, r),
        )
    }

    /** The leader's tag (Acted against type replaces Disobeyed, A.2), then the shielded crewmate (A.2). */
    private fun tags(launch: MissionLaunch, r: HazardResolution): List<ReportTag> {
        val tags = mutableListOf<ReportTag>()
        when (r.leaderTag) {
            ReportTagKind.ACTED_AGAINST_TYPE ->
                tags += ReportTag(r.decidedBy, ReportTagKind.ACTED_AGAINST_TYPE, drivingMemory(launch, r)?.crewmate)
            ReportTagKind.DISOBEYED -> tags += ReportTag(r.decidedBy, ReportTagKind.DISOBEYED)
            else -> Unit
        }
        r.shielded?.let { tags += ReportTag(it, ReportTagKind.SHIELDED) }
        return tags
    }

    /** The leader's applying strong memory that added the action taken; the most recent one when several do (3.5). */
    private fun drivingMemory(launch: MissionLaunch, r: HazardResolution): CrewMemory? {
        val leader = launch.shuttle.leader
        val aboard = launch.shuttle.crew.filter { it.name != leader.name }
        return CrewRules.applyingMemories(launch.memoriesOf(leader.name), launch.sector, r.hazard, launch.order, aboard)
            .lastOrNull { CrewRules.actionAddedBy(it, launch.order) == r.decision }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturnTest.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.contract.MissionReport
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportInjury
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportMemory
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTag
import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.reyes
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.builtins.ListSerializer
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/** GDD 3.3, A.2, A.4, A.7, 4.6 stage 10; B.5 examples. */
class MissionReturnTest {

    /** Returns the scripted values for each nextInt(until) draw, in order. */
    private class ScriptedRandom(vararg values: Int) : Random() {
        private val queue = ArrayDeque(values.toList())
        override fun nextBits(bitCount: Int): Int = error("unscripted draw")
        override fun nextInt(until: Int): Int {
            val v = queue.removeFirstOrNull() ?: error("no more scripted draws")
            require(v in 0 until until) { "scripted $v outside 0 until $until" }
            return v
        }
    }

    private val ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5)
    private val swarmNest = Hazards.swarmNest

    private fun v(action: Action, reason: String = "Steady.", protect: String? = null) = CrewDecision(action, protect, reason)

    private fun launch(
        crew: List<CrewMember>,
        leader: CrewMember,
        planet: Planet,
        hazards: List<Hazard>,
        order: Order,
        sector: Int,
        memories: Map<String, CrewMemoryLog> = emptyMap(),
    ) = MissionLaunch(Shuttle(crew, leader), planet, hazards, order, sector, ship, memories = memories)

    private fun seal(launch: MissionLaunch, random: Random, vararg votes: Map<String, CrewDecision>): SealedMission =
        MissionResolver.resolveWith(launch, random) { votes[it.hazardNumber - 1].getValue(it.crewMember.name) }

    private fun memoryLines(): MemoryLines {
        val text = """{"game":"Starship Dispatch","contentType":"memoryLines","schemaVersion":1,"gddVersion":"1.5","generatedAt":"2026-11-23T00:00:00+00:00","generator":"test","placeholders":{},"views":{},"lines":[{"memoryType":"CREWMATE_DIED_AFTER_MY_DECISION","view":"crewScreen","text":"{crewmate} died at the {hazard}. I pushed us deeper.","score":94,"provenance":"ai-generated","sources":["4.9"]}]}"""
        return when (val r = MemoryLines.parse(text)) {
            is Result.Success -> r.data
            is Result.Error -> fail("memory lines didn't parse: ${r.error}")
        }
    }

    private val reyesMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 3,
        hazard = Hazard("Swarm nest", HazardCategory.FAUNA),
        crewmate = "Reyes",
        strongThroughSector = 4,
    )

    // ---- B.5: the key moment ----

    private fun keyMoment(): ReturnedMission {
        val l = launch(
            listOf(vasquez, okafor), okafor, Planet(Resource.FUEL, 4),
            listOf(Hazards.territorialBeast, Hazards.acidStorm), Order.BRING_IT_HOME, 4,
            memories = mapOf("Okafor" to CrewMemoryLog(listOf(reyesMemory, Backstory.okaforTomas))),
        )
        val sealed = seal(
            l, ScriptedRandom(),
            mapOf(
                "Vasquez" to v(Action.PUSH_DEEPER, "We need every drop."),
                "Okafor" to v(Action.ABORT, "Not losing another one. Not like Reyes.", protect = "Vasquez"),
            ),
        )
        return MissionReturn.apply("m-0412", sealed, Relationships())
    }

    @Test
    fun keyMomentReportMatchesB5Exactly() {
        val expected = """
            {
              "missionId": "m-0412",
              "returnedEarly": true,
              "recalled": false,
              "minutesAway": 15,
              "stormDelayMinutes": 0,
              "hazards": [
                {
                  "name": "Territorial beast",
                  "votes": [
                    { "crew": "Vasquez", "action": "push_deeper", "quote": "We need every drop." },
                    { "crew": "Okafor", "action": "abort", "protect": "Vasquez", "quote": "Not losing another one. Not like Reyes." }
                  ],
                  "category": "Fauna",
                  "decision": "abort",
                  "decidedBy": "Okafor",
                  "result": "aborted",
                  "cargo": 0,
                  "tags": [
                    { "crew": "Okafor", "tag": "ACTED_AGAINST_TYPE", "memoryOf": "Reyes" },
                    { "crew": "Vasquez", "tag": "SHIELDED" }
                  ]
                }
              ],
              "cargo": { "fuel": 0 },
              "planetStillAvailable": true,
              "relationshipChanges": [ { "from": "Vasquez", "to": "Okafor", "change": 1 } ],
              "injuries": [],
              "newStrongMemories": [],
              "usedFallback": false
            }
        """.trimIndent()
        val actual = ContractJson.json.encodeToJsonElement(MissionReport.serializer(), keyMoment().report)
        assertEquals(ContractJson.json.parseToJsonElement(expected), actual)
    }

    @Test
    fun overruledAndShieldedCrewmateRemembersBoth() {
        val result = keyMoment()
        val beast = Hazards.territorialBeast
        assertEquals(
            listOf(
                CrewMemory.formed(MemoryType.OVERRULED_BY, 4, beast, "Okafor"),
                CrewMemory.formed(MemoryType.PROTECTED_BY, 4, beast, "Okafor"),
            ),
            result.memories.getValue("Vasquez").memories,
        )
        assertEquals(listOf(reyesMemory, Backstory.okaforTomas), result.memories.getValue("Okafor").memories)
        assertEquals(1, result.relationships.score("Vasquez", "Okafor"))
        assertEquals(0, result.relationships.score("Okafor", "Vasquez"))
    }

    // ---- B.5: the swarm nest death ----

    private fun swarmNestDeath(before: Relationships = Relationships()): ReturnedMission {
        val l = launch(
            listOf(okafor, reyes), okafor, Planet(Resource.FUEL, 4), listOf(swarmNest, Hazards.caveIn),
            Order.YOUR_CALL, 3, memories = mapOf("Okafor" to CrewMemoryLog.starting(okafor)),
        )
        // Check 63%: roll 99 fails; Reyes (index 1) is struck; death roll 0 < 250 kills.
        val sealed = seal(
            l, ScriptedRandom(99, 1, 0),
            mapOf("Okafor" to v(Action.PUSH_DEEPER, "Deeper."), "Reyes" to v(Action.PROCEED, "Careful.")),
        )
        assertEquals(63, sealed.hazards.single().resolution.safetyChance)
        return MissionReturn.apply("m-0300", sealed, before, memoryLines = memoryLines())
    }

    @Test
    fun swarmNestDeathMatchesB5InjuriesAndNewStrongMemories() {
        val report = swarmNestDeath().report
        val injuries = """[ { "crew": "Reyes", "hazard": "Swarm nest", "died": true } ]"""
        val memories = """
            [
              {
                "crew": "Okafor",
                "memory": {
                  "type": "CREWMATE_DIED_AFTER_MY_DECISION",
                  "sector": 3,
                  "hazard": { "name": "Swarm nest", "category": "Fauna" },
                  "crewmate": "Reyes",
                  "strongThroughSector": 4
                },
                "line": "Reyes died at the swarm nest. I pushed us deeper."
              }
            ]
        """.trimIndent()
        assertEquals(
            ContractJson.json.parseToJsonElement(injuries),
            ContractJson.json.encodeToJsonElement(ListSerializer(ReportInjury.serializer()), report.injuries),
        )
        assertEquals(
            ContractJson.json.parseToJsonElement(memories),
            ContractJson.json.encodeToJsonElement(ListSerializer(ReportMemory.serializer()), report.newStrongMemories),
        )
    }

    @Test
    fun deadCrewMemberLeavesTheRelationshipTableAndTheMemories() {
        val before = Relationships(
            mapOf(
                "Okafor" to mapOf("Reyes" to 2, "Lin" to 1),
                "Reyes" to mapOf("Okafor" to 2),
                "Lin" to mapOf("Reyes" to -1),
            ),
        )
        val result = swarmNestDeath(before)
        assertEquals(Relationships(mapOf("Okafor" to mapOf("Lin" to 1))), result.relationships)
        assertEquals(emptyList(), result.report.relationshipChanges)
        assertEquals(listOf("Reyes"), result.died)
        assertEquals(emptyMap(), result.injured)
        assertEquals(setOf("Okafor"), result.memories.keys)
        assertEquals(
            listOf(Backstory.okaforTomas, CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, swarmNest, "Reyes")),
            result.memories.getValue("Okafor").memories,
        )
    }

    // ---- Overruled, hurt by the push ----

    @Test
    fun overruledAndHurtByThePushDropsTwoStepsTowardTheLeader() {
        val l = launch(
            listOf(okafor, lin), okafor, Planet(Resource.ORE, 3), listOf(Hazards.acidStorm, Hazards.caveIn),
            Order.YOUR_CALL, 1,
        )
        val sealed = seal(l, ScriptedRandom(99, 1), mapOf("Okafor" to v(Action.PUSH_DEEPER), "Lin" to v(Action.PROCEED)))
        assertEquals(43, sealed.hazards.single().resolution.safetyChance)
        val result = MissionReturn.apply("m-1", sealed, Relationships(), medbay = true)

        assertEquals(listOf(RelationshipChange("Lin", "Okafor", -2)), result.report.relationshipChanges)
        assertEquals(-2, result.relationships.score("Lin", "Okafor"))
        assertEquals(
            listOf(MemoryType.HURT_BY_CREWMATE_PUSH, MemoryType.OVERRULED_BY),
            result.memories.getValue("Lin").memories.map { it.type },
        )
        assertTrue(result.memories.getValue("Lin").memories.all { it.crewmate == "Okafor" })
        assertEquals(emptyList(), result.memories.getValue("Okafor").memories)
        assertEquals(listOf(ReportInjury("Lin", "Acid storm", died = false, recoversInShipMinutes = 60)), result.report.injuries)
        assertEquals(mapOf("Lin" to 60L), result.injured)
        assertTrue(result.report.returnedEarly)
        assertEquals(mapOf(Resource.ORE to 0), result.report.cargo)
    }

    // ---- Protection ----

    @Test
    fun protectorTakesTheInjuryAndTheProtectedGainsTwo() {
        val l = launch(
            listOf(reyes, lin), reyes, Planet(Resource.FUEL, 3), listOf(Hazards.caveIn, Hazards.acidStorm),
            Order.YOUR_CALL, 1,
        )
        val sealed = seal(
            l, ScriptedRandom(99, 1),
            mapOf("Reyes" to v(Action.PROCEED, protect = "Lin"), "Lin" to v(Action.PROCEED)),
        )
        val result = MissionReturn.apply("m-2", sealed, Relationships())

        assertEquals(
            listOf(ReportInjury("Reyes", "Cave-in", protectedCrew = "Lin", died = false, recoversInShipMinutes = 120)),
            result.report.injuries,
        )
        assertEquals(listOf(RelationshipChange("Lin", "Reyes", 2)), result.report.relationshipChanges)
        assertEquals(
            listOf(CrewMemory.formed(MemoryType.INJURED_AT_HAZARD, 1, Hazards.caveIn)),
            result.memories.getValue("Reyes").memories,
        )
        assertEquals(
            listOf(CrewMemory.formed(MemoryType.PROTECTED_BY, 1, Hazards.caveIn, "Reyes")),
            result.memories.getValue("Lin").memories,
        )
        assertEquals(mapOf("Reyes" to 120L), result.injured)
    }

    // ---- Disobeyed ----

    private fun disobeyed(struck: Int): ReturnedMission {
        val l = launch(
            listOf(okafor, vasquez), okafor, Planet(Resource.ORE, 3), listOf(Hazards.acidStorm, Hazards.caveIn),
            Order.NOBODY_GETS_HURT, 1,
        )
        val sealed = seal(
            l, ScriptedRandom(99, struck),
            mapOf("Okafor" to v(Action.PUSH_DEEPER), "Vasquez" to v(Action.PROCEED)),
        )
        return MissionReturn.apply("m-3", sealed, Relationships())
    }

    @Test
    fun disobeyedLeaderWhoseCrewmateIsHurtFormsAStrongMemory() {
        val result = disobeyed(struck = 1)
        val expected = CrewMemory.formed(MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE, 1, Hazards.acidStorm, "Vasquez")
        assertEquals(2, expected.strongThroughSector)
        assertEquals(listOf(ReportTag("Okafor", ReportTagKind.DISOBEYED)), result.report.hazards.single().tags)
        assertEquals(listOf(expected), result.memories.getValue("Okafor").memories)
        assertEquals(listOf(ReportMemory("Okafor", expected, null)), result.report.newStrongMemories)
        assertEquals(
            listOf(MemoryType.HURT_BY_CREWMATE_PUSH, MemoryType.OVERRULED_BY),
            result.memories.getValue("Vasquez").memories.map { it.type },
        )
    }

    @Test
    fun disobeyedLeaderHurtThemselvesFormsNoDisobedienceMemory() {
        val result = disobeyed(struck = 0)
        assertEquals(
            listOf(CrewMemory.formed(MemoryType.INJURED_AT_HAZARD, 1, Hazards.acidStorm)),
            result.memories.getValue("Okafor").memories,
        )
        assertEquals(emptyList(), result.report.newStrongMemories)
        assertEquals(listOf(MemoryType.OVERRULED_BY), result.memories.getValue("Vasquez").memories.map { it.type })
        assertEquals(listOf(RelationshipChange("Vasquez", "Okafor", -1)), result.report.relationshipChanges)
    }

    // ---- Acted against type ----

    @Test
    fun actedAgainstTypeReplacesDisobeyedAndNamesTheMemory() {
        val l = launch(
            listOf(okafor, lin), okafor, Planet(Resource.ORE, 3), listOf(Hazards.caveIn, Hazards.acidStorm),
            Order.BRING_IT_HOME, 1, memories = mapOf("Okafor" to CrewMemoryLog.starting(okafor)),
        )
        val sealed = seal(
            l, ScriptedRandom(),
            mapOf("Okafor" to v(Action.ABORT, "Not again.", protect = "Lin"), "Lin" to v(Action.ABORT)),
        )
        val result = MissionReturn.apply("m-4", sealed, Relationships())
        assertEquals(
            listOf(
                ReportTag("Okafor", ReportTagKind.ACTED_AGAINST_TYPE, memoryOf = "Tomas"),
                ReportTag("Lin", ReportTagKind.SHIELDED),
            ),
            result.report.hazards.single().tags,
        )
        assertEquals(listOf(Backstory.okaforTomas), result.memories.getValue("Okafor").memories)
        assertEquals(
            listOf(CrewMemory.formed(MemoryType.PROTECTED_BY, 1, Hazards.caveIn, "Okafor")),
            result.memories.getValue("Lin").memories,
        )
        assertEquals(listOf(RelationshipChange("Lin", "Okafor", 1)), result.report.relationshipChanges)
    }

    // ---- Mission together and Big haul ----

    @Test
    fun missionTogetherGivesOneEachWayButAPairAtThreeShowsNone() {
        val l = launch(
            listOf(okafor, reyes), okafor, Planet(Resource.FUEL, 4), listOf(Hazards.territorialBeast, Hazards.acidStorm),
            Order.YOUR_CALL, 2,
        )
        val sealed = seal(
            l, ScriptedRandom(0, 0),
            mapOf("Okafor" to v(Action.PROCEED), "Reyes" to v(Action.PROCEED)),
            mapOf("Okafor" to v(Action.PROCEED), "Reyes" to v(Action.PROCEED)),
        )
        val before = Relationships(mapOf("Okafor" to mapOf("Reyes" to 3)))
        val result = MissionReturn.apply("m-5", sealed, before)

        assertEquals(listOf(RelationshipChange("Reyes", "Okafor", 1)), result.report.relationshipChanges)
        assertEquals(3, result.relationships.score("Okafor", "Reyes"))
        assertEquals(150, result.cargo)
        assertEquals(mapOf(Resource.FUEL to 150), result.report.cargo)
        assertFalse(result.report.returnedEarly)
        assertEquals(60, result.report.minutesAway)
        val haul = CrewMemory.formed(MemoryType.BIG_HAUL, 2)
        assertEquals(listOf(haul), result.memories.getValue("Okafor").memories)
        assertEquals(listOf(haul), result.memories.getValue("Reyes").memories)
    }

    @Test
    fun soloPushThenAbortBringsBackLessThanABigHaulAndChangesNoRelationship() {
        val l = launch(
            listOf(reyes), reyes, Planet(Resource.FUEL, 4), listOf(Hazards.caveIn, Hazards.acidStorm), Order.YOUR_CALL, 2,
        )
        val sealed = seal(l, ScriptedRandom(0), mapOf("Reyes" to v(Action.PUSH_DEEPER)), mapOf("Reyes" to v(Action.ABORT)))
        val result = MissionReturn.apply("m-6", sealed, Relationships())
        assertEquals(112, result.cargo)
        assertEquals(emptyList(), result.memories.getValue("Reyes").memories)
        assertEquals(emptyList(), result.report.relationshipChanges)
    }

    @Test
    fun bigHaulNeedsFourStarsAndOneAndAHalfShares() {
        assertFalse(MissionReturn.bigHaul(Planet(Resource.FUEL, 4), 112))
        assertTrue(MissionReturn.bigHaul(Planet(Resource.FUEL, 4), 113))
        assertTrue(MissionReturn.bigHaul(Planet(Resource.ORE, 5), 270))
        assertFalse(MissionReturn.bigHaul(Planet(Resource.ORE, 5), 269))
        assertFalse(MissionReturn.bigHaul(Planet(Resource.FUEL, 3), 1000))
    }

    @Test
    fun usedFallbackIsPassedToTheReport() {
        val l = launch(listOf(lin), lin, Planet(Resource.FUEL, 1), listOf(Hazards.caveIn), Order.YOUR_CALL, 1)
        val sealed = seal(l, ScriptedRandom(), mapOf("Lin" to v(Action.ABORT)))
        assertTrue(MissionReturn.apply("m-7", sealed, Relationships(), usedFallback = true).report.usedFallback)
    }
}
```