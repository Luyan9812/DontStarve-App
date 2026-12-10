package com.luyan.dontstarve.ui.catalog

import androidx.compose.runtime.Immutable
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.domain.solver.CatalogFilter

/**
 * 图鉴页状态。[query] 是输入框即时值，[appliedQuery] 是防抖后参与过滤的值，
 * 避免逐字过滤打断输入。
 */
@Immutable
data class CatalogUiState(
    val query: String = "",
    val appliedQuery: String = "",
    val sort: CatalogFilter.SortKey = CatalogFilter.SortKey.PRIORITY,
    val markFilter: CatalogFilter.MarkFilter = CatalogFilter.MarkFilter.ALL,
    val type: String? = null,
    val warly: Boolean = false,
    val marks: Marks = Marks(),
    val chips: List<CatalogFilter.TypeChip> = emptyList(),
    val list: List<Food> = emptyList(),
) {
    /** 「共 N 道收藏的菜」这类计数文案（对照 web 版 `共 N 道菜`） */
    val countLabel: String
        get() {
            val scope = when (markFilter) {
                CatalogFilter.MarkFilter.FAV -> "收藏的"
                CatalogFilter.MarkFilter.MADE -> "常做的"
                CatalogFilter.MarkFilter.ALL -> ""
            }
            return "共 ${list.size} 道" + scope + "菜"
        }
}
