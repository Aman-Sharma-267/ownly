package com.ownly.app.data.ai

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.json.JSONObject

/**
 * Turns raw invoice text into product suggestions using Gemini via Firebase AI Logic.
 *
 * Privacy note: only the text recognised on-device is sent. The invoice image
 * never leaves the phone.
 */
class InvoiceParser {

    suspend fun parse(invoiceText: String): InvoiceParseResult {
        if (invoiceText.isBlank()) return InvoiceParseResult.Failure("No text was found in that image.")
        return try {
            val prompt = buildPrompt(invoiceText.take(MAX_TEXT_CHARS), IsoDate.today())
            val response = Gemini.jsonModel.generateContent(prompt)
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
        val json = JSONObject(Gemini.extractJson(raw))

        val purchase = json.optString("purchaseDate").trim()
        val months = if (json.isNull("warrantyMonths")) null else json.optInt("warrantyMonths", 0)

        return InvoiceDraft(
            name = json.optString("name").trim(),
            brand = json.optString("brand").trim(),
            serialNumber = json.optString("serialNumber").trim(),
            store = json.optString("store").trim(),
            price = json.optString("price").replace(Regex("[^0-9.]"), ""),
            purchaseDate = IsoDate.normalize(purchase),
            warrantyEndDate = endDate(purchase, months),
        )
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
        private const val MAX_TEXT_CHARS = 12_000
    }
}
