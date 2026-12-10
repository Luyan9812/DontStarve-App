package com.luyan.dontstarve

import com.luyan.dontstarve.domain.engine.Expr
import com.luyan.dontstarve.domain.engine.ExprParseException
import com.luyan.dontstarve.domain.engine.ExprSimplifier
import com.luyan.dontstarve.domain.engine.LuaExprParser
import com.luyan.dontstarve.domain.engine.RefKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lua 判定式解析（对照 web 版 tests/logic.test.js 的解析器断言移植）。
 */
class LuaExprParserTest {

    private fun parse(src: String): Expr = LuaExprParser.parse(src)

    // ---------- 结构 ----------

    @Test
    fun `优先级 or 最低然后 and 然后比较然后加法`() {
        // (a or b) and c == 2 + 3
        val e = parse("names.a or names.b and tags.c == 2 + 3")
        assertTrue(e is Expr.Or)
        val or = e as Expr.Or
        assertEquals(2, or.items.size)
        assertTrue(or.items[0] is Expr.Ref)
        val and = or.items[1] as Expr.And
        val cmp = and.items[1] as Expr.Cmp
        assertTrue(cmp.l is Expr.Ref)
        assertTrue(cmp.r is Expr.Sum)
    }

    @Test
    fun `减号与不等号不能误吞`() {
        // ~= 是不等比较，两侧单独成元
        val e = parse("tags.x ~= 2") as Expr.Cmp
        assertEquals(com.luyan.dontstarve.domain.engine.CmpOp.NE, e.op)
    }

    @Test
    fun `小数与点号引用`() {
        val e = parse("names.berries >= 1.5") as Expr.Cmp
        assertEquals(1.5, (e.r as Expr.Num).v, 0.0)
        assertEquals("berries", (e.l as Expr.Ref).key)
    }

    @Test
    fun `括号改变结合`() {
        val e = parse("(names.a or names.b) and tags.c") as Expr.And
        assertTrue(e.items[0] is Expr.Or)
    }

    @Test
    fun `true false 字面量`() {
        assertTrue((parse("true") as Expr.BoolLit).v)
        assertTrue(!(parse("false") as Expr.BoolLit).v)
    }

    // ---------- 非法输入必须抛错（web: 断言错误消息含关键词） ----------

    @Test
    fun `结尾悬空操作数报意外结束`() {
        val ex = assertThrows(ExprParseException::class.java) { parse("names.a and") }
        assertTrue(ex.message ?: "", ex.message.orEmpty().contains("意外结束"))
    }

    @Test
    fun `未知符号报无法解析`() {
        val ex = assertThrows(ExprParseException::class.java) { parse("names.a $ 2") }
        assertTrue(ex.message ?: "", ex.message.orEmpty().contains("无法解析"))
    }

    @Test
    fun `整体非法字符也报无法解析`() {
        val ex = assertThrows(ExprParseException::class.java) { parse("@") }
        assertTrue(ex.message ?: "", ex.message.orEmpty().contains("无法解析"))
    }

    @Test
    fun `未知记号原样报出来`() {
        val ex = assertThrows(ExprParseException::class.java) { parse("foo.bar") }
        assertTrue(ex.message ?: "", ex.message.orEmpty().contains("未知记号"))
    }

    @Test
    fun `括号不配对报期望`() {
        val ex = assertThrows(ExprParseException::class.java) { parse("(names.a") }
        assertTrue(ex.message ?: "", ex.message.orEmpty().contains("期望"))
    }

    // ---------- simplify：nil 守卫合并 ----------

    @Test
    fun `or 零守卫被剥掉`() {
        val e = ExprSimplifier.simplify(parse("(tags.x or 0) >= 2"))
        assertTrue(e is Expr.Cmp)
        val cmp = e as Expr.Cmp
        assertTrue(cmp.l is Expr.Ref)
        assertTrue(cmp.l is Expr.Ref && (cmp.l as Expr.Ref).kind == RefKind.TAGS)
    }

    @Test
    fun `and 里的裸引用守卫与比较项去重`() {
        // tags.x and tags.x >= 2 → tags.x >= 2
        val e = ExprSimplifier.simplify(parse("tags.x and tags.x >= 2"))
        assertTrue(e is Expr.Cmp)
    }

    @Test
    fun `不同键或不同表的引用不算同一个守卫`() {
        // names.a 和 tags.a 不同表，守卫不删；names.a 和 tags.x >= 2 更是两回事
        val e = ExprSimplifier.simplify(parse("names.a and tags.a >= 2"))
        assertTrue(e is Expr.And && e.items.size == 2)
    }

    // ---------- 全量数据回归 ----------

    @Test
    fun `81 条判定式都能解析并且简化后语义节点类型合法`() {
        val data = TestData.gameData
        for (f in data.foods) {
            val e = ExprSimplifier.simplify(LuaExprParser.parse(f.lua))
            fun walk(x: Expr) {
                when (x) {
                    is Expr.And -> x.items.forEach(::walk)
                    is Expr.Or -> x.items.forEach(::walk)
                    is Expr.Not -> walk(x.x)
                    is Expr.Cmp -> {
                        walk(x.l); walk(x.r)
                    }
                    is Expr.Sum -> x.items.forEach(::walk)
                    is Expr.Ref, is Expr.Num, is Expr.BoolLit -> Unit
                }
            }
            walk(e)
        }
    }
}
