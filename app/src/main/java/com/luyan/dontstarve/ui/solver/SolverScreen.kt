package com.luyan.dontstarve.ui.solver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.Ingredient

/**
 * 反查页（对照 web 版 #solver）：锅格 → 标签汇总 → 结果区 → 食材选择器，整页单列滚动。
 */
@Composable
fun SolverScreen(
    state: SolverUiState,
    ingredientById: Map<String, Ingredient>,
    tagZh: Map<String, String>,
    onSlotClick: (Int) -> Unit,
    onClear: () -> Unit,
    onWarly: (Boolean) -> Unit,
    onPickerQuery: (String) -> Unit,
    onPickerTag: (String?) -> Unit,
    onPutIngredient: (String) -> Unit,
    onFillWith: (List<String>) -> Unit,
    onOpenDetail: (Food) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "slots") {
            SlotGrid(
                slots = state.slots,
                active = state.active,
                warly = state.warly,
                ingredientById = ingredientById,
                tagZh = tagZh,
                onSlotClick = onSlotClick,
                onClear = onClear,
                onWarly = onWarly,
            )
        }
        item(key = "tags") {
            TagSummaryRow(summaries = state.tagSummaries)
        }
        item(key = "result") {
            ResultPanel(
                full = state.full,
                partial = state.partial,
                computing = state.computing,
                onOpenDetail = onOpenDetail,
                onFillWith = onFillWith,
            )
            Spacer(Modifier.height(4.dp))
            HorizontalDivider()
        }
        item(key = "picker") {
            PickerHeader(
                query = state.pickerQuery,
                onQuery = onPickerQuery,
                tagsInUse = state.tagsInUse,
                selectedTag = state.pickerTag,
                onTag = onPickerTag,
                tagZh = tagZh,
                countLabel = "共 ${state.pickerList.size} 样",
            )
        }
        if (state.pickerList.isEmpty()) {
            item(key = "picker-empty") {
                Text(
                    text = "没有匹配的食材。",
                    modifier = Modifier.padding(vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(state.pickerList, key = { it.id }) { ing ->
                IngredientRow(
                    ingredient = ing,
                    tagZh = tagZh,
                    onClick = onPutIngredient,
                )
            }
        }
    }
}
