package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.contract.CrewVoteDto
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.okafor
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew.vasquez
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.fail

/** GDD 4.6 stage 7 (Check); B.2-B.4 worked example. */
class CrewVoteCheckTest {
    private val reyesMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 3,
        hazard = Hazard("Swarm nest", HazardCategory.FAUNA),
        crewmate = "Reyes",
        strongThroughSector = 4,
    )

    /** The B.2 situation: Okafor leads Vasquez on a 4-star fuel planet in Sector 4. */
    private val b2 = CrewDecisionRequest(
        crewMember = okafor,
        isLeader = true,
        memories = CrewMemoryLog(listOf(reyesMemory, Backstory.okaforTomas)),
        sector = 4,
        aboard = listOf(CrewmateAboard(vasquez, myRelationship = 1)),
        planet = Planet(Resource.FUEL, 4),
        hazard = Hazard("Territorial beast", HazardCategory.FAUNA),
        hazardNumber = 1,
        missionSoFar = MissionSoFar(),
        order = Order.BRING_IT_HOME,
        ship = ShipStatus(fuel = 120, fuelNeededToJump = 200, stormShipHours = 2.5),
    )

    private val b4Json = """{"action": "abort", "protect": "Vasquez", "reason": "Not losing another one. Not like Reyes."}"""

    private val filter = WordListProfanityFilter(listOf("frak", "Smeg"))
    private val check = CrewVoteCheck(filter)

    private fun vote(action: Action = Action.PROCEED, protect: String? = null, reason: String = "Steady.") =
        CrewVoteDto(action, protect, reason)

    private fun passed(result: Result<CrewDecision, CrewVoteCheckError>): CrewDecision = when (result) {
        is Result.Success -> result.data
        is Result.Error -> fail("expected the vote to pass, got ${result.error}")
    }

    private fun errorOf(result: Result<CrewDecision, CrewVoteCheckError>): CrewVoteCheckError = when (result) {
        is Result.Success -> fail("expected the vote to be rejected, got ${result.data}")
        is Result.Error -> result.error
    }

    @Test
    fun b4ReplyPassesAndBecomesOkaforsVote() {
        val reply = ContractJson.json.decodeFromString(CrewVoteDto.serializer(), b4Json)
        assertEquals(
            CrewDecision(Action.ABORT, "Vasquez", "Not losing another one. Not like Reyes."),
            passed(check.check(reply, b2)),
        )
    }

    @Test
    fun aVoteWithoutAProtectedCrewmatePasses() {
        val decision = passed(check.check(vote(Action.PUSH_DEEPER, reason = "We need every drop."), b2))
        assertNull(decision.protect)
    }

    @Test
    fun protectingACrewmateWhoIsNotAboardIsRejected() {
        assertEquals(
            CrewVoteCheckError.ProtectedCrewmateNotAboard("Lin", listOf("Vasquez")),
            errorOf(check.check(vote(Action.ABORT, protect = "Lin"), b2)),
        )
    }

    @Test
    fun protectingYourselfIsRejectedBecauseYouAreNotACrewmateAboard() {
        assertEquals(
            CrewVoteCheckError.ProtectedCrewmateNotAboard("Okafor", listOf("Vasquez")),
            errorOf(check.check(vote(Action.ABORT, protect = "Okafor"), b2)),
        )
    }

    @Test
    fun protectingOnASoloFlightIsRejected() {
        assertEquals(
            CrewVoteCheckError.ProtectedCrewmateNotAboard("Vasquez", emptyList()),
            errorOf(check.check(vote(Action.PROCEED, protect = "Vasquez"), listOf(Action.PROCEED), emptyList())),
        )
    }

    @Test
    fun protectedNameMustMatchExactly() {
        assertEquals(
            CrewVoteCheckError.ProtectedCrewmateNotAboard("vasquez", listOf("Vasquez")),
            errorOf(check.check(vote(Action.ABORT, protect = "vasquez"), b2)),
        )
    }

    @Test
    fun aQuoteOfExactlyEightyCharactersPasses() {
        val quote = "a".repeat(80)
        assertEquals(quote, passed(check.check(vote(reason = quote), b2)).reason)
    }

    @Test
    fun aQuoteOfEightyOneCharactersIsRejected() {
        assertEquals(
            CrewVoteCheckError.QuoteTooLong(81, 80),
            errorOf(check.check(vote(reason = "a".repeat(81)), b2)),
        )
    }

    @Test
    fun anEmojiCountsAsOneCharacter() {
        val rocket = "\uD83D\uDE80"
        assertEquals(1, CrewVoteCheck.characterCount(rocket))
        passed(check.check(vote(reason = rocket.repeat(80)), b2))
        assertEquals(CrewVoteCheckError.QuoteTooLong(81, 80), errorOf(check.check(vote(reason = rocket.repeat(81)), b2)))
    }

    @Test
    fun profanityIsCaughtAsAWholeWordIgnoringCase() {
        assertEquals(CrewVoteCheckError.Profanity("Frak"), errorOf(check.check(vote(reason = "Frak this beast."), b2)))
        assertEquals(CrewVoteCheckError.Profanity("SMEG"), errorOf(check.check(vote(reason = "Pure SMEG, all of it"), b2)))
    }

    @Test
    fun aCleanWordThatContainsAFilteredWordPasses() {
        passed(check.check(vote(reason = "The fraktal ridge holds."), b2))
    }

    @Test
    fun anEmptyWordListLetsEveryQuoteThrough() {
        val open = CrewVoteCheck(WordListProfanityFilter(emptyList()))
        passed(open.check(vote(reason = "Frak it."), b2))
    }

    @Test
    fun aFilteredEntryMustBeASingleWord() {
        assertFailsWith<IllegalArgumentException> { WordListProfanityFilter(listOf("two words")) }
        assertFailsWith<IllegalArgumentException> { WordListProfanityFilter(listOf("")) }
    }

    @Test
    fun anActionTheRulesDidNotAllowIsRejected() {
        val faded = b2.copy(sector = 5)
        assertEquals(
            CrewVoteCheckError.ActionNotAllowed(Action.ABORT, listOf(Action.PUSH_DEEPER, Action.PROCEED)),
            errorOf(check.check(vote(Action.ABORT), faded)),
        )
    }

    @Test
    fun theFirstProblemIsReported() {
        val bad = vote(Action.ABORT, protect = "Lin", reason = "frak ".repeat(20))
        assertEquals(
            CrewVoteCheckError.ProtectedCrewmateNotAboard("Lin", listOf("Vasquez")),
            errorOf(check.check(bad, b2)),
        )
        assertEquals(
            CrewVoteCheckError.QuoteTooLong(100, 80),
            errorOf(check.check(vote(reason = "frak ".repeat(20)), b2)),
        )
    }

    @Test
    fun everyPassedVoteIsAcceptedByItsRequest() {
        val decision = passed(check.check(vote(Action.ABORT, protect = "Vasquez"), b2))
        assertEquals(true, b2.accepts(decision))
    }

    @Test
    fun aBlankQuoteIsAFailedAttempt() {
        val check = CrewVoteCheck(WordListProfanityFilter.forGame())
        listOf("", "   ", "\n\t").forEach { quote ->
            val result = check.check(CrewVoteDto(Action.PROCEED, null, quote), listOf(Action.PROCEED), emptyList())
            assertEquals(Result.Error(CrewVoteCheckError.BlankQuote), result, "quote=\"$quote\"")
        }
    }

    @Test
    fun theGamesFilterCatchesTheContentChecksWordsAsWholeWordsInAnyCase() {
        val filter = WordListProfanityFilter.forGame()
        assertEquals("Damn", filter.firstProfanity("Damn it, Captain."))
        assertEquals(null, filter.firstProfanity("Hello from the shell of the drill."))   // "hell" inside words
        assertEquals(11, WordListProfanityFilter.GAME_WORDS.size)
    }
}
