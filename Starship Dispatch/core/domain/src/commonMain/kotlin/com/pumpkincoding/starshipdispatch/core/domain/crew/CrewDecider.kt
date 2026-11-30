package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable

/**
 * Where every crew vote comes from. GDD 3.5 "How the AI layer is attached".
 *
 * Two implementations: the rules version ([RulesCrewDecider]) and the Crew Agent. Both receive the same
 * [CrewDecisionRequest], with the same [CrewDecisionRequest.allowedActions], and return the same [CrewDecision],
 * so the rules engine works identically with either.
 */
interface CrewDecider {
    suspend fun decide(request: CrewDecisionRequest): CrewDecision
}

/**
 * One crew member's vote at a hazard. Field names and shapes follow the Crew Agent output schema (GDD B.3)
 * and reply (B.4): `action`, `protect` (a crewmate's name or null) and `reason` (the quote shown in the report, B.5).
 */
@Serializable
data class CrewDecision(
    val action: Action,
    val protect: String?,
    val reason: String,
)
