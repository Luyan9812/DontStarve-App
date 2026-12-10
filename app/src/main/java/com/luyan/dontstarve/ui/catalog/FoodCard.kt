package com.luyan.dontstarve.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luyan.dontstarve.domain.format.Formats
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.repo.MarkKind
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.ui.components.ItemThumb
import com.luyan.dontstarve.ui.components.MarkButtons
import com.luyan.dontstarve.ui.components.StatRow
import com.luyan.dontstarve.ui.components.ThumbSize
import com.luyan.dontstarve.ui.components.TypeAccent

/**
 * 图鉴卡片（对照 web 版 card()）：图标 + 名称 + 优先级印章 + 数值 + 配方 + 类型/保质期脚注 + 标记按钮。
 */
@Composable
fun FoodCard(
    food: Food,
    marks: Marks,
    ingredientName: (String) -> String,
    onClick: () -> Unit,
    onToggleMark: (MarkKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row {
            // 左侧色条：按食物类型（对照 web 版 .card::before）
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(TypeAccent.of(food.foodtype)),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemThumb(id = food.id, label = food.name, size = ThumbSize.Lg)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = food.en,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                PrioritySeal(food.priority)
            }

            StatRow(food = food)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "配方",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Formats.countItems(food.examples).forEach { (id, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ItemThumb(id = id, label = ingredientName(id), size = ThumbSize.Xs)
                            Spacer(Modifier.width(3.dp))
                            Text("×$n", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = ingredientName(id),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TagPill(text = food.foodtypeZh.ifEmpty { "其他" })
                Text(
                    text = Formats.perishText(food.perishDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (food.warly) TagPill(text = "沃利专属", emphasized = true)
                if (food.oneat) TagPill(text = "特殊效果", emphasized = true)
                Spacer(Modifier.weight(1f))
                MarkButtons(food = food, marks = marks, onToggle = onToggleMark)
            }
            }
        }
    }
}

/** 优先级印章（对照 web 版 .seal） */
@Composable
fun PrioritySeal(priority: Double, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = Formats.fmtNum(priority),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = "优先",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun TagPill(text: String, emphasized: Boolean = false, modifier: Modifier = Modifier) {
    val bg = if (emphasized) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (emphasized) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}
