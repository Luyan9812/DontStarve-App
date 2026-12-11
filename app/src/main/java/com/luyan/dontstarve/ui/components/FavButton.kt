package com.luyan.dontstarve.ui.components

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
import com.luyan.dontstarve.ui.theme.LocalDstColors

/**
 * 收藏星标按钮（对照 web 版 markButton）。
 * 图标「☆ / ★」区分开关，选中态用金色与 aria 语义区分。
 */
@Composable
fun FavButton(
    food: Food,
    favs: Set<String>,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val on = food.id in favs
    val label = if (on) "取消收藏" else "收藏"
    FilledTonalIconButton(
        onClick = onToggle,
        modifier = modifier
            .size(36.dp)
            .semantics { contentDescription = "$label：${food.name}" },
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (on) LocalDstColors.current.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Text(if (on) "★" else "☆", fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
