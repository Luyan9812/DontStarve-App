package com.luyan.dontstarve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.luyan.dontstarve.ui.App
import com.luyan.dontstarve.ui.theme.DontStarveTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DontStarveApp).container
        setContent {
            DontStarveTheme {
                App(container = container)
            }
        }
    }
}
