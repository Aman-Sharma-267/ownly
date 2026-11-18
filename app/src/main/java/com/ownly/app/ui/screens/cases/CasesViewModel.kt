package com.ownly.app.ui.screens.cases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.model.Case
import com.ownly.app.data.repo.CaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CasesUiState(
    val loading: Boolean = true,
    val cases: List<Case> = emptyList(),
    val error: String? = null,
)

class CasesViewModel(repo: CaseRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CasesUiState())
    val uiState: StateFlow<CasesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repo.observeCases().collect { list ->
                    _uiState.update {
                        CasesUiState(
                            loading = list == null,
                            cases = list ?: it.cases,
                            error = null,
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, error = e.message ?: "Could not load your cases.")
                }
            }
        }
    }

    companion object {
        fun factory(app: OwnlyApplication): ViewModelProvider.Factory = viewModelFactory {
            initializer { CasesViewModel(app.caseRepository) }
        }
    }
}
