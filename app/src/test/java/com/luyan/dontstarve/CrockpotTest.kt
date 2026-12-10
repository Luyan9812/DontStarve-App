package com.luyan.dontstarve

import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.domain.model.CookOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 烹饪判定引擎测试（对照 web 版 tests/engine.test.js 逐条移植，是引擎的行为规格）。
 */
class CrockpotTest {

    private val data = TestData.gameData
    private val cp = Crockpot(data)

    private fun result(slots: List<String?>) = cp.cook(slots).result

    private fun food(id: String) = data.foodById.getValue(id)

    // ---------- 数据相关（引擎视角） ----------

    @Test
    fun `通过 local 表定义的食材也已展开`() {
        for (id in listOf("carrot", "corn", "pumpkin", "onion", "red_cap", "pomegranate", "dragonfruit")) {
            assertTrue("$id 缺失", data.ingredientTags.containsKey(id))
        }
        assertEquals(1.0, data.ingredientTags.getValue("carrot").getValue("veggie"), 0.0)
        assertEquals(0.5, data.ingredientTags.getValue("red_cap").getValue("veggie"), 0.0)
    }

    @Test
    fun `每道菜都有判定式中文名优先级`() {
        for (f in data.foods) {
            assertTrue("${f.id} 缺判定式", f.test.isNotEmpty() && f.lua.isNotEmpty())
            assertTrue("${f.id} 缺中文名", f.name.isNotEmpty() && f.name != f.id)
            assertTrue("${f.id} 优先级不是数字", f.priority.isFinite())
        }
    }

    @Test
    fun `每道菜的 Lua 判定式都能解析`() {
        for (f in data.foods) {
            com.luyan.dontstarve.domain.engine.LuaExprParser.parse(f.lua)
        }
    }

    // ---------- 经典配方回归 ----------

    @Test
    fun `肉乘 4 做出炖肉骨`() {
        assertEquals("bonestew", result(listOf("meat", "meat", "meat", "meat"))?.id)
    }

    @Test
    fun `1 肉加 3 浆果做出肉丸`() {
        assertEquals("meatballs", result(listOf("meat", "berries", "berries", "berries"))?.id)
    }

    @Test
    fun `3 蜂蜜加 1 浆果做出太妃糖`() {
        assertEquals("taffy", result(listOf("honey", "honey", "honey", "berries"))?.id)
    }

    @Test
    fun `1 蜂蜜加 3 肉做出蜂蜜火腿`() {
        assertEquals("honeyham", result(listOf("honey", "meat", "meat", "meat"))?.id)
    }

    @Test
    fun `鱼加树枝在 inedible 上限内做出炸鱼排`() {
        assertEquals("fishsticks", result(listOf("fish", "twigs", "berries", "berries"))?.id)
    }

    @Test
    fun `鱼加 2 树枝因 inedible 超限判定失败退回湿糊糊`() {
        assertEquals("wetgoop", result(listOf("fish", "fish", "twigs", "twigs"))?.id)
    }

    @Test
    fun `怪物肉乘 4 普通角色做怪物千层饼沃利做怪物鞑靼`() {
        val slots = listOf("monstermeat", "monstermeat", "monstermeat", "monstermeat")
        assertEquals("monsterlasagna", cp.cook(slots).result?.id)
        assertEquals("monstertartare", cp.cook(slots, CookOptions(warly = true)).result?.id)
    }

    @Test
    fun `沃利专属菜默认不出现在普通角色的候选里`() {
        val ids = cp.candidates(listOf("twigs", "twigs", "twigs", "twigs")).map { it.id }
        assertFalse(ids.contains("monstertartare"))
        // 骨汤：2 骨头 + 1 洋葱 + 任意
        val slots = listOf("boneshard", "boneshard", "onion", "meat")
        assertEquals("bonesoup", cp.cook(slots, CookOptions(warly = true)).result?.id)
        assertFalse(cp.candidates(slots).any { it.id == "bonesoup" })
    }

