package com.ytmrs.android

import com.ytmrs.android.ui.VoiceDownloadFailure
import com.ytmrs.android.ui.voiceDownloadFailure
import com.ytmrs.android.voice.InsufficientSpaceException
import com.ytmrs.android.voice.VOICE_LANGUAGE_PRESETS
import com.ytmrs.android.voice.firstSpokenQuery
import com.ytmrs.android.voice.resolveVoiceIntentConfig
import com.ytmrs.android.voice.shouldUseOnDeviceVoiceSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSearchLogicTest {

    @Test
    fun firstSpokenQuery_nullOrEmpty_isNull() {
        assertNull(firstSpokenQuery(null))
        assertNull(firstSpokenQuery(emptyList()))
    }

    @Test
    fun firstSpokenQuery_skipsBlankAndTrims() {
        assertEquals("daft punk", firstSpokenQuery(listOf("  ", " daft punk ")))
    }

    @Test
    fun firstSpokenQuery_takesFirstNonBlank() {
        assertEquals("a", firstSpokenQuery(listOf("a", "b")))
    }

    @Test
    fun firstSpokenQuery_keepsVietnameseDiacritics() {
        assertEquals("Chúng Ta Của Hiện Tại", firstSpokenQuery(listOf(" Chúng Ta Của Hiện Tại ")))
    }

    @Test
    fun resolveVoiceIntentConfig_autoOnAndroid14Plus_enablesLanguageDetection() {
        val config = resolveVoiceIntentConfig(selectedLanguageTag = null, sdkInt = 34)
        assertNull(config.languageTag)
        assertTrue(config.enableLanguageDetection)
    }

    @Test
    fun resolveVoiceIntentConfig_autoOnAndroid13AndOlder_usesSystemDefault() {
        val config = resolveVoiceIntentConfig(selectedLanguageTag = null, sdkInt = 33)
        assertNull(config.languageTag)
        assertFalse(config.enableLanguageDetection)
    }

    @Test
    fun resolveVoiceIntentConfig_explicitLanguage_overridesAutoDetection() {
        val config = resolveVoiceIntentConfig(selectedLanguageTag = "vi-VN", sdkInt = 34)
        assertEquals("vi-VN", config.languageTag)
        assertFalse(config.enableLanguageDetection)
    }

    @Test
    fun voiceLanguagePresets_prioritizeEnglishAndVietnamese() {
        assertEquals(listOf("en-US", "vi-VN"), VOICE_LANGUAGE_PRESETS.take(2).map { it.tag })
    }

    @Test
    fun resolveVoiceIntentConfig_blankLanguage_treatedAsAuto() {
        val config = resolveVoiceIntentConfig(selectedLanguageTag = "  ", sdkInt = 34)
        assertNull(config.languageTag)
        assertTrue(config.enableLanguageDetection)
    }

    @Test
    fun onDeviceUsedWhenEnabledEvenWithSystemRecognizer() {
        assertTrue(shouldUseOnDeviceVoiceSearch(onDeviceSetting = true, systemRecognizerAvailable = true))
    }

    @Test
    fun onDeviceUsedWhenThereIsNoSystemRecognizer() {
        assertTrue(shouldUseOnDeviceVoiceSearch(onDeviceSetting = false, systemRecognizerAvailable = false))
    }

    @Test
    fun systemRecognizerStaysDefaultWhenAvailableAndSwitchOff() {
        assertFalse(shouldUseOnDeviceVoiceSearch(onDeviceSetting = false, systemRecognizerAvailable = true))
    }

    @Test
    fun voiceDownloadFailure_distinguishesSpaceFromNetwork() {
        assertEquals(VoiceDownloadFailure.Space, voiceDownloadFailure(InsufficientSpaceException()))
        assertEquals(VoiceDownloadFailure.Network, voiceDownloadFailure(java.io.IOException("offline")))
        assertEquals(VoiceDownloadFailure.Network, voiceDownloadFailure(null))
    }
}
