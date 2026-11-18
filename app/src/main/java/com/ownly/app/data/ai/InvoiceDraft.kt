package com.ownly.app.data.ai

/**
 * What Gemini suggests after reading an invoice.
 * Everything here is only a suggestion until the user confirms it.
 */
data class InvoiceDraft(
    val name: String = "",
    val brand: String = "",
    val serialNumber: String = "",
    val store: String = "",
    val price: String = "",
    /** ISO yyyy-MM-dd, empty when unknown. */
    val purchaseDate: String = "",
    /** ISO yyyy-MM-dd, empty when unknown. */
    val warrantyEndDate: String = "",
)

/** A field extracted by AI, kept with its raw string so it stays editable. */
sealed class InvoiceParseResult {
    data class Success(val draft: InvoiceDraft) : InvoiceParseResult()
    data class Failure(val message: String) : InvoiceParseResult()
}
