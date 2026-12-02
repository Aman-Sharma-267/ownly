package com.ownly.app.ui.screens.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ownly.app.OwnlyApplication
import com.ownly.app.R
import com.ownly.app.data.model.Attachment
import com.ownly.app.data.model.Product
import com.ownly.app.ui.components.CloudImage
import com.ownly.app.ui.components.LoadingContent
import com.ownly.app.ui.components.WarrantyBadge
import com.ownly.app.ui.components.formatDate
import com.ownly.app.ui.components.formatPrice
import com.ownly.app.ui.theme.BrandMist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    onOpenCase: (String) -> Unit,
    onOpenDocument: (Attachment) -> Unit,
) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: ProductDetailViewModel = viewModel(factory = ProductDetailViewModel.factory(app, productId))
    val state by vm.uiState.collectAsStateWithLifecycle()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReportDialog by rememberSaveable { mutableStateOf(false) }
    var problemTitle by rememberSaveable { mutableStateOf("") }

    val product = state.product

    // A new case is open → show it.
    LaunchedEffect(state.createdCaseId) {
        val caseId = state.createdCaseId ?: return@LaunchedEffect
        vm.consumeCreatedCase()
        onOpenCase(caseId)
    }

    // Wait for the delete to finish before leaving the screen.
    LaunchedEffect(state.deleted) {
        if (state.deleted) onDeleted()
    }

    Scaffold { padding ->
        when {
            state.loading -> LoadingContent("Loading product…")

            product == null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(state.error ?: "Product not found", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onBack) { Text("Go back") }
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
            ) {
                // ---- Top bar ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }

                // ---- Hero photo ----
                if (product.photos.isNotEmpty()) {
                    CloudImage(
                        model = product.photos.first().url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(BrandMist),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_product_box),
                                    contentDescription = null,
                                    modifier = Modifier.size(76.dp),
                                )
                            }
                        }
                    }
                }

                // ---- Title block ----
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(product.name.ifBlank { "Unnamed product" }, style = MaterialTheme.typography.headlineMedium)
                    val sub = product.brand.ifBlank { null }
                    if (sub != null) {
                        Text(sub, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (product.serialNumber.isNotBlank()) {
                        Text(
                            "SN: ${product.serialNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    WarrantyBadge(product.warrantyEndDate)
                }

                // ---- Details ----
                SectionTitle("Details")
                DetailRow("Store", product.store.ifBlank { "—" })
                DetailRow("Price", product.price?.let { formatPrice(it) } ?: "—")
                DetailRow("Purchased", product.purchaseDate?.let { formatDate(it) } ?: "—")
                DetailRow("Warranty ends", product.warrantyEndDate?.let { formatDate(it) } ?: "No date on record")

                // ---- Documents ----
                SectionTitle("Documents")
                val docs = product.attachments.filter { it.kind != Product.KIND_PHOTO }
                if (docs.isEmpty()) {
                    Text(
                        "No invoice or warranty card attached yet — add them from the edit screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(docs, key = { it.id }) { doc ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { onOpenDocument(doc) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(doc.name, style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (product.photos.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(product.photos.drop(1), key = { it.id }) { photo ->
                            CloudImage(
                                model = photo.url,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenDocument(photo) },
                            )
                        }
                    }
                }

                // ---- Report a problem ----
                Spacer(Modifier.height(24.dp))
                FilledTonalButton(
                    onClick = {
                        problemTitle = ""
                        showReportDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp),
                ) {
                    Icon(Icons.Rounded.ReportProblem, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Report a Problem", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Keeps a dated record of what the seller promised.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp),
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showDeleteDialog && product != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${product.name}?") },
            text = { Text("This also deletes its invoice, warranty card and photos. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.deleteProduct()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ showDeleteDialog = false }) { Text("Cancel") } },
        )
    }

    if (state.deleting) {
        Dialog(onDismissRequest = {}) {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text("Deleting…", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Removing the product, its documents and its cases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showReportDialog && product != null) {
        AlertDialog(
            onDismissRequest = { if (!state.creatingCase) showReportDialog = false },
            title = { Text("Report a problem") },
            text = {
                Column {
                    Text("Describe the problem in a few words. A case with a dated timeline will be opened for ${product.name.ifBlank { "this product" }}.")
                    OutlinedTextField(
                        value = problemTitle,
                        onValueChange = { problemTitle = it.take(120) },
                        label = { Text("What went wrong?") },
                        placeholder = { Text("e.g. Screen flickers after two weeks") },
                        singleLine = true,
                        enabled = !state.creatingCase,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReportDialog = false
                        vm.createCase(problemTitle)
                    },
                    enabled = problemTitle.isNotBlank() && !state.creatingCase,
                ) {
                    Text(if (state.creatingCase) "Opening…" else "Open case")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showReportDialog = false },
                    enabled = !state.creatingCase,
                ) { Text("Cancel") }
            },
        )
    }

    state.caseError?.let { error ->
        AlertDialog(
            onDismissRequest = vm::dismissCaseError,
            title = { Text("Couldn't open the case") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = vm::dismissCaseError) { Text("OK") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.titleLarge)
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}
