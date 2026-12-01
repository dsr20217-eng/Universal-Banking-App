package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "CoreLensAiService"
private const val AI_TIMEOUT_MS = 60_000L

class CoreLensAiService {

    companion object {
        const val DEFAULT_MODEL = "gemini-3.8-flash"
    }

    private val model by lazy {
        Firebase.ai.generativeModel(DEFAULT_MODEL)
    }

    fun streamAnalysis(prompt: String): Flow<String> = flow {
        val accumulated = StringBuilder()
        withTimeout(AI_TIMEOUT_MS) {
            model.generateContentStream(prompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    accumulated.append(part)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun analyzeOnce(prompt: String): Result<String> {
        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                model.generateContent(prompt)
            }
            val text = response.text
            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Gemini returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI Logic generation timed out", e)
            Result.failure(IllegalStateException("AI analysis timed out after 60 seconds. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic generation failed", e)
            Result.failure(e)
        }
    }
}
