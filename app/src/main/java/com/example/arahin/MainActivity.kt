package com.example.arahin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The system status bar and navigation/gesture bar stay visible: their insets are reserved by
        // the chrome (see design/Chrome.kt) instead of being hidden or mimicked in-app.
        val startScreen = intent?.getStringExtra("screen")
        val startTheme = intent?.getStringExtra("theme")
        setContent {
            ArahinApp(startScreen = startScreen, startTheme = startTheme)
        }
    }
}
