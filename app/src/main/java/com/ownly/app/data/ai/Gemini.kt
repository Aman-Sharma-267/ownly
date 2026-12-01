package com.ownly.app.data.ai

import android.os.SystemClock
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One place for the Gemini models used by the app.
 *
 * The free tier gives the Flash models (Gemini 4 Hydrogen, 3.8 Flash) only a
 * handful of requests per day, and those models are often "experiencing high
 * demand". The Flash-Lite models get a much larger daily allowance and answer
 * in a couple of seconds, so they are tried first. The bigger models are only
 * asked when both Lite models are unavailable.
 *
 * Requests are always raced: the same prompt goes to every model in the current
 * lane at once, the first usable answer wins, and the rest are cancelled.
 */
object Gemini {

    private const val TAG = "Gemini"

    /** How long a single model gets before we give up on that attempt. */
    private const val REQUEST_TIMEOUT_MS = 20_000L

    /** The Lite lane normally answers in ~2s, so this only bites when it is down. */
    private const val FAST_LANE_TIMEOUT_MS = 12_000L

    /** Hard cap for the last-resort lane. */
    private const val BACKUP_LANE_TIMEOUT_MS = 30_000L

    private const val ATTEMPTS_PER_MODEL = 2
    private const val RETRY_DELAY_MS = 1_000L

