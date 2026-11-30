package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.rules.SafetyCheck
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import starshipdispatch.feature.crew.presentation.generated.resources.Res
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_big_haul
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_crewmate_died
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_disobedience_hurt
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_hurt_by_push
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_injured
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_overruled
import starshipdispatch.feature.crew.presentation.generated.resources.memory_plain_protected

/**
 * Maps a crew member to the Crew screen. [lines] is null when the memory lines couldn't be loaded; every memory
 * then shows its plain line, as it does when the file has no line for its type (GDD 4.9).
 */
fun CrewRecord.toCrewMemberUi(sector: Int, lines: MemoryLines?, status: CrewStatus? = null): CrewMemberUi = CrewMemberUi(
    name = member.name,
    initial = member.name.take(1),
    crewClass = member.crewClass,
    trait = member.trait,
    rank = member.rank,
    leaderSafetyBonus = SafetyCheck.PER_LEADER_RANK * member.rank,
    memories = memories.memories.asReversed().map { it.toMemoryLineUi(sector, lines) },
    status = status,
)

fun CrewMemory.toMemoryLineUi(sector: Int, lines: MemoryLines?): MemoryLineUi = MemoryLineUi(
    text = lines?.crewScreen(this)?.let { UiText.DynamicString(it) } ?: type.plainLine(),
    strongThroughSector = if (isStrong(sector)) strongThroughSector else null,
)

private fun MemoryType.plainLine(): UiText = UiText.Resource(
    when (this) {
        MemoryType.CREWMATE_DIED_AFTER_MY_DECISION -> Res.string.memory_plain_crewmate_died
        MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE -> Res.string.memory_plain_disobedience_hurt
        MemoryType.HURT_BY_CREWMATE_PUSH -> Res.string.memory_plain_hurt_by_push
        MemoryType.OVERRULED_BY -> Res.string.memory_plain_overruled
        MemoryType.INJURED_AT_HAZARD -> Res.string.memory_plain_injured
        MemoryType.PROTECTED_BY -> Res.string.memory_plain_protected
        MemoryType.BIG_HAUL -> Res.string.memory_plain_big_haul
    }
)
