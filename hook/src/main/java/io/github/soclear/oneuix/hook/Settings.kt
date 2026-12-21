package io.github.soclear.oneuix.hook

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.net.wifi.WifiInfo
import android.view.View
import android.widget.TextView
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.afterAttachTry
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog

@SuppressLint("PrivateApi")
object Settings {
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun showPackageInfo() {
        if (param.packageName != Package.SETTINGS) return
        afterAttach {
            try {
                val controllerClass = param.classLoader.loadClass(
                    "com.android.settings.applications.appinfo.AppHeaderViewPreferenceController"
                )
                val appEntryClass = param.classLoader.loadClass(
                    $$"com.android.settingslib.applications.ApplicationsState$AppEntry"
                )
                val method = controllerClass.getDeclaredMethod(
                    "setAppLabelAndIcon",
                    PackageInfo::class.java,
                    appEntryClass
                )
                xposedModule.hook(method).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val header = chain.thisObject.reflect["mHeader"]
                        val mRootView = header?.reflect?.get("mRootView") as? View ?: return@intercept result

                        @SuppressLint("DiscouragedApi")
                        val identifier = mRootView.resources.getIdentifier(
                            "entity_header_summary", "id", Package.SETTINGS
                        )
                        val packageInfo = chain.args[0] as PackageInfo
                        val versionName = packageInfo.versionName
                        val versionCode = packageInfo.longVersionCode
                        val packageName = packageInfo.packageName
                        mRootView.findViewById<TextView>(identifier)?.apply {
                            @SuppressLint("SetTextI18n")
                            text = "$text $versionName ($versionCode)\n$packageName"
                            setTextIsSelectable(true)
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    // 支持任意字体
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun supportAnyFont() {
        if (param.packageName != Package.SETTINGS) return
        afterAttach {
            try {
                val clazz = param.classLoader.loadClass(
                    "com.samsung.android.settings.display.SecDisplayUtils"
                )
                val method = clazz.getDeclaredMethod("isInvalidFont", Context::class.java, String::class.java)
                xposedModule.hook(method).intercept { false }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun showMoreBatteryInfo() {
        // res/xml/sec_battery_info_settings.xml
        // com.samsung.android.settings.deviceinfo.batteryinfo
        if (param.packageName != Package.SETTINGS) return
        afterAttach {
            try {
                val clazz = param.classLoader.loadClass(
                    "com.samsung.android.settings.deviceinfo.batteryinfo.BatteryRegulatoryPreferenceController"
                )
                val method = clazz.getDeclaredMethod("getAvailabilityStatus")
                xposedModule.hook(method).intercept { 0 }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun showForcePeakRefreshRatePreference() {
        if (param.packageName != Package.SETTINGS) return
        afterAttach {
            try {
                val clazz = param.classLoader.loadClass(
                    "com.android.settings.development.ForcePeakRefreshRatePreferenceController"
                )
                val method = clazz.getDeclaredMethod("isAvailable")
                xposedModule.hook(method).intercept { true }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun supportOutdoorMode() {
        if (param.packageName != Package.SETTINGS) return
        try {
            val controllerClass = param.classLoader.loadClass(
                "com.samsung.android.settings.display.controller.SecOutDoorModePreferenceController"
            )
            val isAvailableMethod = controllerClass.getDeclaredMethod("isAvailable")
            xposedModule.hook(isAvailableMethod).intercept { true }
        } catch (t: Throwable) {
            xlog(t)
        }

        try {
            val runeClass = runCatching {
                param.classLoader.loadClass("com.samsung.android.settings.Rune")
            }.getOrNull()
            val method = runeClass?.declaredMethods?.firstOrNull {
                it.name == "supportOutdoorMode" && it.parameterTypes.contentEquals(arrayOf(Context::class.java))
            }
            if (method != null) {
                xposedModule.hook(method).intercept { true }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun showWiFiLinkSpeed() = afterAttachTry(param.packageName == Package.SETTINGS) {
        val connectedListAdapterClass = classLoader.loadClass(
            "com.samsung.android.settings.wifi.ConnectedListAdapter"
        )
        val viewHolderClass = classLoader.loadClass(
            $$"androidx.recyclerview.widget.RecyclerView$ViewHolder"
        )

        fun getLinkSpeed(thisObject: Any, position: Int): String? {
            val wifiEntries = thisObject.reflect["mWifiEntries"] as? List<*> ?: return null
            val wifiEntry = wifiEntries.getOrNull(position) ?: return null
            val wifiInfo = wifiEntry.reflect["mWifiInfo"] as? WifiInfo ?: return null
            return "${wifiInfo.txLinkSpeedMbps},${wifiInfo.rxLinkSpeedMbps}"
        }

        val onBindViewHolderMethod = connectedListAdapterClass.getDeclaredMethod(
            "onBindViewHolder",
            viewHolderClass,
            Int::class.javaPrimitiveType
        )
        xposedModule.hook(onBindViewHolderMethod).intercept { chain ->
            val result = chain.proceed()
            try {
                val position = chain.args[1] as Int
                val linkSpeed = getLinkSpeed(chain.thisObject, position)
                if (linkSpeed != null) {
                    val mSummary = chain.args[0].reflect["mSummary"] as? TextView
                    mSummary?.append(" $linkSpeed")
                }
            } catch (t: Throwable) {
                xlog(t)
            }
            result
        }
    }
}
