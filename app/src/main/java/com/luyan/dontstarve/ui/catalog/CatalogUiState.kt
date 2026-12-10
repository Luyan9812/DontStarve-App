package com.luyan.dontstarve.ui.catalog

import androidx.compose.runtime.Immutable
import com.luyan.dontstarve.domain.model.Food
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
    val favOnly: Boolean = false,
    val type: String? = null,
    val warly: Boolean = false,
    val favs: Set<String> = emptySet(),
    val chips: List<CatalogFilter.TypeChip> = emptyList(),
    val list: List<Food> = emptyList(),
) {
    /** 「共 N 道收藏的菜」这类计数文案（对照 web 版 `共 N 道菜`） */
    val countLabel: String
        get() = if (favOnly) "共 ${list.size} 道收藏的菜" else "共 ${list.size} 道菜"
}
