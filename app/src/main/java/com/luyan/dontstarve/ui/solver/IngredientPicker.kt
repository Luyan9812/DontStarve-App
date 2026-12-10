package com.luyan.dontstarve.ui.solver

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.model.Ingredient
import com.luyan.dontstarve.ui.components.ItemThumb
import com.luyan.dontstarve.ui.components.ThumbSize

/**
 * 食材选择器：搜索 + 标签 chips（含「全部」）+ 中文排序列表
 * （对照 web 版 #picker 的搜索/标签筛选/点击入锅）。
 */

@Composable
fun PickerHeader(
    query: String,
    onQuery: (String) -> Unit,
    tagsInUse: List<String>,
    selectedTag: String?,
    onTag: (String?) -> Unit,
    tagZh: Map<String, String>,
    countLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("食材库", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("搜食材名 / 英文 / id") },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedTag == null,
                onClick = { onTag(null) },
                label = { Text("全部") },
            )
            tagsInUse.forEach { t ->
                FilterChip(
                    selected = selectedTag == t,
                    onClick = { onTag(t) },
                    label = { Text(tagZh[t] ?: t) },
                )
            }
        }
        Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 食材行：图标 + 名称 + 标签摘要，点击放入锅中当前格 */
@Composable
fun IngredientRow(
    ingredient: Ingredient,
    tagZh: Map<String, String>,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick(ingredient.id) },
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemThumb(id = ingredient.id, label = ingredient.name, size = ThumbSize.Sm)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = tagLine(ingredient.tags, tagZh),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = ingredient.en,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
