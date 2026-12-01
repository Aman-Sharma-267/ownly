package com.ownly.app.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import java.io.IOException
import kotlinx.coroutines.delay

/**
 * One place for the Gemini models used by the app.
 *
 * Both models run through Firebase AI Logic, so App Check must be set up.
 * Requests are retried and then failed over to a second model, because the
 * free tier regularly answers "this model is experiencing high demand".
 */
object Gemini {

    const val MODEL_NAME = "gemini-4-hydrogen"

    /** Previous-generation stable model, used when the primary is overloaded. */
    private const val FALLBACK_MODEL_NAME = "gemini-3.8-flash"

    private const val TAG = "Gemini"
    private const val ATTEMPTS = 2
    private val RETRY_DELAYS_MS = longArrayOf(1_500, 4_000)

    /** A failure already translated into something worth showing the user. */
    class AiException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private val ai by lazy { Firebase.ai(backend = GenerativeBackend.googleAI()) }

    private val jsonModels by lazy {
        listOf(
            MODEL_NAME to model(MODEL_NAME, json = true),
            FALLBACK_MODEL_NAME to model(FALLBACK_MODEL_NAME, json = true),
        )
    }

    private val textModels by lazy {
        listOf(
            MODEL_NAME to model(MODEL_NAME, json = false),
            FALLBACK_MODEL_NAME to model(FALLBACK_MODEL_NAME, json = false),
        )
    }

    private fun model(name: String, json: Boolean): GenerativeModel = ai.generativeModel(
        modelName = name,
        generationConfig = generationConfig {
            // Gemini 4 ignores temperature/topP/topK; the thinking level is the
            // knob that controls latency and token spend.
            thinkingConfig = ThinkingConfig.Builder()
                .setThinkingLevel(ThinkingLevel.LOW)
                .build()
            if (json) responseMimeType = "application/json"
        },
    )

    /** Ask for bare JSON (invoice fields, seller-message drafts). */
    suspend fun generateJson(prompt: String): String = generate(prompt, jsonModels)

    /** Ask for plain English (case summaries). */
    suspend fun generateText(prompt: String): String = generate(prompt, textModels)

    private suspend fun generate(prompt: String, models: List<Pair<String, GenerativeModel>>): String {
        var last: Exception? = null
        models.forEachIndexed { index, (name, model) ->
            repeat(ATTEMPTS) { attempt ->
                try {
                    val text = model.generateContent(prompt).text
                    if (!text.isNullOrBlank()) return text
                    last = AiException("The AI returned an empty answer. Try again.")
                } catch (e: Exception) {
                    Log.w(TAG, "Request to $name failed (attempt ${attempt + 1})", e)
                    last = e
                    if (!e.isRetryable()) throw e.toUserFacing()
                }
                if (attempt < ATTEMPTS - 1) delay(RETRY_DELAYS_MS[attempt])
            }
            if (index < models.lastIndex) {
                Log.w(TAG, "$name still failing, falling back to $FALLBACK_MODEL_NAME", last)
            }
        }
        throw (last ?: AiException("The AI service is unavailable right now.")).toUserFacing()
    }

    private fun Exception.isRetryable(): Boolean = when (this) {
        is QuotaExceededException, is PermissionMissingException -> false
        is ServerException, is RequestTimeoutException, is IOException -> true
        else -> message?.let(::isOverloadMessage) ?: false
    }

    private fun Exception.toUserFacing(): Exception {
        val text = message.orEmpty()
        val friendly = when {
            this is AiException -> return this
            this is QuotaExceededException ->
                "The free AI limit is busy right now. Wait a minute and try again — " +
                    "daily limits reset around 1:30 PM IST."
            this is PermissionMissingException ||
                text.contains("App Check", ignoreCase = true) ||
                text.contains("attestation", ignoreCase = true) ->
                "AI isn't authorised on this install. Reinstall the app or contact the developer."
            this is ServerException || isOverloadMessage(text) ->
                "Gemini is busy right now (high demand). Please try again in a minute."
            this is RequestTimeoutException ->
                "The AI took too long to answer. Check your connection and try again."
            this is IOException ->
                "Couldn't reach the AI service. Check your connection and try again."
            else -> text.ifBlank { "Something went wrong with the AI. Please try again." }
        }
        return AiException(friendly, this)
    }

    private fun isOverloadMessage(text: String): Boolean =
        text.contains("high demand", ignoreCase = true) ||
            text.contains("UNAVAILABLE", ignoreCase = true) ||
            text.contains("temporarily", ignoreCase = true) ||
            text.contains("503")

    /** Gemini is asked for bare JSON, but strip code fences defensively. */
    fun extractJson(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }
}
