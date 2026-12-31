package com.ytmrs.android.ui

import com.ytmrs.android.voice.InsufficientSpaceException

enum class VoiceDownloadFailure { Space, Network }

fun voiceDownloadFailure(error: Throwable?): VoiceDownloadFailure =
    if (error is InsufficientSpaceException) VoiceDownloadFailure.Space else VoiceDownloadFailure.Network

enum class VoiceDialogFocus { None, Confirm, Retry, Listening, Cancel }

/** The focus phase of the voice dialog; continuous listening levels keep the same phase. */
fun voiceDialogFocus(state: VoiceQueryState): VoiceDialogFocus = when (state) {
    is VoiceQueryState.Hidden -> VoiceDialogFocus.None
    is VoiceQueryState.Download -> when {
        state.failure != null -> VoiceDialogFocus.Retry
        state.downloadedBytes == null -> VoiceDialogFocus.Confirm
        else -> VoiceDialogFocus.Cancel
    }
    is VoiceQueryState.Listening -> VoiceDialogFocus.Listening
    is VoiceQueryState.Transcribing -> VoiceDialogFocus.Cancel
}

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
