package com.luyan.dontstarve.domain.model

/** 食用效果（oneatenfn）简述，移植自 web 版 app.js 的 EFFECTS 表 */
object FoodEffects {

    private val EFFECTS = mapOf(
        "jellybean" to "吃下后一段时间内持续回复生命。",
        "voltgoatjelly" to "吃下后一段时间内攻击附带电击。",
        "glowberrymousse" to "吃下后身体会发光一段时间。",
        "frogfishbowl" to "吃下后立即弄干身体，并在一段时间内不会变潮湿。",
        "shroomcake" to "吃下后获得睡眠抗性。",
        "nightmarepie" to "吃下后交换当前生命与理智的百分比。",
        "sweettea" to "吃下后一段时间内持续回复理智。",
        "shroombait" to "吃下的生物会陷入昏睡。",
        "batnosehat" to "可以戴在头上，持续缓慢补充饱食度。",
        "dustmeringue" to "用来喂食尘蛾。",
        "beefalotreat" to "喂牛用：大幅提升驯化度。",
        "beefalofeed" to "喂牛用：提升驯化度。",
    )

    fun textFor(foodId: String): String? = EFFECTS[foodId]
}
