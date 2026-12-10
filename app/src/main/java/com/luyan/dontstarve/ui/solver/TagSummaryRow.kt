package com.luyan.dontstarve.ui.solver

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.luyan.dontstarve.domain.format.Formats
import com.luyan.dontstarve.ui.theme.Blood
import com.luyan.dontstarve.ui.theme.Gold
import com.luyan.dontstarve.ui.theme.Moss

/**
 * 锅内标签实时汇总（对照 web 版 renderTagsum）：
 * 不可食用 / 怪物肉标红；整数标签金边、小数标签绿边；数值金色加粗。
 */
@Composable
fun TagSummaryRow(summaries: List<TagSummary>, modifier: Modifier = Modifier) {
    if (summaries.isEmpty()) {
        Text(
            text = "标签累计会出现在这里（决定成败的关键）",
            modifier = modifier.padding(vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        summaries.forEach { s ->
            val border = when {
                s.negative -> Blood.copy(alpha = 0.6f)
                s.whole -> Gold.copy(alpha = 0.5f)
                else -> Moss.copy(alpha = 0.55f)
            }
            val fg = if (s.negative) Blood else MaterialTheme.colorScheme.onSurface
            val valueFg = if (s.negative) Blood else Gold
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, border),
            ) {
                Text(
                    text = buildAnnotatedString {
                        append(s.zh)
                        append(" ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = valueFg)) {
                            append(Formats.fmtNum(s.value))
                        }
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                )
            }
        }
    }
}
