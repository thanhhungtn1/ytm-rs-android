package com.ytmrs.android.ui

sealed interface VoiceDownloadTarget {
    data object DetectionSetup : VoiceDownloadTarget

    data class LanguagePack(
        val languageCode: String,
        val languageLabel: String,
    ) : VoiceDownloadTarget
}

sealed interface VoiceQueryState {
    data object Hidden : VoiceQueryState

    data class Download(
        val target: VoiceDownloadTarget,
        val totalBytes: Long,
        val downloadedBytes: Long? = null,
        val failed: Boolean = false,
    ) : VoiceQueryState

    data class Listening(
        val level: Float,
        val hearing: Boolean,
    ) : VoiceQueryState

    data class Transcribing(
        val languageLabel: String? = null,
    ) : VoiceQueryState
}
