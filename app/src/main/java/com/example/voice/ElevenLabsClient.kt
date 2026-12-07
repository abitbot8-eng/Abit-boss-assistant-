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

object ElevenLabsClient {

    val PRESET_VOICES = listOf(
        ElevenLabsPreset("Bella (Soft Female)", "EXAVITQu4vr4xnSDxMaL"),
        ElevenLabsPreset("Rachel (Natural Female)", "21m00Tcm4TlvDq8ikWAM"),
        ElevenLabsPreset("Elli (Cute Young Female)", "MF3mGyEYCl7XYWbV9V6O"),
        ElevenLabsPreset("Adam (Natural Male)", "pNInz6obpgDQGcFmaJgB"),
        ElevenLabsPreset("Antoni (Calm Male)", "ErXwobaYiN019PkySvjV")
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun verifyConnection(apiKey: String, voiceId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            require(apiKey.isNotBlank()) { "ElevenLabs API key is required." }
            require(voiceId.isNotBlank()) { "ElevenLabs Voice ID is required." }
            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices/$voiceId")
                .addHeader("xi-api-key", apiKey.trim())
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs HTTP ${resp.code}: ${body.take(160)}")
                    )
                }
                val name = runCatching { JSONObject(body).optString("name") }.getOrNull().orEmpty()
                Result.success(if (name.isNotBlank()) "Connected to voice: $name" else "Connected to ElevenLabs voice $voiceId")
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
            require(apiKey.isNotBlank() && voiceId.isNotBlank()) { "ElevenLabs credentials missing." }
            val payload = JSONObject().apply {
                put("text", text.take(1200))
                put("model_id", "eleven_multilingual_v2")
                put("voice_settings", JSONObject().apply {
                    put("stability", 0.48)
                    put("similarity_boost", 0.78)
                })
            }.toString()

            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
                .addHeader("xi-api-key", apiKey.trim())
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs synthesis error ${resp.code}: ${err.take(140)}")
                    )
                }
                val bytes = resp.body?.bytes() ?: throw IllegalStateException("Empty audio stream")
                val outFile = File(context.cacheDir, "lumi_tts_${System.currentTimeMillis()}.mp3")
                outFile.writeBytes(bytes)
                Result.success(outFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
