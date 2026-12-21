package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.ui.component.OneUIBlue
import io.github.soclear.oneuix.ui.component.OneUICard
import io.github.soclear.oneuix.ui.component.OneUIIconCircle
import io.github.soclear.oneuix.ui.component.OneUIRow
import io.github.soclear.oneuix.ui.theme.oneUIStyle

private data class MainEntry(
    val category: Category,
    val titleRes: Int,
    val iconRes: Int?
)

// 图标均为从本机提取并烘焙好的固定圆形 PNG（res/drawable-nodpi），不再运行时向系统查询图标
private val MainGroups: List<List<MainEntry>> = listOf(
    // 1. 系统基础
    listOf(
        MainEntry(Category.Android, R.string.category_android, R.drawable.ic_cat_android),
        MainEntry(Category.SystemUI, R.string.category_systemui, R.drawable.ic_cat_systemui),
        MainEntry(Category.Settings, R.string.category_settings, R.drawable.ic_cat_settings),
        MainEntry(Category.DualApp, R.string.category_dual_app, R.drawable.ic_cat_dualapp)
    ),
    // 2. 通讯交互
    listOf(
        MainEntry(Category.Call, R.string.category_call, R.drawable.ic_cat_call),
        MainEntry(Category.Messaging, R.string.category_messaging, R.drawable.ic_cat_messaging),
        MainEntry(Category.Browser, R.string.category_browser, R.drawable.ic_cat_browser)
    ),
    // 3. 媒体
    listOf(
        MainEntry(Category.Camera, R.string.category_camera, R.drawable.ic_cat_camera),
        MainEntry(Category.Gallery, R.string.category_gallery, R.drawable.ic_cat_gallery),
        MainEntry(Category.Video, R.string.category_video, R.drawable.ic_cat_video),
        MainEntry(Category.Notes, R.string.category_notes, R.drawable.ic_cat_notes),
        MainEntry(Category.PhotoRetouching, R.string.category_photo_retouching, R.drawable.ic_cat_photoretouching),
        MainEntry(Category.SketchBook, R.string.category_sketch_book, R.drawable.ic_cat_sketchbook)
    ),
    // 4. 工具
    listOf(
        MainEntry(Category.GalaxyStore, R.string.category_galaxy_store, R.drawable.ic_cat_galaxystore),
        MainEntry(Category.Wallet, R.string.category_wallet, R.drawable.ic_cat_wallet),
        MainEntry(Category.HealthMonitor, R.string.category_health_monitor, R.drawable.ic_cat_healthmonitor),
        MainEntry(Category.WatchManager, R.string.category_watch_manager, R.drawable.ic_cat_watchmanager),
        MainEntry(Category.SamsungHealth, R.string.category_shealth, R.drawable.ic_cat_shealth),
        MainEntry(Category.Calendar, R.string.category_calendar, R.drawable.ic_cat_calendar),
        MainEntry(Category.Weather, R.string.category_weather, R.drawable.ic_cat_weather)
    ),
)

// One UI 9 主界面：黑色背景、分组大圆角卡片、固定小圆图标
@Composable
fun ListPaneCategory(
    onItemClick: (Category) -> Unit,
    onAboutClick: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = oneUIStyle(34, 40, 700),
                color = Color.White
            )
        }
        OneUICard {
            OneUIRow(
                title = stringResource(R.string.backup_config),
                showDivider = true,
                clickable = true,
                onClick = onBackup,
                titleColor = OneUIBlue
            )
            OneUIRow(
                title = stringResource(R.string.restore_config),
                showDivider = false,
                clickable = true,
                onClick = onRestore,
                titleColor = OneUIBlue
            )
        }
        MainGroups.forEach { group ->
            OneUICard {
                group.forEachIndexed { index, entry ->
                    OneUIRow(
                        title = stringResource(entry.titleRes),
                        leading = {
                            if (entry.iconRes != null) {
                                Image(
                                    painter = painterResource(entry.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                OneUIIconCircle(
                                    icon = ImageVector.vectorResource(R.drawable.apps),
                                    color = Color(0xFF8E8E93),
                                    size = 28.dp
                                )
                            }
                        },
                        showDivider = index != group.lastIndex,
                        clickable = true,
                        onClick = { onItemClick(entry.category) }
                    )
                }
            }
        }
        // 底部独立卡片：关于模块（灰蓝圆底 i 图标，与其它行同尺寸）
        OneUICard {
            OneUIRow(
                title = stringResource(R.string.about_module),
                leading = {
                    OneUIIconCircle(
                        icon = ImageVector.vectorResource(R.drawable.info),
                        color = Color(0xFF7178A8),
                        size = 28.dp
                    )
                },
                showDivider = false,
                clickable = true,
                onClick = onAboutClick
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
