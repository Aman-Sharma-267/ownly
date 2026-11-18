package com.ownly.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.ownly.app.ui.nav.OwnlyApp
import com.ownly.app.ui.theme.OwnlyTheme

class MainActivity : ComponentActivity() {

    private val openProductId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openProductId.value = intent?.getStringExtra(EXTRA_OPEN_PRODUCT_ID)

        setContent {
            OwnlyTheme {
                OwnlyApp(
                    openProductId = openProductId.value,
                    onOpenProductHandled = { openProductId.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openProductId.value = intent.getStringExtra(EXTRA_OPEN_PRODUCT_ID)
    }

    companion object {
        const val EXTRA_OPEN_PRODUCT_ID = "open_product_id"
    }
}
