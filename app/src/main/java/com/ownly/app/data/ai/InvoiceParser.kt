package com.ownly.app.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONObject

/**
 * Turns raw invoice text into product suggestions using Gemini via Firebase AI Logic.
 *
 * Privacy note: only the text recognised on-device is sent. The invoice image
 * never leaves the phone.
 */
class InvoiceParser {

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.2f
                responseMimeType = "application/json"
            },
        )
    }

    suspend fun parse(invoiceText: String): InvoiceParseResult {
        if (invoiceText.isBlank()) return InvoiceParseResult.Failure("No text was found in that image.")
        return try {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val prompt = buildPrompt(invoiceText.take(MAX_TEXT_CHARS), today)
            val response = model.generateContent(prompt)
            val raw = response.text ?: return InvoiceParseResult.Failure("The AI returned an empty answer.")
            InvoiceParseResult.Success(fromJson(raw))
        } catch (e: Exception) {
            InvoiceParseResult.Failure(
                e.message ?: "Could not reach the AI service. Check your connection and try again.",
            )
        }
    }

    private fun buildPrompt(text: String, today: String): String = """
        You read purchase invoices for a consumer product vault app.
        Today's date is $today.

        From the invoice text below, extract these fields:
        - name: the product name (short, no store name)
        - brand: the brand or manufacturer
        - serialNumber: serial number / IMEI if printed
        - store: the seller or shop name
        - price: the final amount paid, digits only, no currency symbol
        - purchaseDate: date of purchase as YYYY-MM-DD
        - warrantyMonths: the warranty length in months stated on the invoice, otherwise null

        Respond with ONLY a JSON object using exactly these keys:
        {"name": "", "brand": "", "serialNumber": "", "store": "", "price": "", "purchaseDate": "", "warrantyMonths": null}

        Use an empty string for any field you cannot find. Do not guess wildly.

        Invoice text:
        ---
        $text
        ---
    """.trimIndent()

    private fun fromJson(raw: String): InvoiceDraft {
        // Gemini is told to return bare JSON, but strip any code fences defensively.
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        val jsonText = if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
        val json = JSONObject(jsonText)

        val purchase = json.optString("purchaseDate").trim()
        val months = if (json.isNull("warrantyMonths")) null else json.optInt("warrantyMonths", 0)

        return InvoiceDraft(
            name = json.optString("name").trim(),
            brand = json.optString("brand").trim(),
            serialNumber = json.optString("serialNumber").trim(),
            store = json.optString("store").trim(),
            price = json.optString("price").replace(Regex("[^0-9.]"), ""),
            purchaseDate = normalizeDate(purchase),
            warrantyEndDate = endDate(purchase, months),
        )
    }

    /** Accepts yyyy-MM-dd; returns empty when it cannot parse. */
    private fun normalizeDate(value: String): String {
        if (value.isBlank()) return ""
        val formats = listOf("yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy", "d MMM yyyy", "MMM d, yyyy")
        for (pattern in formats) {
            try {
                val parsed = SimpleDateFormat(pattern, Locale.US).parse(value) ?: continue
                return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
            } catch (_: Exception) {
                // try next format
            }
        }
        return ""
    }

    private fun endDate(purchaseIso: String, months: Int?): String {
        if (purchaseIso.isBlank() || months == null || months <= 0) return ""
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(purchaseIso) ?: return ""
            val cal = Calendar.getInstance().apply {
                timeInMillis = parsed.time
                add(Calendar.MONTH, months)
            }
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val MODEL_NAME = "gemini-4-hydrogen"
        private const val MAX_TEXT_CHARS = 12_000
    }
}
