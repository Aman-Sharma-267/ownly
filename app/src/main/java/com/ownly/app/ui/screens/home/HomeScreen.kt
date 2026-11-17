package com.ownly.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.model.Product
import com.ownly.app.data.model.WarrantyStatus
import com.ownly.app.ui.components.EmptyState
import com.ownly.app.ui.components.LoadingContent
import com.ownly.app.ui.components.ProductCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onProductClick: (String) -> Unit,
    onAddProduct: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: ProductsViewModel = viewModel(factory = ProductsViewModel.factory(app))
    val state by vm.uiState.collectAsStateWithLifecycle()

    var expiringOnly by rememberSaveable { mutableStateOf(false) }

    val visible = if (expiringOnly) {
        state.products.filter {
            WarrantyStatus.of(it.warrantyEndDate) in setOf(WarrantyStatus.EXPIRING, WarrantyStatus.EXPIRED)
        }
    } else {
        state.products
    }
    val expiringCount = state.products.count {
        WarrantyStatus.of(it.warrantyEndDate) in setOf(WarrantyStatus.EXPIRING, WarrantyStatus.EXPIRED)
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddProduct,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Product") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Ownly", style = MaterialTheme.typography.headlineMedium)
                    val sub = when {
                        state.loading -> "Loading…"
                        expiringCount > 0 -> "${state.products.size} products · $expiringCount need attention"
                        else -> "${state.products.size} products"
                    }
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }

            if (state.products.isNotEmpty()) {
                Row(Modifier.padding(top = 8.dp)) {
                    FilterChip(
                        selected = expiringOnly,
                        onClick = { expiringOnly = !expiringOnly },
                        label = { Text("Expiring soon") },
                    )
                }
            }

            when {
                state.loading -> LoadingContent()

                state.error != null -> EmptyState(
                    icon = Icons.Rounded.Inventory2,
                    title = "Couldn't load your products",
                    subtitle = state.error,
                )

                visible.isEmpty() -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.Inventory2,
                        title = if (state.products.isEmpty()) "No products yet" else "Nothing here",
                        subtitle = if (state.products.isEmpty()) {
                            "Tap \u002B Add Product to store your first invoice and warranty card."
                        } else {
                            "No warranties in this filter."
                        },
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(visible, key = { it.id }) { product ->
                        ProductCard(product = product, onClick = { onProductClick(product.id) })
                    }
                }
            }
        }
    }
}
