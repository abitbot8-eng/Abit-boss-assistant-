package com.example

import com.example.data.LumiAiRepository
import com.example.model.LumiEmotion
import com.example.model.LumiLanguage
import com.example.voice.LocalVoiceCommand
import com.example.voice.LumiCommandRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `creator identity command triggers CreatorIdentity`() {
        val cmd = LumiCommandRouter.match("Who created you Lumi?", "LUMI TURN ON")
        assertEquals(LocalVoiceCommand.CreatorIdentity, cmd)
    }

    @Test
    fun `language switch voice commands map to Hindi English Nepali Hinglish`() {
        assertEquals(
            LocalVoiceCommand.SwitchLanguage(LumiLanguage.HINDI),
            LumiCommandRouter.match("LUMI, Hindi mein baat karo.", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.SwitchLanguage(LumiLanguage.ENGLISH),
            LumiCommandRouter.match("LUMI, speak English.", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.SwitchLanguage(LumiLanguage.NEPALI),
            LumiCommandRouter.match("LUMI, Nepali mein bolo.", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.SwitchLanguage(LumiLanguage.HINGLISH),
            LumiCommandRouter.match("LUMI, switch to Hinglish", "LUMI TURN ON")
        )
    }

    @Test
    fun `silent mode and custom wake phrase match accurately`() {
        assertEquals(
            LocalVoiceCommand.EnterSilentMode,
            LumiCommandRouter.match("LUMI silent", "HEY LUMI")
        )
        assertEquals(
            LocalVoiceCommand.WakeFromSilent,
            LumiCommandRouter.match("hey lumi wake up", "HEY LUMI")
        )
    }

    @Test
    fun `emotion parser strips tag and resolves emotion enum`() {
        val (emotion, clean) = LumiAiRepository.parseEmotionAndCleanText("[EMOTION:EXCITED] Hello from AABIT BOSS!")
        assertEquals(LumiEmotion.EXCITED, emotion)
        assertEquals("Hello from AABIT BOSS!", clean)

        val (fallbackEmotion, fallbackClean) = LumiAiRepository.parseEmotionAndCleanText("Plain response")
        assertEquals(LumiEmotion.HAPPY, fallbackEmotion)
        assertEquals("Plain response", fallbackClean)
    }

    @Test
    fun `call contact regex parses English and Hindi call commands`() {
        val cmd = LumiCommandRouter.match("LUMI call Papa", "LUMI TURN ON")
        assertTrue(cmd is LocalVoiceCommand.CallContact)
        assertEquals("papa", (cmd as LocalVoiceCommand.CallContact).targetName)

        val hindiCmd = LumiCommandRouter.match("Papa ko call lagao", "LUMI TURN ON")
        assertTrue(hindiCmd is LocalVoiceCommand.CallContact)
        assertEquals("papa", (hindiCmd as LocalVoiceCommand.CallContact).targetName)
    }

    @Test
    fun `open app youtube song scanner and flashlight commands match locally`() {
        assertEquals(
            LocalVoiceCommand.OpenApp("whatsapp"),
            LumiCommandRouter.match("open whatsapp", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.OpenApp("instagram"),
            LumiCommandRouter.match("Instagram kholo", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.OpenYouTubeSearch("kesariya"),
            LumiCommandRouter.match("play kesariya on youtube", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.OpenScanner,
            LumiCommandRouter.match("open scanner", "LUMI TURN ON")
        )
        assertEquals(
            LocalVoiceCommand.ToggleFlashlight(true),
            LumiCommandRouter.match("torch on", "LUMI TURN ON")
        )
    }
}
