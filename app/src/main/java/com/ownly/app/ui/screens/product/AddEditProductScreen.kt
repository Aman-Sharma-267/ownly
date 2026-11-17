package com.ownly.app.ui.screens.product

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.model.Product
import com.ownly.app.ui.components.LoadingContent
import com.ownly.app.ui.theme.Green

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    productId: String?,
    onDone: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: AddEditProductViewModel =
        viewModel(key = productId ?: "new", factory = AddEditProductViewModel.factory(app, productId))
    val state by vm.uiState.collectAsStateWithLifecycle()

    // Launchers
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4),
    ) { uris -> if (uris.isNotEmpty()) vm.addPhotos(uris) }
    val invoicePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::setInvoice)
    }
    val cardPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::setWarrantyCard)
    }

    // Date pickers
    var showPurchasePicker by rememberSaveable { mutableStateOf(false) }
    var showWarrantyPicker by rememberSaveable { mutableStateOf(false) }
    val purchasePickerState = androidx.compose.material3.rememberDatePickerState()
    val warrantyPickerState = androidx.compose.material3.rememberDatePickerState()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (productId == null) "Add Product" else "Edit Product") },
            navigationIcon = {
                IconButton(onClick = onDone) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            },
            actions = {
                TextButton(
                    onClick = vm::save,
                    enabled = state.name.isNotBlank() && !state.saving && !state.loading,
                ) {
                    Text(if (state.saving) "Saving…" else "Save", fontWeight = FontWeight.SemiBold)
                }
            },
        )

        if (state.loading) {
            LoadingContent("Loading product…")
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            // ---- Scan invoice (wired up in Part 2) ----
            FilledTonalButton(
                onClick = {},
                enabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Scan Invoice")
            }
            Text(
                "Point at your invoice — we'll fill in the details for you. Arrives in the next update.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                HorizontalDivider(Modifier.weight(1f))
                Text(
                    "  or fill in manually  ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(Modifier.weight(1f))
            }

            LabeledField("Product name *", state.name, vm::setName)
            LabeledField("Brand", state.brand, vm::setBrand)
            LabeledField("Serial number", state.serialNumber, vm::setSerialNumber)
            LabeledField("Store", state.store, vm::setStore)
            LabeledField(
                "Price",
                state.priceText,
                vm::setPriceText,
                keyboardType = KeyboardType.Number,
                prefix = "₹ ",
            )

            // Purchase date
            DatePickerField(
                label = "Purchase date",
                value = state.purchaseDate,
                onClear = { vm.setPurchaseDate(null) },
            ) { showPurchasePicker = true }

            // Warranty quick chips + end date
            Text(
                "Warranty",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf("6 mo" to 6, "1 yr" to 12, "2 yr" to 24, "3 yr" to 36).forEach { (label, months) ->
                    FilterChip(
                        selected = false,
                        onClick = { vm.applyWarrantyMonths(months) },
                        label = { Text(label) },
                    )
                }
            }
            DatePickerField(
                label = "Warranty ends on",
                value = state.warrantyEnd,
                onClear = { vm.setWarrantyEnd(null) },
            ) { showWarrantyPicker = true }

            // ---- Attachments ----
            Text(
                "Product photos",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp),
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                items(state.newPhotos, key = { it.uri.toString() }) { file ->
                    EditableThumb(uri = file.uri, onRemove = { vm.removeNewFile(file) })
                }
                items(state.existingPhotos, key = { it.id }) { attachment ->
                    EditableThumb(uri = null, url = attachment.url, onRemove = { vm.removeExisting(attachment) })
                }
                item {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = "Add photos")
                    }
                }
            }

            AttachmentChipRow(
                title = "Invoice",
                existing = state.existingInvoice,
                newFile = state.newInvoice,
                onAdd = {
                    invoicePicker.launch(arrayOf("image/*", "application/pdf"))
                },
                onRemoveNew = { state.newInvoice?.let(vm::removeNewFile) },
                onRemoveExisting = { state.existingInvoice?.let(vm::removeExisting) },
            )
            AttachmentChipRow(
                title = "Warranty card",
                existing = state.existingWarrantyCard,
                newFile = state.newWarrantyCard,
                onAdd = {
                    cardPicker.launch(arrayOf("image/*", "application/pdf"))
                },
                onRemoveNew = { state.newWarrantyCard?.let(vm::removeNewFile) },
                onRemoveExisting = { state.existingWarrantyCard?.let(vm::removeExisting) },
            )

            // ---- Privacy note ----
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            ) {
                Text(
                    "Every AI suggestion will need your confirmation. Only invoice text is sent to the AI — never your images or files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }

            state.error?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = vm::save,
                enabled = state.name.isNotBlank() && !state.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(if (state.saving) "Saving…" else "Save product", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    // ---- Date picker dialogs ----
    if (showPurchasePicker) {
        DatePickerDialog(
            onDismissRequest = { showPurchasePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        purchasePickerState.selectedDateMillis?.let(vm::setPurchaseDate)
                        showPurchasePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = { TextButton({ showPurchasePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = purchasePickerState) }
    }
    if (showWarrantyPicker) {
        DatePickerDialog(
            onDismissRequest = { showWarrantyPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        warrantyPickerState.selectedDateMillis?.let(vm::setWarrantyEnd)
                        showWarrantyPicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = { TextButton({ showWarrantyPicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = warrantyPickerState) }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        prefix = prefix?.let { { Text(it) } },
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    value: Long?,
    onClear: () -> Unit,
    onOpen: () -> Unit,
) {
    OutlinedTextField(
        value = if (value != null) com.ownly.app.ui.components.formatDate(value) else "",
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = { Text("Pick a date") },
        trailingIcon = {
            Row {
                if (value != null) {
                    IconButton(onClick = onClear) { Icon(Icons.Rounded.Close, "Clear") }
                }
                TextButton(onClick = onOpen) { Text("Pick") }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clickable(onClick = onOpen),
        enabled = true,
    )
}

@Composable
private fun EditableThumb(
    uri: android.net.Uri?,
    url: String? = null,
    onRemove: () -> Unit,
) {
    Box(modifier = Modifier.size(72.dp)) {
        AsyncImage(
            model = uri ?: url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Remove",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun AttachmentChipRow(
    title: String,
    existing: com.ownly.app.data.model.Attachment?,
    newFile: com.ownly.app.data.repo.LocalFile?,
    onAdd: () -> Unit,
    onRemoveNew: () -> Unit,
    onRemoveExisting: () -> Unit,
) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        val current = existing ?: newFile
        if (current == null) {
            AssistChip(
                onClick = onAdd,
                label = { Text(if (title == "Invoice") "Add invoice" else "Add card") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        } else {
            AssistChip(
                onClick = {},
                label = {
                    Text(
                        when (current) {
                            is com.ownly.app.data.repo.LocalFile -> current.name
                            is com.ownly.app.data.model.Attachment -> current.name
                            else -> title
                        },
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { if (newFile != null) onRemoveNew() else onRemoveExisting() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove", Modifier.size(16.dp))
                    }
                },
            )
        }
    }
}
