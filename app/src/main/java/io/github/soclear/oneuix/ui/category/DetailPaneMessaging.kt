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
fun DetailPaneMessaging(
    uiState: Preference.Other,
    onEvent: (MessagingEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    PackagePane(modifier) {
        OneUICard {
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.sms),
            title = stringResource(id = R.string.supportBlockMessage_title),
            checked = uiState.supportBlockMessage,
            onCheckedChange = { onEvent(MessagingEvent.SupportBlockMessage(it)) },
            showDivider = true
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.sms),
            title = stringResource(id = R.string.smsOtpAutofill_title),
            summary = stringResource(id = R.string.smsOtpAutofill_summary),
            checked = uiState.smsOtpAutofill,
            onCheckedChange = { onEvent(MessagingEvent.SmsOtpAutofill(it)) },
            showDivider = false
        )
        }
    }
}

sealed interface MessagingEvent {
    @JvmInline
    value class SupportBlockMessage(val value: Boolean) : MessagingEvent

    @JvmInline
    value class SmsOtpAutofill(val value: Boolean) : MessagingEvent
}

fun SettingViewModel.onMessagingEvent(event: MessagingEvent) {
    updateData { preference ->
        when (event) {
            is MessagingEvent.SupportBlockMessage -> preference.copy(
                other = preference.other.copy(supportBlockMessage = event.value)
            )

            is MessagingEvent.SmsOtpAutofill -> preference.copy(
                other = preference.other.copy(smsOtpAutofill = event.value)
            )
        }
    }
}
