package com.luyan.dontstarve.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * 固定深色主题（与 web 版一致的墨黑纸黄手册风），
 * 不跟随系统、不用动态取色，保证色板与 TYPE_ACCENT 的语义色稳定。
 */
private val ColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    primaryContainer = GoldDim,
    onPrimaryContainer = Paper,
    secondary = Moss,
    onSecondary = Ink,
    tertiary = Blood,
    onTertiary = Paper,
    background = Ink,
    onBackground = Paper,
    surface = Ink2,
    onSurface = Paper,
    surfaceVariant = Ink3,
    onSurfaceVariant = PaperDim,
    outline = PaperMute,
    error = Blood,
    onError = Paper,
)

@Composable
fun DontStarveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        content = content,
    )
}
