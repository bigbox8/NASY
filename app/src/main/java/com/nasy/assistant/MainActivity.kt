package com.nasy.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nasy.assistant.ui.navigation.AppNavigation
import com.nasy.assistant.ui.theme.NASyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NASyTheme {
                AppNavigation()
            }
        }
    }
}
