package com.ownly.app.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ownly.app.OwnlyApplication
import com.ownly.app.ui.screens.auth.AuthScreen
import com.ownly.app.ui.screens.cases.CasesScreen
import com.ownly.app.ui.screens.home.HomeScreen
import com.ownly.app.ui.screens.product.AddEditProductScreen
import com.ownly.app.ui.screens.product.DocumentViewerScreen
import com.ownly.app.ui.screens.product.ProductDetailScreen
import com.ownly.app.ui.screens.settings.SettingsScreen

@Composable
fun OwnlyApp() {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val user by app.authRepository.authState()
        .collectAsStateWithLifecycle(initialValue = app.authRepository.currentUser())

    if (user == null) {
        AuthScreen()
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val topLevelRoutes = setOf(Routes.HOME, Routes.CASES, Routes.SETTINGS)

    Scaffold(
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.Inventory2, contentDescription = null) },
                        label = { Text("Home") },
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
                        icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null) },
                        label = { Text("Cases") },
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
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("Settings") },
                    )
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
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.CASES) {
                CasesScreen()
            }
            composable(Routes.SETTINGS) {
                SettingsScreen()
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
                )
            }
            composable(
                route = Routes.VIEWER,
                arguments = listOf(
                    navArgument("title") { defaultValue = "" },
                    navArgument("url") { defaultValue = "" },
                ),
            ) { entry ->
                DocumentViewerScreen(
                    title = entry.arguments?.getString("title").orEmpty(),
                    url = entry.arguments?.getString("url").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
