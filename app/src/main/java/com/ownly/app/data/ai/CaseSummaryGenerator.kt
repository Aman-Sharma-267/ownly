package com.ownly.app.data.ai

import com.ownly.app.data.model.Case
import com.ownly.app.data.model.EventTypes

sealed class CaseSummaryResult {
    data class Success(val text: String) : CaseSummaryResult()
    data class Failure(val message: String) : CaseSummaryResult()
}

/**
 * Drafts a copy-paste complaint summary from a case timeline.
 * The user always sees and copies it manually — nothing is sent anywhere.
 */
class CaseSummaryGenerator {

    suspend fun generate(case: Case): CaseSummaryResult {
        if (case.events.isEmpty()) {
            return CaseSummaryResult.Failure("Add at least one entry to the timeline first.")
        }
        return try {
            val response = Gemini.textModel.generateContent(buildPrompt(case))
            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                CaseSummaryResult.Failure("The AI returned an empty summary. Try again.")
            } else {
                CaseSummaryResult.Success(text.take(MAX_CHARS))
            }
        } catch (e: Exception) {
            CaseSummaryResult.Failure(
                e.message ?: "Could not reach the AI service. Check your connection and try again.",
            )
        }
    }

    private fun buildPrompt(case: Case): String {
        val events = case.events
            .sortedBy { it.eventDate }
            .joinToString("\n") { event ->
                buildString {
                    append(IsoDate.from(event.eventDate))
                    append(" — ")
                    append(EventTypes.label(event.type))
                    if (event.notes.isNotBlank()) {
                        append(": ")
                        append(event.notes)
                    }
                    if (event.referenceNumber.isNotBlank()) {
                        append(" (reference ")
                        append(event.referenceNumber)
                        append(")")
                    }
                    event.followUpDate?.let {
                        append(" (follow up on ")
                        append(IsoDate.from(it))
                        append(")")
                    }
                }
            }

        val status = if (case.resolved) "Resolved" else "Open"

        return """
            You draft short, factual complaint summaries for a consumer in India.
            Today's date is ${IsoDate.today()}.

            Product: ${case.productName.ifBlank { "a product" }}
            Problem: ${case.title.ifBlank { "a problem with the product" }}
            Case opened: ${IsoDate.from(case.createdAt)}
            Status: $status

            Timeline:
            $events

            Write a plain-text summary of 120-180 words that the customer can paste into
            a complaint form or send to the seller. Follow these rules:
            - Use ONLY the facts in the timeline. Never invent dates, amounts, names or promises.
            - Start by naming the product and the problem.
            - Then describe what happened in date order, in short sentences.
            - Mention any complaint/reference number and any promised repair or refund.
            - Do not add a heading, title or markdown.
            - End with exactly: "I request a resolution at the earliest."
              If the case is resolved, end with exactly: "This issue has been resolved."

            Write only the summary.
        """.trimIndent()
    }

    companion object {
        private const val MAX_CHARS = 4_000
    }
}
