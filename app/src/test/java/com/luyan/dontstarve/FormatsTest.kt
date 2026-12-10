package com.luyan.dontstarve

import com.luyan.dontstarve.domain.format.Formats
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 格式化工具（对照 web 版 tests/logic.test.js 的格式化断言逐条移植）。
 */
class FormatsTest {

    @Test
    fun `保质期与永不腐坏`() {
        assertEquals("永不腐坏", Formats.perishText(null))
        assertEquals("10 天", Formats.perishText(10.0))
    }

    @Test
    fun `烹饪秒数四舍五入`() {
        assertEquals(20, Formats.cookSeconds(1.0))
        assertEquals(10, Formats.cookSeconds(0.5))
    }

    @Test
    fun `带符号数值 null 按 0 正数带加号`() {
        assertEquals("+5", Formats.signed(5.0))
        assertEquals("-3", Formats.signed(-3.0))
        assertEquals("0", Formats.signed(0.0))
        assertEquals("+9.38", Formats.signed(9.375))
        assertEquals("0", Formats.signed(null))
    }

    @Test
    fun `计数保持首次出现顺序`() {
        assertEquals(
            listOf("a" to 2, "b" to 1),
            Formats.countItems(listOf("a", "b", "a")),
        )
    }

    @Test
    fun `fmtNum 整数无小数点小数最多两位`() {
        assertEquals("3", Formats.fmtNum(3.0))
        assertEquals("3.5", Formats.fmtNum(3.5))
        assertEquals("3.14", Formats.fmtNum(3.14159))
        assertEquals("1.1", Formats.fmtNum(1.1000001))
        assertEquals("0.25", Formats.fmtNum(0.25))
    }
}
