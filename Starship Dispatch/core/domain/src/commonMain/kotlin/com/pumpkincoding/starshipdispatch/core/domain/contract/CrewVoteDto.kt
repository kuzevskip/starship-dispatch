package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The Crew Agent's reply, parsed (pipeline stage 6). GDD 4.6, B.3, B.4: `action`, `protect` (a crewmate's name or
 * null) and `reason`. Stage 7 checks what the schema can't (whether the protected crewmate is aboard, the quote
 * length, profanity) before it becomes a vote.
 */
@Serializable
data class CrewVoteDto(
    val action: Action,
    val protect: String? = null,
    val reason: String,
) {
    /** The vote as the rules engine's [CrewDecision] (3.5). */
    fun toDecision(): CrewDecision = CrewDecision(action, protect, reason)

    companion object {
        fun from(decision: CrewDecision): CrewVoteDto = CrewVoteDto(decision.action, decision.protect, decision.reason)
    }
}

/**
 * The output schema sent with each Crew Agent call (stage 4), enforced by the API's structured output. GDD B.3.
 * The `action` enum is built for each call from the allowed actions, in their order.
 */
object CrewAgentOutputSchema {
    fun forActions(allowedActions: List<Action>): JsonObject {
        require(allowedActions.isNotEmpty()) { "A vote needs at least one allowed action" }
        require(allowedActions.toSet().size == allowedActions.size) { "Allowed actions are listed once each" }
        return buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("action") {
                    put("type", "string")
                    putJsonArray("enum") { allowedActions.forEach { add(serialName(it)) } }
                }
                putJsonObject("protect") {
                    putJsonArray("type") {
                        add("string")
                        add("null")
                    }
                }
                putJsonObject("reason") { put("type", "string") }
            }
            putJsonArray("required") {
                add("action")
                add("protect")
                add("reason")
            }
            put("additionalProperties", false)
        }
    }

    fun forInput(input: CrewAgentInput): JsonObject = forActions(input.allowedActions)

    private fun serialName(action: Action): String =
        ContractJson.json.encodeToJsonElement(Action.serializer(), action).jsonPrimitive.content
}
