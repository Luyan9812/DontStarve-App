package com.luyan.dontstarve.ui.components

import androidx.compose.ui.graphics.Color
import com.luyan.dontstarve.ui.theme.Blood
import com.luyan.dontstarve.ui.theme.Elemental
import com.luyan.dontstarve.ui.theme.Gold
import com.luyan.dontstarve.ui.theme.Moss
import com.luyan.dontstarve.ui.theme.PaperMute
import com.luyan.dontstarve.ui.theme.Roughage

/** 类型语义色（移植自 web 版 TYPE_ACCENT） */
object TypeAccent {

    fun of(typeKey: String?): Color = when (typeKey) {
        "MEAT" -> Blood
        "VEGGIE" -> Moss
        "GOODIES" -> Gold
        "ROUGHAGE" -> Roughage
        "ELEMENTAL" -> Elemental
        else -> PaperMute
    }
}
