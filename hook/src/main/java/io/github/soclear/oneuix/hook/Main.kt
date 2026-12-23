package io.github.soclear.oneuix.hook

import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.systemui.statusbar.NetWorkSpeed
import io.github.soclear.oneuix.hook.util.PreferenceProvider

/**
 * OneUIX Mix —— 仅整合三个模块指定的功能，其余 OneUIX 功能不接入：
 * OneUIX：应用跳转拦截、实时网速、设置 6 项、电话 4 项、相机 2 项、三星浏览器 2 项、日历、应用分身、
 *          相册、应用商店去广告、三星健康监测器、信息拦截短信、三星笔记、图片编辑器/绘图助手去 AI 水印、
 *          视频播放器倍速、三星智能穿戴、天气、隐藏截图行为
 * 汐语 XiYu：国行三星钱包、验证码自动填充
 * LimitOff：降级安装、移除系统签名校验、移除共享用户校验、移除 AASA 安装限制、禁用 FLAG_SECURE
 */
class Main : XposedModule() {
    private var processName = ""

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        processName = param.processName
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) = with(param) {
        if (!isFirstPackage) return@with
        val preference = PreferenceProvider.loadPreference()
        if (packageName == Package.HONEYBOARD || packageName == Package.PHONE ||
            packageName == Package.SPAY || packageName == Package.SYSTEMUI
        ) {
            android.util.Log.i(
                "OneUIXMix",
                "onPackageReady pkg=$packageName process=$processName pref=${preference != null} sdk=${android.os.Build.VERSION.SDK_INT}"
            )
        }
        if (preference == null) return@with

        // CSC 浮动特性开关（即时简报 / 智能拖放）
        if (CscFeatures.enabled(preference)) {
            CscFeatures.install(this@Main, classLoader, preference)
        }

        if (preference.other.hideScreenshotDetection &&
            packageName in preference.other.hideScreenshotDetectionPackages
        ) {
            Other.hideScreenshotDetection()
        }

        when (packageName) {
            Package.BROWSER -> {
                if (preference.other.showMorePlaybackSpeeds) {
                    Browser.showMorePlaybackSpeeds()
                }
                if (preference.other.spoofBrowserCountryCodeToUS) {
                    Browser.setCountryIsoCode("US")
                }
            }

            Package.CALENDAR -> {
                if (preference.other.enableChineseHolidayDisplay) {
                    Calendar.enableChineseHolidayDisplay()
                }
            }

            Package.CAMERA -> {
                Camera.setBooleanFeature(
                    supportAllMenu = preference.camera.supportAllCameraMenu,
                    disableTemperatureCheck = preference.camera.disableCameraTemperatureCheck
                )
            }

            Package.DIALER -> {
                if (preference.call.supportVoiceCallRecording) {
                    Call.supportVoiceCallRecording(
                        preference.call.preferRecordingButton
                    )
                }
                if (preference.call.showGeocodedLocationInRecentCall) {
                    Call.showGeocodedLocationInRecentCall()
                }
                if (preference.call.isOpStyleCHN) {
                    Call.isOpStyleCHN()
                }
            }

            Package.DUAL_APP -> {
                if (preference.other.makeAllUserAppsAvailable) {
                    DualApp.makeAllUserAppsAvailable()
                }
            }

            Package.GALLERY -> {
                if (preference.other.supportAllGallerySettings) {
                    Gallery.supportAllSettings()
                }
            }

            Package.HEALTH_MONITOR -> {
                if (preference.other.bypassHealthMonitorCountryCheck) {
                    HealthMonitor.bypassCountryCheck()
                }
            }

            Package.INCALLUI -> {
                if (preference.call.supportVoiceCallRecording) {
                    Call.supportVoiceCallRecording(
                        preference.call.preferRecordingButton
                    )
                }
            }

            Package.MESSAGING -> {
                if (preference.other.supportBlockMessage) {
                    Messaging.isSupportBlock()
                }
            }

            Package.NOTES -> {
                if (preference.other.supportAllNotesFeatures) {
                    Notes.supportAllFeatures()
                }
            }

            Package.PHOTO_RETOUCHING -> {
                if (preference.other.noAIWatermark) {
                    PhotoRetouching.noAIWatermark()
                }
            }

            Package.SETTINGS -> {
                if (preference.settings.showForcePeakRefreshRatePreference) {
                    Settings.showForcePeakRefreshRatePreference()
                }
                if (preference.settings.supportOutdoorMode) {
                    Settings.supportOutdoorMode()
                }
                if (preference.settings.showMoreBatteryInfo) {
                    Settings.showMoreBatteryInfo()
                }
                if (preference.settings.showPackageInfo) {
                    Settings.showPackageInfo()
                }
                if (preference.settings.showWiFiLinkSpeed) {
                    Settings.showWiFiLinkSpeed()
                }
                if (preference.settings.supportAnyFont) {
                    Settings.supportAnyFont()
                }
                if (preference.android.supportAppJumpBlock) {
                    CoreRune.supportAppJumpBlockSettings()
                }
            }

            Package.SKETCH_BOOK -> {
                if (preference.other.noAIWatermark) {
                    SketchBook.noAIWatermark()
                }
            }

            Package.STORE -> {
                if (preference.other.blockGalaxyStoreAds) {
                    GalaxyStore.blockGalaxyStoreAds()
                }
            }

            Package.SYSTEMUI if (processName == Package.SYSTEMUI) -> {
                with(preference.systemUI.statusBar.networkSpeed) {
                    if (supportRealTime) {
                        NetWorkSpeed.supportRealTime()
                        NetWorkSpeed.configure(this)
                    }
                }
                if (preference.android.disableFlagSecure) {
                    DisableFlagSecure.hookSystemUI(classLoader)
                }
            }

            Package.SYSTEMUI if (processName == "${Package.SYSTEMUI}:screenshot") -> {
                if (preference.android.disableFlagSecure) {
                    DisableFlagSecure.hookSystemUI(classLoader)
                }
            }

            Package.TELEPHONYUI -> {
                if (preference.call.supportVoiceCallRecording) {
                    Call.supportVoiceCallRecording(
                        preference.call.preferRecordingButton
                    )
                }
            }

            Package.VIDEO -> {
                if (preference.other.showMorePlaybackSpeeds) {
                    Video.showMorePlaybackSpeeds()
                }
            }

            Package.WATCH_MANAGER -> {
                if (preference.other.bypassWatchPairingRegionCheck) {
                    WatchPairing.init(
                        bypassRegionCheck = true,
                        connectionMode = WatchPairing.MODE_NONE,
                        supplementChinaWearOsGms = false
                    )
                }
            }

            Package.WEATHER -> {
                if (preference.other.setWeatherProviderCN) {
                    Weather.setProviderCN()
                }
            }

            // ---------------- 汐语 XiYu ----------------
            Package.HONEYBOARD -> {
                if (preference.other.smsOtpAutofill) {
                    SmsOtp.hookKeyboard()
                }
            }

            Package.PHONE -> {
                if (preference.other.smsOtpAutofill) {
                    SmsOtp.hookPhoneCapture()
                }
            }

            Package.SPAY, Package.SPAYFW, Package.UNIONPAY_TSM -> {
                if (preference.other.cnWalletCompat) {
                    Wallet.enableCnRegionCompat()
                }
            }

            // ---------------- SamsungSmartCardRegionFix ----------------
            Package.SAMSUNG_PAY_GEAR -> {
                if (preference.other.smartCardRegionFix) {
                    RegionFix.smartCardGear()
                }
            }

            Package.SHEALTH -> {
                if (preference.other.samsungHealthAccountSync) {
                    RegionFix.samsungHealthAccountSync()
                }
                if (preference.other.samsungHealthStepSync) {
                    RegionFix.samsungHealthStepSync()
                }
            }

            Package.AGENT_STORAGE -> {
                if (preference.other.galleryCloudSyncCompat) {
                    RegionFix.agentStorage()
                }
            }

            // ---------------- OneUI_CSC_Features_Next ----------------
            Package.EARTHQUAKE_WARNING -> {
                if (preference.other.earthquakeWarning) {
                    RegionFix.spoofRegion()
                }
            }

            Package.LIVECAPTION -> {
                if (preference.other.subtitlesAssistant) {
                    RegionFix.spoofRegion()
                }
            }

            // 智能拖放（OneTouch）不做 CHC/CN 地区伪装：港版 OneTouch APK 进入国行分支会调用
            // 国行专属组件导致崩溃。该功能仅靠 CscFeatures 暴露 BIXBY_TOUCH 与
            // ro.otch.support.entrance 两个开关即可，见 CscFeatures.install()。
            // OneTouchFix 修复普通 /data/app 安装缺少特权权限导致的崩溃（应用锁/设置开关）。
            Package.ONETOUCH -> {
                OneTouchFix.install(this@Main, classLoader)
            }
        }
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) = with(param) {
        android.util.Log.i("OneUIXMix", "onSystemServerStarting pid=${android.os.Process.myPid()}")
        recordSystemServerStart()
        // 不依赖偏好读取结果：system_server 里 openRemoteFile 可能失败，OneTouch 截图放行必须常驻
        OneTouchFix.hookSystemServer(this@Main, classLoader)

        val preference = PreferenceProvider.loadPreference()
        if (preference == null) {
            android.util.Log.i("OneUIXMix", "system_server preference is null")
            return@with
        }

        if (CscFeatures.enabled(preference)) {
            CscFeatures.install(this@Main, classLoader, preference)
        }

        if (preference.android.supportAppJumpBlock) {
            CoreRune.supportAppJumpBlockAndroid()
        }

        if (preference.android.disableFlagSecure) {
            DisableFlagSecure.hookSystemServer(classLoader)
        }

        if (preference.android.removeAasaInstallRestriction) {
            Android.removeAasaInstallRestriction()
        }

        // ---------------- LimitOff ----------------
        LimitOff.install()
        if (preference.android.allowDowngrade) {
            LimitOff.allowDowngrade()
        }
        if (preference.android.removeSignVerify) {
            LimitOff.removeSignVerify()
        }
        if (preference.android.disableSharedUserCheck) {
            LimitOff.disableSharedUserCheck()
        }
    }

    /**
     * 记录本次 system_server 启动时间到 Settings.Global，App 用它判断"待软重启"的开关是否已生效。
     * 软重启（zygote restart）与硬重启都会重新进入这里刷新时间戳。
     */
    private fun recordSystemServerStart() {
        try {
            val at = Class.forName("android.app.ActivityThread")
            val thread = at.getMethod("currentActivityThread").invoke(null)
            val ctx = at.getMethod("getSystemContext").invoke(thread) as? android.content.Context
            if (ctx == null) {
                android.util.Log.i("OneUIXMix", "record system_server start: no system context")
                return
            }
            val now = System.currentTimeMillis()
            android.provider.Settings.Global.putLong(
                ctx.contentResolver,
                io.github.soclear.oneuix.common.RebootKeys.GLOBAL_SYSTEM_SERVER_START_MS,
                now
            )
            android.util.Log.i("OneUIXMix", "recorded system_server start ts=$now")
        } catch (t: Throwable) {
            android.util.Log.i("OneUIXMix", "record system_server start failed: $t")
        }
    }
}
