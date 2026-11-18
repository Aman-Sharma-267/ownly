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
    private val openCaseId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readIntent(intent)

        setContent {
            OwnlyTheme {
                OwnlyApp(
                    openProductId = openProductId.value,
                    openCaseId = openCaseId.value,
                    onOpenProductHandled = { openProductId.value = null },
                    onOpenCaseHandled = { openCaseId.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent?) {
        openProductId.value = intent?.getStringExtra(EXTRA_OPEN_PRODUCT_ID)
        openCaseId.value = intent?.getStringExtra(EXTRA_OPEN_CASE_ID)
    }

    companion object {
        const val EXTRA_OPEN_PRODUCT_ID = "open_product_id"
        const val EXTRA_OPEN_CASE_ID = "open_case_id"
    }
}
