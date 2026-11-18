package com.ownly.app.ui.screens.product

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ownly.app.data.ai.InvoiceDraft

/** Choose how to provide the invoice photo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanSourceSheet(
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                "Read an invoice",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                "The text is read on your device, then AI fills the form. Only text is sent — never the photo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            ListItem(
                headlineContent = { Text("Take a photo") },
                supportingContent = { Text("Use the camera on your invoice") },
                leadingContent = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onCamera),
            )
            ListItem(
                headlineContent = { Text("Choose from gallery") },
                supportingContent = { Text("Pick an existing picture of the invoice") },
                leadingContent = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onGallery),
            )
        }
    }
}

/** Blocking progress while OCR + AI run. */
@Composable
fun ScanProgressDialog(stage: String?) {
    Dialog(onDismissRequest = {}) {
        ElevatedCard {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text(
                    stage ?: "Reading…",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Only the invoice text is sent to the AI — never your photo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Review sheet shown after scanning. Every field is editable and nothing is
 * saved until the user taps "Use these details".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceReviewSheet(
    draft: InvoiceDraft,
    onDismiss: () -> Unit,
    onConfirm: (InvoiceDraft) -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.name) }
    var brand by remember(draft) { mutableStateOf(draft.brand) }
    var serial by remember(draft) { mutableStateOf(draft.serialNumber) }
    var store by remember(draft) { mutableStateOf(draft.store) }
    var price by remember(draft) { mutableStateOf(draft.price) }
    var purchase by remember(draft) { mutableStateOf(draft.purchaseDate) }
    var warranty by remember(draft) { mutableStateOf(draft.warrantyEndDate) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Check what we read", style = MaterialTheme.typography.titleLarge)
            Text(
                "These are AI suggestions. Correct anything that looks wrong — nothing is saved until you confirm.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )

            DraftField("Product name", name, draft.name, { name = it })
            DraftField("Brand", brand, draft.brand, { brand = it })
            DraftField("Store", store, draft.store, { store = it })
            DraftField("Serial number", serial, draft.serialNumber, { serial = it })
            DraftField(
                "Price",
                price,
                draft.price,
                { price = it.filter { c -> c.isDigit() || c == '.' } },
                keyboardType = KeyboardType.Number,
                prefix = "₹ ",
            )
            DraftField(
                "Purchase date",
                purchase,
                draft.purchaseDate,
                { purchase = it },
                hint = "YYYY-MM-DD",
            )
            DraftField(
                "Warranty ends",
                warranty,
                draft.warrantyEndDate,
                { warranty = it },
                hint = "YYYY-MM-DD",
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    onConfirm(
                        draft.copy(
                            name = name,
                            brand = brand,
                            serialNumber = serial,
                            store = store,
                            price = price,
                            purchaseDate = purchase,
                            warrantyEndDate = warranty,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Use these details")
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Discard")
            }
        }
    }
}

@Composable
private fun DraftField(
    label: String,
    value: String,
    original: String,
    onValueChange: (String) -> Unit,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        placeholder = { Text(hint ?: "Not found") },
        prefix = prefix?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText = if (original.isBlank()) {
            { Text("Not found on the invoice — fill in if you can") }
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    )
}
