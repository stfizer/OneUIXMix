package io.github.soclear.oneuix.hook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import android.telephony.SmsMessage
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.currentContext

/**
 * 短信验证码自动填充（思路对标汐语 XiYu 3.0 的「验证码自动填充」：识别短信/通知验证码，候选栏一键上屏）。
 *
 * 实现分两段：
 * 1) com.android.phone：hook InboundSmsHandler.dispatchIntent，解析新到短信并提取验证码，
 *    写入 Settings.Secure 缓存（5 分钟有效）并通知三星键盘。
 * 2) com.samsung.android.honeyboard：hook 输入法启动时机，读取缓存验证码，
 *    调用三星键盘自带的 CandyOtpReceiver（SMART_SUGGESTIONS_OTP）把验证码注入候选栏。
 */
object SmsOtp {
    private const val TAG = "OneUIX-SmsOtp"
    private const val KEY_CODE = "oneuix_otp_code"
    private const val KEY_TIME = "oneuix_otp_time"
    private const val KEY_DELIVERED = "oneuix_otp_delivered"
    private const val ACTION_OTP = "io.github.soclear.oneuix.action.SMS_OTP"
    private const val TTL_MS = 5 * 60 * 1000L

    private fun log(msg: String) {
        try { android.util.Log.i("OneUIXMix", "[SmsOtp] $msg") } catch (_: Throwable) {}
    }

    private var keyboardClassLoader: ClassLoader? = null
    private var receiverRegistered = false

    // ------------------------------------------------------------------ phone
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hookPhoneCapture() {
        if (param.packageName != Package.PHONE) return
        val module = xposedModule
        try {
            val cl = param.classLoader
            val cls = runCatching {
                cl.loadClass("com.android.internal.telephony.InboundSmsHandler")
            }.getOrNull() ?: Class.forName("com.android.internal.telephony.InboundSmsHandler")
            var count = 0
            for (m in cls.declaredMethods) {
                if (m.name != "dispatchIntent") continue
                module.hook(m).intercept { chain ->
                    try {
                        val handler = chain.thisObject
                        val intent = chain.args.firstOrNull() as? Intent
                        if (intent != null) handleSmsIntent(handler, intent)
                    } catch (t: Throwable) {
                        log("dispatchIntent error: $t")
                    }
                    chain.proceed()
                }
                count++
            }
            log("phone hook dispatchIntent x$count")
        } catch (t: Throwable) {
            log("phone hook failed: $t")
        }
    }

    private fun handleSmsIntent(handler: Any?, intent: Intent) {
        val extras = intent.extras ?: return
        @Suppress("UNCHECKED_CAST")
        val pdus = extras.get("pdus") as? Array<Any?> ?: return
        val format = extras.getString("format") ?: "3gpp"
        val body = StringBuilder()
        for (pdu in pdus) {
            val bytes = pdu as? ByteArray ?: continue
            try {
                val msg = SmsMessage.createFromPdu(bytes, format)
                val text = msg.displayMessageBody ?: msg.messageBody ?: ""
                body.append(text)
            } catch (_: Throwable) {
            }
        }
        val text = body.toString()
        if (text.isEmpty()) return
        val code = extractOtp(text) ?: return

        val ctx = runCatching {
            handler?.javaClass?.getDeclaredField("mContext")?.apply { isAccessible = true }?.get(handler) as? Context
        }.getOrNull() ?: runCatching { currentContext() }.getOrNull() ?: return
        try {
            val resolver = ctx.contentResolver
            Settings.Secure.putString(resolver, KEY_CODE, code)
            Settings.Secure.putLong(resolver, KEY_TIME, System.currentTimeMillis())
            Settings.Secure.putString(resolver, KEY_DELIVERED, "")
            log("captured OTP code=${code.take(2)}**")
            // 键盘在线时立即推送
            val notify = Intent(ACTION_OTP)
                .setPackage(Package.HONEYBOARD)
                .putExtra("code", code)
            ctx.sendBroadcast(notify)
        } catch (t: Throwable) {
            log("save OTP failed: $t")
        }
    }

    private val keywordRegex = Regex(
        "验证码|校验码|动态码|确认码|安全码|登录码|authentication code|verification code|one[- ]time|OTP|code",
        RegexOption.IGNORE_CASE
    )
    private val withKeywordRegex = Regex(
        "(?:验证码|校验码|动态码|确认码|安全码|登录码|verification code|authentication code|OTP|code)[^0-9]{0,16}(\\d{4,8})",
        RegexOption.IGNORE_CASE
    )
    private val standaloneRegex = Regex("(?<!\\d)(\\d{4,8})(?!\\d)")