    @Test
    fun `树枝乘 4 做出牛饲料`() {
        assertEquals("beefalofeed", result(listOf("twigs", "twigs", "twigs", "twigs"))?.id)
    }

    @Test
    fun `真的没有配方时才退回湿糊糊`() {
        assertEquals("wetgoop", result(listOf("ice", "ice", "ice", "ice"))?.id)
    }

    // ---------- 边界行为 ----------

    @Test
    fun `湿糊糊恒成立因此永远至少有一个候选`() {
        assertTrue(cp.cook(listOf("berries")).candidates.isNotEmpty())
    }

    @Test
    fun `不足 4 格时可给出部分结果`() {
        assertEquals("meatballs", result(listOf("meat"))?.id)
    }

    @Test
    fun `未知食材被忽略不抛错`() {
        val r = cp.cook(listOf("不存在的食材", "meat", null, null))
        assertEquals("meatballs", r.result?.id)
    }

    @Test
    fun `空锅返回空结果而不是湿糊糊`() {
        assertNull(cp.cook(emptyList()).result)
        assertNull(cp.cook(listOf(null, null, null, null)).result)
    }

    @Test
    fun `小数标签可累加到阈值`() {
        val v = cp.ingredientValues(listOf("smallmeat", "smallmeat", "smallmeat", "smallmeat"))
        assertEquals(2.0, v.tags.getValue("meat"), 0.0)
        assertEquals("meatballs", result(listOf("smallmeat", "smallmeat", "smallmeat", "smallmeat"))?.id)
    }

    @Test
    fun `同优先级多解时标记 random 且返回全部候选`() {
        val r = cp.cook(listOf("meat", "berries", "berries", "berries"))
        assertFalse(r.random)
        assertTrue(r.candidates.all { it.priority == r.result?.priority })
        val w = cp.cook(listOf("fish", "fish", "twigs", "twigs"))
        assertTrue(w.candidates.size >= 1)
    }

    @Test
    fun `熟肉别名映射生效`() {
        val a = cp.ingredientValues(listOf("cookedmeat"))
        assertEquals(1.0, a.names.getValue("meat_cooked"), 0.0)
        assertFalse(a.names.containsKey("cookedmeat"))
    }

    @Test
    fun `标签累加与游戏 GetIngredientValues 一致`() {
        val v = cp.ingredientValues(listOf("meat", "meat", "berries"))
        assertEquals(2.0, v.names.getValue("meat"), 0.0)
        assertEquals(1.0, v.names.getValue("berries"), 0.0)
        assertEquals(2.0, v.tags.getValue("meat"), 0.0)
        assertEquals(0.5, v.tags.getValue("fruit"), 0.0) // 1 个浆果 = 0.5 fruit
    }

    // ---------- 数值与保质期 ----------

    @Test
    fun `数值字段已换算`() {
        val mb = food("meatballs")
        assertEquals(62.5, mb.hunger!!, 0.0)
        assertEquals(3.0, mb.health!!, 0.0)
        assertEquals(5.0, mb.sanity, 0.0)
    }

    @Test
    fun `保质期换算成游戏天数永不腐坏统一为 null`() {
        assertEquals(10.0, food("meatballs").perishDays!!, 0.0) // PERISH_MED
        assertEquals(15.0, food("trailmix").perishDays!!, 0.0) // PERISH_SLOW
        assertNull(food("jellybean").perishDays) // perishtime = nil
        assertNull(food("powcake").perishDays) // perishtime = 9000000（永不腐坏）
        for (f in data.foods) {
            assertTrue("${f.id} 保质期异常", f.perishDays == null || f.perishDays > 0)
        }
    }

    // ---------- 示例配方全量回归 ----------

    @Test
    fun `每道菜的示例配方都能稳定做出这道菜`() {
        for (f in data.foods) {
            val r = cp.cook(f.examples, CookOptions(warly = f.warly))
            assertTrue("${f.id} 示例无结果", r.result != null)
            assertEquals("${f.id} 的示例实际做出 ${r.result?.id}", f.id, r.result?.id)
            assertFalse("${f.id} 的示例存在随机解", r.random)
        }
    }

