package com.luyan.dontstarve.ui.solver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.luyan.dontstarve.domain.engine.Crockpot
import com.luyan.dontstarve.domain.model.CookOptions
import com.luyan.dontstarve.domain.model.Food
import com.luyan.dontstarve.domain.model.GameData
import com.luyan.dontstarve.domain.solver.Completions
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 反查页编排：锅格 / 标签汇总 / 出锅判定 / 补齐推演 / 食材选择器。
 * 纯计算（cook / completions）全在 domain 层，这里只做状态编排与防抖。
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SolverViewModel(
    private val data: GameData,
    private val pot: Crockpot,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private data class PotState(
        val slots: List<String?> = listOf(null, null, null, null),
        val active: Int = 0,
        val warly: Boolean = false,
    )

    private data class PickerState(
        val query: String = "",
        val appliedQuery: String = "",
        val tag: String? = null,
    )

    /** 推演结果的来源键：换锅 / 换沃利后旧结果立刻作废 */
    private data class HintKey(val filled: List<String>, val warly: Boolean)

    private data class HintOut(val key: HintKey, val result: Completions.Result?)

    private val potState = MutableStateFlow(PotState())
    private val pickerState = MutableStateFlow(PickerState())

    /** 仅在主线程 buildState 里使用（Collator 非线程安全） */
    private val collator: Collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE)

    private val ingPool: List<String> = data.ingredients.map { it.id }

    /** 在用标签（有食材携带），按 tagZh 顺序 */
    private val tagsInUse: List<String> = data.tagZh.keys
        .filter { t -> data.ingredients.any { t in it.tags } }

    /**
     * 补齐推演：锅内变化后 150ms 再算，算的过程可被下一次变化取消
     * （2~3 样时组合数上万，放后台线程）。结果带来源键，过期结果不会被展示。
     */
    private val hintState: StateFlow<HintOut?> = potState
        .map { HintKey(it.slots.filterNotNull(), it.warly) }
        .distinctUntilChanged()
        .debounce(HINT_DEBOUNCE_MS)
        .mapLatest { key ->
            val result = when {
                key.filled.size < Completions.MIN_FILLED_FOR_HINTS -> null
                key.filled.size >= SLOT_COUNT -> null
                else -> withContext(computeDispatcher) {
                    Completions.completions(pot, key.filled, ingPool, CookOptions(key.warly))
                }
            }
            HintOut(key, result)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 锅派生结果（出锅判定 / 标签 / 推演），不随搜索框输入重算 */
    private val potView: StateFlow<PotDerived> = combine(potState, hintState) { p, hint ->
        buildPotDerived(p, hint)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PotDerived())

    val state: StateFlow<SolverUiState> = combine(potView, pickerState, ::buildState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, SolverUiState())

    init {
        // 选择器搜索 120ms 防抖
        viewModelScope.launch {
            pickerState
                .map { it.query }
                .distinctUntilChanged()
                .debounce(QUERY_DEBOUNCE_MS)
                .collect { q -> pickerState.update { it.copy(appliedQuery = q) } }
        }
    }

    // ---------- 锅格 ----------

    /** 点格子：已选中的满格再按清空；否则选中（对照 web 版 renderSlots 的 onclick） */
    fun onSlotClick(index: Int) {
        potState.update { s ->
            val slots = s.slots.toMutableList()
            val clearing = s.active == index && slots[index] != null
            if (clearing) slots[index] = null
            s.copy(slots = slots, active = index)
        }
    }

    /** 选食材放进当前格，并自动跳到下一个空位（锅满则原地替换） */
    fun putIngredient(id: String) {
        if (id !in data.ingredientById) return
        potState.update { s ->
            val slots = s.slots.toMutableList()
            slots[s.active] = id
            val next = (1..SLOT_COUNT).map { (s.active + it) % SLOT_COUNT }.firstOrNull { slots[it] == null }
            s.copy(slots = slots, active = next ?: s.active)
        }
    }

    fun clearSlots() {
        potState.update { it.copy(slots = listOf(null, null, null, null), active = 0) }
    }

    fun onWarly(enabled: Boolean) {
        potState.update { it.copy(warly = enabled) }
    }

    /** 「把示例放进锅里」：示例按格填入，沃利菜自动开沃利 */
    fun loadIntoPot(food: Food) {
        potState.update {
            it.copy(
                slots = List(SLOT_COUNT) { i -> food.examples.getOrNull(i) },
                active = 0,
                warly = it.warly || food.warly,
            )
        }
    }

    /** 点推演行：按示例补法把空格补上 */
    fun fillWith(add: List<String>) {
        potState.update { s ->
            val queue = ArrayDeque(add)
            val slots = s.slots.map { slot -> slot ?: queue.removeFirstOrNull() }
            s.copy(slots = slots)
        }
    }

    // ---------- 食材选择器 ----------

    fun onPickerQuery(value: String) {
        pickerState.update { it.copy(query = value) }
    }

    /** 再点一次同标签取消（web 只能点「全部」重置，这里做了增强） */
    fun onPickerTag(tag: String?) {
        pickerState.update { it.copy(tag = if (it.tag == tag) null else tag) }
    }

    // ---------- 状态组装 ----------

    /** 锅相关派生结果；与搜索框输入解耦 */
    private data class PotDerived(
        val slots: List<String?> = listOf(null, null, null, null),
        val active: Int = 0,
        val warly: Boolean = false,
        val tagSummaries: List<TagSummary> = emptyList(),
        val full: FullPotView? = null,
        val partial: PartialPotView? = null,
        val computing: Boolean = false,
    )

    private fun buildPotDerived(p: PotState, hint: HintOut?): PotDerived {
        val slots = p.slots
        val filled = slots.filterNotNull()
        val values = pot.ingredientValues(slots)
        val key = HintKey(filled, p.warly)
        // 过期推演（换锅 / 换沃利后的防抖窗口内）一律丢弃
        val hints = if (hint?.key == key) hint.result else null
        val computing = filled.size in Completions.MIN_FILLED_FOR_HINTS until SLOT_COUNT && hints == null
        return PotDerived(
            slots = slots,
            active = p.active,
            warly = p.warly,
            tagSummaries = values.tags.entries
                .sortedByDescending { it.value }
                .map { (t, v) ->
                    TagSummary(
                        tag = t,
                        zh = data.tagName(t),
                        value = v,
                        negative = t in NEG_TAGS,
                        whole = v % 1.0 == 0.0,
                    )
                },
            full = if (filled.size == SLOT_COUNT) buildFull(slots, p.warly) else null,
            partial = if (filled.size == SLOT_COUNT) null else buildPartial(filled, hints),
            computing = computing,
        )
    }

    private fun buildState(derived: PotDerived, pick: PickerState): SolverUiState {
        val query = pick.appliedQuery.trim().lowercase()
        val pickerList = data.ingredients
            .filter { pick.tag == null || pick.tag in it.tags }
            .filter { query.isEmpty() || "${it.name} ${it.en} ${it.id}".lowercase().contains(query) }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
        return SolverUiState(
            slots = derived.slots,
            active = derived.active,
            warly = derived.warly,
            pickerQuery = pick.query,
            pickerTag = pick.tag,
            tagsInUse = tagsInUse,
            pickerList = pickerList,
            tagSummaries = derived.tagSummaries,
            full = derived.full,
            partial = derived.partial,
            computing = derived.computing,
        )
    }

    private fun buildFull(slots: List<String?>, warly: Boolean): FullPotView {
        val opts = CookOptions(warly)
        val res = pot.cook(slots, opts)
        val f = res.result ?: error("满锅必有结果")
        val groupWeight = res.candidates.sumOf { it.weight }
        val lower = pot.candidates(slots, opts)
            .filter { it.priority < f.priority && it.id != GOOP_ID }
        val warlyHint = if (!warly) {
            val w = pot.cook(slots, CookOptions(warly = true)).result
            if (w != null && w.id != f.id && w.warly) {
                "换成沃利的便携烹饪锅，这锅会做出「${w.name}」。"
            } else null
        } else null
        return FullPotView(
            food = f,
            kicker = if (res.random) "可能出锅" else "出锅",
            goopWarn = f.id == GOOP_ID,
            randomWarnCount = if (res.random) res.candidates.size else 0,
            candidates = if (res.random) {
                res.candidates.map { x ->
                    val pct = Math.round((x.weight / groupWeight) * 100.0).toInt()
                    ChanceItem(x, "$pct%", pct)
                }
            } else emptyList(),
            lower = lower,
            warlyHint = warlyHint,
        )
    }

    private fun buildPartial(filled: List<String>, hints: Completions.Result?): PartialPotView {
        val emptyMessage = if (filled.isEmpty()) {
            "放满 4 格食材，这里会告诉你出锅的是什么"
        } else {
            "还差 ${SLOT_COUNT - filled.size} 格才能开火"
        }
        fun view(
            note: String? = null,
            warnNote: String? = null,
            footNote: String? = null,
            total: Int = 0,
            foodCount: Int = 0,
            items: List<HintItem> = emptyList(),
        ) = PartialPotView(emptyMessage, note, warnNote, footNote, total, foodCount, items)

        if (filled.isEmpty()) return view()
        if (filled.size < Completions.MIN_FILLED_FOR_HINTS) {
            return view(note = "再放 1 样，就能推演出补齐后所有可能做出的菜。")
        }
        if (hints == null) return view()
        if (hints.list.isEmpty()) {
            return view(warnNote = "无论怎么补，都只会得到湿糊糊。", total = hints.total)
        }
        val items = hints.list.take(Completions.MAX_HINTS).map { c ->
            val adds = c.example.joinToString("、") { data.ingredientName(it) }
            val pct = maxOf(2, Math.round((c.count.toDouble() / hints.total) * 100).toInt())
            HintItem(c.food, "补 $adds", pct, c.example)
        }
        val unlisted = hints.list.size - Completions.MAX_HINTS
        return view(
            footNote = "进度条表示在全部 ${hints.total} 种补法里，能做出这道菜的比例。" +
                if (unlisted > 0) "另有 $unlisted 道未列出。" else "",
            total = hints.total,
            foodCount = hints.list.size,
            items = items,
        )
    }

    companion object {
        const val SLOT_COUNT = 4
        const val HINT_DEBOUNCE_MS = 150L
        const val QUERY_DEBOUNCE_MS = 120L
        const val GOOP_ID = "wetgoop"
        val NEG_TAGS = setOf("inedible", "monster")

        fun factory(data: GameData, pot: Crockpot): ViewModelProvider.Factory = viewModelFactory {
            initializer { SolverViewModel(data, pot) }
        }
    }
}
