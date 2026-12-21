package io.github.soclear.oneuix.hook

import android.annotation.SuppressLint
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.hook.util.xlog

@SuppressLint("PrivateApi")
object Android {
    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun removeAasaInstallRestriction() {
        try {
            param.classLoader
                .loadClass("com.android.server.asks.ASKSManagerService")
                .declaredMethods
                .filter { it.name == "verifyToken" || it.name == "checkUnknownSourcePackage" }
                .forEach {
                    xposedModule.hook(it).intercept { chain -> 0 }
                }
                .also { }
        } catch (t: Throwable) {
            xlog(t)
        }
        // LimitOff: 未知来源安装直接放行，并让 ASKS 把所有来源视为可信商店
        try {
            param.classLoader
                .loadClass("com.android.server.asks.ASKSManagerService")
                .declaredMethods
                .filter { it.name == "isTrustedStore" }
                .forEach {
                    xposedModule.hook(it).intercept { chain -> true }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }
}
