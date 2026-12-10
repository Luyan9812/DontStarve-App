package com.luyan.dontstarve.domain.format

import kotlin.math.round

/** 杂项格式化（移植自 web 版 logic.js 末尾的工具函数） */
object Formats {

    // 烹饪时长：游戏里是 TUNING.BASE_COOK_TIME * cooktime，BASE_COOK_TIME ≈ 20 秒
    private const val BASE_COOK_SECONDS = 60 * 0.3333

    /** 烹饪时长倍率 → 秒数 */
    fun cookSeconds(mult: Double): Int = round(BASE_COOK_SECONDS * mult).toInt()

    /** JS Number→String 风格：整数无小数点，小数四舍五入保留 2 位且无尾随零 */
    fun fmtNum(v: Double): String {
        val rounded = round(v * 100) / 100
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }

    /** 保质期天数；null = 永不腐坏 */
    fun perishText(days: Double?): String =
        if (days == null) "永不腐坏" else fmtNum(days) + " 天"

    /** 带符号数值（null 按 0 处理，与 web 端 JS 强转一致） */
    fun signed(v: Double?): String {
        val n = v ?: 0.0
        return (if (n > 0) "+" else "") + fmtNum(n)
    }

    /** 统计列表里每样东西出现几次，保持首次出现的顺序 */
    fun <T> countItems(list: List<T>): List<Pair<T, Int>> {
        val counts = linkedMapOf<T, Int>()
        for (x in list) counts[x] = (counts[x] ?: 0) + 1
        return counts.toList()
    }
}
