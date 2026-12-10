package com.luyan.dontstarve.domain.model

/** 求值与烹饪的输入选项 */
data class CookOptions(val warly: Boolean = false)

/** 4 格食材换算出的计数表（与游戏 GetIngredientValues 一致） */
data class IngredientValues(
    /** 食材名（别名已归一）→ 格数 */
    val names: Map<String, Double>,
    /** 标签 → 累加值（可为小数） */
    val tags: Map<String, Double>,
)

/** [com.luyan.dontstarve.domain.engine.Crockpot.cook] 的结果 */
data class CookResult(
    /** 真正会做出的菜；空锅或无候选时为 null */
    val result: Food?,
    /** 同优先级竞争组（含 result） */
    val candidates: List<Food>,
    /** 同优先级有多道菜，出锅时按权重随机 */
    val random: Boolean,
)
