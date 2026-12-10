package com.luyan.dontstarve.data

import com.luyan.dontstarve.data.model.DstDataDto
import com.luyan.dontstarve.data.model.FoodDto
import com.luyan.dontstarve.data.model.IngredientDto
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.GameData
import com.luyan.dontstarve.domain.model.Ingredient

/** DTO → 领域模型映射。数据是静态快照，[load] 结果由调用方缓存复用。 */
class GameRepositoryImpl(private val source: GameDataSource) {

    fun load(): GameData = source.readDto().toDomain()
}

internal fun DstDataDto.toDomain(): GameData = GameData(
    foods = foods.map { it.toDomain() },
    ingredients = ingredients.map { it.toDomain() },
    tagZh = meta.tagZh,
    aliases = meta.aliases,
    ingredientTags = meta.ingredientTags,
    ingredientZh = meta.ingredientZh,
)

internal fun FoodDto.toDomain(): Food = Food(
    id = id,
    name = name,
    en = en,
    test = test,
    lua = lua,
    priority = priority,
    weight = weight,
    health = health,
    hunger = hunger,
    sanity = sanity,
    perishDays = perishDays,
    cooktime = cooktime,
    foodtype = foodtype,
    foodtypeZh = foodtypeZh,
    warly = warly,
    oneat = oneat,
    examples = examples,
)

internal fun IngredientDto.toDomain(): Ingredient = Ingredient(
    id = id,
    name = name,
    en = en,
    tags = tags,
    cookable = cookable,
    dryable = dryable,
)
