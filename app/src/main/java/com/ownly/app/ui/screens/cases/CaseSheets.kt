package com.ownly.app.ui.screens.cases

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ownly.app.data.ai.IsoDate
import com.ownly.app.data.ai.SellerMessageDraft
import com.ownly.app.data.model.EventTypes
import com.ownly.app.ui.components.formatDate
import java.util.Calendar
import java.util.TimeZone

/** Today at midday, so the date reads correctly in every time zone. */
fun todayAtNoon(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/**
 * The Material date picker returns UTC midnight for the chosen day. Turn it
 * into midday local time so timeline dates never slip a day.
 */
fun pickedToLocalNoon(pickedMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = pickedMillis
    }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }.timeInMillis
}

/** The reverse: a local midday value as UTC midnight for the date picker. */
private fun localNoonToPickerDay(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }.timeInMillis
}

/** Sheet for adding a dated timeline entry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEventSheet(
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (type: String, notes: String, eventDate: Long, followUpDate: Long?) -> Unit,
) {
    var type by rememberSaveable { mutableStateOf(EventTypes.CALLED_SELLER) }
    var notes by rememberSaveable { mutableStateOf("") }
    var eventDate by rememberSaveable { mutableStateOf(todayAtNoon()) }
    var reminderOn by rememberSaveable { mutableStateOf(false) }
    var followUp by rememberSaveable { mutableStateOf(todayAtNoon()) }
    var showEventPicker by rememberSaveable { mutableStateOf(false) }
    var showFollowPicker by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Add an entry", style = MaterialTheme.typography.titleLarge)
            Text(
                "Record what you did or what the seller said. Dates make a complaint much stronger.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(16.dp))
            Text("What happened?", style = MaterialTheme.typography.labelLarge)
            EventTypeChips(selected = type, enabled = !saving, onSelect = { type = it })

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1_000) },
                label = { Text("Notes") },
                placeholder = { Text("What was said or agreed?") },
                minLines = 3,
                maxLines = 6,
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )

            DateButton(
                label = "Date",
                millis = eventDate,
                enabled = !saving,
                onClick = { showEventPicker = true },
                modifier = Modifier.padding(top = 12.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Follow-up reminder", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Get a notification to check back.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = reminderOn,
                    onCheckedChange = { reminderOn = it },
                    enabled = !saving,
                )
            }
            if (reminderOn) {
                DateButton(
                    label = "Follow up on",
                    millis = followUp,
                    enabled = !saving,
                    onClick = { showFollowPicker = true },
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    onSave(
                        type,
                        notes,
                        eventDate,
                        if (reminderOn) followUp else null,
                    )
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (saving) "Saving…" else "Save entry")
            }
            TextButton(
                onClick = onDismiss,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Cancel") }
        }
    }

    if (showEventPicker) {
        PickedDateDialog(
            initialMillis = eventDate,
            onDismiss = { showEventPicker = false },
            onPick = {
                eventDate = pickedToLocalNoon(it)
                showEventPicker = false
            },
        )
    }
    if (showFollowPicker) {
        PickedDateDialog(
            initialMillis = followUp,
            onDismiss = { showFollowPicker = false },
            onPick = {
                followUp = pickedToLocalNoon(it)
                showFollowPicker = false
            },
        )
    }
}

/** Paste text from a seller and let the AI turn it into a draft. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasteMessageSheet(
    busy: Boolean,
    onDismiss: () -> Unit,
    onExtract: (String) -> Unit,
) {
    var message by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Paste seller message", style = MaterialTheme.typography.titleLarge)
            Text(
                "Copy the WhatsApp, SMS or email text here. Only this text is sent to the AI, and nothing is saved until you confirm.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(8_000) },
                label = { Text("Message") },
                placeholder = { Text("Paste what the seller wrote…") },
                minLines = 6,
                maxLines = 12,
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onExtract(message) },
                enabled = message.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (busy) "Reading the message…" else "Read with AI")
            }
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Cancel") }
        }
    }
}

/**
 * Confirmation for the AI draft. Everything is editable; the entry is only
 * written when the user taps "Add to timeline".
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SellerDraftSheet(
    draft: SellerMessageDraft,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        type: String,
        notes: String,
        eventDate: Long,
        followUpDate: Long?,
        referenceNumber: String,
    ) -> Unit,
) {
    var type by remember(draft) { mutableStateOf(EventTypes.fromRaw(draft.type)) }
    var notes by remember(draft) { mutableStateOf(draft.summary) }
    var reference by remember(draft) { mutableStateOf(draft.referenceNumber) }
    var eventDate by remember(draft) {
        mutableStateOf(IsoDate.toMillis(draft.eventDate)?.let(::pickedToLocalNoon) ?: todayAtNoon())
    }
    var reminderOn by remember(draft) { mutableStateOf(draft.followUpDate.isNotBlank()) }
    var followUp by remember(draft) {
        mutableStateOf(IsoDate.toMillis(draft.followUpDate)?.let(::pickedToLocalNoon) ?: todayAtNoon())
    }
    var showEventPicker by rememberSaveable { mutableStateOf(false) }
    var showFollowPicker by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Check what we read", style = MaterialTheme.typography.titleLarge)
            Text(
                "This is an AI suggestion, not a fact. Correct anything that looks wrong — it is only saved when you tap \"Add to timeline\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(16.dp))
            Text("Type", style = MaterialTheme.typography.labelLarge)
            EventTypeChips(selected = type, enabled = !saving, onSelect = { type = it })

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1_000) },
                label = { Text("What the message says") },
                minLines = 3,
                maxLines = 6,
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
            OutlinedTextField(
                value = reference,
                onValueChange = { reference = it.take(80) },
                label = { Text("Reference number (optional)") },
                singleLine = true,
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )

            DateButton(
                label = "Date",
                millis = eventDate,
                enabled = !saving,
                onClick = { showEventPicker = true },
                modifier = Modifier.padding(top = 12.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Follow-up reminder", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Get a notification on the promised date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = reminderOn,
                    onCheckedChange = { reminderOn = it },
                    enabled = !saving,
                )
            }
            if (reminderOn) {
                DateButton(
                    label = "Follow up on",
                    millis = followUp,
                    enabled = !saving,
                    onClick = { showFollowPicker = true },
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    onConfirm(
                        type,
                        notes,
                        eventDate,
                        if (reminderOn) followUp else null,
                        reference,
                    )
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (saving) "Saving…" else "Add to timeline") }
            TextButton(
                onClick = onDismiss,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Discard") }
        }
    }

    if (showEventPicker) {
        PickedDateDialog(
            initialMillis = eventDate,
            onDismiss = { showEventPicker = false },
            onPick = {
                eventDate = pickedToLocalNoon(it)
                showEventPicker = false
            },
        )
    }
    if (showFollowPicker) {
        PickedDateDialog(
            initialMillis = followUp,
            onDismiss = { showFollowPicker = false },
            onPick = {
                followUp = pickedToLocalNoon(it)
                showFollowPicker = false
            },
        )
    }
}

/** AI-drafted summary with a copy button and a clear disclaimer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummarySheet(
    text: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Complaint summary", style = MaterialTheme.typography.titleLarge)
            Text(
                "Drafted from your timeline. Read it once and correct any detail before you send it to anyone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )

            OutlinedTextField(
                value = text,
                onValueChange = {},
                readOnly = true,
                minLines = 8,
                maxLines = 20,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            )

            Button(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("Ownly case summary", text))
                    copied = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .height(52.dp),
            ) { Text(if (copied) "Copied" else "Copy summary") }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }

            Spacer(Modifier.height(8.dp))
            Text(
                "Ownly is not a lawyer. This is an AI draft, not legal advice. Check every date and promise before using it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventTypeChips(selected: String, enabled: Boolean, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        EventTypes.selectable.forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onSelect(type) },
                label = { Text(EventTypes.label(type)) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun DateButton(
    label: String,
    millis: Long,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("$label: ${formatDate(millis)}", fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickedDateDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = localNoonToPickerDay(initialMillis))
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let(onPick)
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}
