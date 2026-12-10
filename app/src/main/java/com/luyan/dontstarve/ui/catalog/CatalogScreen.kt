package com.luyan.dontstarve.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.repo.MarkKind
import com.luyan.dontstarve.domain.solver.CatalogFilter

/** 排序项文案（对照 web 版 #sort 下拉） */
val SORT_LABELS = listOf(
    CatalogFilter.SortKey.PRIORITY to "优先级",
    CatalogFilter.SortKey.HUNGER to "饱食",
    CatalogFilter.SortKey.SANITY to "理智",
    CatalogFilter.SortKey.HEALTH to "生命",
    CatalogFilter.SortKey.PERISH to "保质期",
    CatalogFilter.SortKey.NAME to "名称",
)

/**
 * 图鉴页：搜索（防抖交给 VM）+ 排序 + 标记筛选 + 沃利开关 + 类型 chips + 自适应卡片网格。
 */
@Composable
fun CatalogScreen(
    state: CatalogUiState,
    onQueryInput: (String) -> Unit,
    onSort: (CatalogFilter.SortKey) -> Unit,
    onMarkFilter: (CatalogFilter.MarkFilter) -> Unit,
    onType: (String?) -> Unit,
    onWarly: (Boolean) -> Unit,
    onToggleMark: (MarkKind, String) -> Unit,
    onOpenDetail: (Food) -> Unit,
    ingredientName: (String) -> String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        SearchBar(
            query = state.query,
            onQueryInput = onQueryInput,
            sort = state.sort,
            onSort = onSort,
            warly = state.warly,
            onWarly = onWarly,
        )
        MarkFilterRow(markFilter = state.markFilter, onMarkFilter = onMarkFilter, countLabel = state.countLabel)
        TypeChipRow(chips = state.chips, selected = state.type, onType = onType)
        if (state.list.isEmpty()) {
            Text(
                text = "没有符合条件的菜",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.list, key = { it.id }) { food ->
                    FoodCard(
                        food = food,
                        marks = state.marks,
                        ingredientName = ingredientName,
                        onClick = { onOpenDetail(food) },
                        onToggleMark = { onToggleMark(it, food.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryInput: (String) -> Unit,
    sort: CatalogFilter.SortKey,
    onSort: (CatalogFilter.SortKey) -> Unit,
    warly: Boolean,
    onWarly: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryInput,
            modifier = Modifier.weight(1f),
            singleLine = true,
            label = { Text("搜菜名 / 食材 / 标签") },
        )
        SortMenu(sort = sort, onSort = onSort)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("沃利（便携锅）", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = warly,
            onCheckedChange = onWarly,
            modifier = Modifier.semantics {
                contentDescription = "沃利专属菜谱开关"
            },
        )
    }
}

@Composable
private fun SortMenu(sort: CatalogFilter.SortKey, onSort: (CatalogFilter.SortKey) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = SORT_LABELS.firstOrNull { it.first == sort }?.second ?: "优先级"
    TextButton(onClick = { expanded = true }) {
        Text("排序：$label")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        SORT_LABELS.forEach { (key, text) ->
            DropdownMenuItem(
                text = { Text(text) },
                trailingIcon = { if (key == sort) Text("✓") },
                onClick = {
                    onSort(key)
                    expanded = false
                },
            )
        }
    }
}

@Composable
private fun MarkFilterRow(
    markFilter: CatalogFilter.MarkFilter,
    onMarkFilter: (CatalogFilter.MarkFilter) -> Unit,
    countLabel: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            CatalogFilter.MarkFilter.ALL to "全部",
            CatalogFilter.MarkFilter.FAV to "收藏",
            CatalogFilter.MarkFilter.MADE to "常做",
        ).forEach { (key, text) ->
            FilterChip(
                selected = markFilter == key,
                onClick = { onMarkFilter(key) },
                label = { Text(text) },
            )
        }
        Text(
            text = countLabel,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypeChipRow(
    chips: List<CatalogFilter.TypeChip>,
    selected: String?,
    onType: (String?) -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { chip ->
            FilterChip(
                selected = selected == chip.key,
                onClick = { onType(chip.key) },
                label = { Text("${chip.label} ${chip.count}") },
            )
        }
    }
}
