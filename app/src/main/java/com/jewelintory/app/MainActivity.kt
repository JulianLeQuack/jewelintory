package com.jewelintory.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jewelintory.app.ui.AppNavigation
import com.jewelintory.app.ui.theme.JewelintoryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Die Titelleiste ist immer dunkelgrün, deshalb helle Statusleisten-Symbole.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            JewelintoryTheme {
                AppNavigation()
            }
        }
    }
}
