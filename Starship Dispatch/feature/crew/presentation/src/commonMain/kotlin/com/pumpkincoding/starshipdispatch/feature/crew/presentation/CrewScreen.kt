package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pumpkincoding.starshipdispatch.core.designsystem.CoachTargets
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.coachMarkTarget
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import com.pumpkincoding.starshipdispatch.feature.crew.presentation.components.CrewMemberCard
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.feature.crew.presentation.generated.resources.Res
import starshipdispatch.feature.crew.presentation.generated.resources.crew_lines_unavailable
import starshipdispatch.feature.crew.presentation.generated.resources.crew_title

@Composable
fun CrewRoot(
    viewModel: CrewViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CrewScreen(state = state, onAction = viewModel::onAction)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewScreen(
    state: CrewState,
    onAction: (CrewAction) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.crew_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        // Transparent: the app's space backdrop shows through (GDD v1.5 2.3).
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.error?.let { error ->
                item(key = "error") {
                    Text(
                        text = error.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(items = state.crew, key = { it.name }) { member ->
                CrewMemberCard(
                    member = member,
                    memoriesExpanded = member.name in state.expandedMemories,
                    onMemoriesClick = { onAction(CrewAction.OnMemoriesClick(member.name)) },
                    modifier = Modifier.fillMaxWidth().then(
                        if (member.name == state.crew.first().name) Modifier.coachMarkTarget(CoachTargets.CREW_CARD) else Modifier,
                    ),
                )
            }
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

internal object CrewPreviewData {
    val okafor = CrewMemberUi(
        name = "Okafor", initial = "O",
        crewClass = CrewClass.SOLDIER, trait = Trait.RECKLESS, rank = 3, leaderSafetyBonus = 15,
        memories = listOf(
            MemoryLineUi(UiText.DynamicString("Tomas died at the cave-in. I pushed us deeper."), strongThroughSector = 2),
        ),
    )
    val reyes = CrewMemberUi(
        name = "Reyes", initial = "R",
        crewClass = CrewClass.PILOT, trait = Trait.LOYAL, rank = 2, leaderSafetyBonus = 10,
        memories = emptyList(),
    )
    val lin = CrewMemberUi(
        name = "Lin", initial = "L",
        crewClass = CrewClass.MEDIC, trait = Trait.CAUTIOUS, rank = 1, leaderSafetyBonus = 5,
        memories = listOf(
            MemoryLineUi(UiText.DynamicString("Okafor overruled me at the swarm nest."), strongThroughSector = null),
            MemoryLineUi(UiText.DynamicString("I was hurt at the acid storm."), strongThroughSector = null),
        ),
    )
    val vasquez = CrewMemberUi(
        name = "Vasquez", initial = "V",
        crewClass = CrewClass.ENGINEER, trait = Trait.GREEDY, rank = 2, leaderSafetyBonus = 10,
        memories = emptyList(),
    )
    val runStart = CrewState(crew = listOf(reyes, okafor, lin, vasquez), isLoading = false)
}

@Preview(name = "Crew")
@Composable
private fun CrewScreenPreview() {
    StarshipTheme { CrewScreen(state = CrewPreviewData.runStart, onAction = {}) }
}

@Preview(name = "Crew, light")
@Composable
private fun CrewScreenLightPreview() {
    StarshipTheme(darkTheme = false) { CrewScreen(state = CrewPreviewData.runStart, onAction = {}) }
}

@Preview(name = "Loading")
@Composable
private fun CrewScreenLoadingPreview() {
    StarshipTheme { CrewScreen(state = CrewState(), onAction = {}) }
}

@Preview(name = "Memory lines unavailable")
@Composable
private fun CrewScreenLinesUnavailablePreview() {
    StarshipTheme {
        CrewScreen(
            state = CrewPreviewData.runStart.copy(
                error = UiText.Resource(Res.string.crew_lines_unavailable),
                crew = listOf(
                    CrewPreviewData.okafor.copy(
                        memories = listOf(MemoryLineUi(UiText.DynamicString("A crewmate died after my decision."), 2)),
                    ),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview(name = "One open", widthDp = 400)
@Composable
private fun CrewScreenOneOpenPreview() {
    StarshipTheme { CrewScreen(state = CrewPreviewData.runStart.copy(expandedMemories = setOf("Okafor")), onAction = {}) }
}

@Preview(name = "Wide", widthDp = 840)
@Composable
private fun CrewScreenWidePreview() {
    StarshipTheme { CrewScreen(state = CrewPreviewData.runStart, onAction = {}) }
}
