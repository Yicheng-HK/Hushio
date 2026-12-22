package org.hushio.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

val LocalHushioColorMode = compositionLocalOf { 0 }

val ColorModeLabels = listOf(
    "跟随系统",
    "浅色",
    "深色",
    "动态取色 · 系统",
    "动态取色 · 浅色",
    "动态取色 · 深色",
)

val AccentKeyColors: List<Pair<String, Color?>> = listOf(
    "跟随壁纸 / 默认" to null,
    "澎湃蓝" to Color(0xFF3482FF),
    "静夜靛" to Color(0xFF525BC5),
    "松针绿" to Color(0xFF36B37E),
    "青霭" to Color(0xFF008793),
    "琥珀" to Color(0xFFFF8F1F),
    "暮紫" to Color(0xFF7C4DFF),
)

@Composable
fun HushioTheme(
    colorMode: Int = 0,
    keyColor: Color? = null,
    paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TonalSpot,
    colorSpec: ThemeColorSpec = ThemeColorSpec.Spec2025,
    content: @Composable () -> Unit,
) {
    val controller = remember(colorMode, keyColor, paletteStyle, colorSpec) {
        when (colorMode) {
            1 -> ThemeController(ColorSchemeMode.Light)
            2 -> ThemeController(ColorSchemeMode.Dark)
            3 -> ThemeController(ColorSchemeMode.MonetSystem, keyColor = keyColor, colorSpec = colorSpec, paletteStyle = paletteStyle)
            4 -> ThemeController(ColorSchemeMode.MonetLight, keyColor = keyColor, colorSpec = colorSpec, paletteStyle = paletteStyle)
            5 -> ThemeController(ColorSchemeMode.MonetDark, keyColor = keyColor, colorSpec = colorSpec, paletteStyle = paletteStyle)
            else -> ThemeController(ColorSchemeMode.System)
        }
    }
    CompositionLocalProvider(LocalHushioColorMode provides colorMode) {
        MiuixTheme(
            controller = controller,
            content = content,
        )
    }
}

@Composable
fun isHushioDarkTheme(): Boolean = when (LocalHushioColorMode.current) {
    1, 4 -> false
    2, 5 -> true
    else -> isSystemInDarkTheme()
}
