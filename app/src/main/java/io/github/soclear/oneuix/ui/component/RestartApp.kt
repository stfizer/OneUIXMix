package io.github.soclear.oneuix.ui.component

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import java.util.concurrent.TimeUnit

/**
 * 重新启动应用：先 force-stop，再拉起它的启动 Activity。
 * SystemUI 用 killall，系统会自动重启它。
 */
@Composable
fun ColumnScope.RestartApp(
    vararg packageNames: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val appNames = remember(*packageNames) {
        val pm = context.packageManager
        packageNames.joinToString(", ") { packageName ->
            runCatching {
                val appInfo = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(packageName)
        }
    }
    val successMessage = stringResource(R.string.force_stop_success, appNames)

    OneUICard(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clickable {
                    val ok = runCatching {
                        val command = packageNames.joinToString("; ") { packageName ->
                            if (packageName == Package.SYSTEMUI) {
                                "killall $packageName"
                            } else {
                                restartOne(packageName)
                            }
                        }
                        ProcessBuilder("su", "-c", command).start().let {
                            it.waitFor(10, TimeUnit.SECONDS) && it.exitValue() == 0
                        }
                    }.getOrDefault(false)
                    Toast.makeText(
                        context,
                        if (ok) successMessage else context.getString(R.string.restart_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.force_stop_app, appNames),
                color = OneUIBlue,
                style = io.github.soclear.oneuix.ui.theme.oneUIStyle(15, 20, 600),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

// 先强停，再解析 LAUNCHER Activity 并启动；解析不到时退回 monkey 拉起
private fun restartOne(pkg: String): String =
    "am force-stop --user current $pkg; " +
        "c=\$(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER $pkg 2>/dev/null | tail -n 1 | tr -d '\\r'); " +
        "case \"\$c\" in */*) am start --user current -n \"\$c\" >/dev/null 2>&1 ;; " +
        "*) monkey -p $pkg -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 ;; esac"
