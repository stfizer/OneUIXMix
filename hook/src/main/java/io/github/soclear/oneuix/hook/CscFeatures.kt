package io.github.soclear.oneuix.hook

import io.github.libxposed.api.XposedModule
import io.github.soclear.oneuix.common.Preference
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections

/**
 * CSC / 浮动特性开关伪装（对应 CSC Editor Pro 中“即时简报 / 智能拖放”所需选项）：
 *
 * - SEC_FLOATING_FEATURE_COMMON_SUPPORT_BIXBY_TOUCH           —— 智能拖放（OneTouch）
 * - SEC_FLOATING_FEATURE_FRAMEWORK_SUPPORT_PERSONALIZED_DATA_CORE —— 即时简报
 * - ro.otch.support.entrance = true                            —— 智能拖放入口（OneTouch 文档要求）
 *
 * 注意：
 * 1) 不要伪装 SEC_FLOATING_FEATURE_SMARTMANAGER_CONFIG_PACKAGE_NAME。港版固件只有
 *    com.samsung.android.lool，改成国行 com.samsung.android.sm_cn 会让 SystemUI 的
 *    TileFeatureChecker 判定 BatteryModeTile（省电模式磁贴）不可用而把它从控制中心移除，
 *    同时 PowerUiRune.CHN_SMART_MANAGER 会被置为 true，影响电池 UI 与设置/智能管理器联动。
 * 2) ro.otch.support.entrance 必须同时伪装 get(String) 与 getBoolean(String, boolean)：
 *    只改 get(String) 时字符串读取为 true、布尔读取仍为 false，状态不一致会让 OneTouch
 *    走到半初始化的分支里崩溃。
 *
 * 通过 hook SemFloatingFeature / SemCscFeature 与 SystemProperties 的读取实现，只影响本模块
 * 作用域内的进程，不改写任何系统文件或全局属性。
 */
object CscFeatures {
    private const val TAG = "OneUIX-CscFeatures"

    private fun log(msg: String) {
        try { android.util.Log.i("OneUIXMix", "$TAG $msg") } catch (_: Throwable) {}
    }

    const val KEY_BIXBY_TOUCH = "SEC_FLOATING_FEATURE_COMMON_SUPPORT_BIXBY_TOUCH"
    const val KEY_PERSONALIZED_DATA_CORE = "SEC_FLOATING_FEATURE_FRAMEWORK_SUPPORT_PERSONALIZED_DATA_CORE"
    const val KEY_OTCH_ENTRANCE = "ro.otch.support.entrance"

    private data class Config(
        val bixbyTouch: Boolean,
        val personalizedData: Boolean,
        val otchEntrance: Boolean,
    ) {
        fun boolValue(key: String): Boolean? = when (key) {
            KEY_BIXBY_TOUCH -> bixbyTouch
            KEY_PERSONALIZED_DATA_CORE -> personalizedData
            else -> null
        }

        fun stringValue(key: String): String? = when (key) {
            KEY_BIXBY_TOUCH -> if (bixbyTouch) "TRUE" else null
            KEY_PERSONALIZED_DATA_CORE -> if (personalizedData) "TRUE" else null
            KEY_OTCH_ENTRANCE -> if (otchEntrance) "true" else null
            else -> null
        }

        /** ro.otch.support.entrance 的布尔读取（SystemProperties.getBoolean） */
        fun boolPropertyValue(key: String): Boolean? = when (key) {
            KEY_OTCH_ENTRANCE -> otchEntrance
            else -> null
        }
    }

    private val hookedMethods: MutableSet<Method> = Collections.synchronizedSet(HashSet())

    private fun configFrom(pref: Preference): Config = Config(
        bixbyTouch = pref.other.smartDragAndDrop,
        personalizedData = pref.settings.nowBriefSupport,
        otchEntrance = pref.other.smartDragAndDrop,
    )

