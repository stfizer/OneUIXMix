package io.github.soclear.oneuix.hook

import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.hook.util.xlog
import java.lang.reflect.Constructor
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * LimitOff 限制解除功能（移植自 com.limitoff.oneui.MainHook，libxposed API 102）。
 * 运行于 system_server（android 进程）。
 */
object LimitOff {
    private const val TAG = "OneUIX-LimitOff"

    private var hostCl: ClassLoader? = null

    private fun loadClass(name: String): Class<*>? =
        runCatching { Class.forName(name, false, hostCl) }.getOrNull()

    context(xposedModule: XposedModule)
    private fun hook(executable: Executable?, hooker: XposedInterface.Hooker) {
        if (executable == null) return
        try {
            xposedModule.hook(executable).intercept(hooker)
        } catch (t: Throwable) {
            xlog("$TAG hook failed: $executable -> $t")
        }
    }

    context(xposedModule: XposedModule)
    private fun deopt(executable: Executable?) {
        if (executable == null) return
        runCatching { xposedModule.deoptimize(executable) }
    }

    context(xposedModule: XposedModule)
    private fun hookReturn(executable: Executable?, value: Any?) {
        hook(executable) { value }
    }

    // ---------------------------------------------------------------- downgrade
    context(xposedModule: XposedModule)
    fun allowDowngrade() {
        val utils = loadClass("com.android.server.pm.PackageManagerServiceUtils")
        if (utils == null) {
            Log.w(TAG, "downgrade: PackageManagerServiceUtils not found")
            return
        }
        // Android 17 / OneUI 9
        runCatching {
            val lite = loadClass("android.content.pm.PackageInfoLite")
            val m = utils.getDeclaredMethod(
                "checkDowngrade",
                Long::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Array<String>::class.java,
                IntArray::class.java,
                lite
            )
            deopt(m)
            hookReturn(m, null)
            Log.i(TAG, "downgrade: hooked SDK37 checkDowngrade(5 args)")
        }.onFailure { Log.w(TAG, "downgrade SDK37 not found: $it") }

        // Fallbacks
        for (arg in arrayOf(
            "com.android.server.pm.pkg.AndroidPackage",
            "com.android.server.pm.PackageSetting",
            "com.android.internal.pm.parsing.pkg.AndroidPackage"
        )) {
            runCatching {
                val c = loadClass(arg) ?: return@runCatching
                val lite = loadClass("android.content.pm.PackageInfoLite") ?: return@runCatching
                val m = utils.getDeclaredMethod("checkDowngrade", c, lite)
                deopt(m)
                hookReturn(m, null)
                Log.i(TAG, "downgrade: hooked fallback $arg")
            }
        }
    }

    // ------------------------------------------------------- signature / system
    context(xposedModule: XposedModule)
    fun removeSignVerify() {
        val signingDetails = loadClass("android.content.pm.SigningDetails")
        if (signingDetails != null) {
            for (m in signingDetails.declaredMethods) {
                if (m.name == "checkCapability" && m.parameterCount == 2 &&
                    m.parameterTypes[1] == Int::class.javaPrimitiveType
                ) {
                    deopt(m)
                    hook(m) { chain ->
                        val cap = chain.args[1] as Int
                        if (cap != 4 && cap != 16) {
                            true
                        } else {
                            chain.proceed()
                        }
                    }
                } else if (m.name == "hasCommonAncestor") {
                    deopt(m)
                    hook(m) { chain ->
                        if (calledFromSignatureCheck()) {
                            true
                        } else {
                            chain.proceed()
                        }
                    }
                }
            }
            Log.i(TAG, "signature: hooked SigningDetails")
        }

        val helper = loadClass("com.android.server.pm.InstallPackageHelper")
        if (helper != null) {
            for (m in helper.declaredMethods) {
                if (m.name == "doesSignatureMatchForPermissions") {
                    hook(m) { chain ->
                        val r = chain.proceed()
                        if (r == false) {
                            val matched = runCatching {
                                val arg1 = chain.args[1]
                                val pkgName = arg1.javaClass.getMethod("getPackageName").invoke(arg1)
                                pkgName != null && pkgName == chain.args[0]
                            }.getOrDefault(false)
                            if (matched) true else r
                        } else {
                            r
                        }
                    }
                }
            }
            Log.i(TAG, "signature: hooked doesSignatureMatchForPermissions")
        }
    }

    private fun calledFromSignatureCheck(): Boolean {
        for (e in Thread.currentThread().stackTrace) {
            val m = e.methodName
            if (m.contains("verifySignatures") || m.contains("reconcilePackages") ||
                m.contains("scanPackage") || m.contains("preparePackage")
            ) {
                return true
            }
        }
        return false
    }

    // -------------------------------------------------------------- shared user
    context(xposedModule: XposedModule)
    fun disableSharedUserCheck() {
        val utils = loadClass("com.android.server.pm.PackageManagerServiceUtils")
        val signingDetails = loadClass("android.content.pm.SigningDetails")
        val sharedUser = loadClass("com.android.server.pm.SharedUserSetting")
        if (utils != null && signingDetails != null && sharedUser != null) {
            runCatching {
                val m = utils.getDeclaredMethod(
                    "canJoinSharedUserId",
                    String::class.java, signingDetails, sharedUser, Int::class.javaPrimitiveType
                )
                deopt(m)
                hookReturn(m, true)
                Log.i(TAG, "sharedUser: hooked canJoinSharedUserId")
            }.onFailure { Log.w(TAG, "canJoinSharedUserId hook failed: $it") }
        }
        val rpu = loadClass("com.android.server.pm.ReconcilePackageUtils")
        if (rpu != null) {
            runCatching {
                val m = rpu.getDeclaredMethod(
                    "reconcilePackages", java.util.List::class.java,
                    java.util.Map::class.java, java.util.Map::class.java,
                    loadClass("com.android.server.pm.SharedLibrariesImpl"),
                    loadClass("com.android.server.pm.KeySetManagerService"),
                    loadClass("com.android.server.pm.Settings"),
                    loadClass("com.android.server.SystemConfig")
                )
                deopt(m)
            }
            runCatching {
                val f = rpu.getDeclaredField("ALLOW_NON_PRELOADS_SYSTEM_SHAREDUIDS")
                f.isAccessible = true
                runCatching {
                    val af = Field::class.java.getDeclaredField("accessFlags")
                    af.isAccessible = true
                    af.setInt(f, af.getInt(f) and Modifier.FINAL.inv())
                }
                f.set(null, true)
                Log.i(TAG, "sharedUser: ALLOW_NON_PRELOADS_SYSTEM_SHAREDUIDS = true")
            }.onFailure { Log.w(TAG, "ALLOW_NON_PRELOADS_SYSTEM_SHAREDUIDS failed: $it") }
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun install() {
        hostCl = param.classLoader
    }
}
