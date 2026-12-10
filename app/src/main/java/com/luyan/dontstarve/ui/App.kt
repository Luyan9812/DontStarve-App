package com.luyan.dontstarve.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luyan.dontstarve.R
import com.luyan.dontstarve.di.AppContainer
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
 * 应用骨架：页签 + 图鉴页 + 反查页 + 菜谱详情弹层。
 * 「把示例放进锅里」跨页联动反查页（填槽 + 开沃利 + 切 Tab）。
 */
@Composable
fun App(container: AppContainer) {
    val catalogViewModel: CatalogViewModel = viewModel(
        factory = CatalogViewModel.factory(container.gameData, container.marksRepository),
    )
    val solverViewModel: SolverViewModel = viewModel(
        factory = SolverViewModel.factory(container.gameData, container.crockpot),
    )
    val catalogState by catalogViewModel.state.collectAsStateWithLifecycle()
    val solverState by solverViewModel.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(AppTab.CATALOG) }
    var detailFoodId by rememberSaveable { mutableStateOf<String?>(null) }

    val detailFood = remember(detailFoodId, catalogState.marks) {
        detailFoodId?.let { container.gameData.foodById[it] }
    }

    Scaffold(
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
                    onMarkFilter = catalogViewModel::onMarkFilter,
                    onType = catalogViewModel::onType,
                    onWarly = catalogViewModel::onWarly,
                    onToggleMark = catalogViewModel::toggleMark,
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
            marks = catalogState.marks,
            conditions = remember(food.id) { container.describer.describe(food.lua) },
            ingredientName = container.gameData::ingredientName,
            onToggleMark = { catalogViewModel.toggleMark(it, food.id) },
            onPutInPot = {
                solverViewModel.loadIntoPot(food)
                detailFoodId = null
                tab = AppTab.SOLVER
            },
            onDismiss = { detailFoodId = null },
        )
    }
}
