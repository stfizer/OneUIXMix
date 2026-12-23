package io.github.soclear.oneuix.hook

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Rect
import android.os.SystemClock
import android.view.ViewGroup
import android.view.WindowManager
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
 *    → 每次打开/切换页面必崩。这里捕获异常并返回 null，应用侧按 null 走不支持分支。
 * 2) 拖放/收藏的悬浮 UI（DragDetectUIService、IntentsRecommendUIService、
 *    TriggerRippleUIService、SaveCollectionService 等）都继承 Samsung 的
 *    SemUiSupportService，窗口类型写死为 2440，需要 INTERNAL_SYSTEM_WINDOW
 *    （signature|privileged，普通应用拿不到）→ WindowManager.addView 抛
 *    BadTokenException "permission denied for window type 2440" → 服务静默 stopSelf，
 *    表现为长按拖放无反应、收藏无反馈。这里把 2440 降级为 2038
 *    (TYPE_APPLICATION_OVERLAY)，只需 SYSTEM_ALERT_WINDOW（appops 授予）。
 * 3) 长按触发校验 isTriggerPositionValid() 会调用 ActivityManager.getRunningTasks(3)
 *    并排除自身与 bixbytouch，期望拿到宿主 App 的 RunningTaskInfo。普通应用没有
 *    REAL_GET_TASKS 时 getRunningTasks 只返回自己的任务 → 过滤后为空 →
 *    "getTopRunningTask package failed" → 长按事件直接返回 false，拖放/收藏都不触发。
 *    这里记录 ContentProvider.getCallingPackage()（宿主 App 包名），当原始结果里没有
 *    第三方任务时伪造一个 topActivity=宿主包名的 RunningTaskInfo，并填上全屏 bounds
 *    供 getWindowBounds()/Rect.contains() 校验通过。
 */
object OneTouchFix {
    private const val TAG = "OneUIX-OneTouchFix"
    private const val PACKAGE_ONE_TOUCH = "com.samsung.android.onetouch"
    private const val PACKAGE_BIXBY_TOUCH = "com.samsung.android.bixbytouch"
    private const val WINDOW_TYPE_SYSTEM_OVERLAY = 2440
    private const val WINDOW_TYPE_APPLICATION_OVERLAY = 2038
    /** getCallingPackage 记录的宿主包名只在短时间内有效，避免被无关 Provider 调用污染 */
    private const val CALLER_TTL_MS = 5_000L

    private fun log(msg: String) {
        try { android.util.Log.i("OneUIXMix", "$TAG $msg") } catch (_: Throwable) {}
    }

    private val hooked: MutableSet<Method> = Collections.synchronizedSet(HashSet())

    /** 最近一次通过 ContentProvider 调用 OneTouch 的调用方包名（即长按触发的宿主 App） */
    @Volatile
    private var lastCallerPackage: String? = null
    @Volatile
    private var lastCallerAt = 0L

    /** 读取仍处于有效期内的宿主包名，过期返回 null */
    private fun recentCallerPackage(): String? {
        val pkg = lastCallerPackage ?: return null
        if (SystemClock.elapsedRealtime() - lastCallerAt > CALLER_TTL_MS) return null
        return pkg
    }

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
                            log("getVisibleWindowInfoList denied, return null: ${t.javaClass.simpleName}")
                            null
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
                            false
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

        // 3) ContentProvider.getCallingPackage —— 记录宿主 App 包名，供 getRunningTasks 伪造任务
        try {
            val cls = Class.forName("android.content.ContentProvider", false, classLoader)
            val method = cls.getDeclaredMethod("getCallingPackage")
            if (hooked.add(method)) {
                module.hook(method).intercept { chain ->
                    val result = chain.proceed()
                    if (result is String && result.isNotEmpty() &&
                        result != PACKAGE_ONE_TOUCH && result != PACKAGE_BIXBY_TOUCH
                    ) {
                        lastCallerPackage = result
                        lastCallerAt = SystemClock.elapsedRealtime()
                    }
                    result
                }
                count++
            }
        } catch (t: Throwable) {
            log("hook ContentProvider.getCallingPackage failed: $t")
        }

