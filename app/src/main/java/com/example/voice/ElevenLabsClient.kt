package com.example.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class ElevenLabsPreset(val label: String, val voiceId: String)

data class ElevenLabsConnectionInfo(
    val message: String,
    val resolvedVoiceId: String,
    val resolvedVoiceName: String
)

object ElevenLabsClient {

    val PRESET_VOICES = listOf(
        ElevenLabsPreset("Bella (Soft Cute Girl)", "EXAVITQu4vr4xnSDxMaL"),
        ElevenLabsPreset("Rachel (Warm Girl)", "21m00Tcm4TlvDq8ikWAM"),
        ElevenLabsPreset("Elli (Sweet Young Girl)", "MF3mGyEYCl7XYWbV9V6O"),
        ElevenLabsPreset("Aria (Expressive Girl)", "9BWtsMINqrJLrRacOk9x"),
        ElevenLabsPreset("Charlotte (Gentle Girl)", "XB0fDUnXU5powFXDhCwa")
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private fun fetchAccessibleFemaleVoice(apiKey: String): Pair<String, String>? {
        val listReq = Request.Builder()
            .url("https://api.elevenlabs.io/v1/voices")
            .addHeader("xi-api-key", apiKey.trim())
            .get()
            .build()
        return runCatching {
            client.newCall(listReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("voices") ?: return null
                var fallbackPair: Pair<String, String>? = null
                for (i in 0 until arr.length()) {
                    val v = arr.getJSONObject(i)
                    val id = v.optString("voice_id")
                    val name = v.optString("name")
                    val labels = v.optJSONObject("labels")
                    val gender = labels?.optString("gender").orEmpty().lowercase()
                    if (id.isNotBlank() && fallbackPair == null) {
                        fallbackPair = id to name.ifBlank { "Girl Voice" }
                    }
                    if (gender == "female" || name.lowercase() in listOf("bella", "rachel", "elli", "aria", "charlotte", "sarah", "matilda", "lily", "alice", "jessica")) {
                        return@use id to name.ifBlank { "Girl Voice" }
                    }
                }
                fallbackPair
            }
        }.getOrNull()
    }

    suspend fun verifyConnection(apiKey: String, voiceId: String): Result<ElevenLabsConnectionInfo> = withContext(Dispatchers.IO) {
        try {
            val cleanKey = apiKey.trim()
            val cleanVoiceId = voiceId.trim().ifBlank { PRESET_VOICES.first().voiceId }
            require(cleanKey.isNotBlank()) { "ElevenLabs API key is required." }

            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices/$cleanVoiceId")
                .addHeader("xi-api-key", cleanKey)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    val name = runCatching { JSONObject(body).optString("name") }.getOrNull().orEmpty().ifBlank { "Custom Girl Voice" }
                    return@withContext Result.success(
                        ElevenLabsConnectionInfo(
                            message = "Connected to ElevenLabs voice: $name",
                            resolvedVoiceId = cleanVoiceId,
                            resolvedVoiceName = name
                        )
                    )
                }

                // Handle voice_not_found by discovering a valid female voice in the user's account
                if (resp.code == 400 || resp.code == 404 || body.contains("voice_not_found", ignoreCase = true)) {
                    val discovered = fetchAccessibleFemaleVoice(cleanKey)
                    if (discovered != null) {
                        return@withContext Result.success(
                            ElevenLabsConnectionInfo(
                                message = "Voice ID '$cleanVoiceId' not in your library; auto-selected '${discovered.second}' (${discovered.first}).",
                                resolvedVoiceId = discovered.first,
                                resolvedVoiceName = discovered.second
                            )
                        )
                    }
                }

                if (resp.code == 401) {
                    return@withContext Result.failure(
                        IllegalStateException("Invalid ElevenLabs API key (HTTP 401). Please verify your key.")
                    )
                }

                Result.failure(
                    IllegalStateException("ElevenLabs HTTP ${resp.code}: ${body.take(140)}")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun synthesizeToCacheFile(
        context: Context,
        apiKey: String,
        voiceId: String,
        text: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cleanKey = apiKey.trim()
            var targetVoiceId = voiceId.trim().ifBlank { PRESET_VOICES.first().voiceId }
            require(cleanKey.isNotBlank()) { "ElevenLabs credentials missing." }

            fun executeTts(vId: String): Pair<Int, ByteArray?> {
                val payload = JSONObject().apply {
                    put("text", text.take(1200))
                    put("model_id", "eleven_multilingual_v2")
                    put("voice_settings", JSONObject().apply {
                        put("stability", 0.45)
                        put("similarity_boost", 0.80)
                    })
                }.toString()

                val req = Request.Builder()
                    .url("https://api.elevenlabs.io/v1/text-to-speech/$vId")
                    .addHeader("xi-api-key", cleanKey)
                    .addHeader("Accept", "audio/mpeg")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                return client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.code to resp.body?.bytes()
                    } else {
                        val err = resp.body?.string().orEmpty()
                        resp.code to err.toByteArray()
                    }
                }
            }

            var (code, bytes) = executeTts(targetVoiceId)
            if (code !in 200..299 && (code == 400 || code == 404)) {
                val discovered = fetchAccessibleFemaleVoice(cleanKey)
                if (discovered != null && discovered.first != targetVoiceId) {
                    targetVoiceId = discovered.first
                    val retry = executeTts(targetVoiceId)
                    code = retry.first
                    bytes = retry.second
                }
            }

            if (code !in 200..299 || bytes == null) {
                val errMsg = bytes?.decodeToString()?.take(140).orEmpty()
                return@withContext Result.failure(
                    IllegalStateException("ElevenLabs synthesis error $code: $errMsg")
                )
            }

            val outFile = File(context.cacheDir, "lumi_tts_${System.currentTimeMillis()}.mp3")
            outFile.writeBytes(bytes)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
