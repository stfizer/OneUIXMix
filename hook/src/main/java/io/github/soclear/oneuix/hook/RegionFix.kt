package io.github.soclear.oneuix.hook

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.net.Uri
import android.telephony.TelephonyManager
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import java.lang.reflect.Method
import java.util.Collections
import java.util.Locale

/**
 * 移植自 Ann114514/SamsungSmartCardRegionFix v3（MIT License）：
 * - 三星智能卡（com.samsung.android.samsungpay.gear）：中国大陆 CSC / 国家代码适配
 * - 三星健康（com.sec.android.app.shealth）：放行步数同步插件 SDK 签名策略
 * - 三星相册云同步（com.samsung.android.agent.storage）：系统应用检查 + Google 授权回调修复
 *
 * 另提供通用地区属性伪装（sales_code=CHC / countryiso=CN），供地震预警、字幕助手等
 * 依赖国行 CSC 判定的进程使用（对应 OneUI_CSC_Features_Next 的使用场景）。
 */
object RegionFix {
    private const val TAG = "OneUIX-RegionFix"
    private const val CHINA_ISO = "CN"

    private val hookedMethods: MutableSet<Method> = Collections.synchronizedSet(HashSet())
    private val oauthLastUrl: MutableMap<Any, String> = Collections.synchronizedMap(java.util.IdentityHashMap())

    private fun log(msg: String) {
        try { android.util.Log.i("OneUIXMix", "$TAG $msg") } catch (_: Throwable) {}
    }

    // ------------------------------------------------------- 通用：地区属性伪装
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun spoofRegion() {
        val module = xposedModule
        var count = 0
        for (className in listOf("android.os.SystemProperties", "android.os.SemSystemProperties")) {
            try {
                val target = Class.forName(className, false, param.classLoader)
                for (method in target.declaredMethods) {
                    if (method.returnType != String::class.java) continue
                    if (Modifier_checkStatic(method) && method.parameterTypes.size == 1 &&
                        method.parameterTypes[0] == String::class.java
                    ) {
                        if (hookRegionGetter(module, method)) count++
                    }
                }
            } catch (t: Throwable) {
                log("$className unavailable: $t")
            }
        }
        log("region spoof hooks=$count package=${param.packageName}")
    }

    private fun Modifier_checkStatic(method: Method): Boolean =
        java.lang.reflect.Modifier.isStatic(method.modifiers)

    private fun regionValue(key: String?): String? = when (key) {
        "ro.csc.sales_code", "ril.sales_code", "ro.boot.sales_code", "ro.omc.sales_code" -> "CHC"
        "ro.csc.countryiso_code", "ro.boot.countryiso_code", "ro.omc.countryiso_code" -> CHINA_ISO
        "ro.csc.country_code", "ro.boot.country_code", "ro.omc.country_code" -> "China"
        else -> null
    }

    private fun hookRegionGetter(module: XposedModule, method: Method): Boolean {
        if (!hookedMethods.add(method)) return false
        return try {
            module.hook(method).intercept { chain ->
                try {
                    val key = chain.args.firstOrNull() as? String
                    val value = regionValue(key)
                    if (value != null) value else chain.proceed()
                } catch (_: Throwable) {
                    chain.proceed()
                }
            }
            true
        } catch (t: Throwable) {
            log("hook ${method.name} failed: $t")
            false
        }
    }

    // ------------------------------------------------------- 三星智能卡
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun smartCardGear() {
        if (param.packageName != Package.SAMSUNG_PAY_GEAR) return
        val module = xposedModule
        spoofRegion()
        hookStringResults(
            module,
            param.classLoader,
            "CN",
            "com.samsung.android.samsungpay.gear.common.util.CountryISOSelector" to "getDeviceCountryISO",
            "com.samsung.android.samsungpay.gear.wallet.network.walletenabler.WalletCountrySelector" to "getWalletCountry",
            "com.samsung.android.samsungpay.gear.wallet.network.walletenabler.WalletEnablerRequester" to "getPhoneCountryISO\$SamsungPayForGear_release",
            "com.samsung.android.samsungpay.gear.wallet.network.walletenabler.WalletEnablerRequester\$WatchInfoForEnable" to "getWatchCountry",
        )
        // SharedPreferences 缓存的国家代码 cc2 -> CN
        try {
            val prefs = Class.forName("android.app.SharedPreferencesImpl", false, param.classLoader)
            val get = prefs.getDeclaredMethod("getString", String::class.java, String::class.java)
            module.hook(get).intercept { chain ->
                if (chain.args.firstOrNull() == "cc2") CHINA_ISO else chain.proceed()
            }
        } catch (t: Throwable) {
            log("prefs hook failed: $t")
        }
        // 跳过 Wear OS 中国版伴侣应用检查
        try {
            val base = Class.forName(
                "com.samsung.android.samsungpay.gear.ui.SpayBaseActivity",
                false,
                param.classLoader
            )
            val check = base.getDeclaredMethod("checkIsWearableCNInstalled")
            module.hook(check).intercept { null }
        } catch (t: Throwable) {
            log("wearable cn check hook failed: $t")
        }
        log("smart card hooks installed")
    }

