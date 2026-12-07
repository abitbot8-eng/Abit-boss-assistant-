package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AssistantStatus(val label: String) {
    READY("LUMI IS READY"),
    LISTENING("LUMI IS LISTENING"),
    THINKING("LUMI IS THINKING"),
    SPEAKING("LUMI IS SPEAKING"),
    SILENT("LUMI IS SILENT")
}

enum class LumiEmotion(val displayName: String, val badgeText: String) {
    HAPPY("Happy", "Cheerful"),
    EXCITED("Excited", "Sparkling"),
    PLAYFUL("Playful", "Witty"),
    CARING("Caring", "Warm"),
    CALM("Calm", "Serene"),
    CONCERNED("Concerned", "Attentive"),
    SERIOUS("Serious", "Focused"),
    APOLOGETIC("Apologetic", "Gentle"),
    DRAMATICALLY_ANGRY("Playful Angry", "Tsundere"),
    MOTIVATIONAL("Motivational", "Inspired")
}

enum class CharacterStyle(val displayName: String, val isMale: Boolean, val subtitle: String) {
    CUTE_ANIME_GIRL("Cute Anime Girl", false, "Warm pastel twin-tails & bright eyes"),
    ELEGANT_ANIME_GIRL("Elegant Anime Girl", false, "Flowing lavender hair & serene poise"),
    FUTURISTIC_ANIME_GIRL("Futuristic Anime Girl", false, "Holographic cyber visor & neon highlights"),
    CUTE_ANIME_BOY("Cute Anime Boy", true, "Friendly tousled silver-violet hair"),
    ELEGANT_ANIME_BOY("Elegant Anime Boy", true, "Sharp indigo-lavender styling & calm aura")
}

enum class VoiceStyle(val displayName: String, val isMale: Boolean, val pitch: Float, val speed: Float) {
    CUTE_FEMALE("Cute Female", false, 1.14f, 1.04f),
    SOFT_FEMALE("Soft Female", false, 1.06f, 0.96f),
    NATURAL_FEMALE("Natural Female", false, 1.02f, 1.00f),
    MALE("Male", true, 0.88f, 1.00f),
    CALM_MALE("Calm Male", true, 0.84f, 0.94f),
    CUSTOM_VOICE("Custom Voice", false, 1.00f, 1.00f)
}

enum class AvatarMode(val displayName: String) {
    ANIME_3D("3D Anime Character"),
    ANIMATED_ORB("Animated Orb")
}

enum class RgbLightingMode(val displayName: String) {
    RAINBOW("Rainbow"),
    PURPLE("Purple"),
    PINK("Pink"),
    BLUE("Blue"),
    CYAN("Cyan"),
    OFF("Off")
}

enum class LumiLanguage(val displayName: String, val bcp47: String, val nativeHint: String) {
    ENGLISH("English", "en-IN", "English"),
    HINDI("Hindi", "hi-IN", "हिन्दी"),
    NEPALI("Nepali", "ne-NP", "नेपाली"),
    HINGLISH("Hinglish", "en-IN", "Hindi + English")
}

enum class WallpaperStyle(val displayName: String) {
    PURE_PEARL("Pure Pearl White"),
    LAVENDER_SILK("Lavender Silk"),
    CYBER_PRISM("Cyber Prism RGB"),
    SAKURA_CLOUDS("Sakura Clouds")
}

enum class AppThemeStyle(val displayName: String) {
    CUTE_PEARL("Pearl Lavender"),
    FUTURISTIC_AURORA("Futuristic Aurora")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerName: String = "Owner",
    val preferredLanguage: String = LumiLanguage.ENGLISH.name,
    val preferredVoice: String = VoiceStyle.NATURAL_FEMALE.displayName,
    val characterStyle: String = CharacterStyle.CUTE_ANIME_GIRL.displayName,
    val wakePhrase: String = "LUMI TURN ON",
    val avatarMode: String = AvatarMode.ANIME_3D.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "General",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmergencyContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val relationship: String = "Family",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val language: String = LumiLanguage.ENGLISH.name,
    val emotion: String = LumiEmotion.CALM.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class WeatherState(
    val isLoading: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val temperatureC: Double? = null,
    val conditionText: String = "Tap to enable live GPS weather",
    val locationLabel: String = "GPS Location",
    val windKmh: Double? = null,
    val isDay: Boolean = true,
    val errorMessage: String? = null
)

data class LumiPreferences(
    val onboardingCompleted: Boolean = false,
    val termsAccepted: Boolean = false,
    val ownerName: String = "",
    val language: LumiLanguage = LumiLanguage.ENGLISH,
    val characterStyle: CharacterStyle = CharacterStyle.CUTE_ANIME_GIRL,
    val voiceStyle: VoiceStyle = VoiceStyle.NATURAL_FEMALE,
    val avatarMode: AvatarMode = AvatarMode.ANIME_3D,
    val emotion: LumiEmotion = LumiEmotion.HAPPY,
    val rgbLightingMode: RgbLightingMode = RgbLightingMode.RAINBOW,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.PURE_PEARL,
    val themeStyle: AppThemeStyle = AppThemeStyle.CUTE_PEARL,
    val wakePhrase: String = "LUMI TURN ON",
    val silentMode: Boolean = false,
    val geminiModelId: String = "gemini-4-hydrogen",
    val elevenLabsEnabled: Boolean = false,
    val elevenLabsVoiceId: String = "EXAVITQu4vr4xnSDxMaL",
    val elevenLabsApiKey: String = "",
    val voiceLockEnabled: Boolean = false,
    val voiceEnrolled: Boolean = false,
    val voiceSignatureCsv: String = "",
    val emergencyMessage: String = "Emergency! I need help immediately. Please reach out to me."
)
