package com.luyan.dontstarve

import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.domain.repo.MarkKind
import com.luyan.dontstarve.domain.solver.CatalogFilter
import com.luyan.dontstarve.domain.solver.CatalogFilter.MarkFilter
import com.luyan.dontstarve.domain.solver.CatalogFilter.SortKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 图鉴搜索 / 排序 / 筛选纯函数（对照 web 版 app.js 的 visibleFoods / HAYSTACK / SORTERS）。
 */
class CatalogFilterTest {

    private val data = TestData.gameData
    private val haystacks = CatalogFilter.buildHaystacks(data)
    private val all = data.foods

    private fun visible(
        query: String = "",
        sort: SortKey = SortKey.PRIORITY,
        markFilter: MarkFilter = MarkFilter.ALL,
        type: String? = null,
        warly: Boolean = false,
        marks: Marks = Marks(),
    ) = CatalogFilter.visibleFoods(all, haystacks, query, sort, markFilter, type, warly, marks)

    @Test
    fun `默认排除沃利菜开启后全部出现`() {
        assertFalse(visible().any { it.warly })
        assertTrue(visible(warly = true).any { it.warly })
        assertEquals(all.size, visible(warly = true).size)
    }

    @Test
    fun `搜索覆盖菜名英文类型与判定式引用的食材`() {
        // 菜名
        assertTrue(visible(query = "肉丸").any { it.id == "meatballs" })
        // 英文 id
        assertTrue(visible(query = "meatballs").any { it.id == "meatballs" })
        // 判定式里的标签/食材中文名（kabobs 有怪物肉上限）
        assertTrue(visible(query = "怪物肉").any { it.id == "kabobs" })
    }

    @Test
    fun `多词是 AND 关系`() {
        // 名称 + 类型都命中才显示
        val got = visible(query = "肉丸 肉类")
        assertTrue(got.any { it.id == "meatballs" })
        assertTrue(got.none { it.id == "taffy" })
        // 两个词分别属于不同菜 → 一个都不剩
        assertTrue(visible(query = "肉丸 太妃糖").isEmpty())
    }

    @Test
    fun `收藏与常做筛选`() {
        val marks = Marks(fav = setOf("meatballs"), made = setOf("taffy"))
        assertEquals(listOf("meatballs"), visible(markFilter = MarkFilter.FAV, marks = marks).map { it.id })
        assertEquals(listOf("taffy"), visible(markFilter = MarkFilter.MADE, marks = marks).map { it.id })
    }

    @Test
    fun `类型筛选与 chips 计数`() {
        val chips = CatalogFilter.typeChips(all, warly = false)
        assertEquals("全部类型", chips.first().label)
        assertEquals(visible().size, chips.first().count)
        // chips 按数量降序（除「全部」外）
        val counts = chips.drop(1).map { it.count }
        assertEquals(counts.sortedDescending(), counts)
        // 选一个类型过滤后集合大小与 chip 计数一致
        val chip = chips.drop(1).first()
        assertEquals(chip.count, visible(type = chip.key).size)
    }

    @Test
    fun `类型失效判定`() {
        assertFalse(CatalogFilter.isTypeValid(all, warly = false, "不存在的类型"))
        val warlyType = all.first { it.warly }.let { CatalogFilter.typeKey(it) }
        assertTrue(CatalogFilter.isTypeValid(all, warly = true, warlyType))
    }

    @Test
    fun `默认按优先级降序`() {
        val ids = visible(sort = SortKey.PRIORITY).map { it.priority }
        assertEquals(ids.sortedDescending(), ids)
    }

    @Test
    fun `饥饿排序 null 按 0 保质期 null 视为永不腐坏排最前`() {
        val byHunger = visible(sort = SortKey.HUNGER)
        val keys = byHunger.map { it.hunger ?: 0.0 }
        assertEquals(keys.sortedDescending(), keys)
        // hunger=null 的菜（batnosehat/figatoni）按 0 参与排序，必在所有正饥饿之后
        val lastPositive = byHunger.indexOfLast { (it.hunger ?: 0.0) > 0 }
        val firstNull = byHunger.indexOfFirst { it.hunger == null }
        assertTrue(firstNull > lastPositive)

        val byPerish = visible(sort = SortKey.PERISH)
        // 永不腐坏（null）按 +∞ 参与降序，排在最前（与 web 一致）
        val nullCount = byPerish.count { it.perishDays == null }
        assertTrue(byPerish.take(nullCount).all { it.perishDays == null })
    }

    @Test
    fun `按名称排序走中文排序器`() {
        val names = visible(sort = SortKey.NAME).map { it.name }
        val sorted = names.sortedWith(java.text.Collator.getInstance(java.util.Locale.SIMPLIFIED_CHINESE))
        assertEquals(sorted, names)
    }

    @Test
    fun `同分按名字二次排序稳定`() {
        // 两次排序结果一致（稳定）
        assertEquals(visible(sort = SortKey.HUNGER).map { it.id }, visible(sort = SortKey.HUNGER).map { it.id })
    }

    @Test
    fun `类型键与标签`() {
        val f: Food = all.first { it.id == "meatballs" }
        assertEquals(f.foodtype, CatalogFilter.typeKey(f))
        assertTrue(CatalogFilter.typeLabel(f).isNotEmpty())
        // 无类型菜归入「其他」
        val noType = all.first { it.foodtype == null }
        assertEquals("OTHER", CatalogFilter.typeKey(noType))
        assertEquals("其他", CatalogFilter.typeLabel(noType))
    }
}
