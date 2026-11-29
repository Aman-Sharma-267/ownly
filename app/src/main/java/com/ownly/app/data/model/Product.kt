package com.ownly.app.data.model

/** One file attached to a product: invoice, warranty card or a product photo. */
data class Attachment(
    val id: String = "",
    val name: String = "",
    /** First page of the file; "ownly-file://<fileId>" for cloud-stored files. */
    val url: String = "",
    /** "invoice" | "warranty_card" | "photo" */
    val kind: String = "",
    /** "image" | "pdf" — the format the user picked, not how it is stored. */
    val mime: String = "image",
    /**
     * Firestore ids of the stored pages. PDFs are rendered to page images, so
     * a multi-page document has one id per page.
     */
    val pageIds: List<String> = emptyList(),
) {
    val pageCount: Int get() = pageIds.size.coerceAtLeast(1)

    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "url" to url,
        "kind" to kind,
        "mime" to mime,
        "pageIds" to pageIds,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): Attachment = Attachment(
            id = map["id"] as? String ?: "",
            name = map["name"] as? String ?: "",
            url = map["url"] as? String ?: "",
            kind = map["kind"] as? String ?: "photo",
            mime = map["mime"] as? String ?: "image",
            pageIds = (map["pageIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        )
    }
}

/** The central record of the app: a product the user owns. */
data class Product(
    val id: String = "",
    val name: String = "",
    val brand: String = "",
    val serialNumber: String = "",
    val store: String = "",
    val price: Double? = null,
    val purchaseDate: Long? = null,
    val warrantyEndDate: Long? = null,
    val photoUrl: String? = null,
    val attachments: List<Attachment> = emptyList(),
    val createdAt: Long = 0L,
) {
    val photos: List<Attachment> get() = attachments.filter { it.kind == KIND_PHOTO && it.mime == MIME_IMAGE }

    fun toMap(): Map<String, Any?> = mapOf(
        "name" to name,
        "brand" to brand,
        "serialNumber" to serialNumber,
        "store" to store,
        "price" to price,
        "purchaseDate" to purchaseDate,
        "warrantyEndDate" to warrantyEndDate,
        "photoUrl" to photoUrl,
        "attachments" to attachments.map { it.toMap() },
        "createdAt" to createdAt,
    )

    companion object {
        const val KIND_INVOICE = "invoice"
        const val KIND_WARRANTY_CARD = "warranty_card"
        const val KIND_PHOTO = "photo"
        const val MIME_IMAGE = "image"
        const val MIME_PDF = "pdf"

        fun fromSnapshot(id: String, map: Map<String, Any?>): Product {
            @Suppress("UNCHECKED_CAST")
            val rawAttachments = map["attachments"] as? List<Map<String, Any?>> ?: emptyList()
            return Product(
                id = id,
                name = map["name"] as? String ?: "",
                brand = map["brand"] as? String ?: "",
                serialNumber = map["serialNumber"] as? String ?: "",
                store = map["store"] as? String ?: "",
                price = (map["price"] as? Number)?.toDouble(),
                purchaseDate = (map["purchaseDate"] as? Number)?.toLong(),
                warrantyEndDate = (map["warrantyEndDate"] as? Number)?.toLong(),
                photoUrl = map["photoUrl"] as? String,
                attachments = rawAttachments.map { Attachment.fromMap(it) },
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L,
            )
        }
    }
}

/** Warranty status computed from the end date. */
enum class WarrantyStatus {
    NONE,        // no warranty date recorded
    EXPIRED,
    EXPIRING,    // within EXPIRING_WINDOW_DAYS
    HEALTHY,     // > EXPIRING_WINDOW_DAYS left
    ;

    companion object {
        const val EXPIRING_WINDOW_DAYS = 30

        fun of(warrantyEndDate: Long?, now: Long = System.currentTimeMillis()): WarrantyStatus {
            val end = warrantyEndDate ?: return NONE
            val daysLeft = (end - now) / MILLIS_PER_DAY
            return when {
                daysLeft < 0 -> EXPIRED
                daysLeft <= EXPIRING_WINDOW_DAYS -> EXPIRING
                else -> HEALTHY
            }
        }
    }
}

const val MILLIS_PER_DAY: Long = 86_400_000L

/** Days left until the warranty ends (negative = expired). */
fun daysLeft(warrantyEndDate: Long?, now: Long = System.currentTimeMillis()): Int {
    val end = warrantyEndDate ?: return Int.MAX_VALUE
    return ((end - now) / MILLIS_PER_DAY).toInt()
}
