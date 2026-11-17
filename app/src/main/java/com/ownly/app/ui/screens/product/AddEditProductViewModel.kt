package com.ownly.app.ui.screens.product

import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.Query
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.model.Attachment
import com.ownly.app.data.model.Product
import com.ownly.app.data.repo.LocalFile
import com.ownly.app.data.repo.ProductRepository
import java.util.Calendar
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormState(
    val name: String = "",
    val brand: String = "",
    val serialNumber: String = "",
    val store: String = "",
    val priceText: String = "",
    val purchaseDate: Long? = null,
    val warrantyEnd: Long? = null,
    // Not yet uploaded
    val newPhotos: List<LocalFile> = emptyList(),
    val newInvoice: LocalFile? = null,
    val newWarrantyCard: LocalFile? = null,
    // Already uploaded (edit mode)
    val existingPhotos: List<Attachment> = emptyList(),
    val existingInvoice: Attachment? = null,
    val existingWarrantyCard: Attachment? = null,
    val removed: List<Attachment> = emptyList(),
    // Meta
    val createdAt: Long = 0L,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
) {
    val isEdit: Boolean get() = existingPhotos.isNotEmpty() || existingInvoice != null ||
        existingWarrantyCard != null || removed.isNotEmpty() || createdAt != 0L
}

class AddEditProductViewModel(
    private val app: OwnlyApplication,
    private val productId: String?,
) : ViewModel() {

    private val repo: ProductRepository = app.productRepository

    private val _uiState = MutableStateFlow(FormState(loading = productId != null))
    val uiState: StateFlow<FormState> = _uiState.asStateFlow()

    init {
        if (productId != null) {
            viewModelScope.launch {
                try {
                    val product = repo.getProduct(productId)
                    _uiState.update { current ->
                        if (product == null) {
                            current.copy(loading = false, error = "Product not found")
                        } else {
                            current.copy(
                                loading = false,
                                name = product.name,
                                brand = product.brand,
                                serialNumber = product.serialNumber,
                                store = product.store,
                                priceText = product.price?.let { trimPrice(it) } ?: "",
                                purchaseDate = product.purchaseDate,
                                warrantyEnd = product.warrantyEndDate,
                                existingPhotos = product.photos,
                                existingInvoice = product.attachments.firstOrNull { it.kind == Product.KIND_INVOICE },
                                existingWarrantyCard = product.attachments.firstOrNull { it.kind == Product.KIND_WARRANTY_CARD },
                                createdAt = product.createdAt,
                            )
                        }
                    }
                } catch (e: Exception) {
                    _uiState.update { it.copy(loading = false, error = e.message) }
                }
            }
        }
    }

    // ---- Field setters ----

    fun setName(v: String) = _uiState.update { it.copy(name = v) }
    fun setBrand(v: String) = _uiState.update { it.copy(brand = v) }
    fun setSerialNumber(v: String) = _uiState.update { it.copy(serialNumber = v) }
    fun setStore(v: String) = _uiState.update { it.copy(store = v) }
    fun setPriceText(v: String) = _uiState.update { it.copy(priceText = v.filter { c -> c.isDigit() || c == '.' }) }
    fun setPurchaseDate(millis: Long?) = _uiState.update { it.copy(purchaseDate = millis) }
    fun setWarrantyEnd(millis: Long?) = _uiState.update { it.copy(warrantyEnd = millis) }

    /** Quick chip: set warranty end = purchase date + [months]. */
    fun applyWarrantyMonths(months: Int) = _uiState.update { state ->
        val base = state.purchaseDate ?: System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = base; add(Calendar.MONTH, months) }
        state.copy(warrantyEnd = cal.timeInMillis)
    }

    // ---- Pickers ----

    fun addPhotos(uris: List<Uri>) = _uiState.update { state ->
        val files = uris.map { LocalFile(it, displayName(it), Product.KIND_PHOTO, mimeFor(it)) }
        state.copy(newPhotos = state.newPhotos + files)
    }

    fun setInvoice(uri: Uri?) = _uiState.update { state ->
        if (uri == null) state else state.copy(newInvoice = LocalFile(uri, displayName(uri), Product.KIND_INVOICE, mimeFor(uri)))
    }

    fun setWarrantyCard(uri: Uri?) = _uiState.update { state ->
        if (uri == null) state else state.copy(newWarrantyCard = LocalFile(uri, displayName(uri), Product.KIND_WARRANTY_CARD, mimeFor(uri)))
    }

    fun removeNewFile(file: LocalFile) = _uiState.update { state ->
        when {
            state.newPhotos.any { it.uri == file.uri } ->
                state.copy(newPhotos = state.newPhotos.filterNot { it.uri == file.uri })
            state.newInvoice?.uri == file.uri -> state.copy(newInvoice = null)
            state.newWarrantyCard?.uri == file.uri -> state.copy(newWarrantyCard = null)
            else -> state
        }
    }

    fun removeExisting(attachment: Attachment) = _uiState.update { state ->
        when (attachment.kind) {
            Product.KIND_PHOTO -> state.copy(
                existingPhotos = state.existingPhotos.filterNot { it.id == attachment.id },
                removed = state.removed + attachment,
            )
            Product.KIND_INVOICE -> state.copy(
                existingInvoice = null,
                removed = state.removed + attachment,
            )
            else -> state.copy(
                existingWarrantyCard = null,
                removed = state.removed + attachment,
            )
        }
    }

    // ---- Save ----

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank() || state.saving || state.loading) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val kept = buildList {
                    state.existingPhotos.forEach { add(it) }
                    state.existingInvoice?.let { add(it) }
                    state.existingWarrantyCard?.let { add(it) }
                }
                val product = Product(
                    id = productId ?: "",
                    name = state.name.trim(),
                    brand = state.brand.trim(),
                    serialNumber = state.serialNumber.trim(),
                    store = state.store.trim(),
                    price = state.priceText.toDoubleOrNull(),
                    purchaseDate = state.purchaseDate,
                    warrantyEndDate = state.warrantyEnd,
                    attachments = kept,
                    createdAt = if (state.createdAt != 0L) state.createdAt else System.currentTimeMillis(),
                )
                val files = buildList {
                    addAll(state.newPhotos)
                    state.newInvoice?.let { add(it) }
                    state.newWarrantyCard?.let { add(it) }
                }
                if (productId == null) {
                    repo.addProduct(product, files)
                } else {
                    repo.updateProduct(product, files, state.removed)
                }
                _uiState.update { it.copy(saving = false, saved = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(saving = false, error = e.message ?: "Could not save") }
            }
        }
    }

    // ---- Helpers ----

    private fun displayName(uri: Uri): String {
        val resolver = app.contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                cursor.getString(idx)?.let { return it }
            }
        }
        return uri.lastPathSegment ?: "file"
    }

    private fun mimeFor(uri: Uri): String {
        val type = app.contentResolver.getType(uri)
        return if (type == "application/pdf") Product.MIME_PDF else Product.MIME_IMAGE
    }

    private fun trimPrice(d: Double): String =
        if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

    companion object {
        fun factory(app: OwnlyApplication, productId: String?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { AddEditProductViewModel(app, productId) }
            }
    }
}
