package com.luyan.dontstarve.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * 色板移植自 web 版 CSS 变量。暗色是原版「墨黑纸黄」的手册风，
 * 亮色是同一套设计语言的浅面「羊皮纸」：暖纸底、墨褐字、同一批语义色只调明度。
 */

// ==================== 暗色色板（原配色，保持不变） ====================

/** 背景 / 表面 / 次级表面；4、5 是 surfaceContainerHigh / Highest 的续档 */
val Ink = Color(0xFF100C0A)
val Ink2 = Color(0xFF171210)
val Ink3 = Color(0xFF221A15)
val Ink4 = Color(0xFF2A211A)
val Ink5 = Color(0xFF322821)

/** 主文字 / 次文字 / 弱文字与描边 */
val Paper = Color(0xFFE9DCC0)
val PaperDim = Color(0xFFC4B592)
val PaperMute = Color(0xFF8D7F65)

/** 次级描边（分割线、未聚焦输入框） */
val LineDark = Color(0xFF4A3E30)

/** 血红：类型「肉」/ 负数值 / 会导致失败 */
val Blood = Color(0xFFB23A26)
/** 血红容器（强调 pill、警示块） */
val BloodDeep = Color(0xFF6B1E13)

/** 苔绿：类型「蔬菜」/ 正数值 / 判定通过 */
val Moss = Color(0xFF8AA054)

/** 金：类型「零食」/ 收藏星 / 强调 */
val Gold = Color(0xFFD9A94B)
/** 金容器（优先级印章） */
val GoldDim = Color(0xFF8F6F2E)

/** 类型「粗粮」/ 类型「元素」 */
val Roughage = Color(0xFFA08A5C)
val Elemental = Color(0xFF8B97C4)

// ==================== 亮色色板（羊皮纸） ====================

/** 背景 / 表面 / 次级表面；4、5 是 surfaceContainerHigh / Highest 的续档（浅色下逐档压深） */
val Parch = Color(0xFFF4ECDA)
val ParchDim = Color(0xFFEDE2CB)
val ParchDeep = Color(0xFFE4D7BC)
val Parch4 = Color(0xFFDCCDB0)
val Parch5 = Color(0xFFD4C4A5)

/** 主文字 / 次文字 / 弱文字与描边 */
val Sepia = Color(0xFF241B14)
val SepiaDim = Color(0xFF6B5B47)
val SepiaMute = Color(0xFF8A7A5F)

/** 次级描边 */
val LineLight = Color(0xFFC9B99A)

/**
 * 同一批语义色在浅底上的版本，分两档：
 * 「浅」档给装饰图形（类型色条、描边），「墨」档给文字（白底对比度必须 ≥ 4.5:1）。
 */
val BloodLight = Color(0xFFA8341F)   // 血红：图形与文字都够用（5.1:1）
val MossLight = Color(0xFF5C7A2E)    // 苔绿·图形（类型色条）
val MossInk = Color(0xFF4F6B26)      // 苔绿·文字（正数值 / 判定通过，4.7:1）
val GoldLight = Color(0xFF9E7212)    // 金·图形（类型色条，3.0:1 起）
val GoldInk = Color(0xFF7E5A0E)      // 金·文字（收藏星 / 标签数值 / 主色，4.9:1）
val RoughageLight = Color(0xFF8A7040)
val ElementalLight = Color(0xFF5B69A8)

/** 浅色容器（印章、强调 pill、警示块） */
val BloodTint = Color(0xFFF6DCD4)
val GoldTint = Color(0xFFF0E2C2)

/**
 * 领域语义色：Material `colorScheme` 装不下的那部分（类型色、正负数值、收藏金、标签描边）。
 * 两个主题各给一份，通过 [LocalDstColors] 下发，组件里不要再写死颜色常量。
 */
data class DstColors(
    /** 类型色条（移植 web 版 TYPE_ACCENT） */
    val typeMeat: Color,
    val typeVeggie: Color,
    val typeGoodies: Color,
    val typeRoughage: Color,
    val typeElemental: Color,
    val typeOther: Color,
    /** 正 / 负语义色：恢复数值与「负标签」共用（绿 = 好，红 = 坏） */
    val positive: Color,
    val negative: Color,
    /** 收藏星、标签数值的强调金 */
    val accentGold: Color,
    /** 标签 chip 描边：负标签 / 整数标签 / 小数标签 */
    val tagBorderNegative: Color,
    val tagBorderWhole: Color,
    val tagBorderHalf: Color,
)

val DarkDstColors = DstColors(
    typeMeat = Blood,
    typeVeggie = Moss,
    typeGoodies = Gold,
    typeRoughage = Roughage,
    typeElemental = Elemental,
    typeOther = PaperMute,
    positive = Moss,
    negative = Blood,
    accentGold = Gold,
    tagBorderNegative = Blood.copy(alpha = 0.6f),
    tagBorderWhole = Gold.copy(alpha = 0.5f),
    tagBorderHalf = Moss.copy(alpha = 0.55f),
)

val LightDstColors = DstColors(
    typeMeat = BloodLight,
    typeVeggie = MossLight,
    typeGoodies = GoldLight,
    typeRoughage = RoughageLight,
    typeElemental = ElementalLight,
    typeOther = SepiaMute,
    positive = MossInk,
    negative = BloodLight,
    accentGold = GoldInk,
    // 浅底上半透明描边会发糊，统一提高不透明度
    tagBorderNegative = BloodLight.copy(alpha = 0.75f),
    tagBorderWhole = GoldLight.copy(alpha = 0.75f),
    tagBorderHalf = MossLight.copy(alpha = 0.75f),
)

/** 当前主题的领域语义色；只在 [DontStarveTheme] 内被改写 */
val LocalDstColors = staticCompositionLocalOf { DarkDstColors }
