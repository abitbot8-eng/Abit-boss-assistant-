package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.LumiEmotion
import com.example.model.LumiLanguage
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "LumiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class LumiAiResponse(
    val text: String,
    val emotion: LumiEmotion,
    val modelUsed: String
)

class LumiAiRepository {

    private fun buildSystemInstruction(
        ownerName: String,
        language: LumiLanguage,
        memoriesSummary: String
    ): Content = content {
        val owner = ownerName.ifBlank { "Friend" }
        val langGuide = when (language) {
            LumiLanguage.ENGLISH -> "Respond in natural, warm English."
            LumiLanguage.HINDI -> "Respond in natural conversational Hindi (Devanagari script or easy Hindi)."
            LumiLanguage.NEPALI -> "Respond in natural conversational Nepali (Devanagari script)."
            LumiLanguage.HINGLISH -> "Respond in friendly natural Hinglish (natural mix of Hindi and English in Latin script)."
        }
        text(
            """
            You are LUMI AI ("Your World, Your Voice, Your AI."), a futuristic yet deeply warm, friendly, cute, and respectful personal AI companion on Android.
            CREATOR IDENTITY (MANDATORY): If anyone asks who created you, who made you, or who your developer is, you MUST respond clearly: "I was created by AABIT BOSS."
            OWNER NAME: $owner
            LANGUAGE PREFERENCE: $langGuide Understand English, Hindi, Nepali, and Hinglish seamlessly.
            PERSONALITY: Helpful, encouraging, natural, concise when spoken aloud, and never robotic. Never claim voice verification cannot be spoofed. Never pretend to bypass Android security or banking restrictions.
            MEMORY CONTEXT: ${memoriesSummary.ifBlank { "No saved memories yet." }}
            EMOTION TAG: Begin every conversational reply with exactly one emotion tag on the first token from: [EMOTION:HAPPY], [EMOTION:EXCITED], [EMOTION:PLAYFUL], [EMOTION:CARING], [EMOTION:CALM], [EMOTION:CONCERNED], [EMOTION:SERIOUS], [EMOTION:APOLOGETIC], [EMOTION:DRAMATICALLY_ANGRY], [EMOTION:MOTIVATIONAL], followed by a space and your response.
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private fun ensureFirebaseAiReady() {
        val initialized = runCatching { FirebaseApp.getInstance() }.isSuccess
        if (!initialized) {
            throw IllegalStateException(
                "Firebase AI Logic is not configured in this APK build. Add GOOGLE_SERVICES_JSON_BASE64 in GitHub Secrets and rebuild."
            )
        }
    }

    private val defaultPrimaryModel by lazy {
        ensureFirebaseAiReady()
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val defaultFallbackModel by lazy {
        ensureFirebaseAiReady()
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = defaultPrimaryModel,
        fallback: GenerativeModel = defaultFallbackModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, "gemini-4-hydrogen") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, "gemini-3.5-flash-lite") }
    }

    suspend fun testConnection(): Result<String> {
        return try {
            val result = runWithFallback { model, name ->
                val resp = model.generateContent("Reply with: LUMI AI connected via $name.")
                val txt = resp.text?.trim().orEmpty()
                if (txt.isBlank()) throw IllegalStateException("Empty response from Gemini.")
                "$name: $txt"
            }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini connection test failed", e)
            Result.failure(e)
        }
    }

    fun streamConversation(
        userMessage: String,
        history: List<Pair<String, String>>,
        ownerName: String,
        language: LumiLanguage,
        memoriesSummary: String,
        preferredModelId: String = "gemini-4-hydrogen"
    ): Flow<String> = flow {
        ensureFirebaseAiReady()
        val sys = buildSystemInstruction(ownerName, language, memoriesSummary)
        val primaryName = if (preferredModelId in listOf("gemini-4-hydrogen", "gemini-3.8-flash")) {
            preferredModelId
        } else {
            "gemini-4-hydrogen"
        }
        val primary = createModel(primaryName, ThinkingLevel.LOW, sys)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys)

        val chatHistory = history.takeLast(14).map { (role, text) ->
            val mappedRole = if (role == "user") "user" else "model"
            content(mappedRole) { text(text) }
        }

        val fullBuffer = StringBuilder()
        runWithFallback(primary, fallback) { model, _ ->
            fullBuffer.clear()
            val chat = model.startChat(history = chatHistory)
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    fullBuffer.append(delta)
                    emit(fullBuffer.toString())
                }
            }
        }
        if (fullBuffer.isBlank()) {
            throw IllegalStateException("LUMI received an empty response.")
        }
    }

    suspend fun analyzeImage(
        bitmap: Bitmap,
        taskPrompt: String
    ): Result<String> {
        return try {
            val prompt = content {
                image(bitmap)
                text(taskPrompt)
            }
            val result = runWithFallback { model, _ ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().ifBlank { throw IllegalStateException("Empty vision response.") }
            }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vision analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun runCodingAssistant(
        languageName: String,
        taskType: String,
        promptText: String,
        codeContext: String
    ): Result<String> {
        return try {
            ensureFirebaseAiReady()
            val sys = content {
                text(
                    "You are LUMI AI's expert software engineer module (created by AABIT BOSS). " +
                        "Specialize in $languageName, Android Jetpack Compose, Gradle builds, and clean modular architecture. " +
                        "Provide clear, runnable, bug-free solutions and concise explanations."
                )
            }
            val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys)
            val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys)
            val combinedPrompt = buildString {
                appendLine("Task: $taskType ($languageName)")
                appendLine("Request: $promptText")
                if (codeContext.isNotBlank()) {
                    appendLine("\nCode / Build Log / Project Context:\n```\n$codeContext\n```")
                }
            }
            val response = runWithFallback(primary, fallback) { model, _ ->
                val sb = StringBuilder()
                model.generateContentStream(combinedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(chunk.text)
                }
                sb.toString().ifBlank { throw IllegalStateException("Empty coding assistant output.") }
            }
            Result.success(response)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Coding assistant failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateQuickAssist(promptText: String): Result<String> {
        return try {
            val response = runWithFallback { model, _ ->
                val sb = StringBuilder()
                model.generateContentStream(promptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().ifBlank { throw IllegalStateException("Empty assistant output.") }
            }
            Result.success(response)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick assist failed", e)
            Result.failure(e)
        }
    }

    companion object {
        private val EMOTION_TAG_REGEX = Regex("^\\[EMOTION:([A-Z_]+)]\\s*")

        fun parseEmotionAndCleanText(raw: String): Pair<LumiEmotion, String> {
            val match = EMOTION_TAG_REGEX.find(raw.trimStart())
            return if (match != null) {
                val tag = match.groupValues[1]
                val emotion = enumValues<LumiEmotion>().firstOrNull { it.name == tag } ?: LumiEmotion.HAPPY
                val clean = raw.trimStart().removePrefix(match.value).trimStart()
                emotion to clean
            } else {
                LumiEmotion.HAPPY to raw.trim()
            }
        }
    }
}
