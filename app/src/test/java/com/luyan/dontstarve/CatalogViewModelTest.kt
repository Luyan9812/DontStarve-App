package com.luyan.dontstarve

import com.luyan.dontstarve.domain.repo.FavoritesRepository
import com.luyan.dontstarve.domain.solver.CatalogFilter
import com.luyan.dontstarve.ui.catalog.CatalogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

/** 内存收藏仓库，替代 DataStore */
class FakeFavoritesRepository : FavoritesRepository {

    private val state = MutableStateFlow(emptySet<String>())

    override val favs: Flow<Set<String>> = state

    override suspend fun toggleFav(foodId: String) {
        state.value = if (foodId in state.value) state.value - foodId else state.value + foodId
    }
}

/**
 * 图鉴 ViewModel：筛选 / 排序 / 搜索防抖 / 标记持久化（对照 web 版 catalog 状态行为）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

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

    private fun vm(repo: FakeFavoritesRepository = FakeFavoritesRepository()) =
        CatalogViewModel(data, repo)

    @Test
    fun `初始状态按优先级列出非沃利菜`() {
        val state = vm().state.value
        assertEquals(CatalogFilter.SortKey.PRIORITY, state.sort)
        assertFalse(state.warly)
        assertTrue(state.list.isNotEmpty())
        assertTrue(state.list.none { it.warly })
        assertEquals(data.foods.count { !it.warly }, state.list.size)
    }

    @Test
    fun `搜索输入 120ms 防抖后才生效`() = runTest(dispatcher) {
        val viewModel = vm()
        viewModel.onQueryInput("肉丸")
        // 防抖窗口内 appliedQuery 还没更新
        advanceTimeBy(CatalogViewModel.QUERY_DEBOUNCE_MS / 2)
        runCurrent()
        assertEquals("", viewModel.state.value.appliedQuery)
        advanceUntilIdle()
        assertEquals("肉丸", viewModel.state.value.appliedQuery)
        assertTrue(viewModel.state.value.list.any { it.id == "meatballs" })
    }

    @Test
    fun `连续输入只按最终值过滤`() = runTest(dispatcher) {
        val viewModel = vm()
        viewModel.onQueryInput("肉")
        advanceTimeBy(10)
        runCurrent()
        viewModel.onQueryInput("肉丸")
        advanceUntilIdle()
        assertEquals("肉丸", viewModel.state.value.appliedQuery)
        // 输入框保留即时值
        assertEquals("肉丸", viewModel.state.value.query)
    }

    @Test
    fun `排序切换改变列表次序`() {
        val viewModel = vm()
        viewModel.onSort(CatalogFilter.SortKey.HUNGER)
        val keys = viewModel.state.value.list.map { it.hunger ?: 0.0 }
        assertEquals(keys.sortedDescending(), keys)
        assertEquals(CatalogFilter.SortKey.HUNGER, viewModel.state.value.sort)
    }

    @Test
    fun `沃利开关联动列表与类型 chip`() {
        val viewModel = vm()
        val plainCount = viewModel.state.value.list.size
        viewModel.onWarly(true)
        assertTrue(viewModel.state.value.list.size > plainCount)
        assertEquals(data.foods.size, viewModel.state.value.list.size)
        // chips 的「全部类型」计数跟沃利联动
        assertEquals(data.foods.size, viewModel.state.value.chips.first().count)
    }

    @Test
    fun `类型筛选与二次点击取消`() {
        val viewModel = vm()
        val chip = viewModel.state.value.chips[1]
        viewModel.onType(chip.key)
        assertEquals(chip.count, viewModel.state.value.list.size)
        viewModel.onType(chip.key)
        assertNull(viewModel.state.value.type)
    }

    @Test
    fun `沃利切换后失效的类型选中回落全部`() {
        val viewModel = vm()
        // ELEMENTAL（元素）只属于沃利菜 dustmeringue
        viewModel.onWarly(true)
        viewModel.onType("ELEMENTAL")
        assertEquals("ELEMENTAL", viewModel.state.value.type)
        assertEquals(1, viewModel.state.value.list.size)
        // 关沃利后该类型消失，选中回落
        viewModel.onWarly(false)
        assertNull(viewModel.state.value.type)
    }

    @Test
    fun `收藏筛选走 favs`() = runTest(dispatcher) {
        val repo = FakeFavoritesRepository()
        val viewModel = vm(repo)
        viewModel.toggleFav("meatballs")
        assertEquals(setOf("meatballs"), viewModel.state.value.favs)
        viewModel.onFavOnly(true)
        assertEquals(listOf("meatballs"), viewModel.state.value.list.map { it.id })
        // 再点取消
        viewModel.toggleFav("meatballs")
        assertTrue(viewModel.state.value.favs.isEmpty())
    }

    @Test
    fun `计数文案带上筛选范围`() {
        val viewModel = vm()
        assertEquals("共 ${viewModel.state.value.list.size} 道菜", viewModel.state.value.countLabel)
        viewModel.onFavOnly(true)
        assertEquals("共 0 道收藏的菜", viewModel.state.value.countLabel)
    }

    @Test
    fun `收藏写入仓库可读回`() = runTest(dispatcher) {
        val repo = FakeFavoritesRepository()
        val viewModel = vm(repo)
        viewModel.toggleFav("taffy")
        assertEquals(setOf("taffy"), repo.favs.first())
    }
}
