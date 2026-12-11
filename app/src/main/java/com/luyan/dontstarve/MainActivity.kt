package com.luyan.dontstarve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luyan.dontstarve.domain.model.ThemeMode
import com.luyan.dontstarve.ui.App
import com.luyan.dontstarve.ui.settings.SettingsViewModel
import com.luyan.dontstarve.ui.theme.DontStarveTheme

class MainActivity : ComponentActivity() {

    /**
     * 挂在 Activity 上而不是组合里：VM 一建就开始订阅主题流，
     * 且跨配置变更存活 —— 旋转后不会先闪一帧暗色再跳回亮色。
     */
    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.factory((application as DontStarveApp).container.settingsRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DontStarveApp).container
        setContent {
            // 主题模式是应用内开关（不跟随系统），默认暗色
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            DontStarveTheme(mode = themeMode) {
                val view = LocalView.current
                if (!view.isInEditMode) {
                    // 浅底上系统栏图标必须翻成深色，否则状态栏图标会看不见
                    SideEffect {
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = themeMode == ThemeMode.LIGHT
                        controller.isAppearanceLightNavigationBars = themeMode == ThemeMode.LIGHT
                    }
                }
                App(
                    container = container,
                    themeMode = themeMode,
                    onToggleTheme = settingsViewModel::toggleTheme,
                )
            }
        }
    }
}
