package com.luyan.dontstarve.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luyan.dontstarve.R
import com.luyan.dontstarve.di.AppContainer
import com.luyan.dontstarve.domain.model.ThemeMode
import com.luyan.dontstarve.ui.catalog.CatalogScreen
import com.luyan.dontstarve.ui.catalog.CatalogViewModel
import com.luyan.dontstarve.ui.detail.FoodDetailSheet
import com.luyan.dontstarve.ui.solver.SolverScreen
import com.luyan.dontstarve.ui.solver.SolverViewModel

/** 底部两个页签（对照 web 版 tab：图鉴 / 反查） */
enum class AppTab(val label: String) {
    CATALOG("图鉴"),
    SOLVER("反查"),
}

/**
 * 应用骨架：页头（含主题开关）+ 页签 + 图鉴页 + 反查页 + 菜谱详情弹层。
 * 「把示例放进锅里」跨页联动反查页（填槽 + 开沃利 + 切 Tab）。
 */
@Composable
fun App(
    container: AppContainer,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    val catalogViewModel: CatalogViewModel = viewModel(
        factory = CatalogViewModel.factory(container.gameData, container.favoritesRepository),
    )
    val solverViewModel: SolverViewModel = viewModel(
        factory = SolverViewModel.factory(container.gameData, container.crockpot),
    )
    val catalogState by catalogViewModel.state.collectAsStateWithLifecycle()
    val solverState by solverViewModel.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(AppTab.CATALOG) }
    var detailFoodId by rememberSaveable { mutableStateOf<String?>(null) }

    val detailFood = remember(detailFoodId, catalogState.favs) {
        detailFoodId?.let { container.gameData.foodById[it] }
    }

    Scaffold(
        topBar = { AppHeader(themeMode = themeMode, onToggleTheme = onToggleTheme) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t.label) },
                        icon = {
                            Icon(
                                painter = painterResource(
                                    if (t == AppTab.CATALOG) R.drawable.ic_tab_catalog else R.drawable.ic_tab_solver,
                                ),
                                contentDescription = t.label,
                            )
                        },
                    )
                }
            }
        },
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            when (tab) {
                AppTab.CATALOG -> CatalogScreen(
                    state = catalogState,
                    onQueryInput = catalogViewModel::onQueryInput,
                    onSort = catalogViewModel::onSort,
                    onFavOnly = catalogViewModel::onFavOnly,
                    onType = catalogViewModel::onType,
                    onWarly = catalogViewModel::onWarly,
                    onToggleFav = catalogViewModel::toggleFav,
                    onOpenDetail = { detailFoodId = it.id },
                    ingredientName = container.gameData::ingredientName,
                )
                AppTab.SOLVER -> SolverScreen(
                    state = solverState,
                    ingredientById = container.gameData.ingredientById,
                    tagZh = container.gameData.tagZh,
                    onSlotClick = solverViewModel::onSlotClick,
                    onClear = solverViewModel::clearSlots,
                    onWarly = solverViewModel::onWarly,
                    onPickerQuery = solverViewModel::onPickerQuery,
                    onPickerTag = solverViewModel::onPickerTag,
                    onPutIngredient = solverViewModel::putIngredient,
                    onFillWith = solverViewModel::fillWith,
                    onOpenDetail = { detailFoodId = it.id },
                )
            }
        }
    }

    val food = detailFood
    if (food != null) {
        FoodDetailSheet(
            food = food,
            favs = catalogState.favs,
            conditions = remember(food.id) { container.describer.describe(food.lua) },
            ingredientName = container.gameData::ingredientName,
            onToggleFav = { catalogViewModel.toggleFav(food.id) },
            onPutInPot = {
                solverViewModel.loadIntoPot(food)
                detailFoodId = null
                tab = AppTab.SOLVER
            },
            onDismiss = { detailFoodId = null },
        )
    }
}

/**
 * 页头：应用名 + 主题开关（对照 web 版 masthead）。
 *
 * Scaffold 的 topBar 是从 (0,0) 起量的，不替它加状态栏内边距（`TopAppBar` 是自己处理的），
 * 所以这里自行吃掉顶部 inset。只吃 Top：横留仍归正文，否则正文左右内边距会被顶掉。
 * background 写在 windowInsetsPadding 之前，好让底色一直铺到状态栏底下。
 */
@Composable
private fun AppHeader(themeMode: ThemeMode, onToggleTheme: () -> Unit) {
    val light = themeMode == ThemeMode.LIGHT
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "烹饪锅手册",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 8.dp),
        )
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.semantics {
                contentDescription = if (light) "切换到暗色主题" else "切换到亮色主题"
            },
        ) {
            Icon(
                painter = painterResource(if (light) R.drawable.ic_dark_mode else R.drawable.ic_light_mode),
                contentDescription = null,
            )
        }
    }
}
