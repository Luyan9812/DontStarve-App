package com.luyan.dontstarve.data

import android.content.Context
import com.luyan.dontstarve.data.model.DstDataDto
import kotlinx.serialization.json.Json

/**
 * 读取打包在 assets 里的静态数据。JSON 来源由构造器注入，
 * JVM 单测可直接读 src/main/assets/dst_data.json 而无需 Android 环境。
 */
class GameDataSource(private val readJson: () -> String) {

    constructor(context: Context) : this({
        context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
    })

    fun readDto(): DstDataDto = json.decodeFromString(readJson())

    companion object {
        const val ASSET_NAME = "dst_data.json"

        private val json = Json { ignoreUnknownKeys = true }
    }
}
