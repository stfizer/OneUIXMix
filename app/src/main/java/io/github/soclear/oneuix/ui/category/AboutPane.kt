package io.github.soclear.oneuix.ui.category

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.ui.component.OneUIBlue
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUIPage
import io.github.soclear.oneuix.ui.component.OneUIRow
import io.github.soclear.oneuix.ui.component.OneUISectionTitle
import io.github.soclear.oneuix.ui.component.OneUISummaryBlue
import io.github.soclear.oneuix.ui.component.OneUIImageDim
import io.github.soclear.oneuix.ui.theme.oneUIStyle

object AboutLinks {
    const val ONEUIX = "https://github.com/SoClear/OneUIX"
    const val XIYU = "https://github.com/qiaoing888/XiYu"
    const val LIMITOFF = "https://github.com/stfizer/LimitOff"
    const val SMART_CARD_FIX = "https://github.com/Ann114514/SamsungSmartCardRegionFix"
    const val CSC_FEATURES_NEXT = "https://github.com/Ann114514/OneUI_CSC_Features_Next"
}

@Composable
fun AboutPane(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val packageInfo = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
    }
    val versionText = packageInfo?.versionName?.let { name ->
        stringResource(R.string.about_version, name)
    } ?: ""
    val linkFailed = stringResource(R.string.about_link_error)
    val checkUpdateSoon = stringResource(R.string.about_check_update_soon)

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, linkFailed, Toast.LENGTH_SHORT).show()
        }
    }

    OneUIPage(
        title = stringResource(R.string.about_module),
        onBack = onBack,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            // 模块信息：图标 + 名称 + 版本号
            OneUICard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_about_app),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = Color.White,
                            style = oneUIStyle(20, 26, 600)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = versionText,
                            color = OneUISummaryBlue,
                            style = oneUIStyle(13, 18, 400)
                        )
                    }
                }
            }

            OneUISectionTitle(text = stringResource(R.string.about_open_source_title))
            OneUICard {
                OneUIRow(
                    title = stringResource(R.string.about_credit_oneuix_title),
                    summary = stringResource(R.string.about_credit_oneuix_summary),
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_credit_xiyu_title),
                    summary = stringResource(R.string.about_credit_xiyu_summary),
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_credit_limitoff_title),
                    summary = stringResource(R.string.about_credit_limitoff_summary),
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_credit_smartcardfix_title),
                    summary = stringResource(R.string.about_credit_smartcardfix_summary),
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_credit_cscnext_title),
                    summary = stringResource(R.string.about_credit_cscnext_summary),
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_credit_libs_title),
                    summary = stringResource(R.string.about_credit_libs_summary),
                    showDivider = false
                )
            }

            OneUISectionTitle(text = stringResource(R.string.about_repos_title))
            OneUICard {
                OneUIRow(
                    title = stringResource(R.string.about_repo_oneuix),
                    summary = AboutLinks.ONEUIX,
                    clickable = true,
                    onClick = { openUrl(AboutLinks.ONEUIX) },
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_repo_xiyu),
                    summary = AboutLinks.XIYU,
                    clickable = true,
                    onClick = { openUrl(AboutLinks.XIYU) },
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_repo_limitoff),
                    summary = AboutLinks.LIMITOFF,
                    clickable = true,
                    onClick = { openUrl(AboutLinks.LIMITOFF) },
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_repo_smartcardfix),
                    summary = AboutLinks.SMART_CARD_FIX,
                    clickable = true,
                    onClick = { openUrl(AboutLinks.SMART_CARD_FIX) },
                    showDivider = true
                )
                OneUIRow(
                    title = stringResource(R.string.about_repo_cscnext),
                    summary = AboutLinks.CSC_FEATURES_NEXT,
                    clickable = true,
                    onClick = { openUrl(AboutLinks.CSC_FEATURES_NEXT) },
                    showDivider = false
                )
            }

            // 检查更新（占位，待上传 GitHub 后补全）
            OneUICard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            Toast.makeText(context, checkUpdateSoon, Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.about_check_update),
                        color = OneUIBlue,
                        style = oneUIStyle(15, 20, 600)
                    )
                }
            }

            Text(
                text = stringResource(R.string.about_license_note),
                color = OneUIImageDim,
                style = oneUIStyle(12, 17, 400),
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 6.dp)
            )
        }
    }
}