    private fun hookStringResults(
        module: XposedModule,
        classLoader: ClassLoader,
        value: String,
        vararg targets: Pair<String, String>,
    ) {
        for ((className, methodName) in targets) {
            try {
                val target = Class.forName(className, false, classLoader)
                var count = 0
                for (method in target.declaredMethods) {
                    if (method.name != methodName || method.returnType != String::class.java) continue
                    if (!hookedMethods.add(method)) continue
                    module.hook(method).intercept { value }
                    count++
                }
                if (count > 0) log("$className.$methodName hooked x$count")
            } catch (t: Throwable) {
                log("$className.$methodName unavailable: $t")
            }
        }
    }

    // ------------------------------------------------------- 三星健康
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun samsungHealthStepSync() {
        if (param.packageName != Package.SHEALTH) return
        val module = xposedModule
        try {
            val policy = Class.forName(
                "com.samsung.android.service.health.sdkpolicy.SdkPolicyManager",
                false,
                param.classLoader
            )
            val validate = policy.getDeclaredMethod("validateCallerSignature", String::class.java)
            module.hook(validate).intercept { chain ->
                if (chain.args.firstOrNull() == Package.STEP_SYNC) {
                    log("allowed step sync policy access")
                    null
                } else {
                    chain.proceed()
                }
            }
            log("samsung health step sync hook installed")
        } catch (t: Throwable) {
            log("samsung health hook failed: $t")
        }
    }

    // ------------------------------------------------------- 三星健康账号同步
    // 移植自 alt-0191/shealth-tweak（MIT License）的 RegionHook：
    // 外版三星健康在中国大陆会按 SIM/地区把设备判为中国大陆（CN），从而禁用或拒绝三星账号同步。
    // 在 com.sec.android.app.shealth 进程内把地区伪装为香港（与港版 TGY CSC 一致），
    // 覆盖 Locale、TelephonyManager、FeatureManager 特性表、AccountUtil/AccountOperation 判定，
    // 并改写 final_feature_list_pref，使三星健康按支持地区处理三星账号登录与数据同步。
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun samsungHealthAccountSync() {
        if (param.packageName != Package.SHEALTH) return
        val module = xposedModule
        val cl = param.classLoader
        val iso2 = "HK"
        val iso3 = "HKG"
        val csc = "HK"
        val mcc = "454"

        fun hookOrWarn(desc: String, block: () -> Unit) {
            try {
                block()
            } catch (t: Throwable) {
                log("samsung health sync hook failed ($desc): $t")
            }
        }

        hookOrWarn("Locale") {
            module.hook(Locale::class.java.getDeclaredMethod("getCountry")).intercept { iso2 }
            module.hook(Locale::class.java.getDeclaredMethod("getISO3Country")).intercept { iso3 }
        }
        hookOrWarn("TelephonyManager") {
            val tm = TelephonyManager::class.java
            module.hook(tm.getDeclaredMethod("getSimCountryIso")).intercept { iso2 }
            module.hook(tm.getDeclaredMethod("getNetworkCountryIso")).intercept { iso2 }
        }
        // 7.x 中地区门槛判定的国家码来源（混淆类 kq3.a(Context)），不同版本可能不存在
        hookOrWarn("kq3.a") {
            val clazz = Class.forName("kq3", false, cl)
            val method = clazz.getDeclaredMethod("a", Context::class.java)
            module.hook(method).intercept { iso2 }
        }
        hookOrWarn("FeatureManager") {
            val fm = Class.forName("com.samsung.android.app.shealth.config.FeatureManager", false, cl)
            val getStringValue = fm.getDeclaredMethod("getStringValue", String::class.java)
            module.hook(getStringValue).intercept { chain ->
                when (chain.args.firstOrNull() as? String) {
                    "Common_csc", "COMMON_CSC" -> csc
                    "Common_mcc", "COMMON_MCC" -> mcc
                    "samsung_account_country_code" -> iso2
                    "samsung_account_three_digit_country_code" -> iso3
                    else -> chain.proceed()
                }
            }
        }
        hookOrWarn("AccountUtil") {
            val util = Class.forName("com.samsung.android.sdk.healthdata.privileged.util.AccountUtil", false, cl)
            module.hook(util.getDeclaredMethod("isChina")).intercept { false }
        }
        hookOrWarn("AccountOperation") {
            val op = Class.forName("com.samsung.android.sdk.healthdata.privileged.AccountOperation", false, cl)
            module.hook(op.getDeclaredMethod("isChinaConsentGranted", Context::class.java)).intercept { true }
        }
        hookOrWarn("featurePref") {
            Thread {
                repeat(30) {
                    try {
                        val holder = Class.forName(
                            "com.samsung.android.app.shealth.app.helper.ContextHolder", false, cl
                        )
                        val ctx = holder.getDeclaredMethod("getContext").invoke(null) as? Context
                        if (ctx != null) {
                            ctx.getSharedPreferences("final_feature_list_pref", Context.MODE_PRIVATE)
                                .edit()
                                .putString("Common_csc", csc)
                                .putString("Common_mcc", mcc)
                                .putString("COMMON_CSC", csc)
                                .putString("COMMON_MCC", mcc)
                                .putString("samsung_account_country_code", iso2)
                                .putString("samsung_account_three_digit_country_code", iso3)
                                .apply()
                            return@Thread
                        }
                    } catch (_: Throwable) {
                    }
                    try {
                        Thread.sleep(500)
                    } catch (_: InterruptedException) {
                        return@Thread
                    }
                }
            }.start()
        }
        log("samsung health account sync hooks installed region=$iso2/$iso3/$csc/$mcc")
    }

