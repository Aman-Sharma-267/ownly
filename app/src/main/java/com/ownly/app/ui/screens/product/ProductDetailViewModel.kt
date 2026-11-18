package com.ownly.app.ui.screens.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.model.Product
import com.ownly.app.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductDetailUiState(
    val loading: Boolean = true,
    val product: Product? = null,
    val deleting: Boolean = false,
    val deleted: Boolean = false,
    val error: String? = null,
    // "Report a problem"
    val creatingCase: Boolean = false,
    val createdCaseId: String? = null,
    val caseError: String? = null,
)

class ProductDetailViewModel(
    private val app: OwnlyApplication,
    private val productId: String,
) : ViewModel() {

    private val repo = app.productRepository
    private val caseRepo = app.caseRepository

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val product = repo.getProduct(productId)
                _uiState.update {
                    ProductDetailUiState(loading = false, product = product, error = if (product == null) "Product not found" else null)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun deleteProduct() {
        val product = _uiState.value.product ?: return
        _uiState.update { it.copy(deleting = true) }
        viewModelScope.launch {
            try {
                val deletedCaseIds = repo.deleteProduct(product)
                deletedCaseIds.forEach { ReminderScheduler.cancelFollowUp(app, it) }
                _uiState.update { it.copy(deleting = false, deleted = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(deleting = false, error = e.message) }
            }
        }
    }

    /** Opens a case (with a dated timeline) for the problem the user described. */
    fun createCase(title: String) {
        val product = _uiState.value.product ?: return
        if (title.isBlank() || _uiState.value.creatingCase) return

        _uiState.update { it.copy(creatingCase = true, caseError = null) }
        viewModelScope.launch {
            try {
                val id = caseRepo.createCase(
                    productId = product.id,
                    productName = product.name.ifBlank { "Unnamed product" },
                    title = title.trim(),
                )
                _uiState.update { it.copy(creatingCase = false, createdCaseId = id) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        creatingCase = false,
                        caseError = e.message ?: "Could not open the case. Try again.",
                    )
                }
            }
        }
    }

    fun consumeCreatedCase() = _uiState.update { it.copy(createdCaseId = null) }

    fun dismissCaseError() = _uiState.update { it.copy(caseError = null) }

    companion object {
        fun factory(app: OwnlyApplication, productId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ProductDetailViewModel(app, productId) }
            }
    }
}
