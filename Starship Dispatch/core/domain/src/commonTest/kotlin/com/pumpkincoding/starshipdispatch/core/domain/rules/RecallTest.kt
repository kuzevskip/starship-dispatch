package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.domain.util.map
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecallTest {

    /** Returns the scripted values for each nextInt(until) call, in order. */
    private class ScriptedRandom(vararg values: Int) : Random() {
        private val queue = ArrayDeque(values.toList())
        override fun nextBits(bitCount: Int): Int = error("Only nextInt(until) is scripted")
        override fun nextInt(until: Int): Int {
            val v = queue.removeFirst()
            require(v in 0 until until) { "Scripted $v is outside 0 until $until" }
            return v
        }
    }

    private val okafor = StartingCrew.okafor
    private val vasquez = StartingCrew.vasquez
    private val lin = StartingCrew.lin

    // 3-star fuel planet: 90 fuel, 40 minutes, 2 hazards (2.5): 20 minutes = 1200 seconds per hazard (A.8).
    private val planet = Planet(Resource.FUEL, 3)

    private fun seal(
        crew: List<CrewMember>,
        leader: CrewMember,
        votes: Map<String, Action>,
        random: Random,
        hazards: List<Hazard> = listOf(Hazards.territorialBeast, Hazards.acidStorm),
    ): SealedMission {
        val launch = MissionLaunch(
            shuttle = Shuttle(crew, leader),
            planet = planet,
            hazards = hazards,
            order = Order.YOUR_CALL,
            sector = 1,
            ship = ShipStatus(fuel = 0, fuelNeededToJump = 125, stormShipHours = 6.0),
        )
        return MissionResolver.resolveWith(launch, random) {
            CrewDecision(votes.getValue(it.crewMember.name), null, "Moving.")
        }
    }

    private fun proceedMission(): SealedMission = seal(
        listOf(okafor, vasquez), okafor,
        mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PROCEED),
        ScriptedRandom(0, 0),
    )

    private fun Result<SealedMission, RecallError>.value(): SealedMission {
        var v: SealedMission? = null
        map { v = it }
        return assertNotNull(v, "Expected a recall, was $this")
    }

    private fun Result<SealedMission, RecallError>.errorOrNull(): RecallError? = when (this) {
        is Result.Error -> error
        is Result.Success -> null
    }

    @Test
    fun recallBeforeTheFirstHazardIsDecidedReturnsByTheAbortRules() {
        val sealed = proceedMission()
        assertEquals(2400L, sealed.returnSeconds)
        val recalled = Recall.recall(sealed, 300, tutorialComplete = true).value()

        assertTrue(recalled.recalled)
        assertTrue(recalled.hazards.isEmpty())
        assertEquals(600L, recalled.returnSeconds) // 20 min x 0.5 = 10 min
        assertEquals(0, recalled.cargo)
        assertEquals(300L, recalled.turnBackSeconds)
        assertTrue(recalled.planetStillAvailable)

        val report = MissionReturn.apply("m-1", recalled, Relationships()).report
        assertTrue(report.recalled)
        assertTrue(report.returnedEarly)
        assertTrue(report.hazards.isEmpty())
        assertEquals(10, report.minutesAway)
        assertEquals(mapOf(Resource.FUEL to 0), report.cargo)
        assertTrue(report.planetStillAvailable)
    }

    @Test
    fun recallAfterTheFirstHazardKeepsItsCargoAndAbortsAtTheNext() {
        val sealed = proceedMission()
        val recalled = Recall.recall(sealed, 1500, tutorialComplete = true).value()

        assertEquals(1, recalled.hazards.size)
        assertEquals(Hazards.territorialBeast, recalled.hazards.single().hazard)
        assertEquals(45, recalled.cargo)
        assertEquals(1800L, recalled.returnSeconds) // 20 + 20 x 0.5 = 30 min
        assertFalse(recalled.planetStillAvailable)
        assertEquals(Hazards.acidStorm, Recall.turnBackHazard(sealed, 1500))

        val report = MissionReturn.apply("m-2", recalled, Relationships()).report
        assertTrue(report.recalled)
        assertEquals(listOf("Territorial beast"), report.hazards.map { it.name })
        assertEquals(mapOf(Resource.FUEL to 45), report.cargo)
        assertEquals(30, report.minutesAway)
    }

    @Test
    fun recallLaterThanTheAbortReturnComesHomeAtTheRecall() {
        val recalled = Recall.recall(proceedMission(), 2000, tutorialComplete = true).value()
        assertEquals(2000L, recalled.returnSeconds)
        assertEquals(34, recalled.minutesAway)
        assertEquals(45, recalled.cargo)
    }

    @Test
    fun pushedHazardIsDecidedAtTheEndOfItsLongerPart() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PUSH_DEEPER, vasquez.name to Action.PUSH_DEEPER),
            ScriptedRandom(0, 0),
        )
        assertEquals(1500L, sealed.hazards.first().endSeconds) // 20 x 1.25 = 25 min

        val before = Recall.recall(sealed, 1499, tutorialComplete = true).value()
        assertTrue(before.hazards.isEmpty())
        assertEquals(0, before.cargo)
        assertEquals(1499L, before.returnSeconds)

        val atEnd = Recall.recall(sealed, 1500, tutorialComplete = true).value()
        assertEquals(1, atEnd.hazards.size)
        assertEquals(67, atEnd.cargo) // 45 x 1.5
        assertEquals(2100L, atEnd.returnSeconds) // 25 + 10 = 35 min
    }

    @Test
    fun recallDiscardsAnUndecidedFailedCheckAndItsInjury() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PROCEED),
            ScriptedRandom(0, 99, 0),
        )
        assertEquals(1, sealed.injuries.size)
        assertNull(sealed.turnBackSeconds)

        val recalled = Recall.recall(sealed, 1500, tutorialComplete = true).value()
        assertTrue(recalled.injuries.isEmpty())
        val returned = MissionReturn.apply("m-3", recalled, Relationships())
        assertTrue(returned.report.injuries.isEmpty())
        assertTrue(returned.injured.isEmpty())
        assertEquals(45, returned.cargo)
    }

    @Test
    fun recallKeepsMemoriesOfDecidedHazardsOnly() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PUSH_DEEPER),
            ScriptedRandom(0, 0),
        )
        val recalled = Recall.recall(sealed, 1500, tutorialComplete = true).value()
        val returned = MissionReturn.apply("m-4", recalled, Relationships())
        assertEquals(
            listOf(
                FormedMemory(
                    vasquez.name,
                    CrewMemory.formed(MemoryType.OVERRULED_BY, 1, Hazards.territorialBeast, okafor.name),
                ),
            ),
            returned.formedMemories,
        )

        val early = Recall.recall(sealed, 600, tutorialComplete = true).value()
        assertTrue(MissionReturn.apply("m-5", early, Relationships()).formedMemories.isEmpty())
    }

    @Test
    fun beaconDelayIsKeptOnlyWhenItsHazardIsDecided() {
        val sealed = seal(
            listOf(okafor, vasquez), okafor,
            mapOf(okafor.name to Action.PROCEED, vasquez.name to Action.PROCEED),
            ScriptedRandom(0),
            hazards = listOf(Hazards.stormTrackingBeacon, Hazards.acidStorm),
        )
        assertEquals(20L, sealed.stormDelayMinutes)
        assertEquals(20L, Recall.recall(sealed, 1500, tutorialComplete = true).value().stormDelayMinutes)
        val early = Recall.recall(sealed, 600, tutorialComplete = true).value()
        assertEquals(0L, early.stormDelayMinutes)
        assertEquals(0, MissionReturn.apply("m-6", early, Relationships()).report.stormDelayMinutes)
    }

    @Test
    fun abortingCrewCanBeRecalledOnlyBeforeTheyTurnBack() {
        val sealed = seal(
            listOf(lin, vasquez), lin,
            mapOf(lin.name to Action.ABORT, vasquez.name to Action.PUSH_DEEPER),
            ScriptedRandom(),
        )
        assertEquals(300L, sealed.turnBackSeconds)
        assertEquals(600L, sealed.returnSeconds)

        val recalled = Recall.recall(sealed, 299, tutorialComplete = true).value()
        assertTrue(recalled.hazards.isEmpty())
        assertEquals(600L, recalled.returnSeconds)
        assertEquals(RecallError.AlreadyReturning, Recall.recall(sealed, 300, tutorialComplete = true).errorOrNull())
    }

    @Test
    fun recallIsRefusedWhenHomeAlreadyRecalledOrDuringTheTutorial() {
        val sealed = proceedMission()
        assertEquals(RecallError.AlreadyHome, Recall.recall(sealed, 2400, tutorialComplete = true).errorOrNull())
        assertEquals(RecallError.TutorialNotFinished, Recall.recall(sealed, 100, tutorialComplete = false).errorOrNull())
        val recalled = Recall.recall(sealed, 100, tutorialComplete = true).value()
        assertEquals(RecallError.AlreadyRecalled, Recall.recall(recalled, 200, tutorialComplete = true).errorOrNull())
        assertTrue(Recall.canRecall(sealed, 0, tutorialComplete = true))
        assertFalse(Recall.canRecall(sealed, 2400, tutorialComplete = true))
    }
}
