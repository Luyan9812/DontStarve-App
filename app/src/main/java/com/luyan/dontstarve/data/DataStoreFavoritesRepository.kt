package com.luyan.dontstarve.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luyan.dontstarve.domain.repo.FavoritesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.favoritesDataStore: DataStore<Preferences> by preferencesDataStore(name = "dst_marks")

/**
 * 收藏的持久化（DataStore Preferences），键对应 web 端 localStorage 的
 * `dst-cookbook.marks.v1` 的 fav 集合（历史遗留的 made 键不再读取）。
 * 读取时过滤掉已不存在的菜谱 id，防止脏数据。
 */
class DataStoreFavoritesRepository(
    private val dataStore: DataStore<Preferences>,
    private val validIds: Set<String>,
) : FavoritesRepository {

    constructor(context: Context, validIds: Set<String>) : this(context.favoritesDataStore, validIds)

    override val favs: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[KEY_FAV].orEmpty().filter { it in validIds }.toSet()
    }

    override suspend fun toggleFav(foodId: String) {
        if (foodId !in validIds) return
        dataStore.edit { prefs ->
            val cur = prefs[KEY_FAV].orEmpty()
            prefs[KEY_FAV] = if (foodId in cur) cur - foodId else cur + foodId
        }
    }

    companion object {
        val KEY_FAV = stringSetPreferencesKey("fav")
    }
}
