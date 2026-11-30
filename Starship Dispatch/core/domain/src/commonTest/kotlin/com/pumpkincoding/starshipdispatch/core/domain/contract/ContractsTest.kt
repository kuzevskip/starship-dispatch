package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.crew.EarlierHazard
import com.pumpkincoding.starshipdispatch.core.domain.crew.MissionSoFar
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryStrength
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.lin
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GDD 4.6 pipeline formats; B.1-B.5 worked example. */
class ContractsTest {
    private val json = ContractJson.json
    private val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)

    private val reyesMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 3,
        hazard = swarmNest,
        crewmate = "Reyes",
        strongThroughSector = 4,
    )

    /** The B.2 situation: Okafor leads Vasquez on a 4-star fuel planet in Sector 4. */
    private val b2Request = CrewDecisionRequest(
        crewMember = okafor,
        isLeader = true,
        memories = CrewMemoryLog(listOf(reyesMemory, Backstory.okaforTomas)),
        sector = 4,
        aboard = listOf(CrewmateAboard(vasquez, myRelationship = 1)),
        planet = Planet(Resource.FUEL, 4),
        hazard = territorialBeast,
        hazardNumber = 1,
        missionSoFar = MissionSoFar(cargo = 0, earlierHazards = emptyList()),
        order = Order.BRING_IT_HOME,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5, injuredOnShip = emptyList()),
    )

    private val b2Json = """
        {
          "crewMember": {"name": "Okafor", "class": "Soldier", "trait": "Reckless", "rank": 3},
          "isLeader": true,
          "memories": [
            {
              "type": "CREWMATE_DIED_AFTER_MY_DECISION",
              "strength": "strong",
              "appliesNow": true,
              "sector": 3,
              "hazard": "Swarm nest",
              "category": "Fauna",
              "crewmate": "Reyes",
              "strongThroughSector": 4
            },
            {
              "type": "CREWMATE_DIED_AFTER_MY_DECISION",
              "strength": "normal",
              "appliesNow": false,
              "sector": 0,
              "hazard": "Cave-in",
              "category": "Structural",
              "crewmate": "Tomas"
            }
          ],
          "aboard": [
            {"name": "Vasquez", "class": "Engineer", "trait": "Greedy", "rank": 2, "myRelationship": 1}
          ],
          "planet": {"resource": "fuel", "danger": 4, "plannedMinutes": 60},
          "hazard": {"name": "Territorial beast", "category": "Fauna", "number": 1, "of": 2, "counterAboard": true},
          "missionSoFar": {"cargo": 0, "earlierHazards": []},
          "order": "BRING_IT_HOME",
          "ship": {"fuel": 120, "fuelNeededToJump": 200, "stormShipHours": 2.5, "injuredOnShip": []},
          "allowedActions": ["push_deeper", "proceed", "abort"]
        }
    """

    private val b3Json = """
        {
          "type": "object",
          "properties": {
            "action": {"type": "string", "enum": ["push_deeper", "proceed", "abort"]},
            "protect": {"type": ["string", "null"]},
            "reason": {"type": "string"}
          },
          "required": ["action", "protect", "reason"],
          "additionalProperties": false
        }
    """

    private val b4Json = """
        {"action": "abort", "protect": "Vasquez", "reason": "Not losing another one. Not like Reyes."}
    """

    private val b5Json = """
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
                {"crew": "Vasquez", "action": "push_deeper", "quote": "We need every drop."},
                {"crew": "Okafor", "action": "abort", "protect": "Vasquez", "quote": "Not losing another one. Not like Reyes."}
              ],
              "category": "Fauna",
              "decision": "abort",
              "decidedBy": "Okafor",
              "result": "aborted",
              "cargo": 0,
              "tags": [
                {"crew": "Okafor", "tag": "ACTED_AGAINST_TYPE", "memoryOf": "Reyes"},
                {"crew": "Vasquez", "tag": "SHIELDED"}
              ]
            }
          ],
          "cargo": {"fuel": 0},
          "planetStillAvailable": true,
          "relationshipChanges": [{"from": "Vasquez", "to": "Okafor", "change": 1}],
          "injuries": [],
          "newStrongMemories": [],
          "usedFallback": false
        }
    """

    private val b5Report = MissionReport(
        missionId = "m-0412",
        returnedEarly = true,
        minutesAway = 15,
        hazards = listOf(
            ReportHazard(
                name = "Territorial beast",
                category = HazardCategory.FAUNA,
                result = HazardResult.ABORTED,
                votes = listOf(
                    ReportVote("Vasquez", Action.PUSH_DEEPER, "We need every drop."),
                    ReportVote("Okafor", Action.ABORT, "Not losing another one. Not like Reyes.", protect = "Vasquez"),
                ),
                decision = Action.ABORT,
                decidedBy = "Okafor",
                tags = listOf(
                    ReportTag("Okafor", ReportTagKind.ACTED_AGAINST_TYPE, memoryOf = "Reyes"),
                    ReportTag("Vasquez", ReportTagKind.SHIELDED),
                ),
            ),
        ),
        cargo = mapOf(Resource.FUEL to 0),
        planetStillAvailable = true,
        relationshipChanges = listOf(RelationshipChange("Vasquez", "Okafor", 1)),
        newStrongMemories = emptyList(),
        usedFallback = false,
    )

    private fun encode(input: CrewAgentInput) = json.encodeToJsonElement(CrewAgentInput.serializer(), input)

    // --- B.1, B.2: Crew Agent input ---

    @Test
    fun b2InputEncodesToTheExampleJson() {
        assertEquals(json.parseToJsonElement(b2Json), encode(CrewAgentInput.from(b2Request)))
    }

    @Test
    fun b2ExampleJsonDecodesToTheSameInput() {
        assertEquals(CrewAgentInput.from(b2Request), json.decodeFromString(CrewAgentInput.serializer(), b2Json))
    }

    @Test
    fun strongThroughSectorIsSentOnlyWhileTheMemoryIsStrong() {
        val memories = encode(CrewAgentInput.from(b2Request)).jsonObject["memories"]!!.jsonArray
        assertTrue("strongThroughSector" in memories[0].jsonObject)
        assertFalse("strongThroughSector" in memories[1].jsonObject)
    }

    @Test
    fun okaforsMemoryOfReyesIsNormalAndNoLongerAppliesOnceFaded() {
        val input = CrewAgentInput.from(b2Request.copy(sector = 5))
        val reyes = input.memories[0]
        assertEquals(MemoryStrength.NORMAL, reyes.strength)
        assertFalse(reyes.appliesNow)
        assertNull(reyes.strongThroughSector)
        assertEquals(listOf(Action.PUSH_DEEPER, Action.PROCEED), input.allowedActions)
    }

    @Test
    fun okaforsBackstoryAppliesInSectorOneWithACrewmateButNotOnASoloFlight() {
        fun request(aboard: List<CrewmateAboard>) = CrewDecisionRequest(
            crewMember = okafor,
            isLeader = true,
            memories = CrewMemoryLog.starting(okafor),
            sector = 1,
            aboard = aboard,
            planet = Planet(Resource.ORE, 2),
            hazard = caveIn,
            hazardNumber = 1,
            missionSoFar = MissionSoFar(),
            order = Order.YOUR_CALL,
            ship = ShipStatus(fuel = 0, fuelNeededToJump = 125, stormShipHours = 6.0),
        )
        val withLin = CrewAgentInput.from(request(listOf(CrewmateAboard(lin, 0)))).memories.single()
        assertTrue(withLin.appliesNow)
        assertEquals(MemoryStrength.STRONG, withLin.strength)
        assertEquals(2, withLin.strongThroughSector)

        val solo = CrewAgentInput.from(request(emptyList()))
        assertFalse(solo.memories.single().appliesNow)
        assertEquals(listOf(Action.PUSH_DEEPER, Action.PROCEED), solo.allowedActions)
        assertEquals(1, solo.hazard.of)
    }

    @Test
    fun secondHazardCarriesItsNumberAndTheEarlierHazard() {
        val second = b2Request.copy(
            hazard = caveIn,
            hazardNumber = 2,
            missionSoFar = MissionSoFar(cargo = 75, earlierHazards = listOf(EarlierHazard(territorialBeast, Action.PROCEED))),
        )
        val input = CrewAgentInput.from(second)
        assertEquals(CrewAgentHazard("Cave-in", HazardCategory.STRUCTURAL, number = 2, of = 2, counterAboard = true), input.hazard)
        assertEquals(
            CrewAgentMissionSoFar(75, listOf(CrewAgentEarlierHazard("Territorial beast", HazardCategory.FAUNA, Action.PROCEED))),
            input.missionSoFar,
        )
        assertEquals(input, json.decodeFromString(CrewAgentInput.serializer(), json.encodeToString(CrewAgentInput.serializer(), input)))
    }

    @Test
    fun noJumpLeftLeavesOutFuelNeededToJump() {
        val input = CrewAgentInput.from(b2Request.copy(ship = ShipStatus(fuel = 50, fuelNeededToJump = null, stormShipHours = 1.0)))
        assertFalse("fuelNeededToJump" in encode(input).jsonObject["ship"]!!.jsonObject)
    }

    @Test
    fun inputWithAnUnknownFieldIsRejected() {
        val extra = b2Json.trimEnd().removeSuffix("}") + ", \"mood\": \"grim\"}"
        assertFailsWith<SerializationException> { json.decodeFromString(CrewAgentInput.serializer(), extra) }
    }

    // --- B.3: output schema ---

    @Test
    fun b3SchemaIsBuiltFromTheB2AllowedActions() {
        val input = CrewAgentInput.from(b2Request)
        assertEquals(json.parseToJsonElement(b3Json), CrewAgentOutputSchema.forInput(input))
    }

    @Test
    fun schemaEnumFollowsEachCallsAllowedActions() {
        val schema = CrewAgentOutputSchema.forActions(listOf(Action.PROCEED, Action.ABORT))
        val enum = schema["properties"]!!.jsonObject["action"]!!.jsonObject["enum"]
        assertEquals(json.parseToJsonElement("""["proceed", "abort"]"""), enum)
    }

    @Test
    fun schemaNeedsAtLeastOneDistinctAction() {
        assertFailsWith<IllegalArgumentException> { CrewAgentOutputSchema.forActions(emptyList()) }
        assertFailsWith<IllegalArgumentException> { CrewAgentOutputSchema.forActions(listOf(Action.ABORT, Action.ABORT)) }
    }

    // --- B.4: Crew Agent reply ---

    @Test
    fun b4ReplyDecodesToTheVote() {
        assertEquals(
            CrewVoteDto(Action.ABORT, "Vasquez", "Not losing another one. Not like Reyes."),
            json.decodeFromString(CrewVoteDto.serializer(), b4Json),
        )
    }

    @Test
    fun replyWithANullProtectDecodes() {
        val vote = json.decodeFromString(CrewVoteDto.serializer(), """{"action":"push_deeper","protect":null,"reason":"We need every drop."}""")
        assertEquals(CrewVoteDto(Action.PUSH_DEEPER, null, "We need every drop."), vote)
    }

    @Test
    fun malformedRepliesAreRejected() {
        listOf(
            """{"action":"retreat","protect":null,"reason":"x"}""",
            """{"action":"abort","protect":null,"reason":"x","mood":"grim"}""",
            """{"action":"abort","protect":null}""",
            """{"action":"abort","protect":null,"reason":"Not lik""",
            "not json",
        ).forEach { reply ->
            assertFailsWith<IllegalArgumentException>(reply) { json.decodeFromString(CrewVoteDto.serializer(), reply) }
        }
    }

    @Test
    fun voteConvertsToTheRulesDecisionAndBack() {
        val decision = CrewDecision(Action.ABORT, "Vasquez", "Not losing another one. Not like Reyes.")
        val vote = json.decodeFromString(CrewVoteDto.serializer(), b4Json)
        assertEquals(decision, vote.toDecision())
        assertEquals(vote, CrewVoteDto.from(decision))
    }

    // --- 4.6 stage 1: launch request ---

    @Test
    fun launchRequestUsesThePipelineFieldNamesAndRoundTrips() {
        val request = LaunchRequest("p-7", listOf("Okafor", "Vasquez"), "Okafor", Order.BRING_IT_HOME)
        val encoded = json.encodeToJsonElement(LaunchRequest.serializer(), request).jsonObject
        assertEquals(setOf("planetId", "crewIds", "leaderId", "order"), encoded.keys)
        assertEquals(request, json.decodeFromJsonElement(LaunchRequest.serializer(), encoded))
    }

    @Test
    fun launchRequestNeedsOneToThreeCrewIncludingTheLeader() {
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", emptyList(), "Okafor", Order.YOUR_CALL) }
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", listOf("A", "B", "C", "D"), "A", Order.YOUR_CALL) }
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", listOf("Lin"), "Okafor", Order.YOUR_CALL) }
        assertFailsWith<IllegalArgumentException> { LaunchRequest("p-7", listOf("Lin", "Lin"), "Lin", Order.YOUR_CALL) }
        LaunchRequest("p-7", listOf("Lin"), "Lin", Order.NOBODY_GETS_HURT)
        assertFailsWith<IllegalArgumentException> {
            json.decodeFromString(LaunchRequest.serializer(), """{"planetId":"p-7","crewIds":["Lin"],"leaderId":"Okafor","order":"YOUR_CALL"}""")
        }
    }

    // --- B.5: mission report ---

    @Test
    fun b5ReportDecodesToTheExampleTypes() {
        assertEquals(b5Report, json.decodeFromString(MissionReport.serializer(), b5Json))
    }

    @Test
    fun b5ReportEncodesToTheExampleJson() {
        assertEquals(json.parseToJsonElement(b5Json), json.encodeToJsonElement(MissionReport.serializer(), b5Report))
    }

    @Test
    fun b4ReplyBecomesOkaforsB5Vote() {
        val vote = json.decodeFromString(CrewVoteDto.serializer(), b4Json)
        assertEquals(b5Report.hazards.single().votes[1], ReportVote.from("Okafor", vote))
    }

    @Test
    fun reportRejectsImpossibleValues() {
        assertFailsWith<IllegalArgumentException> { b5Report.copy(minutesAway = -1) }
        assertFailsWith<IllegalArgumentException> { b5Report.copy(stormDelayMinutes = -1) }
        assertFailsWith<IllegalArgumentException> { b5Report.copy(cargo = mapOf(Resource.ORE to -5)) }
        assertFailsWith<IllegalArgumentException> { ReportTag("Okafor", ReportTagKind.DISOBEYED, memoryOf = "Reyes") }
        assertFailsWith<IllegalArgumentException> { ReportVote("Okafor", Action.ABORT, "x", protect = "Okafor") }
        assertFailsWith<IllegalArgumentException> { RelationshipChange("Lin", "Lin", 1) }
    }

    @Test
    fun newStrongMemoriesCarryTheStructuredMemory() {
        val memory = CrewMemory.formed(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, 3, swarmNest, "Reyes")
        val report = b5Report.copy(newStrongMemories = listOf(ReportMemory("Okafor", memory)))
        val text = json.encodeToString(MissionReport.serializer(), report)
        assertEquals(report, json.decodeFromString(MissionReport.serializer(), text))
    }

    @Test
    fun aReportWithoutStormDelayMinutesReadsAsNoDelayAndABeaconDelayRoundTrips() {
        // GDD v1.5 B.5: stormDelayMinutes is 0 when the beacon wasn't passed.
        val withoutField = b5Json.replace("\"stormDelayMinutes\": 0,", "")
        assertEquals(0, json.decodeFromString(MissionReport.serializer(), withoutField).stormDelayMinutes)
        val delayed = b5Report.copy(stormDelayMinutes = 20)
        assertEquals(delayed, json.decodeFromString(MissionReport.serializer(), json.encodeToString(MissionReport.serializer(), delayed)))
    }

    // --- GDD v1.5 B.5: the full report ---

    @Test
    fun theSwarmNestReportReadsReyesDeathAndOkaforsNewStrongMemory() {
        val snippet = """
            {"injuries": [{"crew": "Reyes", "hazard": "Swarm nest", "died": true}],
             "newStrongMemories": [{"crew": "Okafor", "memory": {"type": "CREWMATE_DIED_AFTER_MY_DECISION",
              "sector": 3, "hazard": {"name": "Swarm nest", "category": "Fauna"}, "crewmate": "Reyes",
              "strongThroughSector": 4}, "line": "Reyes died at the swarm nest. I pushed us deeper."}]}
        """
        val whole = b5Json.trim().removeSuffix("}").replace("\"injuries\": [],", "").replace("\"newStrongMemories\": [],", "") +
            "," + snippet.trim().removePrefix("{")
        val report = json.decodeFromString(MissionReport.serializer(), whole)
        assertEquals(listOf(ReportInjury("Reyes", "Swarm nest", null, died = true, recoversInShipMinutes = null)), report.injuries)
        val memory = report.newStrongMemories.single()
        assertEquals("Okafor", memory.crew)
        assertEquals(MemoryType.CREWMATE_DIED_AFTER_MY_DECISION, memory.memory.type)
        assertEquals(Hazard("Swarm nest", HazardCategory.FAUNA), memory.memory.hazard)
        assertEquals(4, memory.memory.strongThroughSector)
        assertEquals(report, json.decodeFromString(MissionReport.serializer(), json.encodeToString(MissionReport.serializer(), report)))
    }

    @Test
    fun aReportHazardsResultMatchesItsDecisionChanceAndCargo() {
        val hazard = b5Report.hazards.single()
        assertFailsWith<IllegalArgumentException> { hazard.copy(result = HazardResult.FAILED) }          // an Abort isn't a failure
        assertFailsWith<IllegalArgumentException> { hazard.copy(safetyChance = 65) }                    // an Abort has no check
        assertFailsWith<IllegalArgumentException> { hazard.copy(cargo = 45) }                           // aborted: no cargo
        val passed = hazard.copy(decision = Action.PROCEED, result = HazardResult.PASSED, safetyChance = 65, cargo = 75)
        assertEquals(75, passed.cargo)
        assertFailsWith<IllegalArgumentException> { passed.copy(result = HazardResult.FAILED) }          // failed: no cargo
        assertFailsWith<IllegalArgumentException> { passed.copy(cargo = 0, result = HazardResult.FAILED, safetyChance = null) }
        assertFailsWith<IllegalArgumentException> { passed.copy(safetyChance = 101) }
    }

    @Test
    fun anInjuryRecoversUnlessItKilled() {
        assertEquals(120L, ReportInjury("Lin", "Acid storm", null, died = false, recoversInShipMinutes = 120).recoversInShipMinutes)
        assertFailsWith<IllegalArgumentException> { ReportInjury("Lin", "Acid storm", null, died = true, recoversInShipMinutes = 120) }
        assertFailsWith<IllegalArgumentException> { ReportInjury("Lin", "Acid storm", null, died = false, recoversInShipMinutes = null) }
        assertFailsWith<IllegalArgumentException> { ReportInjury("Lin", "Acid storm", "Lin", died = false, recoversInShipMinutes = 60) }
    }
}
