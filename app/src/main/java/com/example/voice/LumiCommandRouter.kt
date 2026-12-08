package com.example.voice

import com.example.model.LumiLanguage

sealed interface LocalVoiceCommand {
    data object EnterSilentMode : LocalVoiceCommand
    data object WakeFromSilent : LocalVoiceCommand
    data class SwitchLanguage(val language: LumiLanguage) : LocalVoiceCommand
    data object EmergencyCall : LocalVoiceCommand
    data class CallContact(val targetName: String) : LocalVoiceCommand
    data object OpenPhoneDialer : LocalVoiceCommand
    data class OpenYouTubeSearch(val query: String) : LocalVoiceCommand
    data class OpenApp(val appName: String) : LocalVoiceCommand
    data object OpenScanner : LocalVoiceCommand
    data object OpenSettings : LocalVoiceCommand
    data class ToggleFlashlight(val enabled: Boolean) : LocalVoiceCommand
    data class AdjustVolume(val direction: Int) : LocalVoiceCommand
    data class MediaControl(val action: String) : LocalVoiceCommand
    data object ReadVisibleScreen : LocalVoiceCommand
    data object CreatorIdentity : LocalVoiceCommand
    data class QuickGreeting(val kind: String) : LocalVoiceCommand
}

object LumiCommandRouter {

    private val APP_PREFIX_WORDS = listOf("lumi", "hey lumi", "ok lumi", "please", "zara", "ek kaam karo")

