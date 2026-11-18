package com.ownly.app.data.model

/** One dated entry in a case timeline. */
data class TimelineEvent(
    val id: String = "",
    /** One of [EventTypes]. */
    val type: String = EventTypes.NOTE,
    val notes: String = "",
    val eventDate: Long = 0L,
    val referenceNumber: String = "",
    /** Promised date / follow-up date, if this event set one. */
    val followUpDate: Long? = null,
    val createdAt: Long = 0L,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "type" to type,
        "notes" to notes,
        "eventDate" to eventDate,
        "referenceNumber" to referenceNumber,
        "followUpDate" to followUpDate,
        "createdAt" to createdAt,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): TimelineEvent = TimelineEvent(
            id = map["id"] as? String ?: "",
            type = map["type"] as? String ?: EventTypes.NOTE,
            notes = map["notes"] as? String ?: "",
            eventDate = (map["eventDate"] as? Number)?.toLong() ?: 0L,
            referenceNumber = map["referenceNumber"] as? String ?: "",
            followUpDate = (map["followUpDate"] as? Number)?.toLong(),
            createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L,
        )
    }
}

/** A product problem, tracked as a dated timeline. */
data class Case(
    val id: String = "",
    val productId: String = "",
    /** Denormalised so the list works without loading each product. */
    val productName: String = "",
    val title: String = "",
    val resolved: Boolean = false,
    val createdAt: Long = 0L,
    val resolvedAt: Long? = null,
    val events: List<TimelineEvent> = emptyList(),
) {
    val lastEvent: TimelineEvent? get() = events.maxByOrNull { it.eventDate }

    /**
     * The soonest follow-up date that has not passed. When every follow-up is
     * in the past, the most recent one is returned so the UI can still show it.
     */
    val nextFollowUp: Long? get() {
        val dated = events.mapNotNull { it.followUpDate }.filter { it > 0 }
        if (dated.isEmpty()) return null
        val now = System.currentTimeMillis()
        return dated.filter { it >= now }.minOrNull() ?: dated.maxOrNull()
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "title" to title,
        "resolved" to resolved,
        "createdAt" to createdAt,
        "resolvedAt" to resolvedAt,
        "events" to events.map { it.toMap() },
    )

    companion object {
        fun fromSnapshot(id: String, map: Map<String, Any?>): Case {
            @Suppress("UNCHECKED_CAST")
            val rawEvents = map["events"] as? List<Map<String, Any?>> ?: emptyList()
            return Case(
                id = id,
                productId = map["productId"] as? String ?: "",
                productName = map["productName"] as? String ?: "",
                title = map["title"] as? String ?: "",
                resolved = map["resolved"] as? Boolean ?: false,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L,
                resolvedAt = (map["resolvedAt"] as? Number)?.toLong(),
                events = rawEvents.map { TimelineEvent.fromMap(it) },
            )
        }
    }
}

/** Timeline event types and their display labels. */
object EventTypes {
    const val CREATED = "created"
    const val CALLED_SELLER = "called_seller"
    const val VISITED_STORE = "visited_store"
    const val SENT_MESSAGE = "sent_message"
    const val RECEIVED_REPLY = "received_reply"
    const val PROMISED_REPAIR = "promised_repair"
    const val REFUND_DISCUSSED = "refund_discussed"
    const val NOTE = "note"

    /** Types a user can choose when adding an event. */
    val selectable = listOf(
        CALLED_SELLER,
        VISITED_STORE,
        SENT_MESSAGE,
        RECEIVED_REPLY,
        PROMISED_REPAIR,
        REFUND_DISCUSSED,
        NOTE,
    )

    fun label(type: String): String = when (type) {
        CREATED -> "Case opened"
        CALLED_SELLER -> "Called seller"
        VISITED_STORE -> "Visited store"
        SENT_MESSAGE -> "Sent message"
        RECEIVED_REPLY -> "Received reply"
        PROMISED_REPAIR -> "Promised repair"
        REFUND_DISCUSSED -> "Refund discussed"
        else -> "Note"
    }

    /** Maps a free-form AI answer onto one of our known types. */
    fun fromRaw(raw: String): String {
        val value = raw.trim().lowercase().replace(' ', '_').replace('-', '_')
        return selectable.firstOrNull { it == value } ?: NOTE
    }
}
