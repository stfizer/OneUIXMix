package io.github.soclear.oneuix.ui

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.common.RebootKeys

/**
 * 跟踪"需要软重启才生效"的开关变更：
 *
 * - 开关值相对"上次软重启后生效的值(orig)"发生变化 → 记为 pending，UI 轨道显示 Claude 橙；
 * - 改回 orig → 立即取消 pending（恢复默认蓝色）；
 * - system_server 每次启动（含软重启）时由 hook 往 Settings.Global 写入启动时间戳，
 *   App 刷新时发现 启动时间 >= pending 记录时间 → 说明已生效，清除 pending。
 */
class RebootPendingStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("oneuix_reboot_pending", Context.MODE_PRIVATE)

    fun onPreferenceChanged(old: Preference, new: Preference) {
        val editor = prefs.edit()
        val now = System.currentTimeMillis()
        for (key in RebootKeys.SOFT_REBOOT_KEYS) {
            val before = RebootKeys.valueOf(old, key) ?: continue
            val after = RebootKeys.valueOf(new, key) ?: continue
            if (before == after) continue
            // orig：上次软重启后实际生效的值，首次变更时记录，后续变更沿用
            val orig = if (prefs.contains("orig_$key")) prefs.getBoolean("orig_$key", before) else before
            if (after == orig) {
                editor.remove("orig_$key").remove("ts_$key")
            } else {
                editor.putBoolean("orig_$key", orig).putLong("ts_$key", now)
            }
        }
        editor.apply()
    }

    /** 返回当前仍处于待软重启状态的偏好 key 集合 */
    fun refresh(): Set<String> {
        val sysStart = try {
            Settings.Global.getLong(
                appContext.contentResolver,
                RebootKeys.GLOBAL_SYSTEM_SERVER_START_MS,
                0L
            )
        } catch (_: Throwable) {
            0L
        }
        val editor = prefs.edit()
        val pending = HashSet<String>()
        for (key in RebootKeys.SOFT_REBOOT_KEYS) {
            if (!prefs.contains("ts_$key")) continue
            val ts = prefs.getLong("ts_$key", 0L)
            if (sysStart > 0L && sysStart >= ts) {
                editor.remove("orig_$key").remove("ts_$key")
            } else {
                pending.add(key)
            }
        }
        editor.apply()
        return pending
    }
}
