package io.github.soclear.oneuix.common

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Preference(
    val android: Android = Android(),
    val systemUI: SystemUI = SystemUI(),
    val settings: Settings = Settings(),
    val call: Call = Call(),
    val camera: Camera = Camera(),
    val other: Other = Other(),
) {
    @Serializable
    data class Android(
        val supportAppJumpBlock: Boolean = true,
        val disableFlagSecure: Boolean = true,
        val removeAasaInstallRestriction: Boolean = true,
        // LimitOff 限制解除
        val allowDowngrade: Boolean = true,
        val removeSignVerify: Boolean = true,
        val disableSharedUserCheck: Boolean = true,
    )

    @Serializable
    data class SystemUI(
        val statusBar: StatusBar = StatusBar(),
    ) {
        @Serializable
        data class StatusBar(
            val networkSpeed: NetWorkSpeed = NetWorkSpeed(),
        ) {
            @Serializable
            data class NetWorkSpeed(
                val supportRealTime: Boolean = true,
                val layout: Layout = Layout.SYSTEM,
                val showArrows: Boolean = true,
                val marker: Marker = Marker.ARROW,
                val unit: Unit = Unit.BYTES_BINARY,
                val showPerSecond: Boolean = true,
                val textSizeSp: Float = 0f,
                val markerSizeSp: Float = 0f,
                val markerGap: Float = 1f,
                val lineSpacingDp: Float = 0f,
                val threshold: Int = 0,
                val refreshInterval: RefreshInterval = RefreshInterval.ONE_SECOND,
                val paddingEndDp: Float = 0f,
            ) {
                enum class Layout { SYSTEM, SPLIT_HORIZONTAL, SPLIT_VERTICAL, ACTIVE_DIRECTION }

                enum class Marker(val up: String, val down: String) {
                    ARROW("↑", "↓"),
                    TRIANGLE("▲", "▼"),
                    OUTLINE_TRIANGLE("△", "▽"),
                    OUTLINE_ARROW("⇧", "⇩"),
                    DASHED_ARROW("⇡", "⇣"),
                    CHEVRON("⌃", "⌄"),
                    BOTH_DIRECTIONS("↕", "↕"),
                    ASCII("^", "v"),
                    BLOCK_ARROW("⬆", "⬇"),
                }

                enum class Unit(val bits: Boolean, val base: Int, val kiloPrefix: String) {
                    BYTES_BINARY(false, 1024, "K"),
                    BYTES_DECIMAL(false, 1000, "K"),
                    BITS_DECIMAL(true, 1000, "Kb"),
                    BITS_BINARY(true, 1024, "Kib"),
                }

                enum class RefreshInterval(val milliseconds: Long) {
                    QUARTER_SECOND(250),
                    HALF_SECOND(500),
                    ONE_SECOND(1000),
                    TWO_SECONDS(2000),
                    THREE_SECONDS(3000),
                    FOUR_SECONDS(4000),
                    FIVE_SECONDS(5000),
                }
            }
        }
    }

    @Serializable
    data class Settings(
        val showForcePeakRefreshRatePreference: Boolean = true,
        val supportOutdoorMode: Boolean = true,
        val showMoreBatteryInfo: Boolean = true,
        val showPackageInfo: Boolean = true,
        val showWiFiLinkSpeed: Boolean = true,
        val supportAnyFont: Boolean = true,
        // 高级设置
        val nowBriefSupport: Boolean = true,
    )

    @Serializable
    data class Call(
        val supportVoiceCallRecording: Boolean = true,
        val preferRecordingButton: Boolean = true,
        val showGeocodedLocationInRecentCall: Boolean = true,
        val isOpStyleCHN: Boolean = true,
    )

    @Serializable
    data class Camera(
        val supportAllCameraMenu: Boolean = true,
        val disableCameraTemperatureCheck: Boolean = true,
    )

    @Serializable
    data class Other(
        val hideScreenshotDetection: Boolean = true,
        val hideScreenshotDetectionPackages: Set<String> = emptySet(),
        val blockGalaxyStoreAds: Boolean = true,
        val makeAllUserAppsAvailable: Boolean = true,
        val setWeatherProviderCN: Boolean = true,
        val showMorePlaybackSpeeds: Boolean = true,
        val supportAllGallerySettings: Boolean = true,
        val supportAllNotesFeatures: Boolean = true,
        val enableChineseHolidayDisplay: Boolean = true,
        val supportBlockMessage: Boolean = true,
        val spoofBrowserCountryCodeToUS: Boolean = true,
        val noAIWatermark: Boolean = true,
        val bypassHealthMonitorCountryCheck: Boolean = true,
        val bypassWatchPairingRegionCheck: Boolean = true,
        // 汐语 XiYu
        val cnWalletCompat: Boolean = true,
        val smsOtpAutofill: Boolean = true,
        // SamsungSmartCardRegionFix（Ann114514）
        val smartCardRegionFix: Boolean = true,
        val samsungHealthStepSync: Boolean = true,
        val samsungHealthAccountSync: Boolean = true,
        val galleryCloudSyncCompat: Boolean = true,
        // OneUI_CSC_Features_Next（Ann114514）
        val smartDragAndDrop: Boolean = true,
        val earthquakeWarning: Boolean = true,
        val subtitlesAssistant: Boolean = true,
    )

    companion object {
        const val FILE_NAME = "preference.json"
    }
}

val IgnoreUnknownKeysJson = Json {
    ignoreUnknownKeys = true
}
