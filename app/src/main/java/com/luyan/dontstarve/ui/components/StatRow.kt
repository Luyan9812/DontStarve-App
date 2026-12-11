package com.luyan.dontstarve.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luyan.dontstarve.domain.format.Formats
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.ui.theme.LocalDstColors

/** 恢复数值（饱食 / 理智 / 生命），正数绿、负数红、零灰（对照 web 版 stats()） */
@Composable
fun StatRow(food: Food, modifier: Modifier = Modifier, iconSize: ThumbSize = ThumbSize.Sm) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatItem("饱食", "stat_hunger", food.hunger, iconSize)
        StatItem("理智", "stat_sanity", food.sanity, iconSize)
        StatItem("生命", "stat_health", food.health, iconSize)
    }
}

@Composable
private fun StatItem(label: String, iconId: String, value: Double?, iconSize: ThumbSize) {
    val color = statColor(value)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics {
            contentDescription = "$label ${Formats.signed(value)}"
        },
    ) {
        ItemThumb(id = iconId, label = label, size = iconSize)
        Text(
            text = Formats.signed(value),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
    }
}

/** 正数苔绿、负数血红、零用次级文字色（亮暗两套各自取值） */
@Composable
fun statColor(value: Double?): Color = when {
    (value ?: 0.0) > 0 -> LocalDstColors.current.positive
    (value ?: 0.0) < 0 -> LocalDstColors.current.negative
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
