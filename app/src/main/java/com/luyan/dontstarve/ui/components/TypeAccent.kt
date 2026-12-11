package com.luyan.dontstarve.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.luyan.dontstarve.ui.theme.LocalDstColors

/** 类型语义色（移植自 web 版 TYPE_ACCENT），亮暗两套由 [LocalDstColors] 下发 */
object TypeAccent {

    @Composable
    fun of(typeKey: String?): Color {
        val colors = LocalDstColors.current
        return when (typeKey) {
            "MEAT" -> colors.typeMeat
            "VEGGIE" -> colors.typeVeggie
            "GOODIES" -> colors.typeGoodies
            "ROUGHAGE" -> colors.typeRoughage
            "ELEMENTAL" -> colors.typeElemental
            else -> colors.typeOther
        }
    }
}
