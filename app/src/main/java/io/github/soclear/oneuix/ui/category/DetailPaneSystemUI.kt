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
import io.github.soclear.oneuix.ui.component.RestartApp
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUISwitchItem

@Composable
fun DetailPaneSystemUI(
    uiState: Preference.SystemUI,
    onEvent: (SystemUIEvent) -> Unit,
    onNavigateToNetworkSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    PackagePane(modifier) {
        RestartApp(Package.SYSTEMUI)
        OneUICard {
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.net_speed),
            title = stringResource(id = R.string.supportRealTimeNetworkSpeed_title),
            summary = stringResource(id = R.string.supportRealTimeNetworkSpeed_summary),
            clickable = true,
            onClick = onNavigateToNetworkSpeed,
            checked = uiState.statusBar.networkSpeed.supportRealTime,
            onCheckedChange = {
                onEvent(
                    SystemUIEvent.StatusBar.NetWorkSpeedChange(
                        uiState.statusBar.networkSpeed.copy(supportRealTime = it)
                    )
                )
            },
            showDivider = false
        )
        }
    }
}

sealed interface SystemUIEvent {
    sealed interface StatusBar : SystemUIEvent {
        @JvmInline
        value class NetWorkSpeedChange(val value: Preference.SystemUI.StatusBar.NetWorkSpeed) : StatusBar
    }
}

fun SettingViewModel.onSystemUIEvent(event: SystemUIEvent) {
    updateData { preference ->
        when (event) {
            is SystemUIEvent.StatusBar.NetWorkSpeedChange -> preference.copy(
                systemUI = preference.systemUI.copy(
                    statusBar = preference.systemUI.statusBar.copy(
                        networkSpeed = event.value
                    )
                )
            )
        }
    }
}
