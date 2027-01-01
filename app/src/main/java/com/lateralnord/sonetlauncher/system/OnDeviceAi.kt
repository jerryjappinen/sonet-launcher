package com.lateralnord.sonetlauncher.system

import android.util.Log
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.lateralnord.sonetlauncher.data.APPS_PER_PROMPT
import com.lateralnord.sonetlauncher.data.AppToSort
import com.lateralnord.sonetlauncher.data.UseCase
import com.lateralnord.sonetlauncher.data.parseUseCases
import com.lateralnord.sonetlauncher.data.useCasePrompt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Gemini Nano, the AI model that's part of Android on some phones. It runs on the phone, in a system app
 * (AICore): what it's asked never leaves the phone, and Sonet needs no internet permission for it.
 */
object OnDeviceAi {
    /**
     * What each of [apps] is used for, by package name. Null if the phone has no such model or it isn't
     * ready, or if it left out too many of them: then there has to be another way. That can change, so it's
     * checked each time.
     */
    suspend fun useCasesOf(apps: List<AppToSort>): Map<String, UseCase>? {
        if (apps.isEmpty()) return null
        val found = HashMap<String, UseCase>()
        orNull {
            val model = Generation.getClient()
            try {
                // What's found by then still counts.
                withTimeoutOrNull(MAX_MILLIS) {
                    val status = model.checkStatus()
                    if (status != FeatureStatus.AVAILABLE) {
                        // Not downloaded for the user: it's large, and may be over mobile data.
                        Log.i(TAG, "No on-device AI: status $status")
                        return@withTimeoutOrNull
                    }
                    for (some in apps.chunked(APPS_PER_PROMPT)) found += parseUseCases(model.answer(useCasePrompt(some)), some)
                }
            } finally {
                model.close()
            }
        }
        return found.takeIf { it.size >= apps.size * ENOUGH }
    }

    private suspend fun GenerativeModel.answer(prompt: String): String {
        suspend fun ask() = generateContent(
            generateContentRequest(TextPart(prompt)) {
                // The likeliest answer, rather than a creative one.
                temperature = 0f
                topK = 1
                maxOutputTokens = 256
            },
        ).candidates.firstOrNull()?.text.orEmpty()
        while (true) {
            try {
                return ask()
            } catch (e: GenAiException) {
                // It only takes so many requests at a time, and only while Sonet is open. Any other failure won't
                // go away by itself. It's given up on with everything else, after [MAX_MILLIS].
                if (e.errorCode != GenAiException.ErrorCode.BUSY && e.errorCode != GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED) throw e
                delay(RETRY_MILLIS)
            }
        }
    }

    /** Whatever goes wrong, in the library or in the system app, there's another way to sort apps. */
    private suspend fun orNull(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "On-device AI failed", e)
        }
    }

    private const val TAG = "SonetAi"
    /** New users wait for this, with nothing to do meanwhile. */
    private const val MAX_MILLIS = 60_000L
    private const val RETRY_MILLIS = 3_000L
    /** How many of the apps it has to answer for. */
    private const val ENOUGH = 0.5f
}
