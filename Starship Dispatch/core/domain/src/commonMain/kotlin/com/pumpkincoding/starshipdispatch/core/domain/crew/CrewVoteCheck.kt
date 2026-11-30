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

    companion object {
        /** The words the game filters (GDD v1.5 4.6 stage 7): the same list the content checks use for 2.14 T2. */
        val GAME_WORDS: List<String> = listOf(
            "fuck", "shit", "bitch", "asshole", "cunt", "bastard", "damn", "goddamn", "hell", "crap", "piss",
        )

        /** The game's filter (GDD v1.5 4.6). */
        fun forGame(): WordListProfanityFilter = WordListProfanityFilter(GAME_WORDS)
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

    /** The quote is empty or only whitespace: every vote shows a quote (2.3), so this is a failed attempt (v1.5 4.6). */
    data object BlankQuote : CrewVoteCheckError

    /** The quote is longer than [limit] characters. */
    data class QuoteTooLong(val length: Int, val limit: Int) : CrewVoteCheckError

    /** The quote contains [word], caught by the profanity filter. */
    data class Profanity(val word: String) : CrewVoteCheckError
}

/**
 * Pipeline stage 7: turns a parsed reply ([CrewVoteDto]) into a vote, checking what the output schema can't.
 * GDD 4.6: the protected crewmate is aboard, the quote isn't blank and is at most [MAX_QUOTE_CHARACTERS] characters, and the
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
        if (vote.reason.isBlank()) return Result.Error(CrewVoteCheckError.BlankQuote)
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
