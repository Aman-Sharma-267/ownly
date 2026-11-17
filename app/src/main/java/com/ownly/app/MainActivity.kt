package com.ownly.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ownly.app.ui.nav.OwnlyApp
import com.ownly.app.ui.theme.OwnlyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OwnlyTheme {
                OwnlyApp()
            }
        }
    }
}
