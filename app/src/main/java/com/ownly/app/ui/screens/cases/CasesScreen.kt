package com.ownly.app.ui.screens.cases

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import com.ownly.app.ui.components.EmptyState

/** Placeholder for the Issue Timeline module (built in Part 3). */
@Composable
fun CasesScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Text("My Cases", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 16.dp))
        EmptyState(
            icon = Icons.AutoMirrored.Rounded.ListAlt,
            title = "No cases yet",
            subtitle = "When a product develops a fault, tap \u0022Report a Problem\u0022 on it to open a case with a dated timeline. Arrives in the next update.",
            modifier = Modifier.padding(top = 24.dp),
        )
    }
}
