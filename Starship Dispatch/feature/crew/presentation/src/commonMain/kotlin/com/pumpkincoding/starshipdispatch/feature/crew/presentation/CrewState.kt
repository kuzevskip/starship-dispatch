package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import androidx.compose.runtime.Stable
import com.pumpkincoding.starshipdispatch.core.presentation.UiText

@Stable
data class CrewState(
    val crew: List<CrewMemberUi> = emptyList(),
    val isLoading: Boolean = true,
    /** Set when the memory lines couldn't be loaded; the screen still shows the crew, with plain lines. */
    val error: UiText? = null,
    /** The crew members whose memories section is open; every section starts closed (GDD v1.5, 2.3). */
    val expandedMemories: Set<String> = emptySet(),
)

sealed interface CrewAction {
    /** The player tapped the header of [name]'s memories section: open it, or close it if it's open. */
    data class OnMemoriesClick(val name: String) : CrewAction
}
