package io.github.soclear.oneuix.ui.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.common.RebootKeys
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUISectionTitle
import io.github.soclear.oneuix.ui.component.OneUISwitchItem
import io.github.soclear.oneuix.ui.component.RestartApp

@Composable
fun DetailPaneSettings(
    uiState: Preference.Settings,
    uiStateOther: Preference.Other,
    onEvent: (SettingsEvent) -> Unit,
    onNavigateToScreenshotDetectionApps: () -> Unit,
    modifier: Modifier = Modifier,
    pendingRebootKeys: Set<String> = emptySet()
) {
    PackagePane(modifier) {
        RestartApp(Package.SETTINGS, Package.SM_CN)
        OneUICard {
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.logo_dev),
                title = stringResource(id = R.string.showForcePeakRefreshRatePreference_title),
                summary = stringResource(id = R.string.showForcePeakRefreshRatePreference_summary),
                checked = uiState.showForcePeakRefreshRatePreference,
                onCheckedChange = { onEvent(SettingsEvent.ShowForcePeakRefreshRatePreference(it)) },
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                title = stringResource(id = R.string.supportOutdoorMode_title),
                checked = uiState.supportOutdoorMode,
                onCheckedChange = { onEvent(SettingsEvent.SupportOutdoorMode(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.battery),
                title = stringResource(id = R.string.showMoreBatteryInfo_title),
                summary = stringResource(id = R.string.showMoreBatteryInfo_summary),
                checked = uiState.showMoreBatteryInfo,
                onCheckedChange = { onEvent(SettingsEvent.ShowMoreBatteryInfo(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.apk_document),
                title = stringResource(id = R.string.showPackageInfo_title),
                summary = stringResource(id = R.string.showPackageInfo_summary),
                checked = uiState.showPackageInfo,
                onCheckedChange = { onEvent(SettingsEvent.ShowPackageInfo(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.wifi_link_speed),
                title = stringResource(id = R.string.showWiFiLinkSpeed_title),
                summary = stringResource(id = R.string.showWiFiLinkSpeed_summary),
                checked = uiState.showWiFiLinkSpeed,
                onCheckedChange = { onEvent(SettingsEvent.ShowWiFiLinkSpeed(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.font),
                title = stringResource(id = R.string.supportAnyFont_title),
                checked = uiState.supportAnyFont,
                onCheckedChange = { onEvent(SettingsEvent.SupportAnyFont(it)) },
                showDivider = false
            )
        }

        OneUISectionTitle(text = stringResource(id = R.string.advanced_settings_title))
        OneUICard {
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.today),
                title = stringResource(id = R.string.nowBriefSupport_title),
                summary = stringResource(id = R.string.nowBriefSupport_summary),
                checked = uiState.nowBriefSupport,
                pendingReboot = RebootKeys.SETTINGS_NOW_BRIEF_SUPPORT in pendingRebootKeys,
            requiresSoftReboot = true,
                onCheckedChange = { onEvent(SettingsEvent.NowBriefSupport(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.notes),
                title = stringResource(id = R.string.subtitlesAssistant_title),
                summary = stringResource(id = R.string.subtitlesAssistant_summary),
                checked = uiStateOther.subtitlesAssistant,
                onCheckedChange = { onEvent(SettingsEvent.SubtitlesAssistant(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.tab_move),
                title = stringResource(id = R.string.smartDragAndDrop_title),
                summary = stringResource(id = R.string.smartDragAndDrop_summary),
                checked = uiStateOther.smartDragAndDrop,
                pendingReboot = RebootKeys.OTHER_SMART_DRAG_AND_DROP in pendingRebootKeys,
            requiresSoftReboot = true,
                onCheckedChange = { onEvent(SettingsEvent.SmartDragAndDrop(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.notifications),
                title = stringResource(id = R.string.earthquakeWarning_title),
                summary = stringResource(id = R.string.earthquakeWarning_summary),
                checked = uiStateOther.earthquakeWarning,
                onCheckedChange = { onEvent(SettingsEvent.EarthquakeWarning(it)) }
            )
            OneUISwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.screenshot),
                title = stringResource(id = R.string.hideScreenshotDetection_title),
                summary = stringResource(id = R.string.app_picker_selected_count, uiStateOther.hideScreenshotDetectionPackages.size) +
                    "\n" + stringResource(id = R.string.hideScreenshotDetection_summary),
                clickable = true,
                onClick = onNavigateToScreenshotDetectionApps,
                checked = uiStateOther.hideScreenshotDetection,
                onCheckedChange = {
                    onEvent(SettingsEvent.HideScreenshotDetection(it))
                    if (it && uiStateOther.hideScreenshotDetectionPackages.isEmpty()) {
                        onNavigateToScreenshotDetectionApps()
                    }
                },
                showDivider = false
            )
        }
    }
}

sealed interface SettingsEvent {
    @JvmInline
    value class ShowForcePeakRefreshRatePreference(val value: Boolean) : SettingsEvent

    @JvmInline
    value class SupportOutdoorMode(val value: Boolean) : SettingsEvent

    @JvmInline
    value class ShowMoreBatteryInfo(val value: Boolean) : SettingsEvent

    @JvmInline
    value class ShowPackageInfo(val value: Boolean) : SettingsEvent

    @JvmInline
    value class ShowWiFiLinkSpeed(val value: Boolean) : SettingsEvent

    @JvmInline
    value class SupportAnyFont(val value: Boolean) : SettingsEvent

    @JvmInline
    value class NowBriefSupport(val value: Boolean) : SettingsEvent

    @JvmInline
    value class SubtitlesAssistant(val value: Boolean) : SettingsEvent

    @JvmInline
    value class SmartDragAndDrop(val value: Boolean) : SettingsEvent

    @JvmInline
    value class EarthquakeWarning(val value: Boolean) : SettingsEvent

    @JvmInline
    value class HideScreenshotDetection(val value: Boolean) : SettingsEvent

    @JvmInline
    value class HideScreenshotDetectionPackages(val value: Set<String>) : SettingsEvent
}

fun SettingViewModel.onSettingsEvent(event: SettingsEvent) {
    updateData { preference ->
        when (event) {
            is SettingsEvent.ShowForcePeakRefreshRatePreference -> preference.copy(
                settings = preference.settings.copy(
                    showForcePeakRefreshRatePreference = event.value
                )
            )

            is SettingsEvent.SupportOutdoorMode -> preference.copy(
                settings = preference.settings.copy(supportOutdoorMode = event.value)
            )

            is SettingsEvent.ShowMoreBatteryInfo -> preference.copy(
                settings = preference.settings.copy(showMoreBatteryInfo = event.value)
            )

            is SettingsEvent.ShowPackageInfo -> preference.copy(
                settings = preference.settings.copy(showPackageInfo = event.value)
            )

            is SettingsEvent.ShowWiFiLinkSpeed -> preference.copy(
                settings = preference.settings.copy(showWiFiLinkSpeed = event.value)
            )

            is SettingsEvent.SupportAnyFont -> preference.copy(
                settings = preference.settings.copy(supportAnyFont = event.value)
            )

            is SettingsEvent.NowBriefSupport -> preference.copy(
                settings = preference.settings.copy(nowBriefSupport = event.value)
            )

            is SettingsEvent.SubtitlesAssistant -> preference.copy(
                other = preference.other.copy(subtitlesAssistant = event.value)
            )

            is SettingsEvent.SmartDragAndDrop -> preference.copy(
                other = preference.other.copy(smartDragAndDrop = event.value)
            )


            is SettingsEvent.EarthquakeWarning -> preference.copy(
                other = preference.other.copy(earthquakeWarning = event.value)
            )

            is SettingsEvent.HideScreenshotDetection -> preference.copy(
                other = preference.other.copy(hideScreenshotDetection = event.value)
            )

            is SettingsEvent.HideScreenshotDetectionPackages -> preference.copy(
                other = preference.other.copy(hideScreenshotDetectionPackages = event.value)
            )
        }
    }
}
