package com.luyan.dontstarve

import com.luyan.dontstarve.domain.engine.Condition
import com.luyan.dontstarve.domain.engine.ConditionDescriber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 判定式中文翻译（对照 web 版 tests/logic.test.js 逐条移植）。
 * web 侧用 `meta.ingredientZh`，这里用 GameData.ingredientName（同源中文名）。
 */
class ConditionDescriberTest {

    private val data = TestData.gameData
    private val describer = ConditionDescriber(data::ingredientName, data::tagName)

    private fun texts(id: String): List<String> =
        describer.describe(data.foodById.getValue(id).lua).map { it.kind.name.lowercase() + ":" + it.text }

    @Test
    fun `全部 81 条判定式都能翻译成条件清单且无残留`() {
        for (f in data.foods) {
            val conds = describer.describe(f.lua)
            assertTrue("${f.id} 翻译为空", conds.isNotEmpty())
            for (c in conds) {
                assertTrue(f.id, c.kind == Condition.Kind.NEED || c.kind == Condition.Kind.AVOID)
                assertFalse("${f.id} 翻译残留：${c.text}", c.text.contains('?'))
                assertFalse("${f.id} 翻译残留：${c.text}", c.text.contains("names."))
                assertFalse("${f.id} 翻译残留：${c.text}", c.text.contains("tags."))
            }
        }
    }

    @Test
    fun `nil 守卫被合并只剩一条比较`() {
        assertEquals(listOf("need:蛋类值 ≥ 3"), texts("justeggs"))
    }

    @Test
    fun `not 标签被识别为会导致失败`() {
        assertEquals(listOf("need:含有肉类", "avoid:不能有不可食用"), texts("meatballs"))
    }

    @Test
    fun `上限条件归为失败项并合并成一条`() {
        assertTrue(texts("kabobs").contains("avoid:怪物肉值不超过 1"))
        assertTrue(texts("honeynuggets").contains("avoid:肉类值不超过 1.5"))
    }

    @Test
    fun `生熟二选一合计计数与恰好计数`() {
        assertTrue(texts("dragonpie")[0].startsWith("need:火龙果 / 熟火龙果"))
        assertTrue(texts("leafloaf")[0].contains("合计至少 2 个"))
        assertTrue(texts("nightmarepie").contains("need:噩梦燃料 恰好 2 个"))
        assertTrue(texts("mashedpotatoes")[0].contains("土豆 / 熟土豆 合计至少 2 个"))
    }

    @Test
    fun `湿糊糊的 true 判定式给出兜底说明`() {
        assertTrue(texts("wetgoop")[0].contains("兜底"))
    }

    @Test
    fun `食用效果文案覆盖 12 道特殊菜`() {
        val expected = setOf(
            "jellybean", "voltgoatjelly", "glowberrymousse", "frogfishbowl",
            "shroomcake", "nightmarepie", "sweettea", "shroombait",
            "batnosehat", "dustmeringue", "beefalotreat", "beefalofeed",
        )
        for (id in expected) {
            val text = com.luyan.dontstarve.domain.model.FoodEffects.textFor(id)
            assertTrue("$id 缺食用效果", !text.isNullOrEmpty() && text.endsWith("。"))
            assertTrue("$id 不在菜谱表里", data.foodById.containsKey(id))
        }
        // 其他菜没有特殊食用效果
        for (f in data.foods) {
            if (f.id !in expected) {
                assertEquals("${f.id} 不该有食用效果", null, com.luyan.dontstarve.domain.model.FoodEffects.textFor(f.id))
            }
        }
    }

    @Test
    fun `条件清单 kind 顺序符合 web 的 clause 优先级`() {
        // meatballs：先 need 后 avoid
        val kinds = describer.describe(data.foodById.getValue("meatballs").lua).map { it.kind }
        assertEquals(listOf(Condition.Kind.NEED, Condition.Kind.AVOID), kinds)
    }
}
