package com.tm428.oshibox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tm428.oshibox.navigation.AppNavHost
import com.tm428.oshibox.ui.theme.OshiBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OshiBoxTheme {
                AppNavHost()
            }
        }
    }
}
