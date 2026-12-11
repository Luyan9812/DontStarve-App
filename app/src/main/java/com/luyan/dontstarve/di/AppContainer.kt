package com.luyan.dontstarve.di

import android.content.Context
import com.luyan.dontstarve.data.DataStoreFavoritesRepository
import com.luyan.dontstarve.data.DataStoreSettingsRepository
import com.luyan.dontstarve.data.GameDataSource
import com.luyan.dontstarve.data.GameRepositoryImpl
import com.luyan.dontstarve.domain.engine.ConditionDescriber
import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.domain.model.GameData
import com.luyan.dontstarve.domain.repo.FavoritesRepository
import com.luyan.dontstarve.domain.repo.SettingsRepository
import com.luyan.dontstarve.ui.components.BitmapLoader

/**
 * 手写依赖注入（不引 Hilt/Koin）：所有依赖构造注入，懒加载一次。
 */
class AppContainer(context: Context) {

    val gameData: GameData by lazy {
        GameRepositoryImpl(GameDataSource(context)).load()
    }

    val crockpot: Crockpot by lazy { Crockpot(gameData) }

    val favoritesRepository: FavoritesRepository by lazy {
        DataStoreFavoritesRepository(context.applicationContext, gameData.foodById.keys)
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(context.applicationContext)
    }

    val describer: ConditionDescriber by lazy {
        ConditionDescriber(gameData::ingredientName, gameData::tagName)
    }

    val bitmapLoader: BitmapLoader by lazy {
        BitmapLoader(context.applicationContext.assets)
    }
}
