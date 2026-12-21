package io.github.soclear.oneuix.ui.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUISwitchItem
import io.github.soclear.oneuix.ui.component.RestartApp

@Composable
fun DetailPaneWatchManager(
    uiState: Preference.Other,
    onEvent: (WatchManagerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    PackagePane(modifier) {
        RestartApp(Package.WATCH_MANAGER, Package.SAMSUNG_PAY_GEAR)
        OneUICard {
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.lock_open),
                title = stringResource(id = R.string.bypassWatchPairingRegionCheck_title),
                summary = stringResource(id = R.string.bypassWatchPairingRegionCheck_summary),
                checked = uiState.bypassWatchPairingRegionCheck,
                onCheckedChange = { onEvent(WatchManagerEvent.BypassWatchPairingRegionCheck(it)) },
                showDivider = true
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                title = stringResource(id = R.string.smartCardRegionFix_title),
                summary = stringResource(id = R.string.smartCardRegionFix_summary),
                checked = uiState.smartCardRegionFix,
                onCheckedChange = { onEvent(WatchManagerEvent.SmartCardRegionFix(it)) },
                showDivider = false
            )
        }
    }
}

sealed interface WatchManagerEvent {
    @JvmInline
    value class BypassWatchPairingRegionCheck(val value: Boolean) : WatchManagerEvent

    @JvmInline
    value class SmartCardRegionFix(val value: Boolean) : WatchManagerEvent
}

fun SettingViewModel.onWatchManagerEvent(event: WatchManagerEvent) {
    updateData { preference ->
        when (event) {
            is WatchManagerEvent.BypassWatchPairingRegionCheck -> preference.copy(
                other = preference.other.copy(bypassWatchPairingRegionCheck = event.value)
            )

            is WatchManagerEvent.SmartCardRegionFix -> preference.copy(
                other = preference.other.copy(smartCardRegionFix = event.value)
            )
        }
    }
}