    @Test
    fun `示例配方都是 4 格且食材合法`() {
        for (f in data.foods) {
            assertEquals("${f.id} 示例不是 4 格", 4, f.examples.size)
            for (id in f.examples) {
                assertTrue("${f.id} 示例含未知食材 $id", data.ingredientTags.containsKey(id))
            }
        }
    }

    // ---------- 海鱼 ----------

    @Test
    fun `海鱼以 _inv 后缀进锅`() {
        val sea = data.ingredients.filter { Regex("""^oceanfish_\w+_inv$""").matches(it.id) }
        assertEquals(18, sea.size)
        for (i in sea) {
            assertFalse("${i.id} 不应能烤", i.cookable)
            assertFalse("${i.id} 不应能晒", i.dryable)
            assertTrue("${i.id} 缺中文名", i.name != i.id)
        }
        val t = data.ingredientTags
        assertEquals(mapOf("meat" to 0.5, "fish" to 0.5), t.getValue("oceanfish_small_1_inv"))
        assertEquals(mapOf("meat" to 1.0, "fish" to 1.0), t.getValue("oceanfish_medium_1_inv"))
        assertEquals(mapOf("meat" to 1.0, "fish" to 1.0, "frozen" to 1.0), t.getValue("oceanfish_medium_8_inv"))
        // 爆米花鱼 / 玉米鳕鱼是蔬菜，不算鱼
        assertEquals(mapOf("veggie" to 1.0), t.getValue("oceanfish_small_5_inv"))
        assertEquals(mapOf("veggie" to 1.0), t.getValue("oceanfish_medium_5_inv"))
    }

    @Test
    fun `玉米鳕鱼可以代替玉米做鱼肉卷中型海鱼可做炸鱼排`() {
        assertEquals("fishtacos", result(listOf("oceanfish_medium_5_inv", "fish", "twigs", "twigs"))?.id)
        assertEquals("fishsticks", result(listOf("oceanfish_medium_1_inv", "twigs", "berries", "berries"))?.id)
    }

    // ---------- CURATED 日常配方 ----------

    @Test
    fun `常用菜用的是日常做法而不是最便宜组合`() {
        // 重新生成数据时必须原样保留，否则玩家看到的就是 drumstick×4 这类没人会放的东西
        val expect = mapOf(
            "meatballs" to listOf("meat", "ice", "ice", "ice"),
            "dragonpie" to listOf("dragonfruit", "twigs", "twigs", "twigs"),
            "honeyham" to listOf("honey", "meat", "meat", "berries"),
            "baconeggs" to listOf("egg", "egg", "meat", "smallmeat"),
            "perogies" to listOf("egg", "meat", "carrot", "berries"),
            "taffy" to listOf("honey", "honey", "honey", "berries"),
            "turkeydinner" to listOf("drumstick", "drumstick", "meat", "berries"),
            "fishsticks" to listOf("fish", "twigs", "berries", "berries"),
            "jammypreserves" to listOf("berries", "berries", "berries", "berries"),
        )
        for ((id, combo) in expect) {
            assertEquals("${id} 的示例配方被改动了", combo, food(id).examples)
        }
    }

    // ---------- 防御性分支（真实数据到不了，合成数据验证） ----------

    @Test
    fun `判定式缺失的菜构造期就抛错`() {
        val bad = data.copy(foods = data.foods.map { if (it.id == "meatballs") it.copy(test = "") else it })
        val ex = assertThrows(IllegalArgumentException::class.java) { Crockpot(bad) }
        assertTrue(ex.message.orEmpty().contains("meatballs"))
    }

    @Test
    fun `没有兜底菜时判定不中返回 null`() {
        // 去掉湿糊糊兜底：4 块冰（真实数据里只出湿糊糊）什么也做不出来
        val noGoop = data.copy(foods = data.foods.filter { it.id != "wetgoop" })
        val r = Crockpot(noGoop).cook(listOf("ice", "ice", "ice", "ice"))
        assertNull(r.result)
        assertTrue(r.candidates.isEmpty())
    }
}
