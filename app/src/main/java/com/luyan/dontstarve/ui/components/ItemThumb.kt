package com.luyan.dontstarve.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luyan.dontstarve.DontStarveApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 物品图尺寸档（对照 web 版 THUMB_PX） */
enum class ThumbSize(val dp: Dp) {
    Xs(20.dp),
    Sm(24.dp),
    Md(32.dp),
    Lg(64.dp),
    Hero(80.dp),
    Xl(96.dp),
}

/**
 * 物品图标：`assets/img/{id}.png`，缺图用名称首字占位徽章，绝不留碎图。
 * 图片旁总有名称文本，属装饰性质，contentDescription 留空交给读屏跳过。
 */
@Composable
fun ItemThumb(
    id: String,
    label: String,
    size: ThumbSize,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as DontStarveApp
    val loader = remember(app) { app.container.bitmapLoader }
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = id) {
        value = withContext(Dispatchers.IO) { loader.load(id) }
    }
    ThumbBox(bitmap = bitmap, label = label, size = size, modifier = modifier)
}

/** 占位与真图共用的盒子；测试可直接喂 bitmap */
@Composable
fun ThumbBox(bitmap: Bitmap?, label: String, size: ThumbSize, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(6.dp)
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier
                .size(size.dp)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.ifEmpty { "?" }.first().toString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = (size.dp.value * 0.45f).sp,
            )
        }
    }
}
