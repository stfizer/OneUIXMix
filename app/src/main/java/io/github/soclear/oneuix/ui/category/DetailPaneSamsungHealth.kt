package io.github.soclear.oneuix.ui.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.RestartApp
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUISwitchItem

@Composable
fun DetailPaneSamsungHealth(
    uiState: Preference.Other,
    onEvent: (SamsungHealthEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    PackagePane(modifier) {
        RestartApp(Package.SHEALTH)
        OneUICard {
            OneUISwitchItem(
                title = stringResource(id = R.string.samsungHealthAccountSync_title),
                summary = stringResource(id = R.string.samsungHealthAccountSync_summary),
                checked = uiState.samsungHealthAccountSync,
                onCheckedChange = { onEvent(SamsungHealthEvent.SamsungHealthAccountSync(it)) },
                showDivider = true
            )
            OneUISwitchItem(
                title = stringResource(id = R.string.samsungHealthStepSync_title),
                summary = stringResource(id = R.string.samsungHealthStepSync_summary),
                checked = uiState.samsungHealthStepSync,
                onCheckedChange = { onEvent(SamsungHealthEvent.SamsungHealthStepSync(it)) },
                showDivider = false
            )
        }
    }
}

sealed interface SamsungHealthEvent {
    @JvmInline
    value class SamsungHealthAccountSync(val value: Boolean) : SamsungHealthEvent

    @JvmInline
    value class SamsungHealthStepSync(val value: Boolean) : SamsungHealthEvent
}

fun SettingViewModel.onSamsungHealthEvent(event: SamsungHealthEvent) {
    updateData { preference ->
        when (event) {
            is SamsungHealthEvent.SamsungHealthAccountSync -> preference.copy(
                other = preference.other.copy(samsungHealthAccountSync = event.value)
            )

            is SamsungHealthEvent.SamsungHealthStepSync -> preference.copy(
                other = preference.other.copy(samsungHealthStepSync = event.value)
            )
        }
    }
}
