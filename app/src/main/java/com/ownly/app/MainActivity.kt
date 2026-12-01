package com.ownly.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ownly.app.ui.nav.OwnlyApp
import com.ownly.app.ui.screens.splash.OwnlySplash
import com.ownly.app.ui.theme.OwnlyTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val openProductId = mutableStateOf<String?>(null)
    private val openCaseId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readIntent(intent)

        setContent {
            OwnlyTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(SPLASH_MILLIS)
                    showSplash = false
                }

                Box(Modifier.fillMaxSize()) {
                    // Composed underneath the splash so data starts loading at once.
                    OwnlyApp(
                        openProductId = openProductId.value,
                        openCaseId = openCaseId.value,
                        onOpenProductHandled = { openProductId.value = null },
                        onOpenCaseHandled = { openCaseId.value = null },
                    )
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(durationMillis = 300)),
                    ) {
                        OwnlySplash()
                    }
                }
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

        private const val SPLASH_MILLIS = 1_200L
    }
}
