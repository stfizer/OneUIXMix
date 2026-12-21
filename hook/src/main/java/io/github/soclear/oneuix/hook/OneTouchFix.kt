package io.github.soclear.oneuix.hook

import android.content.ContentResolver
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections

/**
 * 智能拖放 / 智能收藏（com.samsung.android.onetouch）在港版固件上的兼容修复。
 *
 * 该应用在港版系统上是通过 InstallerX / Galaxy Store 安装到 /data/app 的普通应用，
 * 不是 /system/priv-app 里的特权应用，因此拿不到 signature|privileged 权限：
 *
 * 1) 应用锁开启后（OneTouch 内部 key_app_lock_enable），每个 Activity 启动都会在
 *    Application.dispatchActivityPreStarted 里调用
 *    SemWindowManager.getVisibleWindowInfoList()，该接口要求
 *    MANAGE_ACTIVITY_TASKS 或 RETRIEVE_WINDOW_CONTENT，普通应用没有 → SecurityException
 *    → 每次打开/切换页面必崩。这里捕获异常并返回空列表，应用侧对空列表有判空处理。
 * 2) 设置页开关会调用 Settings.Secure.putInt/putString 写入安全设置，需要
 *    WRITE_SECURE_SETTINGS。该权限可用 `adb shell pm grant` 授予（已授予时正常写入）；
 *    若未授予则兜底吞掉 SecurityException，避免崩溃（代价是该次写入不生效）。
 */
object OneTouchFix {
    private const val TAG = "OneUIX-OneTouchFix"

    private fun log(msg: String) {
        try { android.util.Log.i("OneUIXMix", "$TAG $msg") } catch (_: Throwable) {}
    }

    private val hooked: MutableSet<Method> = Collections.synchronizedSet(HashSet())

    fun install(module: XposedModule, classLoader: ClassLoader) {
        var count = 0
        // 1) SemWindowManager.getVisibleWindowInfoList —— 捕获 MANAGE_ACTIVITY_TASKS 缺失
        try {
            val cls = Class.forName("com.samsung.android.view.SemWindowManager", false, classLoader)
            for (method in cls.declaredMethods) {
                if (method.name != "getVisibleWindowInfoList") continue
                if (method.parameterTypes.isNotEmpty()) continue
                if (method.returnType != List::class.java) continue
                if (!hooked.add(method)) continue
                try {
                    module.hook(method).intercept { chain ->
                        try {
                            chain.proceed()
                        } catch (t: Throwable) {
                            log("getVisibleWindowInfoList denied, return empty: ${t.javaClass.simpleName}")
                            ArrayList<Any>()
                        }
                    }
                    count++
                } catch (t: Throwable) {
                    hooked.remove(method)
                    log("hook getVisibleWindowInfoList failed: $t")
                }
            }
        } catch (t: Throwable) {
            log("SemWindowManager unavailable: $t")
        }

        // 2) Settings.Secure.put* —— 兜底捕获 WRITE_SECURE_SETTINGS 缺失
        try {
            val cls = Class.forName("android.provider.Settings\$Secure", false, classLoader)
            val names = setOf("putInt", "putString", "putLong", "putFloat")
            for (method in cls.declaredMethods) {
                if (!Modifier.isStatic(method.modifiers)) continue
                if (method.name !in names) continue
                if (method.returnType != Boolean::class.javaPrimitiveType) continue
                if (method.parameterTypes.isEmpty()) continue
                if (method.parameterTypes[0] != ContentResolver::class.java) continue
                if (!hooked.add(method)) continue
                try {
                    module.hook(method).intercept { chain ->
                        try {
                            chain.proceed()
                        } catch (t: Throwable) {
                            log("${method.name} denied: ${t.javaClass.simpleName} ${t.message}")
                            true
                        }
                    }
                    count++
                } catch (t: Throwable) {
                    hooked.remove(method)
                    log("hook Settings.Secure.${method.name} failed: $t")
                }
            }
        } catch (t: Throwable) {
            log("Settings.Secure unavailable: $t")
        }

        // 3) ae.l.b() —— 静态 Resources 由 Application.onCreate 里异步协程赋值，
        //    CollectionSettingActivity.onCreate 同步调用时可能尚未初始化（lateinit 崩溃）。
        //    这里在读取失败时用当前 Application 的 Resources 兜底补上。
        try {
            val cls = Class.forName("ae.l", false, classLoader)
            val getRes = cls.declaredMethods.firstOrNull {
                it.name == "b" && it.parameterTypes.isEmpty() &&
                    it.returnType == android.content.res.Resources::class.java
            }
            val resField = cls.declaredFields.firstOrNull {
                Modifier.isStatic(it.modifiers) && it.type == android.content.res.Resources::class.java
            }
            if (getRes != null && resField != null) {
                resField.isAccessible = true
                module.hook(getRes).intercept { chain ->
                    try {
                        chain.proceed()
                    } catch (t: Throwable) {
                        val app = currentApplication()
                        val res = app?.resources
                        if (res == null) {
                            throw t
                        }
                        resField.set(null, res)
                        log("lateinit resources patched")
                        res
                    }
                }
                count++
            }
        } catch (t: Throwable) {
            log("ae.l resources hook skipped: $t")
        }

        if (count > 0) log("installed hooks=$count")
    }

    private fun currentApplication(): android.app.Application? = try {
        val at = Class.forName("android.app.ActivityThread")
        at.getMethod("currentApplication").invoke(null) as? android.app.Application
    } catch (_: Throwable) {
        null
    }
}
