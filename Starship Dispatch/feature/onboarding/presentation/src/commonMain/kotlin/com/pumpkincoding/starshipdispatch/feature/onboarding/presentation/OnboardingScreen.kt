package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.presentation.ObserveAsEvents
import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.components.OnboardingIllustration
import com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.components.PageDots
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.feature.onboarding.presentation.generated.resources.Res
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_next
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_skip
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_take_command

@Composable
fun OnboardingRoot(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            OnboardingEvent.Finished -> onFinished()
        }
    }

    OnboardingScreen(state = state, onAction = viewModel::onAction)
}

/** Six pages (GDD v1.5, 2.2): Skip on every page, Next on pages 1–5, Take command on the last. */
@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
) {
    // The pager's scroll position is Compose-owned; the page itself lives in the ViewModel, so the two are kept
    // in step: the ViewModel moves the pager (Next), and a swipe reports the settled page back.
    val pagerState = rememberPagerState(initialPage = state.page) { state.pageCount }
    LaunchedEffect(state.page) {
        if (pagerState.currentPage != state.page) pagerState.animateScrollToPage(state.page)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { onAction(OnboardingAction.OnPageSettled(it)) }
    }

    // Transparent: the app's space backdrop shows through, as on every other screen (GDD v1.5 2.3).
    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onAction(OnboardingAction.OnSkipClick) }, enabled = !state.isFinishing) {
                    Text(stringResource(Res.string.onboarding_skip))
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { index ->
                OnboardingPage(page = OnboardingPages[index], modifier = Modifier.fillMaxSize())
            }
            PageDots(
                page = state.page,
                pageCount = state.pageCount,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    onAction(if (state.isLastPage) OnboardingAction.OnTakeCommandClick else OnboardingAction.OnNextClick)
                },
                enabled = !state.isFinishing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(if (state.isLastPage) Res.string.onboarding_take_command else Res.string.onboarding_next)
                )
            }
        }
    }
}

@Composable
private fun OnboardingPage(page: OnboardingPageUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        // The illustration fills the space above the text, as large as fits, so it scales with the screen.
        OnboardingIllustration(
            scene = page.scene,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
        )
        Column(
            modifier = Modifier.widthIn(max = 560.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(page.title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(page.text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

@Preview(name = "First page")
@Composable
private fun OnboardingFirstPagePreview() {
    StarshipTheme { OnboardingScreen(state = OnboardingState(page = 0), onAction = {}) }
}

@Preview(name = "Last page")
@Composable
private fun OnboardingLastPagePreview() {
    StarshipTheme { OnboardingScreen(state = OnboardingState(page = 5), onAction = {}) }
}

@Preview(name = "Finishing")
@Composable
private fun OnboardingFinishingPreview() {
    StarshipTheme { OnboardingScreen(state = OnboardingState(page = 5, isFinishing = true), onAction = {}) }
}

@Preview(name = "Light")
@Composable
private fun OnboardingLightPreview() {
    StarshipTheme(darkTheme = false) { OnboardingScreen(state = OnboardingState(page = 2), onAction = {}) }
}

@Preview(name = "Wide", widthDp = 840)
@Composable
private fun OnboardingWidePreview() {
    StarshipTheme { OnboardingScreen(state = OnboardingState(page = 3), onAction = {}) }
}
