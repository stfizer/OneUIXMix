package io.github.soclear.oneuix.hook

import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.xlog
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 国行三星钱包地区兼容（行为移植自汐语 XiYu 3.0/code8 钱包分支 kg0/fg0/l9/db，
 * 上游包名 com.keyscafe.unlock，上游地址 https://github.com/qiaoing888/XiYu）。
 *
 * 仅在目标进程内改变地区属性 getter 的返回值，不写入任何全局系统属性。
 * 覆盖：三星钱包（com.samsung.android.spay）、支付框架（com.samsung.android.spayfw）、
 * 银联可信服务组件（com.unionpay.tsmservice）。
 */
object Wallet {
    private const val TAG = "OneUIX-Wallet"

    private val targets = setOf(Package.SPAY, Package.SPAYFW, Package.UNIONPAY_TSM)
    private val installed = AtomicBoolean(false)
    private val hooked: MutableSet<Method> = Collections.synchronizedSet(HashSet())

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun enableCnRegionCompat() {
        if (param.packageName !in targets) return
        if (!installed.compareAndSet(false, true)) return
        var count = 0
        count += installClass("android.os.SystemProperties", samsung = false)
        // 可选的三星 helper 不能阻断标准 getter 的 hook
        count += installClass("android.os.SemSystemProperties", samsung = true)
        xlog("$TAG region getter hooks=$count package=${param.packageName}")
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun installClass(className: String, samsung: Boolean): Int {
        var count = 0
        try {
            val target = Class.forName(className, false, param.classLoader)
            for (method in target.declaredMethods) {
                if (method.returnType != String::class.java) continue
                if (Modifier.isAbstract(method.modifiers)) continue
                val name = method.name
                val parameters = method.parameterTypes
                val keyed = (name == "get" || (!samsung && name == "native_get")) &&
                    parameters.isNotEmpty() && parameters[0] == String::class.java
                val fixed = if (samsung && parameters.isEmpty()) helperValue(name) else null
                if (!keyed && fixed == null) continue
                if (hook(method, keyed, fixed)) count++
            }
        } catch (t: Throwable) {
            xlog("$TAG $className unavailable: $t")
        }
        return count
    }

    context(xposedModule: XposedModule)
    private fun hook(method: Method, keyed: Boolean, fixed: String?): Boolean {
        if (hooked.contains(method)) return false
        return try {
            xposedModule.hook(method).intercept { chain ->
                try {
                    val key = if (keyed) chain.args.firstOrNull() as? String else null
                    val value = if (keyed) propertyValue(key) else fixed
                    if (value != null) value else chain.proceed()
                } catch (_: Throwable) {
                    chain.proceed()
                }
            }
            hooked.add(method)
            true
        } catch (t: Throwable) {
            xlog("$TAG ${method.name} hook unavailable: $t")
            false
        }
    }

    private val salesCodeKeys = setOf(
        "ril.sales_code",
        "persist.omc.sales_code",
        "persist.sys.omc_sales_code",
        "ro.boot.sales_code",
        "ro.csc.sales_code",
        "ro.csc.omc_sales_code",
        "ro.omc.sales_code",
    )
    private val countryIsoKeys = setOf(
        "ro.boot.countryiso_code",
        "ro.csc.countryiso_code",
        "ro.csc.omc_countryiso_code",
    )
    private val countryCodeKeys = setOf(
        "ro.boot.country_code",
        "ro.csc.country_code",
        "ro.csc.omc_country_code",
    )

    private fun propertyValue(key: String?): String? = when (key) {
        in salesCodeKeys -> "CHC"
        in countryIsoKeys -> "CN"
        in countryCodeKeys -> "China"
        else -> null
    }

    private fun helperValue(name: String): String? = when (name) {
        "getSalesCode" -> "CHC"
        "getCountryIso" -> "CN"
        "getCountryCode" -> "China"
        else -> null
    }
}
