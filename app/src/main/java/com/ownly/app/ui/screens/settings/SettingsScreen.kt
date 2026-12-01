package com.ownly.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ownly.app.OwnlyApplication

@Composable
fun SettingsScreen(onOpenHelp: () -> Unit) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(app))
    val user by vm.user.collectAsStateWithLifecycle()
    val remindersEnabled by vm.remindersEnabled.collectAsStateWithLifecycle()
    val leadDays by vm.leadDays.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 16.dp))
        Spacer(Modifier.height(16.dp))

        // ---- Account card ----
        ElevatedCard(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        user?.displayName?.ifBlank { null } ?: "Ownly user",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        user?.email ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // ---- Reminders ----
        Text(
            "Reminders",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Warranty reminders", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Get notified before a warranty expires.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = remindersEnabled, onCheckedChange = vm::setRemindersEnabled)
        }
        LeadDaysChips(
            leadDays = leadDays,
            enabled = remindersEnabled,
            onSelect = vm::setLeadDays,
        )
        TextButton(
            onClick = vm::checkForRemindersNow,
            enabled = remindersEnabled,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text("Check for reminders now")
        }

        // ---- Help ----
        Text(
            "Support",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ListItem(
            headlineContent = { Text("Help & Consumer Helpline") },
            supportingContent = { Text("How to escalate, plus official helpline contacts") },
            leadingContent = {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            trailingContent = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
            modifier = Modifier.clickable(onClick = onOpenHelp),
        )

        // ---- About ----
        Text(
            "About",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            "Ownly keeps your purchase documents together, reminds you before a warranty expires and helps you follow up if a problem arises. Your records stay private to your account.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )

        // ---- Sign out ----
        Spacer(Modifier.height(32.dp))
        OutlinedButton(
            onClick = vm::signOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign out")
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Ownly v1.0 · Made for MCA Sem 1 Capstone",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LeadDaysChips(
    leadDays: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    Column(Modifier.padding(top = 4.dp)) {
        Text(
            "Remind me",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            listOf(7, 15, 30, 45).forEach { days ->
                FilterChip(
                    selected = leadDays == days,
                    onClick = { onSelect(days) },
                    label = { Text("$days days") },
                    enabled = enabled,
                )
            }
        }
    }
}
