package io.github.soclear.oneuix.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// One UI 8/9 风格配色：纯黑底、深灰卡片、三星蓝强调色
private val OneUIDarkColorScheme = darkColorScheme(
    primary = Color(0xFF377AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D3A6B),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF9DC0FF),
    onSecondary = Color(0xFF10233F),
    secondaryContainer = Color(0xFF1C2A44),
    onSecondaryContainer = Color(0xFFD6E3FF),
    tertiary = Color(0xFF7FD3C4),
    onTertiary = Color(0xFF003731),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF171719),
    onSurfaceVariant = Color(0xFF9C9C9C),
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = Color(0xFF111113),
    surfaceContainer = Color(0xFF171719),
    surfaceContainerHigh = Color(0xFF202023),
    surfaceContainerHighest = Color(0xFF28282B),
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF2A2A2A),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3A0505),
)

private val OneUILightColorScheme = lightColorScheme(
    primary = Color(0xFF0381FE),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E7FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF005AC1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8E7FF),
    onSecondaryContainer = Color(0xFF001B3D),
    tertiary = Color(0xFF0A7C6E),
    onTertiary = Color.White,
    background = Color(0xFFF7F7F7),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFF7F7F7),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFECECEC),
    onSurfaceVariant = Color(0xFF6B6B6B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFF0F0F0),
    outline = Color(0xFFD5D5D5),
    outlineVariant = Color(0xFFE4E4E4),
    error = Color(0xFFD93025),
    onError = Color.White,
)

// One UI 9 大圆角：卡片 26dp、弹层 28dp
val OneUIShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OneUIXTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OneUIDarkColorScheme else OneUILightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = OneUIShapes,
        content = content
    )
}