    fun match(rawInput: String, wakePhrase: String): LocalVoiceCommand? {
        var text = rawInput.trim().lowercase()
        if (text.isEmpty()) return null

        val cleanWake = wakePhrase.trim().lowercase().ifBlank { "lumi turn on" }

        // Wake & Silent controls
        if (text.contains(cleanWake) || text.contains("lumi turn on") || text == "turn on" ||
            text.contains("lumi wake up") || text.contains("lumi jaago")
        ) {
            return LocalVoiceCommand.WakeFromSilent
        }
        if (text.contains("lumi silent") || text.contains("lumi stop") ||
            text.contains("lumi off") || text.contains("lumi turn off") ||
            text.contains("chup ho jao") || text.contains("silent mode")
        ) {
            return LocalVoiceCommand.EnterSilentMode
        }

        // Creator attribution guarantee
        if ((text.contains("who created") || text.contains("who made") || text.contains("creator") ||
                text.contains("kisne banaya") || text.contains("kasle banayo") || text.contains("developer")) &&
            (text.contains("you") || text.contains("lumi") || text.contains("tumhe") || text.contains("tujhe") || text.contains("timilai"))
        ) {
            return LocalVoiceCommand.CreatorIdentity
        }

        // Language switching
        if (text.contains("hindi mein") || text.contains("speak hindi") || text.contains("hindi bolo") || text.contains("in hindi")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.HINDI)
        }
        if (text.contains("speak english") || text.contains("english mein") || text.contains("english bolo") || text.contains("in english")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.ENGLISH)
        }
        if (text.contains("nepali mein") || text.contains("speak nepali") || text.contains("nepali ma") || text.contains("nepali bolo")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.NEPALI)
        }
        if (text.contains("hinglish")) {
            return LocalVoiceCommand.SwitchLanguage(LumiLanguage.HINGLISH)
        }

        // Emergency & Calling
        if (text.contains("emergency call") || text.contains("sos call") || text == "emergency" || text.contains("bacchao")) {
            return LocalVoiceCommand.EmergencyCall
        }
        if (text.contains("open phone") || text.contains("open dialer") || text.contains("dialer kholo")) {
            return LocalVoiceCommand.OpenPhoneDialer
        }

        // English & Hindi/Hinglish Call matching:
        // e.g. "call papa", "lumi call rahul", "papa ko call lagao", "mummy ko phone karo"
        val hindiCallMatch = Regex("^(.+?)\\s+(?:ko|pe)\\s+(?:call|phone)\\s*(?:karo|lagao|laga|kardo|kar)?$").find(text)
        if (hindiCallMatch != null) {
            val target = cleanPrefix(hindiCallMatch.groupValues[1])
            if (target.isNotEmpty()) return LocalVoiceCommand.CallContact(target)
        }
        val engCallMatch = Regex("(?:lumi[, ]+)?(?:call|phone|ring|dial)\\s+(?:to\\s+)?([a-z0-9 +]{2,32})").find(text)
        if (engCallMatch != null) {
            val target = engCallMatch.groupValues[1]
                .replace(Regex("\\b(ko|karo|lagao|please|now)\\b"), "")
                .trim()
            if (target.isNotEmpty()) return LocalVoiceCommand.CallContact(target)
        }

        // Flashlight / Torch controls
        if (text.contains("torch") || text.contains("flashlight") || text.contains("flash light")) {
            val off = text.contains("off") || text.contains("band") || text.contains("bujhao") || text.contains("close")
            return LocalVoiceCommand.ToggleFlashlight(enabled = !off)
        }

        // Scanner / AI Camera
        if (text.contains("scanner") || text.contains("scan qr") || text.contains("qr code") ||
            text.contains("ai camera") || text.contains("scan karo")
        ) {
            return LocalVoiceCommand.OpenScanner
        }

        // Volume & Media quick controls
        if (text.contains("volume up") || text.contains("awaaz badhao") || text.contains("sound badhao")) {
            return LocalVoiceCommand.AdjustVolume(1)
        }
        if (text.contains("volume down") || text.contains("awaaz kam") || text.contains("sound kam")) {
            return LocalVoiceCommand.AdjustVolume(-1)
        }
        if (text.contains("next song") || text.contains("agla gaana") || text.contains("next track")) {
            return LocalVoiceCommand.MediaControl("next")
        }
        if (text.contains("pause music") || text.contains("pause song") || text.contains("gaana roko") || text.contains("stop music")) {
            return LocalVoiceCommand.MediaControl("pause")
        }

        // YouTube Music & Video Play (English + Hindi + Hinglish)
        val ytPlayMatch = Regex("(?:play|search|sunao|chalao|bajao|lagao)\\s+(.+?)\\s+(?:on youtube|in youtube|youtube par|youtube pe|youtube mein)").find(text)
        if (ytPlayMatch != null) {
            return LocalVoiceCommand.OpenYouTubeSearch(ytPlayMatch.groupValues[1].trim())
        }
        val ytPrefixMatch = Regex("(?:youtube par|youtube pe|youtube mein|on youtube|open youtube(?: and)?(?: search| play)?)\\s*(.*)$").find(text)
        if (ytPrefixMatch != null && text.contains("youtube")) {
            val rawQuery = ytPrefixMatch.groupValues[1]
                .replace(Regex("\\b(chalao|bajao|lagao|search karo|play karo|kholo|play|search)\\b"), "")
                .trim()
            return LocalVoiceCommand.OpenYouTubeSearch(rawQuery)
        }
        val genericPlayMatch = Regex("^(?:lumi[, ]+)?(?:play|chalao|bajao|sunao)\\s+(.+)$").find(text)
        if (genericPlayMatch != null) {
            val song = genericPlayMatch.groupValues[1]
                .replace(Regex("\\b(gaana|song|songs|music|video|please)\\b"), "")
                .trim()
            if (song.isNotEmpty()) return LocalVoiceCommand.OpenYouTubeSearch(song)
        }
        val hindiSongTail = Regex("^(.+?)\\s+(?:song|gaana|gana|music|video)\\s+(?:play|chalao|bajao|lagao|sunao)(?:\\s+karo)?$").find(text)
        if (hindiSongTail != null) {
            val song = cleanPrefix(hindiSongTail.groupValues[1])
            if (song.isNotEmpty()) return LocalVoiceCommand.OpenYouTubeSearch(song)
        }

        // Settings & Screen Reader
        if (text.contains("open settings") || text.contains("settings kholo") || text == "settings") {
            return LocalVoiceCommand.OpenSettings
        }
        if (text.contains("read screen") || text.contains("screen reader")) {
            return LocalVoiceCommand.ReadVisibleScreen
        }

        // Open ANY Installed App (English + Hindi + Hinglish)
        val engOpenApp = Regex("^(?:lumi[, ]+)?(?:open|launch|start|chalu karo)\\s+([a-z0-9 ._-]{2,30})$").find(text)
        if (engOpenApp != null) {
            val appName = engOpenApp.groupValues[1].replace(Regex("\\b(app|karo|please)\\b"), "").trim()
            if (appName.isNotEmpty()) return LocalVoiceCommand.OpenApp(appName)
        }
        val hindiOpenApp = Regex("^(.+?)\\s+(?:app\\s+)?(?:kholo|khol do|open karo|chalao|chala do)$").find(text)
        if (hindiOpenApp != null) {
            val appName = cleanPrefix(hindiOpenApp.groupValues[1])
            if (appName.isNotEmpty()) return LocalVoiceCommand.OpenApp(appName)
        }

        // Instant Warm Greetings (Zero-latency offline friendliness)
        if (text in listOf("hi", "hello", "hey", "hi lumi", "hello lumi", "hey lumi", "namaste", "namaste lumi")) {
            return LocalVoiceCommand.QuickGreeting("hello")
        }
        if (text.contains("how are you") || text.contains("kaise ho") || text.contains("kaisi ho")) {
            return LocalVoiceCommand.QuickGreeting("how_are_you")
        }
        if (text.contains("who are you") || text.contains("tum kaun ho") || text.contains("what is your name") || text.contains("tumhara naam")) {
            return LocalVoiceCommand.QuickGreeting("identity")
        }
        if (text.contains("thank you") || text == "thanks" || text.contains("shukriya")) {
            return LocalVoiceCommand.QuickGreeting("thanks")
        }

        return null
    }

    private fun cleanPrefix(input: String): String {
        var cleaned = input.trim()
        for (p in APP_PREFIX_WORDS) {
            if (cleaned.startsWith("$p ")) {
                cleaned = cleaned.removePrefix("$p ").trim()
            }
        }
        return cleaned
    }
}
