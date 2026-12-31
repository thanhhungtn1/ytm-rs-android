package com.ytmrs.android.ui

import kotlinx.coroutines.CompletableDeferred

/**
 * Tracks which voice-flow generation owns the download confirmation and the
 * playback pause it took. A canceled flow that unwinds late must not clear a
 * newer flow's confirmation or resume playback during the newer flow.
 */
internal class VoiceFlowOwner {
    var generation: Int = 0
        private set

    private var confirm: CompletableDeferred<Boolean>? = null
    private var confirmGeneration = -1
    private var pauseGeneration = -1
    private var pausedTrackId: String? = null

    fun begin(): Int {
        generation++
        return generation
    }

    fun isCurrent(gen: Int): Boolean = gen == generation

    /** Invalidates the current flow, completes its pending prompt false, and returns its generation. */
    fun cancel(): Int {
        val old = generation
        generation++
        confirm?.complete(false)
        confirm = null
        confirmGeneration = -1
        return old
    }

    /** Installs the confirmation step for [gen]; false when [gen] is stale. */
    fun installConfirm(gen: Int, step: CompletableDeferred<Boolean>): Boolean {
        if (gen != generation) return false
        confirm = step
        confirmGeneration = gen
        return true
    }

    fun confirm() {
        confirm?.complete(true)
    }

    fun clearConfirm(gen: Int) {
        if (confirmGeneration == gen) {
            confirm = null
            confirmGeneration = -1
        }
    }

    fun notePaused(gen: Int, trackId: String) {
        if (gen != generation) return
        pausedTrackId = trackId
        pauseGeneration = gen
    }

    /** Takes the pause owned by [gen], if any; a newer flow's pause is untouched. */
    fun takePause(gen: Int): String? {
        if (pauseGeneration != gen) return null
        val id = pausedTrackId
        pausedTrackId = null
        pauseGeneration = -1
        return id
    }
}
