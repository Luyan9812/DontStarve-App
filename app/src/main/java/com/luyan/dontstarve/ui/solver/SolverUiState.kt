package com.luyan.dontstarve.ui.solver

import androidx.compose.runtime.Immutable
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.Ingredient

/** 标签实时汇总项；不可食用 / 怪物肉标红 */
@Immutable
data class TagSummary(
    val tag: String,
    val zh: String,
    val value: Double,
    val negative: Boolean,
    val whole: Boolean,
)

/** 候选菜一行：右侧文案 + 进度条百分比（null 表示不画条） */
@Immutable
data class ChanceItem(
    val food: Food,
    val right: String,
    val pct: Int?,
)

/** 满 4 格的结果（对照 web 版 renderFullPot） */
@Immutable
data class FullPotView(
    val food: Food,
    val kicker: String,
    val goopWarn: Boolean,
    val randomWarnCount: Int,
    val candidates: List<ChanceItem>,
    val lower: List<Food>,
    val warlyHint: String?,
)

/** 补齐推演一行 */
@Immutable
data class HintItem(
    val food: Food,
    /** 「补 肉、冰」文案 */
    val adds: String,
    val pct: Int,
    /** 示例补法的食材 id，点行时直接补进锅 */
    val example: List<String>,
)

/** 不足 4 格的结果（对照 web 版 renderPartialPot） */
@Immutable
data class PartialPotView(
    val emptyMessage: String,
    /** 列表前的说明（如「再放 1 样…」） */
    val note: String?,
    /** 警示（如「无论怎么补，都只会得到湿糊糊。」） */
    val warnNote: String?,
    /** 列表后的脚注（进度条比例说明） */
    val footNote: String?,
    /** 全部补法数（进度条分母的语义参照） */
    val total: Int,
    /** 推演出的菜数（可能超过 [hints] 列出的条数） */
    val foodCount: Int,
    /** 只列出前 [com.luyan.dontstarve.domain.solver.Completions.MAX_HINTS] 条 */
    val hints: List<HintItem>,
)

/** 反查页整体状态 */
@Immutable
data class SolverUiState(
    val slots: List<String?> = listOf(null, null, null, null),
    val active: Int = 0,
    val warly: Boolean = false,
    val pickerQuery: String = "",
    val pickerTag: String? = null,
    val tagsInUse: List<String> = emptyList(),
    val pickerList: List<Ingredient> = emptyList(),
    val tagSummaries: List<TagSummary> = emptyList(),
    val full: FullPotView? = null,
    val partial: PartialPotView? = null,
    /** 补齐推演进行中（2~3 样时） */
    val computing: Boolean = false,
)
