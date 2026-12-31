package com.ytmrs.android.ui

import com.ytmrs.android.voice.InsufficientSpaceException

enum class VoiceDownloadFailure { Space, Network }

fun voiceDownloadFailure(error: Throwable?): VoiceDownloadFailure =
    if (error is InsufficientSpaceException) VoiceDownloadFailure.Space else VoiceDownloadFailure.Network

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
        val failure: VoiceDownloadFailure? = null,
    ) : VoiceQueryState

    data class Listening(
        val level: Float,
        val hearing: Boolean,
    ) : VoiceQueryState

    data class Transcribing(
        val languageLabel: String? = null,
    ) : VoiceQueryState
}
