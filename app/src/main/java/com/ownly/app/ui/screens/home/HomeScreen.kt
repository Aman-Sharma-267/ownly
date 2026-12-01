package com.ownly.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ownly.app.OwnlyApplication
import com.ownly.app.R
import com.ownly.app.data.model.WarrantyStatus
import com.ownly.app.ui.components.EmptyState
import com.ownly.app.ui.components.LoadingContent
import com.ownly.app.ui.components.ProductCard
import com.ownly.app.ui.theme.WarrantyExpired
import com.ownly.app.ui.theme.WarrantyExpiring
import com.ownly.app.ui.theme.WarrantyHealthy

private const val FILTER_ALL = 0
private const val FILTER_ACTIVE = 1
private const val FILTER_EXPIRING = 2
private const val FILTER_EXPIRED = 3

@Composable
fun HomeScreen(
    onProductClick: (String) -> Unit,
    onAddProduct: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: ProductsViewModel = viewModel(factory = ProductsViewModel.factory(app))
    val state by vm.uiState.collectAsStateWithLifecycle()

    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }

    val activeCount = state.products.count {
        WarrantyStatus.of(it.warrantyEndDate) == WarrantyStatus.HEALTHY
    }
    val expiringCount = state.products.count {
        WarrantyStatus.of(it.warrantyEndDate) == WarrantyStatus.EXPIRING
    }
    val expiredCount = state.products.count {
        WarrantyStatus.of(it.warrantyEndDate) == WarrantyStatus.EXPIRED
    }
    val attention = expiringCount + expiredCount

    val visible = when (filter) {
        FILTER_ACTIVE -> state.products.filter {
            WarrantyStatus.of(it.warrantyEndDate) == WarrantyStatus.HEALTHY
        }
        FILTER_EXPIRING -> state.products.filter {
            WarrantyStatus.of(it.warrantyEndDate) == WarrantyStatus.EXPIRING
        }
        FILTER_EXPIRED -> state.products.filter {
            WarrantyStatus.of(it.warrantyEndDate) == WarrantyStatus.EXPIRED
        }
        else -> state.products
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Image(
                painter = painterResource(R.drawable.ownly_wordmark),
                contentDescription = "Ownly",
                modifier = Modifier.height(28.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    state.loading -> "Loading your products…"
                    state.products.isEmpty() -> "Your warranty wallet"
                    attention > 0 -> "${state.products.size} products · $attention need attention"
                    else -> "${state.products.size} products · all covered"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.products.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Active",
                        count = activeCount,
                        accent = WarrantyHealthy,
                        selected = filter == FILTER_ACTIVE,
                        onClick = {
                            filter = if (filter == FILTER_ACTIVE) FILTER_ALL else FILTER_ACTIVE
                        },
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Expiring",
                        count = expiringCount,
                        accent = WarrantyExpiring,
                        selected = filter == FILTER_EXPIRING,
                        onClick = {
                            filter = if (filter == FILTER_EXPIRING) FILTER_ALL else FILTER_EXPIRING
                        },
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Expired",
                        count = expiredCount,
                        accent = WarrantyExpired,
                        selected = filter == FILTER_EXPIRED,
                        onClick = {
                            filter = if (filter == FILTER_EXPIRED) FILTER_ALL else FILTER_EXPIRED
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.products.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (filter) {
                            FILTER_ACTIVE -> "Active warranties"
                            FILTER_EXPIRING -> "Expiring soon"
                            FILTER_EXPIRED -> "Expired"
                            else -> "Products"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${visible.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when {
                state.loading -> LoadingContent()

                state.error != null -> EmptyState(
                    title = "Couldn't load your products",
                    subtitle = state.error,
                )

                visible.isEmpty() -> EmptyState(
                    title = if (state.products.isEmpty()) "No products yet" else "Nothing here",
                    subtitle = if (state.products.isEmpty()) {
                        "Tap Add to keep your first invoice and warranty in one place."
                    } else {
                        "Nothing in this filter — tap the tile again to see everything."
                    },
                    icon = if (state.products.isEmpty()) null else Icons.Rounded.Inventory2,
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visible, key = { it.id }) { product ->
                        ProductCard(product = product, onClick = { onProductClick(product.id) })
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddProduct,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Add") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(accent, CircleShape),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "$count",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
