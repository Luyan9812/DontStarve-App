package com.luyan.dontstarve.domain.engine

import com.luyan.dontstarve.domain.model.CookOptions
import com.luyan.dontstarve.domain.model.CookResult
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.GameData
import com.luyan.dontstarve.domain.model.IngredientValues

/**
 * 烹饪锅判定引擎（移植自 web 版 engine.js，行为与游戏 cooking.lua 一致）：
 * 1. 把格子食材换算成名字计数表 names 和标签累加表 tags
 * 2. 找出所有判定式通过的菜谱
 * 3. 按 priority 取最高的一组；同优先级多道时按 weight 加权随机（[CookResult.random] 标记）
 *
 * 引擎是纯确定性函数，不含随机数。
 */
class Crockpot(private val data: GameData) {

    private val aliases: Map<String, String> = BUILTIN_ALIASES + data.aliases
    private val evaluator = ExprEvaluator()

    /** 预解析全部判定式：任何语法错误在构造期暴露，而不是悄悄变成「永不成立」 */
    private val compiled: Map<String, Expr> = data.foods.associate { f ->
        require(f.test.isNotEmpty()) { "${f.id} 缺少判定式" }
        f.id to LuaExprParser.parse(f.lua)
    }

    /** 把格子食材换算成 { names, tags }，与游戏 GetIngredientValues 一致 */
    fun ingredientValues(slots: List<String?>): IngredientValues {
        val names = mutableMapOf<String, Double>()
        val tags = mutableMapOf<String, Double>()
        for (raw in slots) {
            if (raw.isNullOrEmpty()) continue
            val name = aliases[raw] ?: raw
            names[name] = (names[name] ?: 0.0) + 1
            data.ingredientTags[name]?.forEach { (k, v) -> tags[k] = (tags[k] ?: 0.0) + v }
        }
        return IngredientValues(names, tags)
    }

    /** 当前角色能使用的菜谱池。默认非沃利，普通玩家做不出沃利专属菜 */
    fun pool(opts: CookOptions = CookOptions()): List<Food> =
        if (opts.warly) data.foods else data.foods.filter { !it.warly }

    /** 通过判定的菜谱，已按优先级降序、权重降序 */
    fun candidates(slots: List<String?>, opts: CookOptions = CookOptions()): List<Food> {
        val (names, tags) = ingredientValues(slots)
        return pool(opts)
            .filter { f -> evaluator.matches(compiled.getValue(f.id), names, tags) }
            .sortedWith(compareByDescending<Food> { it.priority }.thenByDescending { it.weight })
    }

    /** 完整结果：真正会做出来的菜 + 同优先级的竞争者 */
    fun cook(slots: List<String?>, opts: CookOptions = CookOptions()): CookResult {
        // 锅里有东西才谈得上烹饪；湿糊糊判定式恒真，不能替空锅返回湿糊糊
        if (slots.none { !it.isNullOrEmpty() }) return CookResult(null, emptyList(), random = false)
        val cands = candidates(slots, opts)
        if (cands.isEmpty()) return CookResult(null, emptyList(), random = false)
        val top = cands.first().priority
        val group = cands.filter { it.priority == top }
        // 权重相同时等价于等概率，取 weight 最高（并列取最前）者作为「最可能」
        val best = group.maxByOrNull { it.weight }!!
        return CookResult(best, group, random = group.size > 1)
    }

    companion object {
        /** 游戏里「熟肉」的旧名映射 */
        val BUILTIN_ALIASES = mapOf(
            "cookedsmallmeat" to "smallmeat_cooked",
            "cookedmonstermeat" to "monstermeat_cooked",
            "cookedmeat" to "meat_cooked",
        )
    }
}
