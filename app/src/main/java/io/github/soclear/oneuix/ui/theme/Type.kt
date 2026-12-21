package io.github.soclear.oneuix.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.soclear.oneuix.R

// One UI 9 系统字体 OneUISans（可变字体，按 wght 轴取 400/500/600/700）
val OneUIFontFamily: FontFamily = FontFamily(
    Font(
        resId = R.font.oneui_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.oneui_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.oneui_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.oneui_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
)

// 文字样式：统一用 OneUIFontFamily
fun oneUIStyle(sizeSp: Int, lineHeightSp: Int, weight: Int, letterSpacingSp: Float = 0f): TextStyle =
    TextStyle(
        fontFamily = OneUIFontFamily,
        fontWeight = FontWeight(weight),
        fontSize = sizeSp.sp,
        lineHeight = lineHeightSp.sp,
        letterSpacing = letterSpacingSp.sp
    )

// 对齐 One UI 9 的字号层级（参考系统设置页实测量级）
val Typography = Typography(
    displaySmall = oneUIStyle(34, 40, 700, -0.2f),
    headlineMedium = oneUIStyle(26, 32, 700),
    titleLarge = oneUIStyle(20, 26, 600),
    titleMedium = oneUIStyle(17, 23, 500),
    titleSmall = oneUIStyle(15, 20, 600),
    bodyLarge = oneUIStyle(16, 23, 400),
    bodyMedium = oneUIStyle(14, 20, 400),
    bodySmall = oneUIStyle(13, 18, 400),
    labelLarge = oneUIStyle(15, 20, 600),
    labelMedium = oneUIStyle(13, 18, 500),
    labelSmall = oneUIStyle(11, 16, 500, 0.2f),
)
