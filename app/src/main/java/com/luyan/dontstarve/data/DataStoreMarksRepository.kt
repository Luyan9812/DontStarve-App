package com.luyan.dontstarve.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luyan.dontstarve.domain.repo.Marks
import com.luyan.dontstarve.domain.repo.MarksRepository
import com.luyan.dontstarve.domain.repo.MarkKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.marksDataStore: DataStore<Preferences> by preferencesDataStore(name = "dst_marks")

/**
 * 收藏 / 常做的持久化（DataStore Preferences），键对应 web 端
 * localStorage 的 `dst-cookbook.marks.v1`（{ fav: [...], made: [...] }）。
 * 读取时过滤掉已不存在的菜谱 id，防止脏数据。
 */
class DataStoreMarksRepository(
    private val dataStore: DataStore<Preferences>,
    private val validIds: Set<String>,
) : MarksRepository {

    constructor(context: Context, validIds: Set<String>) : this(context.marksDataStore, validIds)

    override val marks: Flow<Marks> = dataStore.data.map { prefs ->
        Marks(
            fav = prefs[KEY_FAV].orEmpty().filter { it in validIds }.toSet(),
            made = prefs[KEY_MADE].orEmpty().filter { it in validIds }.toSet(),
        )
    }

    override suspend fun toggleMark(kind: MarkKind, foodId: String) {
        if (foodId !in validIds) return
        val key = if (kind == MarkKind.FAV) KEY_FAV else KEY_MADE
        dataStore.edit { prefs ->
            val cur = prefs[key].orEmpty()
            prefs[key] = if (foodId in cur) cur - foodId else cur + foodId
        }
    }

    companion object {
        val KEY_FAV = stringSetPreferencesKey("fav")
        val KEY_MADE = stringSetPreferencesKey("made")
    }
}
