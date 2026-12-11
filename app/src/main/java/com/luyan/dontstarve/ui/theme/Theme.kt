package com.luyan.dontstarve.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.luyan.dontstarve.domain.model.ThemeMode

/**
 * 两套主题同属一套设计语言：暗色是 web 版的墨黑纸黄手册风（原配色），
 * 亮色是羊皮纸浅面。都不跟随系统、不用动态取色，由应用内开关切换，
 * 保证色板与 [TypeAccent] 的语义色在两边都稳定。
 */

/** 暗色（原配色）：连同此前靠 M3 默认值兜底的角色一起显式定死，避免串成紫色 */
private val DarkColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    primaryContainer = GoldDim,
    onPrimaryContainer = Paper,
    secondary = Moss,
    onSecondary = Ink,
    tertiary = Blood,
    onTertiary = Paper,
    tertiaryContainer = BloodDeep,
    onTertiaryContainer = Paper,
    background = Ink,
    onBackground = Paper,
    surface = Ink2,
    onSurface = Paper,
    surfaceContainerLow = Ink2,
    surfaceContainer = Ink3,
    surfaceContainerHigh = Ink4,
    surfaceContainerHighest = Ink5,
    surfaceVariant = Ink3,
    onSurfaceVariant = PaperDim,
    surfaceTint = Color.Transparent,
    outline = PaperMute,
    outlineVariant = LineDark,
    error = Blood,
    onError = Paper,
    errorContainer = BloodDeep,
    onErrorContainer = Paper,
)

/** 亮色（羊皮纸）：语义色换成浅底对比度足够的加深版 */
private val LightColorScheme = lightColorScheme(
    // 主色 / 次色是文字与控件色，用「墨」档保证可读；类型色条仍用「浅」档
    primary = GoldInk,
    onPrimary = Parch,
    primaryContainer = GoldTint,
    onPrimaryContainer = Sepia,
    secondary = MossInk,
    onSecondary = Parch,
    tertiary = BloodLight,
    onTertiary = Parch,
    tertiaryContainer = BloodTint,
    onTertiaryContainer = Sepia,
    background = Parch,
    onBackground = Sepia,
    surface = ParchDim,
    onSurface = Sepia,
    surfaceContainerLow = ParchDim,
    surfaceContainer = ParchDeep,
    surfaceContainerHigh = Parch4,
    surfaceContainerHighest = Parch5,
    surfaceVariant = ParchDeep,
    onSurfaceVariant = SepiaDim,
    surfaceTint = Color.Transparent,
    outline = SepiaMute,
    outlineVariant = LineLight,
    error = BloodLight,
    onError = Parch,
    errorContainer = BloodTint,
    onErrorContainer = Sepia,
)

@Composable
fun DontStarveTheme(
    mode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val light = mode == ThemeMode.LIGHT
    CompositionLocalProvider(LocalDstColors provides if (light) LightDstColors else DarkDstColors) {
        MaterialTheme(
            colorScheme = if (light) LightColorScheme else DarkColorScheme,
            typography = Typography,
            content = content,
        )
    }
}
