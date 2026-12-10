package com.luyan.dontstarve.ui.solver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.format.Formats
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.ui.components.ItemThumb
import com.luyan.dontstarve.ui.components.StatRow
import com.luyan.dontstarve.ui.components.ThumbSize

/**
 * 结果区：满 4 格给英雄卡 + 概率条 + 被压下候选 + 沃利提示；
 * 不足 4 格给补齐推演（对照 web 版 renderFullPot / renderPartialPot）。
 */
@Composable
fun ResultPanel(
    full: FullPotView?,
    partial: PartialPotView?,
    computing: Boolean,
    onOpenDetail: (Food) -> Unit,
    onFillWith: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (full != null) {
            FullPotResult(view = full, onOpenDetail = onOpenDetail)
        } else if (partial != null) {
            PartialPotResult(view = partial, computing = computing, onFillWith = onFillWith)
        }
    }
}

@Composable
private fun FullPotResult(view: FullPotView, onOpenDetail: (Food) -> Unit) {
    val f = view.food
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemThumb(id = f.id, label = f.name, size = ThumbSize.Hero)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = view.kicker,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(f.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${f.en} · 优先级 ${Formats.fmtNum(f.priority)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        StatRow(food = f, iconSize = ThumbSize.Md)
        if (view.goopWarn) {
            WarnText("没有任何菜谱的条件成立，这锅会变成湿糊糊。")
        }
        if (view.randomWarnCount > 1) {
            WarnText("有 ${view.randomWarnCount} 道菜优先级相同，出锅时按权重随机。")
        }
        Button(onClick = { onOpenDetail(f) }) { Text("查看详情") }

        if (view.candidates.isNotEmpty()) {
            Text("同优先级 · 随机概率", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                view.candidates.forEach { item ->
                    CandidateRow(
                        food = item.food,
                        right = item.right,
                        pct = item.pct,
                        label = null,
                        onClick = { onOpenDetail(item.food) },
                    )
                }
            }
        }
        if (view.lower.isNotEmpty()) {
            Text(
                "条件也成立，但被更高优先级压下",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                view.lower.forEach { food ->
                    CandidateRow(
                        food = food,
                        right = "优先级 ${Formats.fmtNum(food.priority)}",
                        pct = null,
                        label = null,
                        onClick = { onOpenDetail(food) },
                    )
                }
            }
        }
        view.warlyHint?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PartialPotResult(
    view: PartialPotView,
    computing: Boolean,
    onFillWith: (List<String>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(view.emptyMessage, style = MaterialTheme.typography.bodyLarge)
        if (computing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        view.warnNote?.let { WarnText(it) }
        view.note?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (view.hints.isNotEmpty()) {
            Text(
                "补齐后能做出 ${view.foodCount} 道 · 点一下直接补上",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                view.hints.forEach { hint ->
                    CandidateRow(
                        food = hint.food,
                        right = hint.adds,
                        pct = hint.pct,
                        label = "${hint.food.name}：${hint.adds}",
                        onClick = { onFillWith(hint.example) },
                    )
                }
            }
            view.footNote?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 候选行：图标 + 名称 + 右侧文案 + 可选进度条 */
@Composable
private fun CandidateRow(
    food: Food,
    right: String,
    pct: Int?,
    label: String?,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label ?: "${food.name} $right" },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemThumb(id = food.id, label = food.name, size = ThumbSize.Sm)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = food.name + if (food.warly) "（沃利）" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (pct != null) {
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(right, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun WarnText(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}
