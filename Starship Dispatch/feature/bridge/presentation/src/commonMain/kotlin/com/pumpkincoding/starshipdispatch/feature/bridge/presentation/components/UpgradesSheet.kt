package com.pumpkincoding.starshipdispatch.feature.bridge.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipIcons
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import com.pumpkincoding.starshipdispatch.core.designsystem.metalPanel
import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.feature.bridge.presentation.UpgradeUi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.bridge.presentation.generated.resources.Res
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_buy
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_fuel_refinery
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_fuel_refinery_effect
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_installed
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_medbay
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_medbay_effect
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_need_ore
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_ore_cost
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_shuttle_bay
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_shuttle_bay_effect
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrade_after_tutorial
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrades_ore
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrades_text
import starshipdispatch.feature.bridge.presentation.generated.resources.upgrades_title

private val Upgrade.title: StringResource
    get() = when (this) {
        Upgrade.SHUTTLE_BAY -> Res.string.upgrade_shuttle_bay
        Upgrade.FUEL_REFINERY -> Res.string.upgrade_fuel_refinery
        Upgrade.MEDBAY -> Res.string.upgrade_medbay
    }

private val Upgrade.effect: StringResource
    get() = when (this) {
        Upgrade.SHUTTLE_BAY -> Res.string.upgrade_shuttle_bay_effect
        Upgrade.FUEL_REFINERY -> Res.string.upgrade_fuel_refinery_effect
        Upgrade.MEDBAY -> Res.string.upgrade_medbay_effect
    }

private val Upgrade.icon: Painter
    @Composable get() = when (this) {
        Upgrade.SHUTTLE_BAY -> StarshipIcons.Bridge
        Upgrade.FUEL_REFINERY -> StarshipIcons.Fuel
        Upgrade.MEDBAY -> StarshipIcons.Medic
    }

/**
 * Ship upgrades (GDD 2.12): what ore is for. The three modules with what they do and cost, and Buy, Installed, or
 * why not yet. Opens from the ore on the Bridge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpgradesSheet(
    ore: Int,
    upgrades: List<UpgradeUi>,
    busy: Boolean,
    onBuy: (Upgrade) -> Unit,
    onDismiss: () -> Unit,
) {
    // Fully open: all three modules visible at once.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        UpgradesContent(ore, upgrades, busy, onBuy, Modifier.navigationBarsPadding())
    }
}

@Composable
private fun UpgradesContent(
    ore: Int,
    upgrades: List<UpgradeUi>,
    busy: Boolean,
    onBuy: (Upgrade) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.upgrades_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(stringResource(Res.string.upgrades_text), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(StarshipIcons.Ore, null, Modifier.size(18.dp), colors.secondary)
            Text(stringResource(Res.string.upgrades_ore, ore), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        upgrades.forEach { u -> UpgradeRow(u, ore, busy, onBuy = { onBuy(u.upgrade) }) }
    }
}

@Composable
private fun UpgradeRow(u: UpgradeUi, ore: Int, busy: Boolean, onBuy: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().metalPanel(if (u.owned) colors.tertiaryContainer else colors.surfaceContainerHigh, bolts = false)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(u.upgrade.icon, null, Modifier.size(28.dp), if (u.owned) colors.tertiary else colors.onSurfaceVariant)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(u.upgrade.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text(stringResource(u.upgrade.effect), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text(
                    stringResource(Res.string.upgrade_ore_cost, u.upgrade.oreCost),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondary,
                )
            }
            when {
                u.owned -> Text(stringResource(Res.string.upgrade_installed), style = MaterialTheme.typography.labelLarge, color = colors.tertiary, fontWeight = FontWeight.SemiBold)
                u.lockedByTutorial -> Text(stringResource(Res.string.upgrade_after_tutorial), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                u.canBuy -> Button(
                    onClick = onBuy,
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                ) { Text(stringResource(Res.string.upgrade_buy), fontWeight = FontWeight.SemiBold) }
                else -> Text(
                    stringResource(Res.string.upgrade_need_ore, u.upgrade.oreCost - ore),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

// --- Previews -----------------------------------------------------------------------------------

private val previewUpgrades = listOf(
    UpgradeUi(Upgrade.SHUTTLE_BAY, owned = false, canBuy = false, lockedByTutorial = false),
    UpgradeUi(Upgrade.FUEL_REFINERY, owned = true, canBuy = false, lockedByTutorial = false),
    UpgradeUi(Upgrade.MEDBAY, owned = false, canBuy = true, lockedByTutorial = false),
)

@Preview(name = "Upgrades")
@Composable
private fun UpgradesPreview() = StarshipTheme { UpgradesContent(ore = 90, upgrades = previewUpgrades, busy = false, onBuy = {}) }

@Preview(name = "Upgrades, tutorial")
@Composable
private fun UpgradesTutorialPreview() = StarshipTheme {
    UpgradesContent(ore = 0, upgrades = Upgrade.entries.map { UpgradeUi(it, false, false, true) }, busy = false, onBuy = {})
}
