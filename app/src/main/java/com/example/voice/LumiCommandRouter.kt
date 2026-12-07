package com.example.voice

import com.example.model.LumiLanguage

sealed interface LocalVoiceCommand {
    data object EnterSilentMode : LocalVoiceCommand
    data object WakeFromSilent : LocalVoiceCommand
    data class SwitchLanguage(val language: LumiLanguage) : LocalVoiceCommand
    data class SwitchGenderMode(val male: Boolean) : LocalVoiceCommand
    data object EmergencyCall : LocalVoiceCommand
    data class CallContact(val targetName: String) : LocalVoiceCommand
    data object OpenPhoneDialer : LocalVoiceCommand
    data class OpenYouTubeSearch(val query: String) : LocalVoiceCommand
    data object OpenSettings : LocalVoiceCommand
    data object ReadVisibleScreen : LocalVoiceCommand
    data object CreatorIdentity : LocalVoiceCommand
}

object LumiCommandRouter {

    fun match(rawInput: String, wakePhrase: String): LocalVoiceCommand? {
        val text = rawInput.trim().lowercase()
        if (text.isEmpty()) return null

        val cleanWake = wakePhrase.trim().lowercase().ifBlank { "lumi turn on" }

        // Wake & Silent controls
        if (text.contains(cleanWake) || text.contains("lumi turn on") || text == "turn on") {
            return LocalVoiceCommand.WakeFromSilent
        }
        if (text.contains("lumi silent") || text.contains("lumi stop") ||
            text.contains("lumi off") || text.contains("lumi turn off")
        ) {
            return LocalVoiceCommand.EnterSilentMode
        }

        // Creator attribution guarantee
        if ((text.contains("who created") || text.contains("who made") || text.contains("creator") ||
                text.contains("kisne banaya") || text.contains("kasle banayo")) &&
            (text.contains("you") || text.contains("lumi") || text.contains("tumhe") || text.contains("timilai"))
        ) {
            return LocalVoiceCommand.CreatorIdentity
        }

        // Language switching
        if (text.contains("hindi mein baat") || text.contains("speak hindi") || text.contains("hindi bolo")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.HINDI)
        }
        if (text.contains("speak english") || text.contains("english mein baat") || text.contains("english bolo")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.ENGLISH)
        }
        if (text.contains("nepali mein bolo") || text.contains("speak nepali") || text.contains("nepali ma")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.NEPALI)
        }
        if (text.contains("hinglish")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.HINGLISH)
        }

        // Character & Voice gender switching
        if (text.contains("switch to male") || text.contains("male voice") || text.contains("male mode")) {
            return LocalVoiceCommand.SwitchGenderMode(male = true)
        }
        if (text.contains("switch to female") || text.contains("female voice") || text.contains("female mode")) {
            return LocalVoiceCommand.SwitchGenderMode(male = false)
        }

        // Emergency & Calling
        if (text.contains("emergency call") || text.contains("sos call") || text == "emergency") {
            return LocalVoiceCommand.EmergencyCall
        }
        if (text.contains("open phone") || text.contains("open dialer")) {
            return LocalVoiceCommand.OpenPhoneDialer
        }
        val callMatch = Regex("(?:lumi[, ]+)?call\\s+([a-zA-Z0-9 ]{2,30})").find(text)
        if (callMatch != null) {
            val target = callMatch.groupValues[1].trim()
            if (target.isNotEmpty()) return LocalVoiceCommand.CallContact(target)
        }

        // YouTube / Settings / Screen Reader
        if (text.contains("open youtube")) {
            val query = text.substringAfter("open youtube").replace("and search", "").trim()
            return LocalVoiceCommand.OpenYouTubeSearch(query)
        }
        if (text.contains("open settings")) {
            return LocalVoiceCommand.OpenSettings
        }
        if (text.contains("read screen") || text.contains("screen reader")) {
            return LocalVoiceCommand.ReadVisibleScreen
        }

        return null
    }
}
