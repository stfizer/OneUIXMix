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
fun DetailPaneWallet(
    uiState: Preference.Other,
    onEvent: (WalletEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    PackagePane(modifier) {
        RestartApp(Package.SPAY, Package.SPAYFW, Package.UNIONPAY_TSM)
        OneUICard {
            OneUISwitchItem(
                title = stringResource(id = R.string.cnWalletCompat_title),
                summary = stringResource(id = R.string.cnWalletCompat_summary),
                checked = uiState.cnWalletCompat,
                onCheckedChange = { onEvent(WalletEvent.CnWalletCompat(it)) },
                showDivider = false
            )
        }
    }
}

sealed interface WalletEvent {
    @JvmInline
    value class CnWalletCompat(val value: Boolean) : WalletEvent
}

fun SettingViewModel.onWalletEvent(event: WalletEvent) {
    updateData { preference ->
        when (event) {
            is WalletEvent.CnWalletCompat -> preference.copy(
                other = preference.other.copy(cnWalletCompat = event.value)
            )
        }
    }
}
