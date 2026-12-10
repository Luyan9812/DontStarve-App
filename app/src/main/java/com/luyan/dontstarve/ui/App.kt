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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luyan.dontstarve.R
import com.luyan.dontstarve.di.AppContainer
import com.luyan.dontstarve.domain.repo.MarkKind
import com.luyan.dontstarve.ui.catalog.CatalogScreen
import com.luyan.dontstarve.ui.catalog.CatalogViewModel
import com.luyan.dontstarve.ui.detail.FoodDetailSheet

/** 底部两个页签（对照 web 版 tab：图鉴 / 反查） */
enum class AppTab(val label: String) {
    CATALOG("图鉴"),
    SOLVER("反查"),
}

/**
 * 应用骨架：页签 + 图鉴页 + 菜谱详情弹层。
 * 「把示例放进锅里」跨页联动反查页（M4 接入真正的锅格）。
 */
@Composable
fun App(container: AppContainer) {
    val catalogViewModel: CatalogViewModel = viewModel(
        factory = CatalogViewModel.factory(container.gameData, container.marksRepository),
    )
    val state by catalogViewModel.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(AppTab.CATALOG) }
    var detailFoodId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPotFill by rememberSaveable { mutableStateOf(listOf<String>()) }

    val detailFood = remember(detailFoodId, state.marks) {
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
                    state = state,
                    onQueryInput = catalogViewModel::onQueryInput,
                    onSort = catalogViewModel::onSort,
                    onMarkFilter = catalogViewModel::onMarkFilter,
                    onType = catalogViewModel::onType,
                    onWarly = catalogViewModel::onWarly,
                    onToggleMark = catalogViewModel::toggleMark,
                    onOpenDetail = { detailFoodId = it.id },
                    ingredientName = container.gameData::ingredientName,
                )
                AppTab.SOLVER -> SolverPlaceholder(filled = pendingPotFill)
            }
        }
    }

    val food = detailFood
    if (food != null) {
        FoodDetailSheet(
            food = food,
            marks = state.marks,
            conditions = remember(food.id) { container.describer.describe(food.lua) },
            ingredientName = container.gameData::ingredientName,
            onToggleMark = { catalogViewModel.toggleMark(it, food.id) },
            onPutInPot = { examples ->
                pendingPotFill = examples
                detailFoodId = null
                tab = AppTab.SOLVER
            },
            onDismiss = { detailFoodId = null },
        )
    }
}

/** 反查页在 M4 实现；这里先承接「把示例放进锅里」的跨页联动 */
@Composable
private fun SolverPlaceholder(filled: List<String>) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text = if (filled.isEmpty()) {
                "反查页：在图鉴里点「把示例放进锅里」可跳到这里"
            } else {
                "示例配方已带入：${filled.joinToString("、")}"
            },
        )
    }
}
