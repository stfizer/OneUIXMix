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
fun DetailPaneGallery(
    uiState: Preference.Other,
    onEvent: (GalleryEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    PackagePane(modifier) {
        OneUICard {
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.photo_library),
            title = stringResource(id = R.string.supportAllGallerySettings_title),
            summary = stringResource(id = R.string.supportAllGallerySettings_summary),
            checked = uiState.supportAllGallerySettings,
            onCheckedChange = { onEvent(GalleryEvent.SupportAllGallerySettings(it)) },
            showDivider = true
        )
        OneUISwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.photo_library),
            title = stringResource(id = R.string.galleryCloudSyncCompat_title),
            summary = stringResource(id = R.string.galleryCloudSyncCompat_summary),
            checked = uiState.galleryCloudSyncCompat,
            onCheckedChange = { onEvent(GalleryEvent.GalleryCloudSyncCompat(it)) },
            showDivider = false
        )
        }
    }
}

sealed interface GalleryEvent {
    @JvmInline
    value class SupportAllGallerySettings(val value: Boolean) : GalleryEvent

    @JvmInline
    value class GalleryCloudSyncCompat(val value: Boolean) : GalleryEvent
}

fun SettingViewModel.onGalleryEvent(event: GalleryEvent) {
    updateData { preference ->
        when (event) {
            is GalleryEvent.SupportAllGallerySettings -> preference.copy(
                other = preference.other.copy(supportAllGallerySettings = event.value)
            )

            is GalleryEvent.GalleryCloudSyncCompat -> preference.copy(
                other = preference.other.copy(galleryCloudSyncCompat = event.value)
            )
        }
    }
}