        // 4) ActivityManager.getRunningTasks —— 伪造 topActivity=宿主包名 的 RunningTaskInfo
        try {
            val cls = Class.forName("android.app.ActivityManager", false, classLoader)
            val method = cls.getDeclaredMethod("getRunningTasks", Int::class.javaPrimitiveType)
            if (hooked.add(method)) {
                module.hook(method).intercept { chain ->
                    val original: List<*>? = try {
                        chain.proceed() as? List<*>
                    } catch (t: Throwable) {
                        log("getRunningTasks threw: ${t.javaClass.simpleName} ${t.message}")
                        null
                    }
                    val hasForeignTask = original?.any { task ->
                        val pkg = topPackageOf(task)
                        pkg != null && pkg != PACKAGE_ONE_TOUCH && pkg != PACKAGE_BIXBY_TOUCH
                    } == true
                    if (hasForeignTask) {
                        original
                    } else {
                        val pkg = recentCallerPackage() ?: foregroundPackage()
                        if (pkg == null || pkg == PACKAGE_ONE_TOUCH || pkg == PACKAGE_BIXBY_TOUCH) {
                            original ?: ArrayList<Any>()
                        } else {
                            val fake = buildFakeRunningTask(pkg)
                            if (fake != null) {
                                log("getRunningTasks: fabricate top=$pkg (orig=${original?.size ?: -1})")
                                ArrayList<Any>(listOf(fake))
                            } else {
                                original ?: ArrayList<Any>()
                            }
                        }
                    }
                }
                count++
            }
        } catch (t: Throwable) {
            log("hook ActivityManager.getRunningTasks failed: $t")
        }

        // 5) WindowManagerImpl.addView/updateViewLayout —— 2440 系统悬浮窗降级为 2038 应用悬浮窗
        try {
            val cls = Class.forName("android.view.WindowManagerImpl", false, classLoader)
            for (method in cls.declaredMethods) {
                if (method.name != "addView" && method.name != "updateViewLayout") continue
                if (method.parameterTypes.size != 2) continue
                if (method.parameterTypes[1] != ViewGroup.LayoutParams::class.java) continue
                if (!hooked.add(method)) continue
                try {
                    module.hook(method).intercept { chain ->
                        try {
                            val lp = chain.args.getOrNull(1) as? WindowManager.LayoutParams
                            if (lp != null && lp.type == WINDOW_TYPE_SYSTEM_OVERLAY) {
                                lp.type = WINDOW_TYPE_APPLICATION_OVERLAY
                                log("${method.name}: overlay type $WINDOW_TYPE_SYSTEM_OVERLAY -> $WINDOW_TYPE_APPLICATION_OVERLAY flags=0x${Integer.toHexString(lp.flags)}")
                            }
                        } catch (t: Throwable) {
                            log("overlay type rewrite failed: $t")
                        }
                        chain.proceed()
                    }
                    count++
                } catch (t: Throwable) {
                    hooked.remove(method)
                    log("hook WindowManagerImpl.${method.name} failed: $t")
                }
            }
        } catch (t: Throwable) {
            log("WindowManagerImpl unavailable: $t")
        }

        // 6) DragTriggerControlInfo.getExternalDragAllowList —— 允许任意宿主 App 触发拖放
        //    默认 external_drag_allow_list 只有 29 个 App（相册/笔记/我的文件/微信/浏览器等），
        //    其他 App 长按在 phase two 被白名单校验拦下（wg.l2.p 里 me.i2.d 返回 false）→
        //    直接返回 false，不启动 DragDetectUIService → 表现为只有演示界面能触发。
        //    这里把当前宿主包名动态加入白名单。
        try {
            val cls = Class.forName(
                "com.samsung.android.onetouch.domain.entity.drag.DragTriggerControlInfo",
                false, classLoader
            )
            val method = cls.getDeclaredMethod("getExternalDragAllowList")
            if (hooked.add(method)) {
                module.hook(method).intercept { chain ->
                    val original = chain.proceed() as? List<*>
                    val pkg = recentCallerPackage() ?: foregroundPackage()
                    if (pkg == null || pkg == PACKAGE_ONE_TOUCH || pkg == PACKAGE_BIXBY_TOUCH ||
                        original?.contains(pkg) == true
                    ) {
                        original
                    } else {
                        val list = ArrayList<Any?>(original?.size?.plus(1) ?: 1)
                        if (original != null) list.addAll(original)
                        list.add(pkg)
                        log("externalDragAllowList += $pkg (orig=${original?.size ?: -1})")
                        list
                    }
                }
                count++
            }
        } catch (t: Throwable) {
            log("hook DragTriggerControlInfo.getExternalDragAllowList failed: $t")
        }

