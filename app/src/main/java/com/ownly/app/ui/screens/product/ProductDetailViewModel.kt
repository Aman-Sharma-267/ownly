package com.ownly.app.ui.screens.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.model.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductDetailUiState(
    val loading: Boolean = true,
    val product: Product? = null,
    val deleting: Boolean = false,
    val error: String? = null,
)

class ProductDetailViewModel(
    private val app: OwnlyApplication,
    private val productId: String,
) : ViewModel() {

    private val repo = app.productRepository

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
                repo.deleteProduct(product)
            } catch (e: Exception) {
                _uiState.update { it.copy(deleting = false, error = e.message) }
            }
        }
    }

    companion object {
        fun factory(app: OwnlyApplication, productId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ProductDetailViewModel(app, productId) }
            }
    }
}
