package com.luyan.dontstarve.ui.solver

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luyan.dontstarve.domain.format.Formats
import com.luyan.dontstarve.domain.model.Ingredient
import com.luyan.dontstarve.ui.components.ItemThumb
import com.luyan.dontstarve.ui.components.ThumbSize

/**
 * 2×2 锅格 + 清空 + 沃利开关（对照 web 版 renderSlots 与工具条）。
 * 点当前满格 = 清空；点其他格 = 选中，之后选的食材放进来。
 */
@Composable
fun SlotGrid(
    slots: List<String?>,
    active: Int,
    warly: Boolean,
    ingredientById: Map<String, Ingredient>,
    tagZh: Map<String, String>,
    onSlotClick: (Int) -> Unit,
    onClear: () -> Unit,
    onWarly: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("锅里放什么", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClear) { Text("清空") }
            Text("沃利", style = MaterialTheme.typography.bodySmall)
            Switch(
                checked = warly,
                onCheckedChange = onWarly,
                modifier = Modifier.semantics { contentDescription = "沃利专属菜谱开关" },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(2) { c ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(2) { r ->
                        val index = r * 2 + c
                        SlotCell(
                            id = slots[index],
                            index = index,
                            current = active == index,
                            ingredient = slots[index]?.let(ingredientById::get),
                            tagZh = tagZh,
                            onClick = { onSlotClick(index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotCell(
    id: String?,
    index: Int,
    current: Boolean,
    ingredient: Ingredient?,
    tagZh: Map<String, String>,
    onClick: () -> Unit,
) {
    val label = when {
        ingredient == null -> "第 ${index + 1} 格：空"
        current -> "第 ${index + 1} 格：${ingredient.name}，再按一次清空"
        else -> "第 ${index + 1} 格：${ingredient.name}"
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (ingredient == null) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surfaceVariant,
        border = if (current) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .semantics { contentDescription = label },
    ) {
        // 格内内容垂直/水平居中（原先贴顶，显得整体偏上）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (ingredient == null) {
                Text(
                    text = "+",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 22.sp,
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ItemThumb(id = id ?: ingredient.id, label = ingredient.name, size = ThumbSize.Md)
                    Text(
                        text = ingredient.name,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tagLine(ingredient.tags, tagZh),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** 「肉类 1 · 不可食用 1」（对照 web 版 tagLine） */
fun tagLine(tags: Map<String, Double>, tagZh: Map<String, String> = emptyMap()): String =
    tags.entries.joinToString(" · ") { (t, v) ->
        (tagZh[t] ?: t) + " " + Formats.fmtNum(v)
    }
