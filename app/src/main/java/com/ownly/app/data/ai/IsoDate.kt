package com.ownly.app.data.ai

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Small helpers for the ISO yyyy-MM-dd strings the AI answers with. */
object IsoDate {

    private const val ISO = "yyyy-MM-dd"

    private val accepted = listOf(
        ISO,
        "dd-MM-yyyy",
        "dd/MM/yyyy",
        "yyyy/MM/dd",
        "d MMM yyyy",
        "MMM d, yyyy",
    )

    fun today(): String = SimpleDateFormat(ISO, Locale.US).format(Date())

    fun from(millis: Long): String = SimpleDateFormat(ISO, Locale.US).format(Date(millis))

    /** Returns ISO yyyy-MM-dd, or "" when the value cannot be understood. */
    fun normalize(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return ""
        for (pattern in accepted) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val parsed = format.parse(trimmed) ?: continue
                return SimpleDateFormat(ISO, Locale.US).format(parsed)
            } catch (_: Exception) {
                // Try the next pattern.
            }
        }
        return ""
    }

    fun toMillis(iso: String): Long? {
        if (iso.isBlank()) return null
        return try {
            SimpleDateFormat(ISO, Locale.US).apply { isLenient = false }.parse(iso)?.time
        } catch (_: Exception) {
            null
        }
    }
}
