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
