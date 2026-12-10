package com.luyan.dontstarve.domain.model

/**
 * 领域模型：与 web 版 data.js 的字段一一对应，可空字段保持原样
 * （health 为空见 jellybean；hunger 为空见 batnosehat/figatoni；
 * perishDays 为空 = 永不腐坏；foodtype 为空的菜归入「其他」类型桶）。
 */

data class Food(
    val id: String,
    val name: String,
    val en: String,
    /** JS 语法判定式，仅作数据交叉校验，运行时求值用 [lua] */
    val test: String,
    /** Lua 原始判定式，求值与中文翻译共用 */
    val lua: String,
    val priority: Double,
    val weight: Double,
    val health: Double?,
    val hunger: Double?,
    val sanity: Double,
    val perishDays: Double?,
    /** 烹饪时长倍率，实际秒数 ≈ 20 × cooktime */
    val cooktime: Double,
    val foodtype: String?,
    val foodtypeZh: String,
    val warly: Boolean,
    val oneat: Boolean,
    /** 示例配方（日常做法），1~4 个食材 id */
    val examples: List<String>,
)

data class Ingredient(
    val id: String,
    val name: String,
    val en: String,
    /** 标签 → 累加值（可为小数，如浆果 fruit 0.5、藤壶 meat 0.25） */
    val tags: Map<String, Double>,
    val cookable: Boolean,
    val dryable: Boolean,
)

data class GameData(
    val foods: List<Food>,
    val ingredients: List<Ingredient>,
    /** 标签中文名（16 个） */
    val tagZh: Map<String, String>,
    /** 食材别名（cookedmeat → meat_cooked 等） */
    val aliases: Map<String, String>,
    /** 食材 id → 标签值表，引擎统计 tags 用这份 */
    val ingredientTags: Map<String, Map<String, Double>>,
    /** prefab → 中文名兜底字典（含判定式里出现但不在食材表的名字） */
    val ingredientZh: Map<String, String>,
) {
    val foodById: Map<String, Food> = foods.associateBy { it.id }
    val ingredientById: Map<String, Ingredient> = ingredients.associateBy { it.id }

    /** 食材显示名：优先食材表，缺则回落兜底字典 */
    fun ingredientName(id: String): String =
        ingredientById[id]?.name ?: ingredientZh[id] ?: id

    /** 标签显示名 */
    fun tagName(tag: String): String = tagZh[tag] ?: tag
}
