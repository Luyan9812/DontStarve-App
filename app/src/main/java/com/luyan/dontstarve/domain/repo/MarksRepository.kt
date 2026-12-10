package com.luyan.dontstarve.domain.repo

import kotlinx.coroutines.flow.Flow

enum class MarkKind { FAV, MADE }

/** 收藏 / 常做标记，键为菜谱 id（对应 web 端 localStorage 的 dst-cookbook.marks.v1） */
data class Marks(
    val fav: Set<String> = emptySet(),
    val made: Set<String> = emptySet(),
) {
    fun contains(kind: MarkKind, foodId: String): Boolean =
        when (kind) {
            MarkKind.FAV -> foodId in fav
            MarkKind.MADE -> foodId in made
        }

    fun idsOf(kind: MarkKind): Set<String> = when (kind) {
        MarkKind.FAV -> fav
        MarkKind.MADE -> made
    }
}

interface MarksRepository {
    val marks: Flow<Marks>

    /** 切换标记状态（已标记则取消） */
    suspend fun toggleMark(kind: MarkKind, foodId: String)
}
