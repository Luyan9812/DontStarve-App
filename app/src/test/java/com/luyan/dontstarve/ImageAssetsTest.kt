package com.luyan.dontstarve

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 图片完整性测试（对照 web 版 tests/images.test.js）：
 * 每道菜 / 每种食材都必须有对应的 {id}.png，缺图时 UI 只能退回首字占位徽章。
 */
class ImageAssetsTest {

    private val data = TestData.gameData
    private val imgDir = TestData.imgDir

    private val all: List<Pair<String, String>> =
        data.foods.map { "food" to it.id } + data.ingredients.map { "ingredient" to it.id }

    @Test
    fun `assets_img 目录存在`() {
        assertTrue("缺少 assets/img，先运行 node tools/export_data.mjs", imgDir.isDirectory)
    }

    @Test
    fun `每道菜和食材都有图标`() {
        val missing = all.filter { (_, id) ->
            val f = imgDir.resolve("$id.png")
            !f.isFile || f.length() == 0L
        }
        assertTrue("缺图：${missing.map { "${it.first}:${it.second}" }}", missing.isEmpty())
    }

    @Test
    fun `图标是合法 PNG`() {
        val magic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        val bad = all.map { imgDir.resolve("${it.second}.png") }
            .filter { it.isFile }
            .filter { !it.readBytes().copyOfRange(0, 4).contentEquals(magic) }
        assertArrayEquals("以下文件不是 PNG", emptyArray<String>(), bad.map { it.name }.toTypedArray())
    }

    @Test
    fun `状态小图标饱食理智生命就位`() {
        for (id in listOf("stat_hunger", "stat_sanity", "stat_health")) {
            val f = imgDir.resolve("$id.png")
            assertTrue("缺少 $id.png", f.isFile && f.length() > 0)
        }
    }
}
