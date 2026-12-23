package com.walle.controller

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.walle.controller.ui.WallEControllerScreen
import com.walle.controller.ui.theme.WallEControllerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#090B0E")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#090B0E"))
        )
        setContent {
            WallEControllerTheme {
                WallEControllerScreen()
            }
        }
    }
}
