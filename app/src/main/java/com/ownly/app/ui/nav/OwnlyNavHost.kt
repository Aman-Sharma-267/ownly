package com.ownly.app.ui.nav

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ownly.app.OwnlyApplication
import com.ownly.app.R
import com.ownly.app.data.repo.AttachmentStore
import com.ownly.app.ui.screens.auth.AuthScreen
import com.ownly.app.ui.screens.cases.CaseDetailScreen
import com.ownly.app.ui.screens.cases.CasesScreen
import com.ownly.app.ui.screens.help.HelpScreen
import com.ownly.app.ui.screens.home.HomeScreen
import com.ownly.app.ui.screens.product.AddEditProductScreen
import com.ownly.app.ui.screens.product.DocumentViewerScreen
import com.ownly.app.ui.screens.product.ProductDetailScreen
import com.ownly.app.ui.screens.settings.SettingsScreen
import com.ownly.app.ui.screens.setup.FirebaseSetupScreen

@Composable
fun OwnlyApp(
    openProductId: String? = null,
    openCaseId: String? = null,
    onOpenProductHandled: () -> Unit = {},
    onOpenCaseHandled: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as OwnlyApplication

    // Without the Firebase config the auth repository would throw on launch.
    if (!app.firebaseConfigured) {
        FirebaseSetupScreen()
        return
    }

    val user by app.authRepository.authState()
        .collectAsStateWithLifecycle(initialValue = app.authRepository.currentUser())

    if (user == null) {
        AuthScreen()
        return
    }

    RequestNotificationPermission()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Notification tap → open the product it refers to.
    LaunchedEffect(openProductId, user) {
        if (openProductId != null) {
            navController.navigate(Routes.productDetail(openProductId))
            onOpenProductHandled()
        }
    }

    // Follow-up notification tap → open the case it refers to.
    LaunchedEffect(openCaseId, user) {
        if (openCaseId != null) {
            navController.navigate(Routes.caseDetail(openCaseId))
            onOpenCaseHandled()
        }
    }

    val topLevelRoutes = setOf(Routes.HOME, Routes.CASES, Routes.SETTINGS)
    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Image(
                                painter = painterResource(R.drawable.ic_nav_products),
                                contentDescription = null,
                                colorFilter = if (currentRoute == Routes.HOME) {
                                    null
                                } else {
                                    ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                modifier = Modifier.size(26.dp),
                            )
                        },
                        label = { Text("Products") },
                        colors = navItemColors,
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.CASES,
                        onClick = {
                            navController.navigate(Routes.CASES) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Image(
                                painter = painterResource(R.drawable.ic_nav_cases),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(
                                    if (currentRoute == Routes.CASES) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                ),
                                modifier = Modifier.size(26.dp),
                            )
                        },
                        label = { Text("Cases") },
                        colors = navItemColors,
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SETTINGS,
                        onClick = {
                            navController.navigate(Routes.SETTINGS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Image(
                                painter = painterResource(R.drawable.ic_nav_settings),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(
                                    if (currentRoute == Routes.SETTINGS) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                ),
                                modifier = Modifier.size(26.dp),
                            )
                        },
                        label = { Text("Settings") },
                        colors = navItemColors,
                    )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onProductClick = { navController.navigate(Routes.productDetail(it)) },
                    onAddProduct = { navController.navigate(Routes.ADD_PRODUCT) },
                )
            }
            composable(Routes.CASES) {
                CasesScreen(onCaseClick = { navController.navigate(Routes.caseDetail(it)) })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(onOpenHelp = { navController.navigate(Routes.HELP) })
            }
            composable(Routes.ADD_PRODUCT) {
                AddEditProductScreen(productId = null, onDone = { navController.popBackStack() })
            }
            composable(Routes.EDIT_PRODUCT) { entry ->
                val productId = entry.arguments?.getString("productId") ?: return@composable
                AddEditProductScreen(productId = productId, onDone = { navController.popBackStack() })
            }
            composable(Routes.PRODUCT_DETAIL) { entry ->
                val productId = entry.arguments?.getString("productId") ?: return@composable
                ProductDetailScreen(
                    productId = productId,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editProduct(productId)) },
                    onDeleted = { navController.popBackStack() },
                    onOpenCase = { navController.navigate(Routes.caseDetail(it)) },
                    onOpenDocument = { attachment ->
                        val files = attachment.pageIds
                            .ifEmpty { listOf(attachment.url) }
                            .filter { it.isNotBlank() }
                            // pageIds are bare document ids; the viewer needs full models.
                            .map { id ->
                                if (id.startsWith(AttachmentStore.SCHEME)) id else AttachmentStore.SCHEME + id
                            }
                        navController.navigate(Routes.viewer(attachment.name, files))
                    },
                )
            }
            composable(Routes.CASE_DETAIL) { entry ->
                val caseId = entry.arguments?.getString("caseId") ?: return@composable
                CaseDetailScreen(
                    caseId = caseId,
                    onBack = { navController.popBackStack() },
                    onOpenProduct = { navController.navigate(Routes.productDetail(it)) },
                    onDeleted = { navController.popBackStack() },
                )
            }
            composable(Routes.HELP) {
                HelpScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.VIEWER,
                arguments = listOf(
                    navArgument("title") { defaultValue = "" },
                    navArgument("files") { defaultValue = "" },
                ),
            ) { entry ->
                DocumentViewerScreen(
                    title = entry.arguments?.getString("title").orEmpty(),
                    files = entry.arguments?.getString("files").orEmpty()
                        .split("|")
                        .filter { it.isNotBlank() },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

/** Ask once for the Android 13+ notification permission used by warranty reminders. */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Denial is fine; reminders simply stay silent. */ }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted && !asked) {
            asked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
