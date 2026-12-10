package com.luyan.dontstarve

import com.luyan.dontstarve.domain.model.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 数据完整性测试（对照 web 版 tests/completeness.test.js）。
 * 差异说明：web 版断言 foodtype/foodtypeZh 非空，但数据里 batnosehat/sweettea/wetgoop
 * 的 foodtype 本就是 null —— 该断言是 web 的已知 bug，这里按「foodtype 为空时 foodtypeZh 为空串」修正。
 */
class DataIntegrityTest {

    private val data = TestData.gameData

    @Test
    fun `菜谱与食材数量与 meta 一致`() {
        assertEquals(81, data.foods.size)
        assertEquals(91, data.ingredients.size)
    }

    @Test
    fun `每道菜字段齐全`() {
        val num = { v: Double -> v.isFinite() }
        val bad = data.foods.filter { f ->
            f.id.isEmpty() || f.name.isEmpty() || f.en.isEmpty() || f.test.isEmpty() || f.lua.isEmpty() ||
                !num(f.priority) || !num(f.weight) || !num(f.sanity) || !num(f.cooktime) ||
                (f.health != null && !num(f.health)) ||
                (f.hunger != null && !num(f.hunger)) ||
                (f.perishDays != null && !num(f.perishDays)) ||
                (f.foodtype != null && f.foodtypeZh.isEmpty()) ||
                f.examples.isEmpty()
        }
        assertEquals("字段缺失的菜", emptyList<String>(), bad.map { it.id })
    }

    @Test
    fun `foodtype 为空的菜 foodtypeZh 必须为空串`() {
        val bad = data.foods.filter { it.foodtype == null && it.foodtypeZh.isNotEmpty() }
        assertEquals(emptyList<String>(), bad.map { it.id })
    }

    @Test
    fun `示例配方合法：1~4 格且都是存在的食材`() {
        val ings = data.ingredients.map { it.id }.toSet()
        val bad = mutableListOf<String>()
        for (f in data.foods) {
            if (f.examples.size !in 1..4) bad += "${f.id}（${f.examples.size} 格）"
            for (id in f.examples) {
                if (id !in ings) bad += "${f.id} -> $id（食材不存在）"
            }
        }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `test 字段可由 lua 经规范替换得到（防两份判定式漂移）`() {
        val bad = data.foods.filter { luaToJs(it.lua) != it.test }.map { it.id }
        assertEquals("test 与 lua 不一致的菜", emptyList<String>(), bad)
    }

    @Test
    fun `判定式引用的食材与标签都有中文名兜底`() {
        // 判定式里出现的 names.x / tags.x，UI 搜索与条件翻译都要能显示名字
        val refRegex = Regex("""(names|tags)\.(\w+)""")
        val problems = mutableListOf<String>()
        for (f in data.foods) {
            for (m in refRegex.findAll(f.lua)) {
                when (m.groupValues[1]) {
                    "names" -> if (data.ingredientName(m.groupValues[2]) == m.groupValues[2]) {
                        problems += "${f.id} -> names.${m.groupValues[2]}（无中文名）"
                    }
                    "tags" -> if (data.tagName(m.groupValues[2]) == m.groupValues[2]) {
                        problems += "${f.id} -> tags.${m.groupValues[2]}（无标签中文名）"
                    }
                }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `食材标签值都是正数（truthy 语义成立的前提）`() {
        // 引擎求值把「键存在 ⟺ 值 > 0 ⟺ 真」当作 Lua/JS 真值等价的前提
        val bad = data.ingredients.flatMap { ing ->
            ing.tags.filterValues { it <= 0.0 }.keys.map { "${ing.id}.$it" }
        }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `食材表与 meta ingredientTags 一致`() {
        for (ing in data.ingredients) {
            assertEquals(ing.id, ing.tags, data.ingredientTags[ing.id])
        }
    }

    private fun luaToJs(expr: String): String {
        var out = expr
        out = Regex("""\bnot\b""").replace(out, "!")
        out = Regex("""\band\b""").replace(out, "&&")
        out = Regex("""\bor\b""").replace(out, "||")
        out = out.replace("~=", "!==")
        out = Regex("""(?<![!<>=])==(?!=)""").replace(out, "===")
        out = Regex("""(?<!!)!=(?!=)""").replace(out, "!==")
        return out
    }
}
