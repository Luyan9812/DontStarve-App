package com.luyan.dontstarve.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.repo.MarkKind
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.ui.theme.Gold
import com.luyan.dontstarve.ui.theme.Moss

/**
 * 收藏 / 常做两个标记按钮（对照 web 版 markButton）。
 * 图标固定「★ / ✓」，选中态用颜色与 aria 语义区分。
 */
@Composable
fun MarkButtons(
    food: Food,
    marks: Marks,
    onToggle: (MarkKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MarkButton(kind = MarkKind.FAV, food = food, marks = marks, onToggle = onToggle)
        MarkButton(kind = MarkKind.MADE, food = food, marks = marks, onToggle = onToggle)
    }
}

@Composable
private fun MarkButton(
    kind: MarkKind,
    food: Food,
    marks: Marks,
    onToggle: (MarkKind) -> Unit,
) {
    val on = marks.contains(kind, food.id)
    val label = when (kind) {
        MarkKind.FAV -> if (on) "取消收藏" else "收藏"
        MarkKind.MADE -> if (on) "取消「常做」" else "标为常做"
    }
    val icon = if (kind == MarkKind.FAV) "★" else "✓"
    val tint = when {
        !on -> MaterialTheme.colorScheme.onSurfaceVariant
        kind == MarkKind.FAV -> Gold
        else -> Moss
    }
    FilledTonalIconButton(
        onClick = { onToggle(kind) },
        modifier = Modifier
            .size(36.dp)
            .semantics { contentDescription = "$label：${food.name}" },
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = tint,
        ),
    ) {
        Text(icon, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
