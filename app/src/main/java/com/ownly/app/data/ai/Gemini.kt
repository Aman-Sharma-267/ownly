package com.ownly.app.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig

/**
 * One place for the Gemini models used by the app.
 *
 * [jsonModel] always answers with bare JSON, [textModel] answers in plain
 * English. Both run through Firebase AI Logic, so App Check must be set up.
 */
object Gemini {

    const val MODEL_NAME = "gemini-4-hydrogen"

    val jsonModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.2f
                responseMimeType = "application/json"
            },
        )
    }

    val textModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.4f
            },
        )
    }

    /** Gemini is asked for bare JSON, but strip code fences defensively. */
    fun extractJson(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }
}
