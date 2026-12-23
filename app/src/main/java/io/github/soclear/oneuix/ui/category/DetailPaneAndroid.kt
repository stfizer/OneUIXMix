package io.github.soclear.oneuix.ui.category

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.common.RebootKeys
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUISwitchItem

@Composable
fun DetailPaneAndroid(
    uiState: Preference.Android,
    onEvent: (AndroidEvent) -> Unit,
    modifier: Modifier = Modifier,
    pendingRebootKeys: Set<String> = emptySet()
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        OneUICard {
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.block),
            title = stringResource(id = R.string.supportAppJumpBlock_title),
            summary = stringResource(id = R.string.supportAppJumpBlock_summary),
            checked = uiState.supportAppJumpBlock,
            pendingReboot = RebootKeys.ANDROID_SUPPORT_APP_JUMP_BLOCK in pendingRebootKeys,
            requiresSoftReboot = true,
            onCheckedChange = { onEvent(AndroidEvent.SupportAppJumpBlock(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.screenshot),
            title = stringResource(id = R.string.disableFlagSecure_title),
            summary = stringResource(id = R.string.disableFlagSecure_summary),
            checked = uiState.disableFlagSecure,
            pendingReboot = RebootKeys.ANDROID_DISABLE_FLAG_SECURE in pendingRebootKeys,
            requiresSoftReboot = true,
            onCheckedChange = { onEvent(AndroidEvent.DisableFlagSecure(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.lock_open),
            title = stringResource(id = R.string.removeAasaInstallRestriction_title),
            summary = stringResource(id = R.string.removeAasaInstallRestriction_summary),
            checked = uiState.removeAasaInstallRestriction,
            pendingReboot = RebootKeys.ANDROID_REMOVE_AASA in pendingRebootKeys,
            requiresSoftReboot = true,
            onCheckedChange = { onEvent(AndroidEvent.RemoveAasaInstallRestriction(it)) }
        )
        // LimitOff 限制解除
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.lock_open),
            title = stringResource(id = R.string.allowDowngrade_title),
            summary = stringResource(id = R.string.allowDowngrade_summary),
            checked = uiState.allowDowngrade,
            pendingReboot = RebootKeys.ANDROID_ALLOW_DOWNGRADE in pendingRebootKeys,
            requiresSoftReboot = true,
            onCheckedChange = { onEvent(AndroidEvent.AllowDowngrade(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.block),
            title = stringResource(id = R.string.removeSignVerify_title),
            summary = stringResource(id = R.string.removeSignVerify_summary),
            checked = uiState.removeSignVerify,
            pendingReboot = RebootKeys.ANDROID_REMOVE_SIGN_VERIFY in pendingRebootKeys,
            requiresSoftReboot = true,
            onCheckedChange = { onEvent(AndroidEvent.RemoveSignVerify(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.apps),
            title = stringResource(id = R.string.disableSharedUserCheck_title),
            summary = stringResource(id = R.string.disableSharedUserCheck_summary),
            checked = uiState.disableSharedUserCheck,
            pendingReboot = RebootKeys.ANDROID_DISABLE_SHARED_USER_CHECK in pendingRebootKeys,
            requiresSoftReboot = true,
            onCheckedChange = { onEvent(AndroidEvent.DisableSharedUserCheck(it)) },
            showDivider = false
        )
        }
    }
}

sealed interface AndroidEvent {
    @JvmInline
    value class SupportAppJumpBlock(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableFlagSecure(val value: Boolean) : AndroidEvent

    @JvmInline
    value class RemoveAasaInstallRestriction(val value: Boolean) : AndroidEvent

    @JvmInline
    value class AllowDowngrade(val value: Boolean) : AndroidEvent

    @JvmInline
    value class RemoveSignVerify(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableSharedUserCheck(val value: Boolean) : AndroidEvent
}

fun SettingViewModel.onAndroidEvent(event: AndroidEvent) {
    updateData { preference ->
        when (event) {
            is AndroidEvent.SupportAppJumpBlock -> preference.copy(
                android = preference.android.copy(supportAppJumpBlock = event.value)
            )

            is AndroidEvent.DisableFlagSecure -> preference.copy(
                android = preference.android.copy(disableFlagSecure = event.value)
            )

            is AndroidEvent.RemoveAasaInstallRestriction -> preference.copy(
                android = preference.android.copy(removeAasaInstallRestriction = event.value)
            )

            is AndroidEvent.AllowDowngrade -> preference.copy(
                android = preference.android.copy(allowDowngrade = event.value)
            )

            is AndroidEvent.RemoveSignVerify -> preference.copy(
                android = preference.android.copy(removeSignVerify = event.value)
            )

            is AndroidEvent.DisableSharedUserCheck -> preference.copy(
                android = preference.android.copy(disableSharedUserCheck = event.value)
            )
        }
    }
}
