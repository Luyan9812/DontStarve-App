package com.luyan.dontstarve

import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.domain.model.CookOptions
import com.luyan.dontstarve.domain.solver.Completions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 补齐推演（对照 web 版 tests/logic.test.js 的 completions 断言移植）。
 */
class CompletionsTest {

    private val data = TestData.gameData
    private val pot = Crockpot(data)
    private val pool = data.ingredients.map { it.id }

    @Test
    fun `eachMultiset 枚举可重复组合的数量正确`() {
        var n = 0
        Completions.eachMultiset(listOf("a", "b", "c"), 2) { n++ }
        assertEquals(6, n) // C(3+1, 2)
    }

    @Test
    fun `eachMultiset 的组合都不计顺序且允许重复`() {
        val got = mutableListOf<List<String>>()
        Completions.eachMultiset(listOf("a", "b"), 2) { got += it }
        assertEquals(listOf(listOf("a", "a"), listOf("a", "b"), listOf("b", "b")), got)
    }

    @Test
    fun `三块肉补一格能做骨头汤且示例只补一样`() {
        val r = Completions.completions(pot, listOf("meat", "meat", "meat"), pool)
        assertEquals(pool.size, r.total)
        val bonestew = r.list.find { it.food.id == "bonestew" }
        assertTrue(bonestew != null && bonestew.example.size == 1)
        // 示例补法套回去必定能出（或参与随机）这道菜
        for (c in r.list) {
            val res = pot.cook(listOf("meat", "meat", "meat") + c.example)
            assertTrue(c.food.id, res.candidates.any { it.id == c.food.id })
        }
        assertFalse(r.list.any { it.food.id == "wetgoop" })
    }

    @Test
    fun `湿糊糊不进清单但单独计数`() {
        val r = Completions.completions(pot, listOf("meat", "meat", "meat"), pool)
        assertFalse(r.list.any { it.food.id == "wetgoop" })
        // 湿糊糊优先级最低：只有「什么都做不出」的补法才计进 goop
        assertTrue("goop=$r.goop", r.goop > 0)
        assertTrue("goop=$r.goop total=$r.total", r.goop < r.total)
    }

    @Test
    fun `补齐推演默认不含沃利菜开启后才有`() {
        val plain = Completions.completions(pot, listOf("refined_dust", "berries"), pool).list
        val warly = Completions.completions(
            pot, listOf("refined_dust", "berries"), pool, CookOptions(warly = true),
        ).list
        assertFalse(plain.any { it.food.warly })
        assertTrue(warly.any { it.food.id == "dustmeringue" })
    }

    @Test
    fun `满锅不做推演`() {
        val r = Completions.completions(pot, listOf("meat", "meat", "meat", "meat"), pool)
        assertEquals(0, r.total)
        assertTrue(r.list.isEmpty())
    }

    @Test
    fun `推演清单按补法数降序排序`() {
        val r = Completions.completions(pot, listOf("meat", "meat", "meat"), pool)
        val counts = r.list.map { it.count }
        assertEquals(counts.sortedDescending(), counts)
    }

    @Test
    fun `示例补法优先选新增食材种类少的`() {
        val r = Completions.completions(pot, listOf("meat", "meat", "meat"), pool)
        for (c in r.list) {
            // 示例补法只能是缺失格子数以内的量
            assertTrue(c.example.size <= 1)
            assertTrue(c.example.all { it in pool })
        }
    }
}
