package com.luyan.dontstarve.ui.detail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.engine.Condition
import com.luyan.dontstarve.domain.format.Formats
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.FoodEffects
import com.luyan.dontstarve.ui.catalog.TagPill
import com.luyan.dontstarve.ui.components.ItemThumb
import com.luyan.dontstarve.ui.components.StatRow
import com.luyan.dontstarve.ui.components.ThumbSize
import com.luyan.dontstarve.ui.theme.LocalDstColors

/** 详情弹层滚动容器的测试锚点 */
const val TEST_TAG_SHEET = "detail_sheet"

/**
 * 菜谱详情底部弹层（对照 web 版详情抽屉）：数值 / 徽章 / 食用效果 / 档案 /
 * 示例配方 / 判定条件 + 原始 lua + 「把示例放进锅里」。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailSheet(
    food: Food,
    favs: Set<String>,
    conditions: List<Condition>,
    ingredientName: (String) -> String,
    onToggleFav: () -> Unit,
    onPutInPot: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // 内容比屏幕高时停在半展开会让底部够不着，固定全展开
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 显式限高：内容超出屏幕时 verticalScroll 才有可滚区域
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp)
                .testTag(TEST_TAG_SHEET)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemThumb(id = food.id, label = food.name, size = ThumbSize.Xl)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(food.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        food.en,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDismiss) { Text("关闭") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TagPill(food.foodtypeZh.ifEmpty { "其他" })
                TagPill("优先级 ${Formats.fmtNum(food.priority)}")
                if (food.warly) TagPill("沃利专属", emphasized = true)
                if (food.oneat) TagPill("特殊效果", emphasized = true)
            }

            Section("恢复数值") {
                StatRow(food = food, iconSize = ThumbSize.Md)
            }

            if (food.warly) {
                Text(
                    text = "只有沃利的便携烹饪锅能做出这道菜，其他角色用普通锅做不出来。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            FoodEffects.textFor(food.id)?.let { effect ->
                Section("食用效果") {
                    Text(effect, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Section("档案") {
                Kv("优先级", "${Formats.fmtNum(food.priority)}（多道菜同时成立时，数值高者胜出）")
                Kv("权重", "${Formats.fmtNum(food.weight)}（同优先级时按权重随机）")
                Kv("保质期", Formats.perishText(food.perishDays))
                Kv("烹饪时长", "约 ${Formats.cookSeconds(food.cooktime)} 秒（基准 ×${Formats.fmtNum(food.cooktime)}）")
                Kv("食物类型", food.foodtypeZh.ifEmpty { "其他" })
                Kv("prefab", food.id)
            }

            Section("示例配方") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    Formats.countItems(food.examples).forEach { (id, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ItemThumb(id = id, label = ingredientName(id), size = ThumbSize.Xs)
                            Spacer(Modifier.width(4.dp))
                            Text("×$n ", fontWeight = FontWeight.Bold)
                            Text(ingredientName(id))
                        }
                    }
                }
                Text(
                    text = "离线枚举得到的一种稳定组合（必定出这道菜），并非唯一做法。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Section("判定条件") {
                conditions.forEach { c ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (c.kind == Condition.Kind.NEED) "✓" else "✕",
                            color = if (c.kind == Condition.Kind.NEED) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(c.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    text = "原始判定式：",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = food.lua,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPutInPot,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("把示例放进锅里", maxLines = 1)
                }
                FavToggle(
                    fav = food.id in favs,
                    onToggle = onToggleFav,
                )
            }
        }
    }
}

/** 收藏开关：文案短到一行放得下，选中态金色与卡片上的星标一致 */
@Composable
private fun FavToggle(
    fav: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onToggle,
        modifier = modifier,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (fav) LocalDstColors.current.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Text(if (fav) "★ 已收藏" else "☆ 收藏", maxLines = 1)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Kv(key: String, value: String) {
    Row {
        Text(
            text = key,
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}
