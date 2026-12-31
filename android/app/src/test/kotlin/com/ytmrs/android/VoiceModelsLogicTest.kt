package com.ytmrs.android

import com.ytmrs.android.voice.VOICE_AUTO_CANDIDATES
import com.ytmrs.android.voice.VOICE_LID_FILE
import com.ytmrs.android.voice.VOICE_PACKS
import com.ytmrs.android.voice.VOICE_VAD_FILE
import com.ytmrs.android.voice.missingFilesForDetectionSetup
import com.ytmrs.android.voice.missingFilesForLanguage
import com.ytmrs.android.voice.missingFilesForPinnedLanguage
import com.ytmrs.android.voice.voiceSpecForLanguage
import com.ytmrs.android.voice.voiceSpecForPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceModelsLogicTest {
    @Test fun catalog_matchesPinnedPacksAndHashes() {
        val expected = mapOf(
            "en-es-it-pt" to (32_201_841L to "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20"),
            "fr-de" to (32_274_593L to "bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226"),
            "vi" to (36_794_068L to "57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe"),
            "ja" to (38_764_152L to "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7"),
            "ko" to (37_771_646L to "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0"),
            "zh" to (37_248_441L to "87a92276ab44577626e144665c61dcf3b3d750315ee6575c52ce40e12e4fb6ac"),
        )
        assertEquals(expected, VOICE_PACKS.associate { it.id to (it.compressedBytes to it.sha256) })
        assertEquals(1_936_861L, VOICE_VAD_FILE.compressedBytes)
        assertEquals("4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13", VOICE_VAD_FILE.sha256)
        assertEquals(3_877_996L, VOICE_LID_FILE.compressedBytes)
        assertEquals("40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876", VOICE_LID_FILE.sha256)
    }

    @Test fun presetsMapToTheirPackAndLanguageCode() {
        assertEquals("en-es-it-pt" to "en", voiceSpecForPreset("en-US")!!.let { it.pack.id to it.languageCode })
        assertEquals("es" to "en-es-it-pt", voiceSpecForPreset("es-ES")!!.let { it.languageCode to it.pack.id })
        assertEquals("vi" to "vi", voiceSpecForPreset("vi-VN")!!.let { it.languageCode to it.pack.id })
        assertEquals("fr" to "fr-de", voiceSpecForPreset("fr-FR")!!.let { it.languageCode to it.pack.id })
        assertEquals("ja" to "ja", voiceSpecForPreset("ja-JP")!!.let { it.languageCode to it.pack.id })
        assertEquals("ko" to "ko", voiceSpecForPreset("ko-KR")!!.let { it.languageCode to it.pack.id })
        assertEquals("zh" to "zh", voiceSpecForPreset("zh-CN")!!.let { it.languageCode to it.pack.id })
        assertNull(voiceSpecForPreset(null))
        assertNull(voiceSpecForPreset("de-DE"))
    }

    @Test fun everyAutoCandidateMapsToItsOwnLanguageInItsPack() {
        assertEquals(listOf("en", "vi", "ja", "ko", "zh", "es", "fr"), VOICE_AUTO_CANDIDATES)
        for (code in VOICE_AUTO_CANDIDATES) {
            val spec = voiceSpecForLanguage(code)!!
            assertEquals(code, spec.languageCode)
            assertTrue(spec.pack.languages.contains(code))
        }
        assertNull(voiceSpecForLanguage("it"))
    }

    @Test fun missingFiles_followSetupPinnedAndDetectedRules() {
        val none: (String) -> Boolean = { false }
        assertEquals(listOf("vad", "lid"), missingFilesForDetectionSetup(none).map { it.id })
        assertEquals(emptyList<String>(), missingFilesForDetectionSetup { it == "vad" || it == "lid" }.map { it.id })

        val vi = voiceSpecForPreset("vi-VN")!!
        assertEquals(listOf("vad", "vi"), missingFilesForPinnedLanguage(vi, none).map { it.id })
        assertEquals(listOf("vi"), missingFilesForPinnedLanguage(vi) { it == "vad" }.map { it.id })

        assertEquals(listOf("vad", "en-es-it-pt"), missingFilesForLanguage("es", none).map { it.id })
        assertEquals(listOf("en-es-it-pt"), missingFilesForLanguage("es") { it == "vad" }.map { it.id })
        assertTrue(missingFilesForLanguage("it", none).isEmpty())
    }
}
