package com.pumpkincoding.starshipdispatch.feature.settings.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.presentation.ObserveAsEvents
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import starshipdispatch.feature.settings.presentation.generated.resources.Res
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_confirm
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_confirm_text
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_confirm_title
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_failed
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_run
import starshipdispatch.feature.settings.presentation.generated.resources.settings_abandon_run_desc
import starshipdispatch.feature.settings.presentation.generated.resources.settings_back
import starshipdispatch.feature.settings.presentation.generated.resources.settings_cancel
import starshipdispatch.feature.settings.presentation.generated.resources.settings_no_run
import starshipdispatch.feature.settings.presentation.generated.resources.settings_replay_onboarding
import starshipdispatch.feature.settings.presentation.generated.resources.settings_replay_onboarding_desc
import starshipdispatch.feature.settings.presentation.generated.resources.settings_sound
import starshipdispatch.feature.settings.presentation.generated.resources.settings_sound_desc
import starshipdispatch.feature.settings.presentation.generated.resources.settings_tips
import starshipdispatch.feature.settings.presentation.generated.resources.settings_tips_desc
import starshipdispatch.feature.settings.presentation.generated.resources.settings_tips_reset
import starshipdispatch.feature.settings.presentation.generated.resources.settings_title

@Composable
fun SettingsRoot(
    onBack: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onRunAbandoned: () -> Unit,
    onShowTipsAgain: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SettingsEvent.RunAbandoned -> onRunAbandoned()
        }
    }
    SettingsScreen(
        state = state,
        onAction = viewModel::onAction,
        onBack = onBack,
        onReplayOnboarding = onReplayOnboarding,
        onShowTipsAgain = onShowTipsAgain,
    )
}

/** Settings (GDD v1.5 2.3): sound effects on or off; replay onboarding; show the screen tips again; abandon the run, after "This ends the run." */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    onBack: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onShowTipsAgain: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val tipsReset = stringResource(Res.string.settings_tips_reset)
    val scope = rememberCoroutineScope()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(StarshipIcons.Back, contentDescription = stringResource(Res.string.settings_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        // Transparent: the app's space backdrop shows through (GDD v1.5 2.3).
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SoundRow(soundOn = state.soundOn, onToggle = { onAction(SettingsAction.OnSoundToggle) })
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingRow(
                title = stringResource(Res.string.settings_replay_onboarding),
                description = stringResource(Res.string.settings_replay_onboarding_desc),
                enabled = true,
                onClick = onReplayOnboarding,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingRow(
                title = stringResource(Res.string.settings_tips),
                description = stringResource(Res.string.settings_tips_desc),
                enabled = true,
                onClick = {
                    onShowTipsAgain()
                    scope.launch { snackbar.showSnackbar(tipsReset) }
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingRow(
                title = stringResource(Res.string.settings_abandon_run),
                description = stringResource(if (state.hasRun) Res.string.settings_abandon_run_desc else Res.string.settings_no_run),
                enabled = state.hasRun && !state.isAbandoning,
                destructive = true,
                onClick = { onAction(SettingsAction.OnAbandonClick) },
            )
            state.error?.let {
                Text(
                    text = it.asString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
    if (state.isConfirmingAbandon) {
        AlertDialog(
            onDismissRequest = { onAction(SettingsAction.OnAbandonDismiss) },
            title = { Text(stringResource(Res.string.settings_abandon_confirm_title)) },
            text = { Text(stringResource(Res.string.settings_abandon_confirm_text)) },
            confirmButton = {
                TextButton(onClick = { onAction(SettingsAction.OnAbandonConfirm) }) {
                    Text(stringResource(Res.string.settings_abandon_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(SettingsAction.OnAbandonDismiss) }) {
                    Text(stringResource(Res.string.settings_cancel))
                }
            },
        )
    }
}

/** The sound effects switch: the whole row toggles it. */
@Composable
private fun SoundRow(soundOn: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        headlineContent = { Text(stringResource(Res.string.settings_sound)) },
        supportingContent = { Text(stringResource(Res.string.settings_sound_desc)) },
        trailingContent = { Switch(checked = soundOn, onCheckedChange = null) },
        modifier = modifier.fillMaxWidth().toggleable(value = soundOn, role = Role.Switch, onValueChange = { onToggle() }),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun SettingRow(
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        modifier = modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = when {
                !enabled -> colors.outline
                destructive -> colors.error
                else -> colors.onSurface
            },
            supportingColor = if (enabled) colors.onSurfaceVariant else colors.outline,
        ),
    )
}

// --- Previews ----------------------------------------------------------------------------------------

@Preview(name = "Settings, run in progress")
@Composable
private fun SettingsPreview() = StarshipTheme { SettingsScreen(SettingsState(hasRun = true), {}, {}, {}) }

@Preview(name = "Settings, sound off")
@Composable
private fun SettingsSoundOffPreview() = StarshipTheme { SettingsScreen(SettingsState(hasRun = true, soundOn = false), {}, {}, {}) }

@Preview(name = "Settings, no run")
@Composable
private fun SettingsNoRunPreview() = StarshipTheme { SettingsScreen(SettingsState(hasRun = false), {}, {}, {}) }

@Preview(name = "Settings, confirming")
@Composable
private fun SettingsConfirmPreview() =
    StarshipTheme { SettingsScreen(SettingsState(hasRun = true, isConfirmingAbandon = true), {}, {}, {}) }

@Preview(name = "Settings, abandon failed")
@Composable
private fun SettingsFailedPreview() = StarshipTheme {
    SettingsScreen(SettingsState(hasRun = true, error = UiText.Resource(Res.string.settings_abandon_failed)), {}, {}, {})
}

@Preview(name = "Settings, light")
@Composable
private fun SettingsLightPreview() = StarshipTheme(darkTheme = false) { SettingsScreen(SettingsState(hasRun = true), {}, {}, {}) }
