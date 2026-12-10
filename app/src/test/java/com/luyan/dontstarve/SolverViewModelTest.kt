package com.luyan.dontstarve

import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.ui.solver.SolverViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 反查页 ViewModel：槽位交互 / 出锅判定派生 / 补齐推演 / 选择器（对照 web 版反查页行为）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SolverViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val data = TestData.gameData

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vm() = SolverViewModel(data, Crockpot(data), dispatcher)

    // ---------- 槽位 ----------

    @Test
    fun `空锅提示放满 4 格且无标签`() {
        val state = vm().state.value
        assertEquals(listOf<String?>(null, null, null, null), state.slots)
        assertEquals("放满 4 格食材，这里会告诉你出锅的是什么", state.partial?.emptyMessage)
        assertNull(state.full)
        assertTrue(state.tagSummaries.isEmpty())
    }

    @Test
    fun `选中格子放食材并自动跳到下一空位`() {
        val viewModel = vm()
        viewModel.putIngredient("meat")
        assertEquals("meat", viewModel.state.value.slots[0])
        assertEquals(1, viewModel.state.value.active)
        viewModel.putIngredient("ice")
        assertEquals("ice", viewModel.state.value.slots[1])
        assertEquals(2, viewModel.state.value.active)
    }

    @Test
    fun `点当前满格再按清空`() {
        val viewModel = vm()
        viewModel.putIngredient("meat") // 放进 0 号格，选中跳到 1
        // 首次点满格只是选中，不丢食材
        viewModel.onSlotClick(0)
        assertEquals("meat", viewModel.state.value.slots[0])
        // 选中后再点一次才清空
        viewModel.onSlotClick(0)
        assertNull(viewModel.state.value.slots[0])
    }

    @Test
    fun `点其他格子只切换选中不清空`() {
        val viewModel = vm()
        viewModel.putIngredient("meat")
        viewModel.onSlotClick(1)
        assertEquals("meat", viewModel.state.value.slots[0])
        assertEquals(1, viewModel.state.value.active)
    }

    @Test
    fun `锅满后原地替换`() {
        val viewModel = vm()
        listOf("meat", "ice", "berries", "honey").forEach { viewModel.putIngredient(it) }
        // 锅满时停在原处，再选替换当前格
        assertEquals(3, viewModel.state.value.active)
        viewModel.putIngredient("egg")
        assertEquals(listOf("meat", "ice", "berries", "egg"), viewModel.state.value.slots)
    }

    @Test
    fun `清空回到初始空锅`() {
        val viewModel = vm()
        listOf("meat", "ice", "berries", "honey").forEach { viewModel.putIngredient(it) }
        viewModel.clearSlots()
        assertEquals(listOf<String?>(null, null, null, null), viewModel.state.value.slots)
        assertNull(viewModel.state.value.full)
    }

    @Test
    fun `未知食材忽略不入锅`() {
        val viewModel = vm()
        viewModel.putIngredient("不存在的食材")
        assertTrue(viewModel.state.value.slots.all { it == null })
    }

    // ---------- 满锅结果 ----------

    @Test
    fun `满锅给出出锅结果与被压下候选`() {
        val viewModel = vm()
        listOf("meat", "meat", "meat", "ice").forEach { viewModel.putIngredient(it) }
        val full = viewModel.state.value.full!!
        assertEquals("bonestew", full.food.id)
        assertEquals("出锅", full.kicker)
        assertFalse(full.goopWarn)
        assertNull(viewModel.state.value.partial)
        // 肉丸条件也成立但优先级更低；湿糊糊兜底不算被压下
        assertEquals(listOf("meatballs"), full.lower.map { it.id })
        assertNull(full.warlyHint)
    }

    @Test
    fun `同优先级多解标记随机并给百分比`() {
        val viewModel = vm()
        listOf("berries", "egg", "egg", "egg").forEach { viewModel.putIngredient(it) }
        val full = viewModel.state.value.full!!
        assertEquals("可能出锅", full.kicker)
        assertEquals(2, full.randomWarnCount)
        assertEquals(setOf("jammypreserves", "justeggs"), full.candidates.map { it.food.id }.toSet())
        // 权重都是 1，各 50%
        assertEquals(listOf(50, 50), full.candidates.map { it.pct })
    }

    @Test
    fun `全不命中给湿糊糊警示`() {
        val viewModel = vm()
        listOf("ice", "ice", "ice", "ice").forEach { viewModel.putIngredient(it) }
        val full = viewModel.state.value.full!!
        assertEquals("wetgoop", full.food.id)
        assertTrue(full.goopWarn)
    }

    @Test
    fun `非沃利时提示换成沃利能做出专属菜`() {
        val viewModel = vm()
        listOf("monstermeat", "monstermeat", "monstermeat", "monstermeat").forEach {
            viewModel.putIngredient(it)
        }
        val plain = viewModel.state.value.full!!
        assertEquals("monsterlasagna", plain.food.id)
        assertEquals("换成沃利的便携烹饪锅，这锅会做出「怪物鞑靼」。", plain.warlyHint)
        // 开沃利后换成专属菜，提示消失
        viewModel.onWarly(true)
        val warly = viewModel.state.value.full!!
        assertEquals("monstertartare", warly.food.id)
        assertNull(warly.warlyHint)
    }

    @Test
    fun `标签汇总累加且负标签标红`() {
        val viewModel = vm()
        listOf("monstermeat", "monstermeat", "egg", "egg").forEach { viewModel.putIngredient(it) }
        val tags = viewModel.state.value.tagSummaries.associateBy { it.tag }
        assertEquals(2.0, tags.getValue("meat").value, 1e-9)
        assertTrue(tags.getValue("monster").negative)
        assertFalse(tags.getValue("meat").negative)
        // 值大者在前
        val values = viewModel.state.value.tagSummaries.map { it.value }
        assertEquals(values.sortedDescending(), values)
    }

    // ---------- 跨页联动 ----------

    @Test
    fun `把示例放进锅里填满槽位`() {
        val viewModel = vm()
        val food = data.foodById.getValue("meatballs")
        viewModel.loadIntoPot(food)
        assertEquals(food.examples, viewModel.state.value.slots)
        assertEquals(0, viewModel.state.value.active)
    }

    @Test
    fun `沃利菜的示例入锅自动开沃利`() {
        val viewModel = vm()
        assertFalse(viewModel.state.value.warly)
        viewModel.loadIntoPot(data.foodById.getValue("monstertartare"))
        assertTrue(viewModel.state.value.warly)
    }

    @Test
    fun `普通菜的示例入锅不改沃利开关`() {
        val viewModel = vm()
        viewModel.loadIntoPot(data.foodById.getValue("meatballs"))
        assertFalse(viewModel.state.value.warly)
    }

    // ---------- 补齐推演 ----------

    @Test
    fun `只放 1 样时提示再放 1 样`() {
        val viewModel = vm()
        viewModel.putIngredient("meat")
        val partial = viewModel.state.value.partial!!
        assertEquals("还差 3 格才能开火", partial.emptyMessage)
        assertEquals("再放 1 样，就能推演出补齐后所有可能做出的菜。", partial.note)
        assertTrue(partial.hints.isEmpty())
    }

    @Test
    fun `3 样时防抖 150ms 后推演出补法`() = runTest(dispatcher) {
        val viewModel = vm()
        listOf("meat", "meat", "meat").forEach { viewModel.putIngredient(it) }
        advanceTimeBy(SolverViewModel.HINT_DEBOUNCE_MS / 2)
        runCurrent()
        assertTrue(viewModel.state.value.computing)
        advanceUntilIdle()
        val state = viewModel.state.value
        assertFalse(state.computing)
        val partial = state.partial!!
        assertTrue(partial.hints.isNotEmpty())
        assertTrue(partial.foodCount >= partial.hints.size)
        assertTrue(partial.total > 0)
        val bonestew = partial.hints.first { it.food.id == "bonestew" }
        // 只差 1 格，示例补法也是 1 个
        assertEquals(1, bonestew.example.size)
        assertTrue(bonestew.adds.startsWith("补 "))
        assertTrue(bonestew.pct in 2..100)
    }

    @Test
    fun `补齐示例补进锅后成为满锅`() = runTest(dispatcher) {
        val viewModel = vm()
        listOf("meat", "meat", "meat").forEach { viewModel.putIngredient(it) }
        advanceUntilIdle()
        val bonestew = viewModel.state.value.partial!!.hints.first { it.food.id == "bonestew" }
        viewModel.fillWith(bonestew.example)
        val full = viewModel.state.value.full!!
        assertEquals("bonestew", full.food.id)
    }

    @Test
    fun `沃利开关影响推演结果`() = runTest(dispatcher) {
        val viewModel = vm()
        listOf("refined_dust", "berries").forEach { viewModel.putIngredient(it) }
        advanceUntilIdle()
        val plainIds = viewModel.state.value.partial!!.hints.map { it.food.id }
        assertFalse(plainIds.contains("dustmeringue"))
        viewModel.onWarly(true)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.partial!!.hints.any { it.food.id == "dustmeringue" })
    }

    @Test
    fun `换锅后防抖窗口内不展示过期推演`() = runTest(dispatcher) {
        val viewModel = vm()
        listOf("meat", "meat", "meat").forEach { viewModel.putIngredient(it) }
        advanceUntilIdle()
        assertTrue(viewModel.state.value.partial!!.hints.isNotEmpty())
        // 换掉一格：旧推演必须立刻作废，进入计算态而不是显示上一锅的结果
        viewModel.onSlotClick(0)
        viewModel.putIngredient("ice")
        val stale = viewModel.state.value
        assertTrue(stale.computing)
        assertTrue(stale.partial!!.hints.isEmpty())
        // 算完后是新锅的结果
        advanceUntilIdle()
        val fresh = viewModel.state.value
        assertFalse(fresh.computing)
        assertTrue(fresh.partial!!.hints.any { it.food.id == "bonestew" })
    }

    @Test
    fun `沃利开关切换后同样丢弃过期推演`() = runTest(dispatcher) {
        val viewModel = vm()
        listOf("refined_dust", "berries").forEach { viewModel.putIngredient(it) }
        advanceUntilIdle()
        viewModel.onWarly(true)
        assertTrue(viewModel.state.value.computing)
        assertTrue(viewModel.state.value.partial!!.hints.isEmpty())
        advanceUntilIdle()
        assertFalse(viewModel.state.value.computing)
        assertTrue(viewModel.state.value.partial!!.hints.any { it.food.id == "dustmeringue" })
    }

    // ---------- 选择器 ----------

    @Test
    fun `选择器标签筛选与再点取消`() {
        val viewModel = vm()
        val tag = viewModel.state.value.tagsInUse.first()
        viewModel.onPickerTag(tag)
        assertEquals(tag, viewModel.state.value.pickerTag)
        assertTrue(viewModel.state.value.pickerList.all { tag in it.tags })
        viewModel.onPickerTag(tag)
        assertNull(viewModel.state.value.pickerTag)
    }

    @Test
    fun `选择器搜索 120ms 防抖并按中文名匹配`() = runTest(dispatcher) {
        val viewModel = vm()
        val all = viewModel.state.value.pickerList.size
        viewModel.onPickerQuery("大肉")
        // 输入框即时值先变，列表还没过滤
        assertEquals("大肉", viewModel.state.value.pickerQuery)
        assertEquals(all, viewModel.state.value.pickerList.size)
        advanceTimeBy(SolverViewModel.QUERY_DEBOUNCE_MS / 2)
        runCurrent()
        assertEquals(all, viewModel.state.value.pickerList.size)
        advanceUntilIdle()
        assertEquals(listOf("meat"), viewModel.state.value.pickerList.map { it.id })
    }

    @Test
    fun `搜索词首尾空格忽略`() = runTest(dispatcher) {
        val viewModel = vm()
        viewModel.onPickerQuery(" 大肉 ")
        advanceUntilIdle()
        assertEquals(listOf("meat"), viewModel.state.value.pickerList.map { it.id })
    }

    @Test
    fun `选择器列表按中文名排序`() {
        val names = vm().state.value.pickerList.map { it.name }
        val sorted = names.sortedWith(java.text.Collator.getInstance(java.util.Locale.SIMPLIFIED_CHINESE))
        assertEquals(sorted, names)
    }
}
