package com.ownly.app.data.ai

import com.ownly.app.data.model.EventTypes
import org.json.JSONObject

/**
 * What Gemini suggests after reading a seller's message.
 * The user reviews and edits this before it becomes a timeline entry.
 */
data class SellerMessageDraft(
    val summary: String = "",
    /** One of [EventTypes]. */
    val type: String = EventTypes.RECEIVED_REPLY,
    /** ISO yyyy-MM-dd, empty when the message has no date. */
    val eventDate: String = "",
    /** ISO yyyy-MM-dd, empty when no date was promised. */
    val followUpDate: String = "",
    val referenceNumber: String = "",
)

sealed class SellerMessageResult {
    data class Success(val draft: SellerMessageDraft) : SellerMessageResult()
    data class Failure(val message: String) : SellerMessageResult()
}

/**
 * Turns a pasted message from a seller into a dated timeline draft.
 *
 * Privacy note: only the pasted text is sent to the AI. Nothing is saved until
 * the user confirms the draft.
 */
class SellerMessageParser {

    suspend fun parse(
        message: String,
        productName: String,
        caseTitle: String,
    ): SellerMessageResult {
        if (message.isBlank()) {
            return SellerMessageResult.Failure("Paste the message from the seller first.")
        }
        return try {
            val prompt = buildPrompt(message.take(MAX_TEXT_CHARS), productName, caseTitle)
            val response = Gemini.jsonModel.generateContent(prompt)
            val raw = response.text
                ?: return SellerMessageResult.Failure("The AI returned an empty answer.")
            SellerMessageResult.Success(fromJson(raw))
        } catch (e: Exception) {
            SellerMessageResult.Failure(
                e.message ?: "Could not reach the AI service. Check your connection and try again.",
            )
        }
    }

    private fun buildPrompt(message: String, productName: String, caseTitle: String): String = """
        You help a customer in India keep a record of a product problem.
        Today's date is ${IsoDate.today()}.
        Product: ${productName.ifBlank { "a product" }}
        Case: ${caseTitle.ifBlank { "a problem" }}

        Read the message written by the seller and extract:
        - summary: 1-2 factual sentences saying what the seller said, promised or asked. Keep the seller's meaning, do not add opinions.
        - eventType: exactly one of: called_seller, visited_store, sent_message, received_reply, promised_repair, refund_discussed, note
        - eventDate: the date the message was sent or received as YYYY-MM-DD. Use today when the message has no date.
        - followUpDate: the date the seller promised a repair/refund or asked the customer to come back, as YYYY-MM-DD. Empty if none.
        - referenceNumber: any complaint, ticket, job-sheet or order number mentioned. Empty if none.

        Respond with ONLY a JSON object using exactly these keys:
        {"summary": "", "eventType": "received_reply", "eventDate": "", "followUpDate": "", "referenceNumber": ""}

        Never invent dates, numbers or promises that are not in the message.

        Seller message:
        ---
        $message
        ---
    """.trimIndent()

    private fun fromJson(raw: String): SellerMessageDraft {
        val json = JSONObject(Gemini.extractJson(raw))
        return SellerMessageDraft(
            summary = json.optString("summary").trim(),
            type = EventTypes.fromRaw(json.optString("eventType")),
            eventDate = IsoDate.normalize(json.optString("eventDate")),
            followUpDate = IsoDate.normalize(json.optString("followUpDate")),
            referenceNumber = json.optString("referenceNumber").trim(),
        )
    }

    companion object {
        private const val MAX_TEXT_CHARS = 8_000
    }
}