    internal fun extractOtp(text: String): String? {
        if (!keywordRegex.containsMatchIn(text)) return null
        withKeywordRegex.find(text)?.let { return it.groupValues[1] }
        // 关键词在同一条短信中但顺序相反：取最像验证码的独立数字串
        return standaloneRegex.findAll(text).map { it.groupValues[1] }
            .firstOrNull { it.length in 4..8 && !it.startsWith("1") }
    }

    // -------------------------------------------------------------- keyboard
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hookKeyboard() {
        if (param.packageName != Package.HONEYBOARD) return
        val module = xposedModule
        keyboardClassLoader = param.classLoader
        try {
            // 强制启用三星键盘的 OTP 智能候选能力
            val flag = param.classLoader.loadClass("dk.b")
            for (m in flag.declaredMethods) {
                if (m.name == "b" && m.parameterCount == 0 &&
                    m.returnType == Boolean::class.javaPrimitiveType
                ) {
                    module.hook(m).intercept { true }
                }
            }
        } catch (t: Throwable) {
            log("dk.b hook failed: $t")
        }
        try {
            val svc = param.classLoader.loadClass("com.samsung.android.honeyboard.service.HoneyBoardService")
            val names = setOf(
                "onCreate", "onStartInput", "onStartInputView", "onWindowShown",
                "onStartInputInternal", "onStartInputViewInternal"
            )
            var count = 0
            for (m in svc.declaredMethods) {
                if (m.name !in names) continue
                module.hook(m).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val ctx = chain.thisObject as? Context
                        if (ctx != null) {
                            ensureReceiver(ctx)
                            deliverCachedOtp(ctx, null)
                        }
                    } catch (t: Throwable) {
                        log("keyboard deliver error: $t")
                    }
                    result
                }
                count++
            }
            log("keyboard hooks names=$names found=$count methods=${svc.declaredMethods.map { it.name }.filter { it.startsWith("on") }}")
        } catch (t: Throwable) {
            log("keyboard hook failed: $t")
        }
    }

    private fun ensureReceiver(ctx: Context) {
        if (receiverRegistered) return
        synchronized(this) {
            if (receiverRegistered) return
            try {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        try {
                            val code = intent.getStringExtra("code") ?: return
                            deliverCachedOtp(context, code)
                        } catch (t: Throwable) {
                            log("receiver error: $t")
                        }
                    }
                }
                val filter = IntentFilter(ACTION_OTP)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    ctx.registerReceiver(receiver, filter)
                }
                receiverRegistered = true
            } catch (t: Throwable) {
                log("registerReceiver failed: $t")
            }
        }
    }

    private fun deliverCachedOtp(ctx: Context, pushedCode: String?) {
        val resolver = ctx.contentResolver
        val code = pushedCode ?: Settings.Secure.getString(resolver, KEY_CODE)
        val time = Settings.Secure.getLong(resolver, KEY_TIME, 0L)
        val delivered = Settings.Secure.getString(resolver, KEY_DELIVERED)
        log("deliver code=$code pushed=${pushedCode != null} age=${System.currentTimeMillis() - time} delivered=$delivered")
        if (code == null) return
        if (System.currentTimeMillis() - time > TTL_MS) return
        if (delivered == "$code:$time") return
        if (injectCandidate(ctx, code)) {
            runCatching { Settings.Secure.putString(resolver, KEY_DELIVERED, "$code:$time") }
        }
    }

    private fun injectCandidate(ctx: Context, code: String): Boolean {
        return try {
            val cl = keyboardClassLoader ?: ctx.classLoader
            val cls = Class.forName(
                "com.samsung.android.honeyboard.base.broadcastreceiver.broadcastreceiverlist.CandyOtpReceiver",
                false, cl
            )
            val receiver = cls.getDeclaredConstructor().newInstance() as BroadcastReceiver
            val intent = Intent("com.samsung.android.intent.action.SMART_SUGGESTIONS_OTP")
                .putExtra("SMART_SUGGESTIONS_OTP", code as CharSequence)
            receiver.onReceive(ctx, intent)
            log("injected OTP candidate")
            true
        } catch (t: Throwable) {
            log("injectCandidate failed: $t")
            false
        }
    }
}
