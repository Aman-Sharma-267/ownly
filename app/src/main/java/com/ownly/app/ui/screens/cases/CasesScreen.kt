package com.ownly.app.ui.screens.cases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import com.ownly.app.ui.components.EmptyState
import com.ownly.app.ui.components.LoadingContent

@Composable
private fun selectedChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
)

private const val FILTER_OPEN = "open"
private const val FILTER_RESOLVED = "resolved"
private const val FILTER_ALL = "all"

/** Every case the user has opened, filterable by status. */
@Composable
fun CasesScreen(onCaseClick: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as OwnlyApplication
    val vm: CasesViewModel = viewModel(factory = CasesViewModel.factory(app))
    val state by vm.uiState.collectAsStateWithLifecycle()

    var filter by rememberSaveable { mutableStateOf(FILTER_OPEN) }

    val open = state.cases.filterNot { it.resolved }
    val resolved = state.cases.filter { it.resolved }
    val visible = when (filter) {
        FILTER_OPEN -> open
        FILTER_RESOLVED -> resolved
        else -> state.cases
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            "Cases",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            when {
                state.loading -> "Loading…"
                state.cases.isEmpty() -> "Faults and follow-ups"
                open.isEmpty() -> "Everything is resolved"
                else -> "${open.size} open · ${resolved.size} resolved"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filter == FILTER_OPEN,
                onClick = { filter = FILTER_OPEN },
                label = { Text("Open (${open.size})") },
                colors = selectedChipColors(),
            )
            FilterChip(
                selected = filter == FILTER_RESOLVED,
                onClick = { filter = FILTER_RESOLVED },
                label = { Text("Resolved (${resolved.size})") },
                colors = selectedChipColors(),
            )
            FilterChip(
                selected = filter == FILTER_ALL,
                onClick = { filter = FILTER_ALL },
                label = { Text("All") },
                colors = selectedChipColors(),
            )
        }

        when {
            state.loading -> LoadingContent()

            state.error != null -> EmptyState(
                title = "Couldn't load your cases",
                subtitle = state.error,
            )

            visible.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyState(
                    title = when (filter) {
                        FILTER_OPEN -> if (state.cases.isEmpty()) "No cases yet" else "No open cases"
                        FILTER_RESOLVED -> "Nothing resolved yet"
                        else -> "No cases yet"
                    },
                    subtitle = if (state.cases.isEmpty()) {
                        "When something goes wrong, open the product and tap Report a Problem."
                    } else {
                        "Nothing in this filter."
                    },
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(visible, key = { it.id }) { case ->
                    CaseCard(case = case, onClick = { onCaseClick(case.id) })
                }
            }
        }
    }
}