        if (count > 0) log("installed hooks=$count")
    }

    /**
     * system_server 侧：放行 OneTouch 的 READ_FRAME_BUFFER 检查。
     *
     * 长按拖放在 phase one 会调用 SemWindowManager.screenshot() 截图存缓存，走
     * IWindowManager.takeScreenshotToTargetWindow → WindowManagerService
     * .takeScreenshotToTargetWindowFromCapture()，里面要求 READ_FRAME_BUFFER
     * （signature|recents|role，普通 /data/app 应用拿不到）→ SecurityException →
     * 截图缓存为空 → phase two "acquire: screenshot ... from cache failed!" → 长按失败。
     * 这里只对 OneTouch 调用 takeScreenshotToTargetWindow() 时放行该权限检查。
     */
    fun hookSystemServer(module: XposedModule, classLoader: ClassLoader) {
        hookScreenshotPermission(module, classLoader)
        hookProviderVisibility(module, classLoader)
        hookAppOpsAllow(module, classLoader)
    }

    /**
     * system_server 侧：对 OneTouch 永久放行 SYSTEM_ALERT_WINDOW / GET_USAGE_STATS。
     *
     * 1.9.9 之前的方案依赖 `adb shell appops set ... allow`，但该授权会被系统重置为 default
     * （三星"未使用的应用自动撤销权限"/权限管理），一旦被重置：
     * IntentsRecommendUIService 等用 2440→2038 添加悬浮窗时 WMS 拒绝
     * （BadTokenException: permission denied for window type 2038）→ 服务在 addView 抛异常且
     * 未捕获，随后 updateViewLayout 再抛 "not attached to window manager" → 进程 FATAL →
     * 桌面弹「智能收藏」屡次停止运行。
     *
     * AppOpsService 的所有检查路径（checkOperation / noteOperation / startOperation）最终都
     * 汇入静态合成方法 checkOperationImpl(AppOpsService, op, uid, pkg, attributionTag,
     * deviceId, raw)。这里对 uid 与包名都匹配 OneTouch 且 op 为 SAW(24)/USAGE_STATS(43) 的
     * 请求直接返回 MODE_ALLOWED(0)，不再依赖 appops 持久化授权。
     */
    private fun hookAppOpsAllow(module: XposedModule, classLoader: ClassLoader) {
        try {
            val cls = classLoader.loadClass("com.android.server.appop.AppOpsService")
            val method = cls.declaredMethods.firstOrNull { m ->
                Modifier.isStatic(m.modifiers) &&
                    m.returnType == Int::class.javaPrimitiveType &&
                    m.parameterTypes.size == 7 &&
                    m.parameterTypes[0].name == "com.android.server.appop.AppOpsService" &&
                    m.parameterTypes[1] == Int::class.javaPrimitiveType &&
                    m.parameterTypes[2] == Int::class.javaPrimitiveType &&
                    m.parameterTypes[3] == String::class.java &&
                    m.parameterTypes[4] == String::class.java &&
                    m.parameterTypes[5] == Int::class.javaPrimitiveType &&
                    m.parameterTypes[6] == Boolean::class.javaPrimitiveType
            }
            if (method == null) {
                log("system_server: AppOps checkOperationImpl not found")
                return
            }
            module.hook(method).intercept { chain ->
                val op = chain.args[1] as Int
                val uid = chain.args[2] as Int
                val pkgName = chain.args[3] as? String
                if ((op == 24 || op == 43) && pkgName == PACKAGE_ONE_TOUCH) {
                    try {
                        val ctx = contextOf(chain.args[0])
                        val expectedUid = ctx?.packageManager?.getPackageUid(PACKAGE_ONE_TOUCH, 0) ?: -1
                        if (expectedUid != -1 && uid == expectedUid) {
                            return@intercept 0
                        }
                    } catch (_: Throwable) {
                    }
                }
                chain.proceed()
            }
            log("system_server: appops allow hook installed (${method.name})")
        } catch (t: Throwable) {
            log("system_server: appops allow hook failed: $t")
        }
    }

    private fun hookScreenshotPermission(module: XposedModule, classLoader: ClassLoader) {
        try {
            val cls = classLoader.loadClass("com.android.server.wm.WindowManagerService")
            val methods = cls.declaredMethods.filter {
                it.name.startsWith("checkCallingPermission") &&
                    it.parameterTypes.size == 3 &&
                    it.parameterTypes[0] == String::class.java &&
                    it.parameterTypes[1] == String::class.java &&
                    it.parameterTypes[2] == Boolean::class.javaPrimitiveType &&
                    it.returnType == Boolean::class.javaPrimitiveType
            }
            if (methods.isEmpty()) {
                log("system_server: WMS checkCallingPermission not found")
                return
            }
            for (method in methods) {
                module.hook(method).intercept { chain ->
                    val perm = chain.args.getOrNull(0) as? String
                    val tag = chain.args.getOrNull(1) as? String
                    if (perm == "android.permission.READ_FRAME_BUFFER" &&
                        tag == "takeScreenshotToTargetWindow()"
                    ) {
                        try {
                            val uid = android.os.Binder.getCallingUid()
                            val pkg = contextOf(chain.thisObject)?.packageManager?.getNameForUid(uid)
                            if (pkg == PACKAGE_ONE_TOUCH) {
                                log("system_server: allow READ_FRAME_BUFFER for $pkg uid=$uid")
                                return@intercept true
                            }
                        } catch (_: Throwable) {
                        }
                    }
                    chain.proceed()
                }
            }
            log("system_server screenshot permission hooks=${methods.size}")
        } catch (t: Throwable) {
            log("system_server screenshot permission hook failed: $t")
        }
    }

    /**
     * system_server 侧：放行 OneTouch ContentProvider 的包可见性过滤。
     *
     * 框架 SemOneTouchApi 在宿主 App 进程里通过 ContentResolver 调
     * content://com.samsung.android.onetouch.externalEvent（query_find_view_info /
     * query_custom_video_class_name / method_on_long_pressed）。Android 11+ 的包可见性
     * 规则要求宿主 App 在 manifest 里声明 <queries> 或 QUERY_ALL_PACKAGES 才能解析到
     * 该 provider，否则 AMS 侧 ComputerEngine.resolveContentProvider 的
     * shouldFilterApplication 会返回 null，宿主进程只打一行
     * "Failed to find provider info for com.samsung.android.onetouch.externalEvent"，
     * 长按事件根本到不了 OneTouch → 拖放不触发（收藏走无障碍通道所以不受影响）。
     *
     * 这里只针对该 authority：正常解析失败时用系统 uid(1000) 再解析一次绕过可见性过滤。
     */
    private fun hookProviderVisibility(module: XposedModule, classLoader: ClassLoader) {
        val authority = "com.samsung.android.onetouch.externalEvent"
        try {
            val cls = classLoader.loadClass("com.android.server.pm.ComputerEngine")
            val method = cls.declaredMethods.firstOrNull {
                it.name == "resolveContentProvider" &&
                    it.parameterTypes.size == 4 &&
                    it.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    it.parameterTypes[1] == Int::class.javaPrimitiveType &&
                    it.parameterTypes[2] == Long::class.javaPrimitiveType &&
                    it.parameterTypes[3] == String::class.java
            }
            if (method == null) {
                log("system_server: ComputerEngine.resolveContentProvider not found")
                return
            }
            val guard = ThreadLocal<Boolean>()
            module.hook(method).intercept { chain ->
                val result = chain.proceed()
                if (result == null && chain.args.getOrNull(3) == authority && guard.get() != true) {
                    val userId = chain.args[0] as Int
                    val flags = chain.args[2] as Long
                    val callingUid = chain.args[1] as Int
                    guard.set(true)
                    try {
                        val bypass = method.invoke(chain.thisObject, userId, 1000, flags, authority)
                        log("system_server: bypass provider visibility for $authority callerUid=$callingUid -> ${bypass != null}")
                        bypass
                    } catch (t: Throwable) {
                        log("system_server: bypass provider visibility failed: $t")
                        null
                    } finally {
                        guard.set(false)
                    }
                } else {
                    result
                }
            }
            log("system_server: provider visibility hook installed")
        } catch (t: Throwable) {
            log("system_server: provider visibility hook failed: $t")
        }
    }

    private fun contextOf(obj: Any): Context? {
        var cls: Class<*>? = obj.javaClass
        while (cls != null && cls != Any::class.java) {
            try {
                val field = cls.getDeclaredField("mContext")
                field.isAccessible = true
                val value = field.get(obj)
                if (value is Context) return value
            } catch (_: Throwable) {
            }
            cls = cls.superclass
        }
        return null
    }

    private fun topPackageOf(task: Any?): String? = try {
        if (task is ActivityManager.RunningTaskInfo) task.topActivity?.packageName else null
    } catch (_: Throwable) {
        null
    }

    /** 兜底：从 UsageStats 取最近一个前台包名（需 appops GET_USAGE_STATS，缺失时返回 null） */
    private fun foregroundPackage(): String? = try {
        val app = currentApplication() ?: return null
        val usm = app.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - 60_000, now) ?: return null
        var latestPkg: String? = null
        var latestTs = 0L
        val event = android.app.usage.UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                val p = event.packageName
                if (!p.isNullOrEmpty() && p != PACKAGE_ONE_TOUCH && p != PACKAGE_BIXBY_TOUCH && event.timeStamp >= latestTs) {
                    latestTs = event.timeStamp
                    latestPkg = p
                }
            }
        }
        latestPkg
    } catch (t: Throwable) {
        log("foregroundPackage failed: ${t.javaClass.simpleName}")
        null
    }

    private fun buildFakeRunningTask(pkg: String): Any? = try {
        val info = ActivityManager.RunningTaskInfo()
        val component = ComponentName(pkg, pkg)
        info.topActivity = component
        info.baseActivity = component
        info.taskId = 1
        info.isRunning = true
        info.numActivities = 1
        val cfg = findConfiguration(info)
        if (cfg != null) {
            val dm = Resources.getSystem().displayMetrics
            val wcField = Configuration::class.java.getDeclaredField("windowConfiguration")
            wcField.isAccessible = true
            val wc = wcField.get(cfg)
            if (wc != null) {
                val setBounds = wc.javaClass.getMethod("setBounds", Rect::class.java)
                setBounds.invoke(wc, Rect(0, 0, dm.widthPixels, dm.heightPixels))
            }
        }
        info
    } catch (t: Throwable) {
        log("buildFakeRunningTask failed: $t")
        null
    }

    private fun findConfiguration(info: Any): Configuration? {
        var cls: Class<*>? = info.javaClass
        while (cls != null && cls != Any::class.java) {
            try {
                val field = cls.getDeclaredField("configuration")
                field.isAccessible = true
                val value = field.get(info)
                if (value is Configuration) return value
            } catch (_: Throwable) {
            }
            cls = cls.superclass
        }
        return null
    }

    private fun currentApplication(): android.app.Application? = try {
        val at = Class.forName("android.app.ActivityThread")
        at.getMethod("currentApplication").invoke(null) as? android.app.Application
    } catch (_: Throwable) {
        null
    }
}
