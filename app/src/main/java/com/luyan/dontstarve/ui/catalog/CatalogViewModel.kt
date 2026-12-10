package com.luyan.dontstarve.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.luyan.dontstarve.domain.model.GameData
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.domain.repo.MarksRepository
import com.luyan.dontstarve.domain.repo.MarkKind
import com.luyan.dontstarve.domain.solver.CatalogFilter
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 图鉴页编排：搜索（120ms 防抖）/ 排序 / 标记 / 类型 / 沃利开关。
 * 过滤排序全部走 domain 的 [CatalogFilter] 纯函数，VM 只做状态编排。
 */
@OptIn(FlowPreview::class)
class CatalogViewModel(
    private val data: GameData,
    private val marksRepo: MarksRepository,
) : ViewModel() {

    private data class Filters(
        val rawQuery: String = "",
        val query: String = "",
        val sort: CatalogFilter.SortKey = CatalogFilter.SortKey.PRIORITY,
        val markFilter: CatalogFilter.MarkFilter = CatalogFilter.MarkFilter.ALL,
        val type: String? = null,
        val warly: Boolean = false,
    )

    private val haystacks = CatalogFilter.buildHaystacks(data)
    private val filters = MutableStateFlow(Filters())
    private val marks: StateFlow<Marks> = marksRepo.marks
        .stateIn(viewModelScope, SharingStarted.Eagerly, Marks())

    val state: StateFlow<CatalogUiState> = combine(filters, marks, ::buildState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CatalogUiState())

    init {
        // 输入防抖 120ms（与 web 版一致），不打断逐字输入
        viewModelScope.launch {
            filters
                .map { it.rawQuery }
                .distinctUntilChanged()
                .debounce(QUERY_DEBOUNCE_MS)
                .collect { q -> filters.update { it.copy(query = q) } }
        }
    }

    fun onQueryInput(value: String) {
        filters.update { it.copy(rawQuery = value) }
    }

    fun onSort(sort: CatalogFilter.SortKey) {
        filters.update { it.copy(sort = sort) }
    }

    fun onMarkFilter(filter: CatalogFilter.MarkFilter) {
        filters.update { it.copy(markFilter = filter) }
    }

    /** 点类型 chip；再点同一项回到「全部类型」 */
    fun onType(type: String?) {
        filters.update { it.copy(type = if (it.type == type) null else type) }
    }

    fun onWarly(enabled: Boolean) {
        filters.update { it.copy(warly = enabled) }
    }

    fun toggleMark(kind: MarkKind, foodId: String) {
        viewModelScope.launch { marksRepo.toggleMark(kind, foodId) }
    }

    private fun buildState(f: Filters, m: Marks): CatalogUiState {
        val chips = CatalogFilter.typeChips(data.foods, f.warly)
        // 沃利开关切换后选中类型可能失效，回落「全部」
        val type = f.type?.takeIf { CatalogFilter.isTypeValid(data.foods, f.warly, it) }
        val list = CatalogFilter.visibleFoods(
            foods = data.foods,
            haystacks = haystacks,
            query = f.query,
            sort = f.sort,
            markFilter = f.markFilter,
            type = type,
            warly = f.warly,
            marks = m,
        )
        return CatalogUiState(
            query = f.rawQuery,
            appliedQuery = f.query,
            sort = f.sort,
            markFilter = f.markFilter,
            type = type,
            warly = f.warly,
            marks = m,
            chips = chips,
            list = list,
        )
    }

    companion object {
        const val QUERY_DEBOUNCE_MS = 120L

        fun factory(data: GameData, marksRepo: MarksRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CatalogViewModel(data, marksRepo) }
        }
    }
}