    fun enabled(pref: Preference): Boolean =
        pref.other.smartDragAndDrop || pref.settings.nowBriefSupport

    fun install(module: XposedModule, classLoader: ClassLoader, pref: Preference) {
        val config = configFrom(pref)
        var count = 0
        // 1) SemFloatingFeature（浮动特性读取入口）
        for (className in listOf(
            "com.samsung.android.feature.SemFloatingFeature",
            "com.samsung.android.feature.SemCscFeature",
        )) {
            try {
                val target = Class.forName(className, false, classLoader)
                for (method in target.declaredMethods) {
                    if (!matchFeatureReader(method)) continue
                    if (!hookedMethods.add(method)) continue
                    val isBool = isBooleanReturn(method)
                    val isStr = isStringReturn(method)
                    try {
                        module.hook(method).intercept { chain ->
                            try {
                                val key = chain.args.firstOrNull() as? String
                                if (key == null) {
                                    chain.proceed()
                                } else if (isBool && config.boolValue(key) == true) {
                                    true
                                } else {
                                    val str = config.stringValue(key)
                                    if (isStr && str != null) str else chain.proceed()
                                }
                            } catch (_: Throwable) {
                                chain.proceed()
                            }
                        }
                        count++
                    } catch (t: Throwable) {
                        hookedMethods.remove(method)
                        log("$TAG hook ${target.simpleName}.${method.name} failed: $t")
                    }
                }
            } catch (t: Throwable) {
                log("$TAG $className unavailable: $t")
            }
        }
        // 2) SystemProperties / SemSystemProperties 读取（ro.otch.support.entrance）
        for (className in listOf(
            "android.os.SystemProperties",
            "android.os.SemSystemProperties",
        )) {
            try {
                val sysProp = Class.forName(className, false, classLoader)
                for (method in sysProp.declaredMethods) {
                    if (!Modifier.isStatic(method.modifiers)) continue
                    if (method.parameterTypes.isEmpty()) continue
                    if (method.parameterTypes[0] != String::class.java) continue
                    val name = method.name
                    val isStringGetter = name == "get" &&
                        method.returnType == String::class.java &&
                        method.parameterTypes.size == 1
                    val isBooleanGetter = name == "getBoolean" &&
                        isBooleanReturn(method) &&
                        method.parameterTypes.size in 1..2
                    if (!isStringGetter && !isBooleanGetter) continue
                    if (!hookedMethods.add(method)) continue
                    try {
                        module.hook(method).intercept { chain ->
                            try {
                                val key = chain.args.firstOrNull() as? String
                                if (key == null) {
                                    chain.proceed()
                                } else if (isBooleanGetter) {
                                    val b = config.boolPropertyValue(key)
                                    if (b != null) b else chain.proceed()
                                } else {
                                    val value = config.stringValue(key)
                                    if (value != null) value else chain.proceed()
                                }
                            } catch (_: Throwable) {
                                chain.proceed()
                            }
                        }
                        count++
                    } catch (t: Throwable) {
                        hookedMethods.remove(method)
                        log("$TAG hook ${className}.${method.name} failed: $t")
                    }
                }
            } catch (t: Throwable) {
                log("$TAG $className unavailable: $t")
            }
        }
        if (count > 0) {
            log("$TAG installed hooks=$count bixby=${config.bixbyTouch} nowBrief=${config.personalizedData}")
        }
    }

    private fun matchFeatureReader(method: Method): Boolean {
        val name = method.name
        if (name !in setOf("getBoolean", "getString", "getInt", "getLong", "getInteger", "hasFeature", "contains", "get")) {
            return false
        }
        if (method.parameterTypes.isEmpty() || method.parameterTypes[0] != String::class.java) return false
        return true
    }

    private fun isBooleanReturn(method: Method): Boolean =
        method.returnType == Boolean::class.javaPrimitiveType || method.returnType == Boolean::class.java

    private fun isStringReturn(method: Method): Boolean = method.returnType == String::class.java
}
