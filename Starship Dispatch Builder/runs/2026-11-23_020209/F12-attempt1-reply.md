# F12, attempt 1: reply

## Summary

Added CrewVoteCheck, pipeline stage 7 (GDD 4.6): it turns a parsed CrewVoteDto into the rules engine's CrewDecision after checking that the action is allowed, the protected crewmate is aboard, the quote is at most 80 characters, and the profanity filter passes, returning a typed CrewVoteCheckError otherwise (the caller counts it as a failed attempt). The profanity word list isn't in the GDD, so the filter is injected (ProfanityFilter, with a whole-word, case-insensitive WordListProfanityFilter); CrewVoteCheckTest covers the B.4 example and each rejection.

## Questions for the developer

- 4.6 stage 7: the profanity filter's word list (or service) isn't defined. Which words are filtered, and should matching be whole-word and case-insensitive (as implemented) or substring?
- 4.6 stage 7: 'quote ≤ 80 characters' doesn't say how characters are counted. The code counts Unicode code points (an emoji is 1); should it count UTF-16 units or grapheme clusters instead?
- 4.6 stage 7: is an empty or blank quote (`reason`) acceptable, or a failed attempt? The code currently lets it through.
- 4.6 stage 7: the output is called `CrewVote`, but no such type is defined; the check returns the existing CrewDecision (3.5). Should CrewVote be a separate type (e.g. carrying the crew member's name or a fallback flag)?

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewVoteCheck.kt

```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.CrewVoteDto
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/**
 * Finds profanity in a crew member's quote (pipeline stage 7, GDD 4.6). The GDD doesn't list the words, so the
 * game supplies the filter.
 */
fun interface ProfanityFilter {
    /** The first offending word in [text], or `null` if it is clean. */
    fun firstProfanity(text: String): String?
}

/**
 * A [ProfanityFilter] over a word list: a word matches when it appears as a whole word, ignoring case.
 * Words are runs of letters and digits; anything else separates them.
 */
class WordListProfanityFilter(words: Collection<String>) : ProfanityFilter {
    private val words: Set<String> = words.map { it.lowercase() }.toSet()

    init {
        this.words.forEach { word ->
            require(word.isNotEmpty() && word.all { it.isLetterOrDigit() }) {
                "A filtered word must be one word of letters and digits, was \"$word\""
            }
        }
    }

    override fun firstProfanity(text: String): String? =
        wordsOf(text).firstOrNull { it.lowercase() in words }

    private fun wordsOf(text: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        for (c in text) {
            if (c.isLetterOrDigit()) {
                current.append(c)
            } else if (current.isNotEmpty()) {
                result += current.toString()
                current.clear()
            }
        }
        if (current.isNotEmpty()) result += current.toString()
        return result
    }
}

/** Why a parsed Crew Agent reply was rejected at stage 7 (GDD 4.6). Each counts as a failed attempt. */
sealed interface CrewVoteCheckError : Error {
    /** The action isn't one the rules allowed for this vote (normally prevented by the output schema, B.3). */
    data class ActionNotAllowed(val action: Action, val allowed: List<Action>) : CrewVoteCheckError

    /** The protected crewmate isn't aboard the shuttle (this includes the crew member themselves). */
    data class ProtectedCrewmateNotAboard(val name: String, val aboard: List<String>) : CrewVoteCheckError

    /** The quote is longer than [limit] characters. */
    data class QuoteTooLong(val length: Int, val limit: Int) : CrewVoteCheckError

    /** The quote contains [word], caught by the profanity filter. */
    data class Profanity(val word: String) : CrewVoteCheckError
}

/**
 * Pipeline stage 7: turns a parsed reply ([CrewVoteDto]) into a vote, checking what the output schema can't.
 * GDD 4.6: the protected crewmate is aboard, the quote is at most [MAX_QUOTE_CHARACTERS] characters, and the
 * profanity filter passes. The action is checked against the allowed actions too, as a guard behind B.3.
 *
 * The vote is the rules engine's [CrewDecision] (3.5). The first problem found is reported; the caller counts
 * any error as a failed attempt (retry or fallback rules, stage 5).
 */
class CrewVoteCheck(private val profanity: ProfanityFilter) {

    /** Checks [vote] for the vote described by [request]. */
    fun check(vote: CrewVoteDto, request: CrewDecisionRequest): Result<CrewDecision, CrewVoteCheckError> =
        check(vote, request.allowedActions, request.aboard.map { it.member.name })

    /**
     * Checks [vote] against [allowedActions] and the names of the crewmates [aboard] (not including the crew
     * member who voted).
     */
    fun check(
        vote: CrewVoteDto,
        allowedActions: List<Action>,
        aboard: List<String>,
    ): Result<CrewDecision, CrewVoteCheckError> {
        if (vote.action !in allowedActions) {
            return Result.Error(CrewVoteCheckError.ActionNotAllowed(vote.action, allowedActions))
        }
        val protect = vote.protect
        if (protect != null && protect !in aboard) {
            return Result.Error(CrewVoteCheckError.ProtectedCrewmateNotAboard(protect, aboard))
        }
        val length = characterCount(vote.reason)
        if (length > MAX_QUOTE_CHARACTERS) {
            return Result.Error(CrewVoteCheckError.QuoteTooLong(length, MAX_QUOTE_CHARACTERS))
        }
        profanity.firstProfanity(vote.reason)?.let { return Result.Error(CrewVoteCheckError.Profanity(it)) }
        return Result.Success(vote.toDecision())
    }

    companion object {
        /** A quote is at most 80 characters (4.6, stage 7). */
        const val MAX_QUOTE_CHARACTERS = 80

        /** Characters as Unicode code points: a surrogate pair (an emoji, say) counts as one. */
        fun characterCount(text: String): Int {
            var count = 0
            var i = 0
            while (i < text.length) {
                i += if (text[i].isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()) 2 else 1
                count++
            }
            return count
        }
    }
}
```

## core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewVoteCheckTest.kt

```kotlin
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
}
```