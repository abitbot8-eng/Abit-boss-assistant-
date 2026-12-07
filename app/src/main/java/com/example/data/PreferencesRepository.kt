package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeStyle
import com.example.model.AvatarMode
import com.example.model.CharacterStyle
import com.example.model.LumiEmotion
import com.example.model.LumiLanguage
import com.example.model.LumiPreferences
import com.example.model.RgbLightingMode
import com.example.model.VoiceStyle
import com.example.model.WallpaperStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumiDataStore by preferencesDataStore(name = "lumi_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val LANGUAGE = stringPreferencesKey("language")
        val CHARACTER_STYLE = stringPreferencesKey("character_style")
        val VOICE_STYLE = stringPreferencesKey("voice_style")
        val AVATAR_MODE = stringPreferencesKey("avatar_mode")
        val EMOTION = stringPreferencesKey("emotion")
        val RGB_MODE = stringPreferencesKey("rgb_mode")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val WAKE_PHRASE = stringPreferencesKey("wake_phrase")
        val SILENT_MODE = booleanPreferencesKey("silent_mode")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val ELEVENLABS_ENABLED = booleanPreferencesKey("elevenlabs_enabled")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val ELEVENLABS_API_KEY = stringPreferencesKey("elevenlabs_api_key")
        val VOICE_LOCK_ENABLED = booleanPreferencesKey("voice_lock_enabled")
        val VOICE_ENROLLED = booleanPreferencesKey("voice_enrolled")
        val VOICE_SIGNATURE = stringPreferencesKey("voice_signature")
        val EMERGENCY_MESSAGE = stringPreferencesKey("emergency_message")
    }

    val preferencesFlow: Flow<LumiPreferences> = context.lumiDataStore.data.map { prefs ->
        LumiPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            ownerName = prefs[Keys.OWNER_NAME] ?: "",
            language = enumOrDefault(prefs[Keys.LANGUAGE], LumiLanguage.ENGLISH),
            characterStyle = enumOrDefault(prefs[Keys.CHARACTER_STYLE], CharacterStyle.CUTE_ANIME_GIRL),
            voiceStyle = enumOrDefault(prefs[Keys.VOICE_STYLE], VoiceStyle.NATURAL_FEMALE),
            avatarMode = enumOrDefault(prefs[Keys.AVATAR_MODE], AvatarMode.ANIME_3D),
            emotion = enumOrDefault(prefs[Keys.EMOTION], LumiEmotion.HAPPY),
            rgbLightingMode = enumOrDefault(prefs[Keys.RGB_MODE], RgbLightingMode.RAINBOW),
            wallpaperStyle = enumOrDefault(prefs[Keys.WALLPAPER], WallpaperStyle.PURE_PEARL),
            themeStyle = enumOrDefault(prefs[Keys.THEME_STYLE], AppThemeStyle.CUTE_PEARL),
            wakePhrase = prefs[Keys.WAKE_PHRASE] ?: "LUMI TURN ON",
            silentMode = prefs[Keys.SILENT_MODE] ?: false,
            geminiModelId = prefs[Keys.GEMINI_MODEL] ?: "gemini-4-hydrogen",
            elevenLabsEnabled = prefs[Keys.ELEVENLABS_ENABLED] ?: false,
            elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID] ?: "EXAVITQu4vr4xnSDxMaL",
            elevenLabsApiKey = prefs[Keys.ELEVENLABS_API_KEY] ?: "",
            voiceLockEnabled = prefs[Keys.VOICE_LOCK_ENABLED] ?: false,
            voiceEnrolled = prefs[Keys.VOICE_ENROLLED] ?: false,
            voiceSignatureCsv = prefs[Keys.VOICE_SIGNATURE] ?: "",
            emergencyMessage = prefs[Keys.EMERGENCY_MESSAGE]
                ?: "Emergency! I need help immediately. Please reach out to me."
        )
    }

    suspend fun update(transform: (LumiPreferences) -> LumiPreferences) {
        context.lumiDataStore.edit { prefs ->
            val current = LumiPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
                ownerName = prefs[Keys.OWNER_NAME] ?: "",
                language = enumOrDefault(prefs[Keys.LANGUAGE], LumiLanguage.ENGLISH),
                characterStyle = enumOrDefault(prefs[Keys.CHARACTER_STYLE], CharacterStyle.CUTE_ANIME_GIRL),
                voiceStyle = enumOrDefault(prefs[Keys.VOICE_STYLE], VoiceStyle.NATURAL_FEMALE),
                avatarMode = enumOrDefault(prefs[Keys.AVATAR_MODE], AvatarMode.ANIME_3D),
                emotion = enumOrDefault(prefs[Keys.EMOTION], LumiEmotion.HAPPY),
                rgbLightingMode = enumOrDefault(prefs[Keys.RGB_MODE], RgbLightingMode.RAINBOW),
                wallpaperStyle = enumOrDefault(prefs[Keys.WALLPAPER], WallpaperStyle.PURE_PEARL),
                themeStyle = enumOrDefault(prefs[Keys.THEME_STYLE], AppThemeStyle.CUTE_PEARL),
                wakePhrase = prefs[Keys.WAKE_PHRASE] ?: "LUMI TURN ON",
                silentMode = prefs[Keys.SILENT_MODE] ?: false,
                geminiModelId = prefs[Keys.GEMINI_MODEL] ?: "gemini-4-hydrogen",
                elevenLabsEnabled = prefs[Keys.ELEVENLABS_ENABLED] ?: false,
                elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID] ?: "EXAVITQu4vr4xnSDxMaL",
                elevenLabsApiKey = prefs[Keys.ELEVENLABS_API_KEY] ?: "",
                voiceLockEnabled = prefs[Keys.VOICE_LOCK_ENABLED] ?: false,
                voiceEnrolled = prefs[Keys.VOICE_ENROLLED] ?: false,
                voiceSignatureCsv = prefs[Keys.VOICE_SIGNATURE] ?: "",
                emergencyMessage = prefs[Keys.EMERGENCY_MESSAGE]
                    ?: "Emergency! I need help immediately. Please reach out to me."
            )
            val next = transform(current)
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.TERMS_ACCEPTED] = next.termsAccepted
            prefs[Keys.OWNER_NAME] = next.ownerName
            prefs[Keys.LANGUAGE] = next.language.name
            prefs[Keys.CHARACTER_STYLE] = next.characterStyle.name
            prefs[Keys.VOICE_STYLE] = next.voiceStyle.name
            prefs[Keys.AVATAR_MODE] = next.avatarMode.name
            prefs[Keys.EMOTION] = next.emotion.name
            prefs[Keys.RGB_MODE] = next.rgbLightingMode.name
            prefs[Keys.WALLPAPER] = next.wallpaperStyle.name
            prefs[Keys.THEME_STYLE] = next.themeStyle.name
            prefs[Keys.WAKE_PHRASE] = next.wakePhrase
            prefs[Keys.SILENT_MODE] = next.silentMode
            prefs[Keys.GEMINI_MODEL] = next.geminiModelId
            prefs[Keys.ELEVENLABS_ENABLED] = next.elevenLabsEnabled
            prefs[Keys.ELEVENLABS_VOICE_ID] = next.elevenLabsVoiceId
            prefs[Keys.ELEVENLABS_API_KEY] = next.elevenLabsApiKey
            prefs[Keys.VOICE_LOCK_ENABLED] = next.voiceLockEnabled
            prefs[Keys.VOICE_ENROLLED] = next.voiceEnrolled
            prefs[Keys.VOICE_SIGNATURE] = next.voiceSignatureCsv
            prefs[Keys.EMERGENCY_MESSAGE] = next.emergencyMessage
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }
}
