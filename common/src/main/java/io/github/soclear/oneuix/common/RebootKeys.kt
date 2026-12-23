package io.github.soclear.oneuix.common

/**
 * 需要软重启（zygote / system_server 重启）才能生效的偏好项。
 *
 * 判定依据：对应 hook 安装在 system_server 进程（Main.onSystemServerStarting）。system_server
 * 只在开机或软重启时加载模块与偏好，用户改完开关后不软重启不会生效。
 * 仅在被 hook 的目标 App 进程里生效的功能（设置、电话、相册等）不在此列。
 */
object RebootKeys {
    /** system_server 启动时由 hook 写入 Settings.Global 的时间戳（用于清除"待重启"状态） */
    const val GLOBAL_SYSTEM_SERVER_START_MS = "oneuix_system_server_start_ms"

    const val ANDROID_SUPPORT_APP_JUMP_BLOCK = "android.supportAppJumpBlock"
    const val ANDROID_DISABLE_FLAG_SECURE = "android.disableFlagSecure"
    const val ANDROID_REMOVE_AASA = "android.removeAasaInstallRestriction"
    const val ANDROID_ALLOW_DOWNGRADE = "android.allowDowngrade"
    const val ANDROID_REMOVE_SIGN_VERIFY = "android.removeSignVerify"
    const val ANDROID_DISABLE_SHARED_USER_CHECK = "android.disableSharedUserCheck"
    const val SETTINGS_NOW_BRIEF_SUPPORT = "settings.nowBriefSupport"
    const val OTHER_SMART_DRAG_AND_DROP = "other.smartDragAndDrop"

    val SOFT_REBOOT_KEYS: List<String> = listOf(
        ANDROID_SUPPORT_APP_JUMP_BLOCK,
        ANDROID_DISABLE_FLAG_SECURE,
        ANDROID_REMOVE_AASA,
        ANDROID_ALLOW_DOWNGRADE,
        ANDROID_REMOVE_SIGN_VERIFY,
        ANDROID_DISABLE_SHARED_USER_CHECK,
        SETTINGS_NOW_BRIEF_SUPPORT,
        OTHER_SMART_DRAG_AND_DROP,
    )

    fun valueOf(preference: Preference, key: String): Boolean? = when (key) {
        ANDROID_SUPPORT_APP_JUMP_BLOCK -> preference.android.supportAppJumpBlock
        ANDROID_DISABLE_FLAG_SECURE -> preference.android.disableFlagSecure
        ANDROID_REMOVE_AASA -> preference.android.removeAasaInstallRestriction
        ANDROID_ALLOW_DOWNGRADE -> preference.android.allowDowngrade
        ANDROID_REMOVE_SIGN_VERIFY -> preference.android.removeSignVerify
        ANDROID_DISABLE_SHARED_USER_CHECK -> preference.android.disableSharedUserCheck
        SETTINGS_NOW_BRIEF_SUPPORT -> preference.settings.nowBriefSupport
        OTHER_SMART_DRAG_AND_DROP -> preference.other.smartDragAndDrop
        else -> null
    }
}