    /**
     * Flash-Lite: about 500 free requests per day each, and the fastest
     * models available. This is the normal path for every AI feature.
     */
    private val FAST_MODEL_NAMES = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
    )

    /**
     * Bigger models with better reasoning, but only ~20 free requests per day
     * each. Kept as a safety net for when the Lite lane cannot answer.
     */
    private val BACKUP_MODEL_NAMES = listOf(
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
    )

    private data class Candidate(val name: String, val model: GenerativeModel)

    /** A failure already translated into something worth showing the user. */
    class AiException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private val ai by lazy { Firebase.ai(backend = GenerativeBackend.googleAI()) }

    private val jsonFast by lazy { fastModels(json = true) }
    private val jsonBackup by lazy { backupModels(json = true) }
    private val textFast by lazy { fastModels(json = false) }
    private val textBackup by lazy { backupModels(json = false) }

    private fun fastModels(json: Boolean): List<Candidate> = FAST_MODEL_NAMES.map { name ->
        Candidate(name, model(name, json = json, thinking = false))
    }

    private fun backupModels(json: Boolean): List<Candidate> = BACKUP_MODEL_NAMES.map { name ->
        Candidate(name, model(name, json = json, thinking = true))
    }

    private fun model(name: String, json: Boolean, thinking: Boolean): GenerativeModel =
        ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                if (thinking) {
                    // Gemini 4 ignores temperature/topP/topK; the thinking level
                    // is the knob that controls latency and token spend. The
                    // Flash-Lite models do not take a thinking level, so it is
                    // only set for models that support it.
                    thinkingConfig = ThinkingConfig.Builder()
                        .setThinkingLevel(ThinkingLevel.LOW)
                        .build()
                }
                if (json) responseMimeType = "application/json"
            },
            requestOptions = RequestOptions(timeoutInMillis = REQUEST_TIMEOUT_MS + 5_000),
        )

    /** Ask for bare JSON (invoice fields, seller-message drafts). */
    suspend fun generateJson(prompt: String): String =
        generate(prompt, jsonFast, jsonBackup, json = true)

    /** Ask for plain English (case summaries). */
    suspend fun generateText(prompt: String): String =
        generate(prompt, textFast, textBackup, json = false)

    private suspend fun generate(
        prompt: String,
        fast: List<Candidate>,
        backup: List<Candidate>,
        json: Boolean,
    ): String {
        val fastError: AiException = try {
            val quick = withTimeoutOrNull(FAST_LANE_TIMEOUT_MS) { race(prompt, fast, json) }
            if (quick != null) return quick
            AiException("The AI took too long to answer.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            Log.w(TAG, "Lite models unavailable, trying the Flash models", e)
            e
        }

        // A missing App Check token breaks every model, so don't waste requests.
        if (fastError.cause is PermissionMissingException) throw fastError

        val fallback = withTimeoutOrNull(BACKUP_LANE_TIMEOUT_MS) {
            race(prompt, fast + backup, json)
        }
        if (fallback != null) return fallback
        throw fastError
    }

    /**
     * Sends the same prompt to every candidate at once and returns the first
     * non-blank answer. If every candidate fails, the most useful error is
     * translated for the user.
     */
    private suspend fun race(
        prompt: String,
        candidates: List<Candidate>,
        json: Boolean,
    ): String {
        // The requests run in their own scope. When one model wins we return
        // immediately instead of waiting for the slower ones to notice the
        // cancel; a cancelled HTTP call can otherwise keep the user waiting for
        // the full timeout even though the answer is already on screen.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val winner = CompletableDeferred<String>()
            val failures = ConcurrentLinkedQueue<Exception>()
            val remaining = AtomicInteger(candidates.size)
            val startedAt = SystemClock.elapsedRealtime()

            fun recordFailure(error: Exception) {
                failures.add(error)
                if (remaining.decrementAndGet() == 0) {
                    winner.completeExceptionally(pickFailure(failures.toList()))
                }
            }

            candidates.forEach { candidate ->
                scope.launch {
                    var lastError: Exception? = null
                    for (attempt in 0 until ATTEMPTS_PER_MODEL) {
                        try {
                            // null means our own timeout fired; the SDK timeout
                            // is slightly longer so this is the one that usually
                            // wins.
                            val text = withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
                                ask(candidate, prompt, json)
                            }
                            if (text != null) {
                                winner.complete(text)
                                Log.i(
                                    TAG,
                                    "${candidate.name} answered in " +
                                        "${SystemClock.elapsedRealtime() - startedAt} ms",
                                )
                                return@launch
                            }
                            lastError = AiException("The AI took too long to answer.")
                            Log.w(
                                TAG,
                                "${candidate.name} timed out (attempt ${attempt + 1})",
                            )
                        } catch (e: CancellationException) {
                            // The winner finished or the screen went away.
                            throw e
                        } catch (e: Exception) {
                            lastError = e
                            Log.w(TAG, "${candidate.name} failed (attempt ${attempt + 1})", e)
                        }

                        val canRetry = attempt < ATTEMPTS_PER_MODEL - 1 &&
                            lastError.isWorthRetrying()
                        if (!canRetry) break
                        delay(RETRY_DELAY_MS)
                    }
                    recordFailure(
                        lastError ?: AiException("The AI returned an empty answer."),
                    )
                }
            }

            return winner.await()
        } finally {
            scope.cancel()
        }
    }

    private suspend fun ask(candidate: Candidate, prompt: String, json: Boolean): String {
        val text = candidate.model.generateContent(prompt).text.orEmpty()
        if (text.isBlank()) throw AiException("The AI returned an empty answer.")
        if (json && !looksLikeJson(text)) {
            throw AiException("The AI returned an unreadable answer.")
        }
        return text
    }

    /** Only overloads and network hiccups are worth a second try. */
    private fun Exception.isWorthRetrying(): Boolean = when (this) {
        is QuotaExceededException, is PermissionMissingException -> false
        else -> true
    }

    /** Pick the failure that best explains what to do next. */
    private fun pickFailure(failures: List<Exception>): AiException {
        val chosen = failures.firstOrNull { it is PermissionMissingException }
            ?: failures.firstOrNull { it is QuotaExceededException }
            ?: failures.firstOrNull {
                it is ServerException || isOverloadMessage(it.message.orEmpty())
            }
            ?: failures.firstOrNull { it is RequestTimeoutException || it is IOException }
            ?: failures.firstOrNull { it is AiException }
            ?: failures.firstOrNull()
        return chosen?.toUserFacing()
            ?: AiException("The AI service is unavailable right now.")
    }

    private fun Exception.toUserFacing(): AiException {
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
                "The AI is briefly busy. Please tap scan again in a few seconds."
            this is RequestTimeoutException ->
                "The AI took too long to answer. Check your connection and try again."
            this is IOException ->
                "Couldn't reach the AI service. Check your connection and try again."
            text.contains("not found", ignoreCase = true) ||
                text.contains("404") ||
                text.contains("not supported", ignoreCase = true) ->
                "The AI service is unavailable right now. Please try again."
            else -> text.ifBlank { "Something went wrong with the AI. Please try again." }
        }
        return AiException(friendly, this)
    }

    private fun isOverloadMessage(text: String): Boolean =
        text.contains("high demand", ignoreCase = true) ||
            text.contains("UNAVAILABLE", ignoreCase = true) ||
            text.contains("temporarily", ignoreCase = true) ||
            text.contains("503")

    private fun looksLikeJson(text: String): Boolean =
        text.contains('{') && text.contains('}')

    /** Gemini is asked for bare JSON, but strip code fences defensively. */
    fun extractJson(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }
}
