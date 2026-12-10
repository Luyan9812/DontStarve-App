package com.luyan.dontstarve.domain.repo

import kotlinx.coroutines.flow.Flow

/** 收藏的菜谱 id（对应 web 端 localStorage `dst-cookbook.marks.v1` 的 fav 集合） */
interface FavoritesRepository {
    val favs: Flow<Set<String>>

    /** 切换收藏状态（已收藏则取消） */
    suspend fun toggleFav(foodId: String)
}
