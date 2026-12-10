package com.luyan.dontstarve

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [com.luyan.dontstarve.domain.model.GameData] 名称查找的三级回退：
 * 食材表 → 兜底字典 → 原样返回（判定式引用了不在食材表的名字时不能崩）。
 */
class GameDataTest {

    private val data = TestData.gameData

    @Test
    fun `食材表里有的用食材中文名`() {
        assertEquals(data.ingredientById.getValue("meat").name, data.ingredientName("meat"))
    }

    @Test
    fun `食材表没有但有兜底字典的用兜底名`() {
        val id = data.ingredientZh.keys.first { it !in data.ingredientById }
        assertEquals(data.ingredientZh.getValue(id), data.ingredientName(id))
    }

    @Test
    fun `两边都没有的原样返回 id`() {
        assertEquals("不存在的食材id", data.ingredientName("不存在的食材id"))
    }

    @Test
    fun `标签名未知时原样返回`() {
        val known = data.tagZh.keys.first()
        assertEquals(data.tagZh.getValue(known), data.tagName(known))
        assertEquals("未知标签", data.tagName("未知标签"))
    }
}
