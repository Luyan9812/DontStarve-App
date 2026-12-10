package com.luyan.dontstarve.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.solver.CatalogFilter

/** 搜索框测试锚点 */
const val TEST_TAG_SEARCH = "catalog_search"

/** 菜谱网格测试锚点（懒加载列表滚动定位用） */
const val TEST_TAG_GRID = "catalog_grid"

/** 网格表头 key（占满整行，跟随列表滚动） */
private const val KEY_MARK_FILTER = "header_mark_filter"
private const val KEY_TYPE_CHIPS = "header_type_chips"
private const val KEY_EMPTY = "empty"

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
 * 图鉴页：搜索（防抖交给 VM）固定在顶部，其余筛选压成两行并入网格表头，
 * 与菜谱卡片一起滚动，列表区可占满整屏。
 */
@Composable
fun CatalogScreen(
    state: CatalogUiState,
    onQueryInput: (String) -> Unit,
    onSort: (CatalogFilter.SortKey) -> Unit,
    onFavOnly: (Boolean) -> Unit,
    onType: (String?) -> Unit,
    onWarly: (Boolean) -> Unit,
    onToggleFav: (String) -> Unit,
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
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 320.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag(TEST_TAG_GRID),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = KEY_MARK_FILTER) {
                FavFilterRow(
                    favOnly = state.favOnly,
                    onFavOnly = onFavOnly,
                    countLabel = state.countLabel,
                    warly = state.warly,
                    onWarly = onWarly,
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = KEY_TYPE_CHIPS) {
                TypeChipRow(chips = state.chips, selected = state.type, onType = onType)
            }
            if (state.list.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = KEY_EMPTY) {
                    Text(
                        text = "没有符合条件的菜",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                items(state.list, key = { it.id }) { food ->
                    FoodCard(
                        food = food,
                        favs = state.favs,
                        ingredientName = ingredientName,
                        onClick = { onOpenDetail(food) },
                        onToggleFav = { onToggleFav(food.id) },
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SearchField(
            query = query,
            onQueryInput = onQueryInput,
            modifier = Modifier.weight(1f),
        )
        SortMenu(sort = sort, onSort = onSort)
    }
}

/** 搜索框视觉高度（比默认 OutlinedTextField 的 56dp 矮一截） */
private val SEARCH_FIELD_HEIGHT = 44.dp

/** 搜索框触控区高度（保持 48dp 可达性下限） */
private val SEARCH_HIT_HEIGHT = 48.dp

/** 紧凑搜索框：填充式圆角胶囊，聚焦时描边变主色 */
@Composable
private fun SearchField(
    query: String,
    onQueryInput: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor =
        if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    BasicTextField(
        value = query,
        onValueChange = onQueryInput,
        modifier = modifier
            .fillMaxWidth()
            .height(SEARCH_HIT_HEIGHT)
            .testTag(TEST_TAG_SEARCH),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        interactionSource = interactionSource,
        decorationBox = { inner ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SEARCH_FIELD_HEIGHT)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, borderColor, shape)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "搜菜名 / 食材 / 标签",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    }
                }
            }
        },
    )
}

@Composable
private fun SortMenu(sort: CatalogFilter.SortKey, onSort: (CatalogFilter.SortKey) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = SORT_LABELS.firstOrNull { it.first == sort }?.second ?: "优先级"
    // DropdownMenu 相对直接父布局定位：不套 Box 的话父布局是整行，菜单会跑到屏幕左边
    Box {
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
}

/** 收藏筛选 + 计数 + 沃利开关压成一行 */
@Composable
private fun FavFilterRow(
    favOnly: Boolean,
    onFavOnly: (Boolean) -> Unit,
    countLabel: String,
    warly: Boolean,
    onWarly: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            false to "全部",
            true to "收藏",
        ).forEach { (onlyFav, text) ->
            FilterChip(
                selected = favOnly == onlyFav,
                onClick = { onFavOnly(onlyFav) },
                label = { Text(text) },
            )
        }
        Text(
            text = countLabel,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("沃利", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = warly,
            onCheckedChange = onWarly,
            modifier = Modifier.semantics {
                contentDescription = "沃利专属菜谱开关"
            },
        )
    }
}

/** 类型 chips 单行横向滚动，窄屏不再折成多行吃掉半个屏幕 */
@Composable
private fun TypeChipRow(
    chips: List<CatalogFilter.TypeChip>,
    selected: String?,
    onType: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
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
