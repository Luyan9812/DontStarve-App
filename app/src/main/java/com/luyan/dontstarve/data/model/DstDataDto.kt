package com.luyan.dontstarve.data.model

import kotlinx.serialization.Serializable

/** dst_data.json 的序列化结构，字段名与 web 版 data.js 保持一致 */
@Serializable
data class DstDataDto(
    val meta: MetaDto,
    val foods: List<FoodDto>,
    val ingredients: List<IngredientDto>,
)

@Serializable
data class MetaDto(
    val source: String = "",
    val recipeCount: Int,
    val ingredientCount: Int,
    val tagZh: Map<String, String> = emptyMap(),
    val aliases: Map<String, String> = emptyMap(),
    val ingredientTags: Map<String, Map<String, Double>> = emptyMap(),
    val ingredientZh: Map<String, String> = emptyMap(),
)

@Serializable
data class FoodDto(
    val id: String,
    val name: String,
    val en: String,
    val test: String,
    val lua: String,
    val priority: Double,
    val weight: Double,
    val health: Double? = null,
    val hunger: Double? = null,
    val sanity: Double,
    val perishDays: Double? = null,
    val cooktime: Double,
    val foodtype: String? = null,
    val foodtypeZh: String = "",
    val warly: Boolean = false,
    val oneat: Boolean = false,
    val examples: List<String> = emptyList(),
)

@Serializable
data class IngredientDto(
    val id: String,
    val name: String,
    val en: String,
    val tags: Map<String, Double> = emptyMap(),
    val cookable: Boolean = false,
    val dryable: Boolean = false,
)
