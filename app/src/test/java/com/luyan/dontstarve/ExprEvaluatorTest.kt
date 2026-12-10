package com.luyan.dontstarve

import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.domain.engine.ExprEvaluator
import com.luyan.dontstarve.domain.engine.ExprSimplifier
import com.luyan.dontstarve.domain.engine.LuaExprParser
import com.luyan.dontstarve.domain.model.CookOptions
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lua 语义求值器（web 侧直接 eval JS 判定式，这里是语义等价的显式实现）。
 */
class ExprEvaluatorTest {

    private val data = TestData.gameData
    private val ev = ExprEvaluator()
    private val cp = Crockpot(data)

    private fun match(lua: String, names: Map<String, Double> = emptyMap(), tags: Map<String, Double> = emptyMap()) =
        ev.matches(ExprSimplifier.simplify(LuaExprParser.parse(lua)), names, tags)

    @Test
    fun `真值语义 nil 与 false 为假数字含 0 为真`() {
        assertFalse(match("names.a"))
        assertTrue(match("names.a", names = mapOf("a" to 0.0))) // Lua：0 也是真
        assertTrue(match("names.a", names = mapOf("a" to 3.0)))
        assertFalse(match("false"))
        assertTrue(match("true"))
        assertTrue(match("not names.a"))
    }

    @Test
    fun `and or 返回操作数值支撑 or 零守卫参与运算`() {
        // (names.a or 0) >= 1：a 缺失时按 0 比较 → false；有 a=1 → true
        assertFalse(match("(names.a or 0) >= 1"))
        assertTrue(match("(names.a or 0) >= 1", names = mapOf("a" to 1.0)))
    }

    @Test
    fun `序比较遇 nil 返回 false 而不是崩溃`() {
        assertFalse(match("names.a >= 1"))
        assertFalse(match("tags.t <= 2"))
    }

    @Test
    fun `nil 相等语义两边都缺才算相等`() {
        assertTrue(match("names.a == names.b"))
        assertFalse(match("names.a == names.b", names = mapOf("a" to 1.0)))
    }

    @Test
    fun `六种比较与布尔相等逐个分支`() {
        // EQ / NE 覆盖 nil、数字、布尔、跨类型四类组合
        assertTrue(match("names.a == names.b"))
        assertTrue(match("1 == 1"))
        assertFalse(match("1 == 2"))
        assertTrue(match("true == true"))
        assertFalse(match("false == true"))
        assertFalse(match("true == 1"))
        assertTrue(match("1 ~= 2"))
        assertFalse(match("1 ~= 1"))
        assertTrue(match("names.a ~= 1"))
        // 序比较四种运算符，含右侧缺键按 false 处理
        assertTrue(match("2 > 1"))
        assertFalse(match("1 > 2"))
        assertTrue(match("1 < 2"))
        assertTrue(match("2 >= 2"))
        assertTrue(match("1 <= 2"))
        assertFalse(match("1 >= names.a"))
        assertFalse(match("1 <= tags.t"))
    }

    @Test
    fun `每道菜的判定式在自己的示例配方下都成立`() {
        for (f in data.foods) {
            val v = cp.ingredientValues(f.examples)
            val expr = ExprSimplifier.simplify(LuaExprParser.parse(f.lua))
            assertTrue("${f.id} 判定式在示例下不成立", ev.matches(expr, v.names, v.tags))
        }
    }

    @Test
    fun `任意槽位组合求值都不抛错`() {
        val ids = listOf("meat", "berries", "twigs", "ice", "monstermeat", "honey", "fish", "egg", "butter", "refined_dust")
        val exprs = data.foods.map { ExprSimplifier.simplify(LuaExprParser.parse(it.lua)) }
        // 枚举 4 个位置放 id 或空
        val slots = arrayOfNulls<String>(4)
        fun rec(i: Int) {
            if (i == 4) {
                val v = cp.ingredientValues(slots.toList())
                for (e in exprs) ev.matches(e, v.names, v.tags)
                return
            }
            slots[i] = null
            rec(i + 1)
            for (id in ids) {
                slots[i] = id
                rec(i + 1)
            }
        }
        rec(0)
    }

    @Test
    fun `沃利过滤与求值无关判定式只看槽位`() {
        val slots = listOf("monstermeat", "monstermeat", "monstermeat", "monstermeat")
        val v = cp.ingredientValues(slots)
        assertTrue(
            ev.matches(
                ExprSimplifier.simplify(LuaExprParser.parse(data.foodById.getValue("monstertartare").lua)),
                v.names, v.tags,
            ),
        )
        // 普通候选里没有 monstertartare（warly 过滤在 candidates 层）
        assertFalse(cp.candidates(slots, CookOptions()).any { it.id == "monstertartare" })
    }
}
