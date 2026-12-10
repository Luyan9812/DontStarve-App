package com.luyan.dontstarve

import com.luyan.dontstarve.data.GameDataSource
import com.luyan.dontstarve.data.GameRepositoryImpl
import com.luyan.dontstarve.domain.model.GameData
import java.io.File

/**
 * JVM 单测共享的真实数据：直接读打包的 dst_data.json。
 * AGP 单元测试工作目录是模块目录（app/），与 Android Studio / 命令行一致。
 */
object TestData {

    val jsonFile: File = File("src/main/assets/${GameDataSource.ASSET_NAME}").absoluteFile

    val imgDir: File = File("src/main/assets/img").absoluteFile

    val gameData: GameData by lazy {
        check(jsonFile.exists()) { "找不到 ${jsonFile}，单测依赖打包在 assets 里的真实数据" }
        GameRepositoryImpl(GameDataSource { jsonFile.readText() }).load()
    }
}
