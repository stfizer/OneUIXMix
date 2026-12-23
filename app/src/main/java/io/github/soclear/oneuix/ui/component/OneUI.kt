package io.github.soclear.oneuix.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.ui.theme.oneUIStyle

// One UI 9 组件库（尺寸/颜色按系统设置页截图实测）：纯黑背景、#171719 大圆角卡片、三星蓝开关
val OneUIBlue = Color(0xFF377AFF)
/** 已修改但需软重启后才生效的开关轨道色（Claude 橙） */
val OneUIRebootOrange = Color(0xFFD97757)
val OneUISummaryBlue = Color(0xFF4D8DFF)
val OneUICardColor = Color(0xFF171719)
val OneUIDividerColor = Color(0xFF3A3A3C)
val OneUIImageDim = Color(0xFF9A9A9E)
val OneUISwitchDivider = Color(0xFF636365)

val OneUICardShape = RoundedCornerShape(26.dp)

@Composable
fun OneUIPage(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(66.dp)
                .padding(start = if (onBack != null) 12.dp else 22.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                // One UI 9 圆形返回按钮
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF212124))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.arrow_back),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
            }
            Text(
                text = title,
                style = oneUIStyle(26, 32, 700),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            trailing?.invoke()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            content = content
        )
    }
}

@Composable
fun OneUICard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .clip(OneUICardShape)
            .background(OneUICardColor),
        content = content
    )
}

@Composable
fun OneUISectionTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = OneUIImageDim,
        style = oneUIStyle(13, 18, 400),
        modifier = modifier.padding(start = 26.dp, end = 20.dp, top = 12.dp, bottom = 2.dp)
    )
}

@Composable
fun OneUISwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pendingReboot: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    // 实测 One UI 9：轨道约 34×20dp，滑块 16dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 16.dp else 2.dp,
        label = "oneui_switch_thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            checked && pendingReboot -> OneUIRebootOrange
            checked -> OneUIBlue
            else -> Color(0xFF646567)
        },
        label = "oneui_switch_track"
    )
    Box(
        modifier = modifier
            .size(width = 34.dp, height = 20.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .alpha(if (enabled) 1f else 0.4f)
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(
                        value = checked,
                        onValueChange = onCheckedChange,
                        enabled = enabled,
                        role = Role.Switch,
                        interactionSource = interactionSource,
                        indication = null
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(CircleShape)
                .background(Color(0xFFFAFAFC))
        )
    }
}

@Composable
fun OneUIAppIcon(
    bitmap: ImageBitmap?,
    fallbackIcon: ImageVector,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        OneUIIconCircle(
            icon = fallbackIcon,
            color = fallbackColor,
            modifier = modifier,
            size = size
        )
    }
}

@Composable
fun OneUIIconCircle(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun OneUIRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    clickable: Boolean = false,
    onClick: () -> Unit = {},
    toggleableRow: Boolean = false,
    checked: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    summaryColor: Color = OneUISummaryBlue
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = when {
        toggleableRow && onCheckedChange != null -> Modifier.toggleable(
            value = checked,
            onValueChange = onCheckedChange,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = LocalIndication.current
        )

        clickable -> Modifier.clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )

        else -> Modifier
    }
    Column(modifier = modifier.fillMaxWidth().then(clickModifier)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (leading != null) 17.dp else 19.dp,
                    end = 19.dp,
                    top = if (leading != null) 12.dp else 15.dp,
                    bottom = if (leading != null) 12.dp else 15.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(15.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (enabled) titleColor else titleColor.copy(alpha = 0.45f),
                    style = oneUIStyle(17, 23, 500)
                )
                if (!summary.isNullOrEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = summary,
                        color = summaryColor,
                        style = oneUIStyle(11, 16, 400)
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(
                    start = if (leading != null) 60.dp else 16.dp,
                    end = 16.dp
                ),
                thickness = 0.8.dp,
                color = OneUIDividerColor
            )
        }
    }
}

@Composable
fun OneUISwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    clickable: Boolean = false,
    onClick: () -> Unit = {},
    pendingReboot: Boolean = false,
    requiresSoftReboot: Boolean = false,
    showDivider: Boolean = true
) {
    OneUIRow(
        title = title,
        summary = summary,
        // 需要软重启的选项：未开启时小字提示为 Claude 橙（该功能需软重启才会生效），开启后恢复默认蓝
        summaryColor = if (requiresSoftReboot && !checked) OneUIRebootOrange else OneUISummaryBlue,
        modifier = modifier,
        showDivider = showDivider,
        clickable = clickable,
        onClick = onClick,
        toggleableRow = !clickable,
        checked = checked,
        onCheckedChange = onCheckedChange,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // One UI 9：只有能点进二级菜单的选项（clickable=true）才在开关左侧显示细竖线
                if (clickable) {
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(20.dp)
                            .background(OneUISwitchDivider)
                    )
                    Spacer(Modifier.width(12.dp))
                }
                OneUISwitch(
                    checked = checked,
                    pendingReboot = pendingReboot,
                    onCheckedChange = if (clickable) onCheckedChange else null
                )
            }
        }
    )
}

// 兼容旧调用：单项独立卡片
@Composable
fun SwitchItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    clickable: Boolean = false,
    onClick: () -> Unit = {},
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    OneUICard(modifier = modifier) {
        OneUISwitchItem(
            title = title,
            summary = summary,
            icon = icon,
            clickable = clickable,
            onClick = onClick,
            checked = checked,
            onCheckedChange = onCheckedChange,
            showDivider = false
        )
    }
}