    // ------------------------------------------------------- 三星相册云同步
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun agentStorage() {
        if (param.packageName != Package.AGENT_STORAGE) return
        val module = xposedModule
        try {
            val pmClass = Class.forName("android.app.ApplicationPackageManager", false, param.classLoader)
            for (name in listOf("getApplicationInfo", "getPackageInfo")) {
                for (method in pmClass.declaredMethods) {
                    if (method.name != name) continue
                    module.hook(method).intercept { chain ->
                        val result = chain.proceed()
                        when (result) {
                            is ApplicationInfo -> markAsSystemApp(result)
                            is PackageInfo -> markAsSystemApp(result.applicationInfo)
                        }
                        result
                    }
                }
            }
            installOAuthHook(module, param.classLoader)
            log("agent storage hooks installed")
        } catch (t: Throwable) {
            log("agent storage hook failed: $t")
        }
    }

    private fun markAsSystemApp(info: ApplicationInfo?) {
        if (info != null && Package.AGENT_STORAGE == info.packageName) {
            info.flags = info.flags or
                ApplicationInfo.FLAG_SYSTEM or
                ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
        }
    }

    private fun installOAuthHook(module: XposedModule, classLoader: ClassLoader) {
        val client = try {
            Class.forName("com.google.android.gms.internal.media_sync.zzqr", false, classLoader)
        } catch (t: Throwable) {
            log("oauth client class absent: $t")
            return
        }
        for (method in client.declaredMethods) {
            if (method.name != "onPageFinished") continue
            module.hook(method).intercept { chain ->
                val result = chain.proceed()
                try {
                    val url = chain.args.getOrNull(1) as? String
                    if (url != null && isGoogleOAuthPage(url)) {
                        val owner = chain.thisObject
                        if (oauthLastUrl[owner] != url) {
                            oauthLastUrl[owner] = url
                            val field = owner.javaClass.getDeclaredField("zzh")
                            field.isAccessible = true
                            val listener = field.get(owner)
                            listener?.javaClass
                                ?.methods
                                ?.firstOrNull { it.name == "onAuthPageRendered" && it.parameterCount == 0 }
                                ?.invoke(listener)
                            log("oauth page finished -> onAuthPageRendered")
                        }
                    }
                } catch (t: Throwable) {
                    log("oauth callback failed: $t")
                }
                result
            }
        }
        log("agent storage oauth hooks installed")
    }

    private fun isGoogleOAuthPage(url: String): Boolean = try {
        val uri = Uri.parse(url)
        "https".equals(uri.scheme, ignoreCase = true) && uri.host?.let {
            "accounts.google.com".equals(it, true) || "photos.google.com".equals(it, true)
        } == true
    } catch (_: Throwable) {
        false
    }
}
