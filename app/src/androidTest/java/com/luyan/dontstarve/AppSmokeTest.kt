package com.luyan.dontstarve

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.luyan.dontstarve.ui.catalog.TEST_TAG_GRID
import com.luyan.dontstarve.ui.catalog.TEST_TAG_SEARCH
import com.luyan.dontstarve.ui.detail.TEST_TAG_SHEET
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI 冒烟：图鉴 → 详情 → 反查 → 收藏持久化（真 DataStore 路径）。
 * 需真机 / 模拟器：`./gradlew connectedDebugAndroidTest`。
 */
@RunWith(AndroidJUnit4::class)
class AppSmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /** 懒加载网格里把目标卡片滚进视野 */
    private fun scrollToFood(name: String) {
        compose.onNodeWithTag(TEST_TAG_GRID).performScrollToNode(hasText(name))
    }

    @Test
    fun launchShowsCatalogWithFoods() {
        scrollToFood("肉丸")
        compose.onNodeWithText("肉丸").assertIsDisplayed()
        compose.onNodeWithTag(TEST_TAG_SEARCH).assertIsDisplayed()
        compose.onNodeWithText("反查").assertIsDisplayed()
    }

    @Test
    fun searchFiltersCatalog() {
        compose.onNodeWithTag(TEST_TAG_SEARCH).performTextInput("龙派")
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("taffy").fetchSemanticsNodes().isEmpty()
        }
        // 英文名出现在卡片上（搜索框里的输入文本不算）
        compose.onNodeWithText("dragonpie").assertIsDisplayed()
    }

    @Test
    fun foodCardOpensDetailSheet() {
        scrollToFood("肉丸")
        compose.onNodeWithText("肉丸").performClick()
        compose.onNodeWithText("恢复数值").assertIsDisplayed()
        // 弹层内容较长，滚到最底部（判定条件在操作按钮上方）
        compose.onNodeWithTag(TEST_TAG_SHEET).performScrollToNode(hasText("把示例放进锅里"))
        compose.onNodeWithText("把示例放进锅里").assertIsDisplayed()
        compose.onNodeWithText("判定条件").assertIsDisplayed()
        compose.onNodeWithText("关闭").performScrollTo().performClick()
        compose.waitUntil(3_000) {
            compose.onAllNodesWithText("判定条件").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun putExampleInPotJumpsToSolver() {
        scrollToFood("肉丸")
        compose.onNodeWithText("肉丸").performClick()
        compose.onNodeWithTag(TEST_TAG_SHEET).performScrollToNode(hasText("把示例放进锅里"))
        compose.onNodeWithText("把示例放进锅里").performClick()
        compose.onNodeWithText("锅里放什么").assertIsDisplayed()
        // 示例配方入锅后必定出这道菜
        compose.onNodeWithText("出锅").assertIsDisplayed()
    }

    @Test
    fun markPersistsAcrossRecreation() {
        scrollToFood("肉丸")
        // 保证起点是「未收藏」（DataStore 是真持久化，测试可重复运行）
        if (compose.onAllNodesWithContentDescription("取消收藏：肉丸")
                .fetchSemanticsNodes().isNotEmpty()
        ) {
            compose.onNodeWithContentDescription("取消收藏：肉丸").performClick()
        }
        compose.onNodeWithContentDescription("收藏：肉丸").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithContentDescription("取消收藏：肉丸")
                .fetchSemanticsNodes().isNotEmpty()
        }
        // 重启 Activity 后收藏仍在
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        scrollToFood("肉丸")
        compose.onNodeWithContentDescription("取消收藏：肉丸").assertIsDisplayed()
        // 收藏筛选只剩这道菜（筛选行在网格表头里，滚回表头才在语义树上）
        compose.onNodeWithTag(TEST_TAG_GRID).performScrollToNode(hasText("收藏"))
        compose.onNodeWithText("收藏").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("taffy").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("肉丸").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("太妃糖").fetchSemanticsNodes().isEmpty())
    }
}
