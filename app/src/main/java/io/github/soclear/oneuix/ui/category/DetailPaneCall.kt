package io.github.soclear.oneuix.ui.category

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
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.RestartApp
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUISwitchItem

@Composable
fun DetailPaneCall(
    uiState: Preference.Call,
    onEvent: (CallEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        RestartApp(Package.DIALER, Package.TELEPHONYUI)
        OneUICard {
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.call_recording),
            title = stringResource(id = R.string.supportVoiceCallRecording_title),
            summary = stringResource(id = R.string.supportVoiceCallRecording_summary),
            checked = uiState.supportVoiceCallRecording,
            onCheckedChange = { onEvent(CallEvent.SupportVoiceCallRecording(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.call_recording),
            title = stringResource(id = R.string.preferRecordingButton_title),
            checked = uiState.preferRecordingButton,
            onCheckedChange = { onEvent(CallEvent.PreferRecordingButton(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.person_pin_circle),
            title = stringResource(id = R.string.showGeocodedLocationInRecentCall_title),
            checked = uiState.showGeocodedLocationInRecentCall,
            onCheckedChange = { onEvent(CallEvent.ShowGeocodedLocationInRecentCall(it)) }
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.call_log),
            title = stringResource(id = R.string.isOpStyleCHN_title),
            checked = uiState.isOpStyleCHN,
            onCheckedChange = { onEvent(CallEvent.IsOpStyleCHN(it)) },
            showDivider = false
        )
        }
    }
}

sealed interface CallEvent {
    @JvmInline
    value class SupportVoiceCallRecording(val value: Boolean) : CallEvent

    @JvmInline
    value class PreferRecordingButton(val value: Boolean) : CallEvent

    @JvmInline
    value class ShowGeocodedLocationInRecentCall(val value: Boolean) : CallEvent

    @JvmInline
    value class IsOpStyleCHN(val value: Boolean) : CallEvent
}

fun SettingViewModel.onCallEvent(event: CallEvent) {
    updateData { preference ->
        when (event) {
            is CallEvent.SupportVoiceCallRecording -> preference.copy(
                call = preference.call.copy(supportVoiceCallRecording = event.value)
            )

            is CallEvent.PreferRecordingButton -> preference.copy(
                call = preference.call.copy(preferRecordingButton = event.value)
            )

            is CallEvent.ShowGeocodedLocationInRecentCall -> preference.copy(
                call = preference.call.copy(showGeocodedLocationInRecentCall = event.value)
            )

            is CallEvent.IsOpStyleCHN -> preference.copy(
                call = preference.call.copy(isOpStyleCHN = event.value)
            )
        }
    }
}
