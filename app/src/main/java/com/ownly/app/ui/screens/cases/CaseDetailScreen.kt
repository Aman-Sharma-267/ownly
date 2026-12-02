package com.ownly.app.ui.screens.cases

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ownly.app.OwnlyApplication
import com.ownly.app.R
import com.ownly.app.data.model.EventTypes
import com.ownly.app.data.model.TimelineEvent
import com.ownly.app.ui.components.LoadingContent
import com.ownly.app.ui.components.formatDate
import com.ownly.app.ui.theme.WarrantyExpiring

/** One case: facts, status toggle, six-month timeline and the three AI actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
    caseId: String,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onDeleted: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: CaseDetailViewModel = viewModel(factory = CaseDetailViewModel.factory(app, caseId))
    val state by vm.uiState.collectAsStateWithLifecycle()

    var showAddEvent by rememberSaveable { mutableStateOf(false) }
    var showPaste by rememberSaveable { mutableStateOf(false) }
    var showDeleteCase by rememberSaveable { mutableStateOf(false) }
    var eventToDelete by remember { mutableStateOf<TimelineEvent?>(null) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onDeleted()
    }
    // Once the AI has read the pasted message, move to the confirmation sheet.
    LaunchedEffect(state.sellerDraft) {
        if (state.sellerDraft != null) showPaste = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = { Text("Case") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.case != null) {
                        IconButton(onClick = { showDeleteCase = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete case",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        val current = state.case
        when {
            state.loading -> LoadingContent("Loading case…")

            current == null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(state.error ?: "Case not found", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onBack) { Text("Go back") }
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(current.title, style = MaterialTheme.typography.headlineSmall)
                        if (current.productName.isNotBlank()) {
                            Text(
                                current.productName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    CaseStatusBadge(current.resolved)
                }

                Spacer(Modifier.height(12.dp))

                // ---- Facts ----
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        FactRow("Opened", formatDate(current.createdAt))
                        current.resolvedAt?.let { FactRow("Resolved", formatDate(it)) }
                        if (!current.resolved) {
                            current.nextFollowUp?.let {
                                FactRow(
                                    label = "Next follow-up",
                                    value = formatDate(it),
                                    valueColor = if (it >= System.currentTimeMillis()) WarrantyExpiring else null,
                                )
                            }
                        }
                        FactRow(
                            "Timeline",
                            "${current.events.size} ${if (current.events.size == 1) "entry" else "entries"}",
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                        Text("Status", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            FilterChip(
                                selected = !current.resolved,
                                onClick = { vm.setResolved(false) },
                                enabled = !state.saving,
                                label = { Text("Open") },
                            )
                            FilterChip(
                                selected = current.resolved,
                                onClick = { vm.setResolved(true) },
                                enabled = !state.saving,
                                label = { Text("Resolved") },
                            )
                        }
                    }
                }

                // ---- Actions ----
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { showAddEvent = true },
                    enabled = !state.saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add entry")
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showPaste = true },
                        enabled = !state.saving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste message")
                    }
                    OutlinedButton(
                        onClick = { vm.draftSummary() },
                        enabled = !state.saving && !state.summaryBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Draft summary")
                    }
                }
                if (current.productId.isNotBlank()) {
                    TextButton(
                        onClick = { onOpenProduct(current.productId) },
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_product_box),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Open product")
                    }
                }

                // ---- Timeline ----
                Spacer(Modifier.height(16.dp))
                Text("Timeline", style = MaterialTheme.typography.titleLarge)
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                )

                val ordered = current.events.sortedWith(
                    compareBy({ it.eventDate }, { it.createdAt }),
                )
                ordered.forEachIndexed { index, event ->
                    TimelineRow(
                        event = event,
                        isLast = index == ordered.lastIndex,
                        onDelete = if (event.type == EventTypes.CREATED) {
                            null
                        } else {
                            { eventToDelete = event }
                        },
                    )
                }

                if (ordered.size <= 1) {
                    Text(
                        "Add what happened next — a call, a visit, a message, or a promise the seller made.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }

    // ---- Add entry ----
    if (showAddEvent) {
        AddEventSheet(
            saving = state.saving,
            onDismiss = { showAddEvent = false },
            onSave = { type, notes, eventDate, followUp ->
                showAddEvent = false
                vm.addEvent(type, notes, eventDate, followUp)
            },
        )
    }

    // ---- Paste message → AI draft ----
    if (showPaste) {
        PasteMessageSheet(
            busy = state.sellerBusy,
            onDismiss = { showPaste = false },
            onExtract = vm::extractSellerMessage,
        )
    }
    state.sellerDraft?.let { draft ->
        SellerDraftSheet(
            draft = draft,
            saving = state.saving,
            onDismiss = vm::dismissSellerDraft,
            onConfirm = { type, notes, eventDate, followUp, reference ->
                vm.confirmSellerDraft(type, notes, eventDate, followUp, reference)
            },
        )
    }

    // ---- Draft summary ----
    if (state.summaryBusy) {
        Dialog(onDismissRequest = {}) {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text("Drafting your summary…", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Only your timeline text is sent to the AI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    state.summary?.let { text ->
        SummarySheet(text = text, onDismiss = vm::dismissSummary)
    }

    // ---- Confirmations and errors ----
    if (showDeleteCase && state.case != null) {
        AlertDialog(
            onDismissRequest = { showDeleteCase = false },
            title = { Text("Delete this case?") },
            text = { Text("Its timeline, notes and follow-up reminders will be removed. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteCase = false
                        vm.deleteCase()
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteCase = false }) { Text("Cancel") } },
        )
    }

    eventToDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text("Delete this entry?") },
            text = {
                Text(
                    "${EventTypes.label(event.type)} · ${formatDate(event.eventDate)}" +
                        if (event.notes.isNotBlank()) "\n\n${event.notes}" else "",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        eventToDelete = null
                        vm.deleteEvent(event.id)
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { eventToDelete = null }) { Text("Cancel") } },
        )
    }

    state.sellerError?.let { error ->
        AlertDialog(
            onDismissRequest = vm::dismissSellerError,
            title = { Text("Couldn't read the message") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = vm::dismissSellerError) { Text("OK") } },
        )
    }

    state.summaryError?.let { error ->
        AlertDialog(
            onDismissRequest = vm::dismissSummaryError,
            title = { Text("Couldn't draft a summary") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = vm::dismissSummaryError) { Text("OK") } },
        )
    }

    state.actionError?.let { error ->
        AlertDialog(
            onDismissRequest = vm::dismissActionError,
            title = { Text("Couldn't save that") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = vm::dismissActionError) { Text("OK") } },
        )
    }
}

@Composable
private fun FactRow(
    label: String,
    value: String,
    valueColor: Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}
