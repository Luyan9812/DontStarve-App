package com.luyan.dontstarve.domain.solver

import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.GameData
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.domain.repo.MarkKind
import java.text.Collator
import java.util.Locale

/**
 * 图鉴的搜索 / 排序 / 筛选（移植自 web 版 app.js 的 visibleFoods / HAYSTACK / SORTERS）。
 * 纯函数，便于 JVM 直测。
 */
object CatalogFilter {

    enum class SortKey { PRIORITY, HUNGER, SANITY, HEALTH, PERISH, NAME }

    enum class MarkFilter(val markKind: MarkKind?) {
        ALL(null),
        FAV(MarkKind.FAV),
        MADE(MarkKind.MADE),
    }

    /** 类型 chip：key 为类型键（OTHER 归并无类型菜），带计数 */
    data class TypeChip(val key: String?, val label: String, val count: Int)

    private val collator: Collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE)

    private val REF_REGEX = Regex("""(names|tags)\.(\w+)""")

    fun typeKey(f: Food): String = f.foodtype ?: "OTHER"

    fun typeLabel(f: Food): String = f.foodtypeZh.ifEmpty { "其他" }

    /** 搜索语料：菜名、英文、类型、判定式里出现的食材与标签、示例配方 */
    fun buildHaystacks(data: GameData): Map<String, String> =
        data.foods.associate { f ->
            val refs = REF_REGEX.findAll(f.lua).map { m ->
                val (kind, key) = m.destructured
                if (kind == "names") "${data.ingredientName(key)} $key" else data.tagName(key)
            }
            val parts = listOf(f.name, f.en, f.id, typeLabel(f)) + refs + f.examples.map { data.ingredientName(it) }
            f.id to parts.joinToString(" ").lowercase()
        }

    fun visibleFoods(
        foods: List<Food>,
        haystacks: Map<String, String>,
        query: String,
        sort: SortKey,
        markFilter: MarkFilter,
        type: String?,
        warly: Boolean,
        marks: Marks,
    ): List<Food> {
        val terms = query.lowercase().split(Regex("""\s+""")).filter { it.isNotEmpty() }
        val markIds = markFilter.markKind?.let { marks.idsOf(it) }
        return foods
            .filter { warly || !it.warly }
            .filter { markIds == null || it.id in markIds }
            .filter { type == null || typeKey(it) == type }
            .filter { f -> terms.all { (haystacks[f.id] ?: "").contains(it) } }
            .sortedWith(sorter(sort))
    }

    /** 排序器：主键降序/中文序，同分回退名字比较（与 web 端 `SORTERS[...] || collator.compare` 一致） */
    fun sorter(sort: SortKey): Comparator<Food> {
        val main: Comparator<Food> = when (sort) {
            SortKey.PRIORITY -> compareByDescending { it.priority }
            SortKey.HUNGER -> compareByDescending { it.hunger ?: 0.0 }
            SortKey.SANITY -> compareByDescending { it.sanity }
            SortKey.HEALTH -> compareByDescending { it.health ?: 0.0 }
            SortKey.PERISH -> compareByDescending { it.perishDays ?: Double.POSITIVE_INFINITY }
            SortKey.NAME -> Comparator { _, _ -> 0 }
        }
        return main.thenComparing { a, b -> collator.compare(a.name, b.name) }
    }

    /** 类型 chip 列表（含「全部类型」），按数量降序。选中项失效的重置用 [isTypeValid] 处理 */
    fun typeChips(foods: List<Food>, warly: Boolean): List<TypeChip> {
        val pool = foods.filter { warly || !it.warly }
        val counts = linkedMapOf<String, Int>()
        val labels = linkedMapOf<String, String>()
        for (f in pool) {
            val key = typeKey(f)
            counts[key] = (counts[key] ?: 0) + 1
            labels[key] = typeLabel(f)
        }
        val chips = mutableListOf(TypeChip(null, "全部类型", pool.size))
        counts.entries.sortedByDescending { it.value }.forEach { (k, n) ->
            chips += TypeChip(k, labels.getValue(k), n)
        }
        return chips
    }

    /** 选中的类型在当前沃利开关下是否仍有效 */
    fun isTypeValid(foods: List<Food>, warly: Boolean, type: String?): Boolean =
        type == null || foods.any { (warly || !it.warly) && typeKey(it) == type }
}
