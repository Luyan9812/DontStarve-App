package com.luyan.dontstarve.domain.solver

import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.domain.model.CookOptions
import com.luyan.dontstarve.domain.model.Food

/**
 * 补齐推演（移植自 web 版 logic.js 的 eachMultiset/completions）：
 * 锅里已有几样，枚举剩余格子的所有可重复补法，推演补齐后能做出哪些菜。
 */
object Completions {

    /** 只放 1 样时补法有 6 万多种，推演太慢，不做 */
    const val MIN_FILLED_FOR_HINTS = 2

    /** UI 只列出前 N 条 */
    const val MAX_HINTS = 30

    /** 一道菜的推演结果：在 [count] 种补法里会（或可能随机）出锅 */
    data class Completion(val food: Food, val count: Int, val example: List<String>)

    data class Result(
        /** 总补法数 */
        val total: Int,
        /** 只做出湿糊糊的补法数（不计入 [list]） */
        val goop: Int,
        /** 按补法数降序、优先级降序 */
        val list: List<Completion>,
    )

    /** 枚举所有可重复的 k 元组合（不计顺序），对每一组回调 */
    fun eachMultiset(pool: List<String>, k: Int, onPick: (List<String>) -> Unit) {
        val pick = mutableListOf<String>()
        fun rec(start: Int) {
            if (pick.size == k) {
                onPick(pick.toList())
                return
            }
            for (i in start until pool.size) {
                pick.add(pool[i])
                rec(i)
                pick.removeAt(pick.size - 1)
            }
        }
        rec(0)
    }

    /**
     * [filled] 是锅里已有的食材，[pool] 是可选食材 id 池。
     * 湿糊糊不算「能做出」，单独计数；每菜记录命中补法数与「新增食材种类最少」的示例补法。
     */
    fun completions(
        pot: Crockpot,
        filled: List<String>,
        pool: List<String>,
        opts: CookOptions = CookOptions(),
    ): Result {
        val missing = 4 - filled.size
        if (missing <= 0) return Result(total = 0, goop = 0, list = emptyList())
        data class Acc(val food: Food, val count: Int, val example: List<String>, val distinct: Int)
        val byId = linkedMapOf<String, Acc>()
        var total = 0
        var goop = 0
        eachMultiset(pool, missing) { add ->
            total++
            val res = pot.cook(filled + add, opts)
            for (f in res.candidates) {
                if (f.id == "wetgoop") {
                    goop++
                    continue
                }
                val distinct = add.count { it !in filled }
                val cur = byId[f.id]
                byId[f.id] = when {
                    cur == null -> Acc(f, 1, add, distinct)
                    // 示例补法要「新增食材种类最少」的那一种
                    distinct < cur.distinct -> Acc(f, cur.count + 1, add, distinct)
                    else -> cur.copy(count = cur.count + 1)
                }
            }
        }
        val list = byId.values
            // 补法越多越容易做成，排前面；同数时高优先级在前
            .sortedWith(compareByDescending<Acc> { it.count }.thenByDescending { it.food.priority })
            .map { Completion(it.food, it.count, it.example) }
        return Result(total, goop, list)
    }
}
