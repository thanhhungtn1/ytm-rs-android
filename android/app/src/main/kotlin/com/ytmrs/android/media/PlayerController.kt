package com.ytmrs.android.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.ytmrs.android.auth.SessionStore
import com.ytmrs.android.core.YtmRepository
import com.ytmrs.android.history.ListeningHistoryStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uniffi.ytm_android_ffi.FfiArtResult
import uniffi.ytm_android_ffi.FfiLyricsLine
import uniffi.ytm_android_ffi.FfiLyricsResult
import uniffi.ytm_android_ffi.FfiLyricsSourceResult
import uniffi.ytm_android_ffi.FfiMusicVideo
import uniffi.ytm_android_ffi.FfiResolvedStream
import uniffi.ytm_android_ffi.FfiSongRating
import uniffi.ytm_android_ffi.FfiResolvedVideoStream
import uniffi.ytm_android_ffi.FfiTrack
import java.util.concurrent.ConcurrentHashMap

enum class RepeatMode {
    Off,
    All,
    One,
}

enum class MediaSourceMode {
    Song,
    Video,
}

data class PlaybackState(
    val queue: List<FfiTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.Off,
    val sourceMode: MediaSourceMode = MediaSourceMode.Song,
    val preferredSourceMode: MediaSourceMode = MediaSourceMode.Song,
    val videoCounterpart: FfiMusicVideo? = null,
    val songCounterpart: FfiTrack? = null,
    val videoLookupDone: Boolean = false,
    val videoSwitching: Boolean = false,
    val videoAspectRatio: Float = 16f / 9f,
    val preferredVideoQuality: Int = 0,
    val currentVideoHeight: Int = 0,
    val availableVideoHeights: List<Int> = emptyList(),
    val activeMediaId: String? = null,
    val art: FfiArtResult? = null,
    val lyrics: FfiLyricsResult? = null,
    val lyricsLoading: Boolean = false,
    val error: String? = null,
    /** The account's rating of the current song, once read (`null` until then). */
    val rating: FfiSongRating? = null,
    /** Animated-cover clip URL for the current song (Apple Music), when found. */
    val canvasClipUrl: String? = null,
    /** Sleep timer: epoch ms it pauses at (0 = off). */
    val sleepTimerEndsAtMs: Long = 0L,
    /** Sleep timer armed to pause at the end of the current song. */
    val sleepAtSongEnd: Boolean = false,
    /** This queue slot was downloaded for offline playback. */
    val downloaded: Boolean = false,
    /** Bumped whenever the downloads index changes (UI refreshes badges/lists). */
    val downloadedVersion: Int = 0,
    /** Audio codec/bitrate label resolved for the current song stream. */
    val audioFormatLabel: String? = null,
    /** Name of the custom audio source serving this song, or null for YouTube Music. */
    val activeSourceName: String? = null,
    /** Public like count from watch metadata, when available. */
    val publicLikeCount: ULong? = null,
    /** Whether speed/EQ/pitch/reverb overrides are saved specifically for this song. */
    val isSoundRemembered: Boolean = false,
) {
    val currentTrack: FfiTrack?
        get() = queue.getOrNull(currentIndex)

    val isShowingVideo: Boolean
        get() = sourceMode == MediaSourceMode.Video

    fun lyricsPositionFor(rawPositionMs: Long): Long =
        if (isShowingVideo && currentTrack?.hasVideo == false) {
            (rawPositionMs - (videoCounterpart?.offsetMs ?: 0L)).coerceAtLeast(0L)
        } else {
            rawPositionMs
        }

    val canSwitchSource: Boolean
        get() = currentTrack?.hasVideo == true ||
            videoCounterpart != null ||
            sourceMode == MediaSourceMode.Video
}

/**
 * Coordinates Media3 `MediaController`, queue management, Song/Video source switching,
 * stream resolution, prefetch, radio autofill, cover art processing, lyrics fetching,
 * and 30fps progress clock ticks.
 */
class PlayerController private constructor(
    context: Context,
    private val repository: YtmRepository,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val hardwareProfile = detectVideoHardwareProfile(appContext)
    private val transitionWakeLock = PlaybackWakeLock(appContext)
    private val _state = MutableStateFlow(
        PlaybackState(
            preferredVideoQuality = repository.sessionStore.getVideoQuality(),
            preferredSourceMode = if (repository.sessionStore.getPreferVideoMode()) {
                MediaSourceMode.Video
            } else {
                MediaSourceMode.Song
            },
        ),
    )
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controllerDeferred: CompletableDeferred<MediaController>? = null
    private var playJob: Job? = null
    private var switchJob: Job? = null
    private var radioJob: Job? = null
    private var prefetchJob: Job? = null
    private var tickerJob: Job? = null
    private var artLyricsJob: Job? = null
    private var lyricsJob: Job? = null
    private var lyricsTrackId: String? = null
    private val streamCache = ConcurrentHashMap<String, Pair<Long, FfiResolvedStream>>()
    private val videoStreamCache = ConcurrentHashMap<String, Pair<Long, FfiResolvedVideoStream>>()
    private var playGeneration: Long = 0L
    private var currentVideoIsHls: Boolean = false
    private var currentHlsHeights: Set<Int> = emptySet()
    private var videoRecoveryGen: Long = -1L
    private var videoRecoveryStage: Int = 0
    @Volatile private var audioSourcesVersion: Long = 0L
    private var audioRecoveryGen: Long = -1L
    private var audioRecoveryStage: Int = 0
    @Volatile private var sponsorSegmentsVideoId: String? = null
    private val historyStore = ListeningHistoryStore.get(appContext)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val historyDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val historyLock = Any()
    private var historyRowId: Long? = null
    private var historyHeardMs: Long = 0L
    private var historyLastSavedMs: Long = 0L
    private var historyPlayedOut: Boolean = false
    private var historyLastTickRealtimeMs: Long = 0L
    private var lastPreviousPressAtMs: Long = 0L
    private var uiObservingPosition: Boolean = false
    // True while the timeline was set by an outside controller (Android Auto):
    // natural track transitions then belong to that queue, not to the prequeue
    // mechanism below, which expects to own a two-item timeline.
    @Volatile
    private var externallyDriven: Boolean = false
    private var queuedNextIndex: Int? = null
    private var queuedNextSourceMode: MediaSourceMode = MediaSourceMode.Song
    private var queuedNextVideoStream: FfiResolvedVideoStream? = null

    // ---- parity pass: reporting, ratings extras, sound, lyrics extras ----
    private var reportJob: Job? = null
    private var sleepJob: Job? = null
    private var transitionsSinceRadio: Int = 0
    private var scrobbledThisTrack: Boolean = false
    private var sponsorSegments: List<uniffi.ytm_android_ffi.FfiSegment> = emptyList()
    /** Volume multipliers the controller owns: fade-on-pause/skip × normalization cuts × EQ headroom. */
    @Volatile private var fadeFactor: Float = 1f
    @Volatile private var normDownFactor: Float = 1f
    @Volatile private var eqPreGainFactor: Float = 1f
    private var resumeSnapshotJob: Job? = null
    private var fadePauseJob: Job? = null

    private val transportBridge = object : PlaybackService.TransportBridge {
        override fun onSkipNext() = skipNext()
        override fun onSkipPrevious() = skipPrevious()
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onDisconnected(controller: MediaController) {
            controller.removeListener(playerListener)
            if (this@PlayerController.controller === controller) {
                this@PlayerController.controller = null
            }
            queuedNextIndex = null
            queuedNextVideoStream = null
            tickerJob?.cancel()
            _state.update { it.copy(isPlaying = false, isBuffering = false) }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            syncTicker(isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = controller?.duration?.takeIf { it > 0 }
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = dur ?: it.durationMs,
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                _positionMs.value = 0L
                return
            }
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) return

            if (externallyDriven && queuedNextIndex == null) {
                advanceExternalQueue(mediaItem)
                return
            }

            val nextIdx = queuedNextIndex ?: return
            queuedNextIndex = null
            val nextMode = queuedNextSourceMode
            val nextVideoStream = queuedNextVideoStream
            queuedNextVideoStream = null

            val nextTrack = _state.value.queue.getOrNull(nextIdx) ?: return
            val generation = ++playGeneration
            playJob?.cancel()
            switchJob?.cancel()
            radioJob?.cancel()
            artLyricsJob?.cancel()
            lastPreviousPressAtMs = 0L

            controller?.takeIf { it.isConnected }?.let { mc ->
                while (mc.currentMediaItemIndex > 0) {
                    mc.removeMediaItem(0)
                }
            }

            currentVideoIsHls = nextVideoStream?.isHls ?: false
            videoRecoveryGen = -1L
            videoRecoveryStage = 0
            audioRecoveryGen = -1L
            audioRecoveryStage = 0
            val streamHeights = nextVideoStream?.availableHeights
                ?.map { it.toInt() }
                ?.filter { it > 0 }
                ?.distinct()
                ?.sortedDescending()
                .orEmpty()
            currentHlsHeights = if (currentVideoIsHls) streamHeights.toSet() else emptySet()

            val cachedAudio = streamCache["${nextTrack.id}@v$audioSourcesVersion@any"]?.second
                ?: streamCache[nextTrack.id]?.second
            val durMs = when {
                nextVideoStream != null && nextVideoStream.durationMs > 0uL -> nextVideoStream.durationMs.toLong()
                cachedAudio != null && cachedAudio.durationMs > 0uL -> cachedAudio.durationMs.toLong()
                else -> (nextTrack.durationSecs ?: 0u).toLong() * 1000L
            }

            // Natural transition out of the previous track: count it as finished cleanly.
            markHistoryPlayedOut()

            _state.update { state ->
                state.copy(
                    currentIndex = nextIdx,
                    durationMs = durMs,
                    sourceMode = nextMode,
                    videoCounterpart = null,
                    songCounterpart = null,
                    videoLookupDone = false,
                    videoSwitching = false,
                    videoAspectRatio = if (nextVideoStream != null) aspectOf(nextVideoStream, 16f / 9f) else 16f / 9f,
                    currentVideoHeight = nextVideoStream?.height?.toInt() ?: 0,
                    availableVideoHeights = streamHeights,
                    activeMediaId = nextTrack.id,
                    lyrics = null,
                    lyricsLoading = true,
                    error = null,
                    rating = null,
                    canvasClipUrl = null,
                    audioFormatLabel = if (nextMode == MediaSourceMode.Video) null else cachedAudio?.formatLabel,
                    activeSourceName = if (nextMode == MediaSourceMode.Video) null else cachedAudio?.sourceName,
                    publicLikeCount = null,
                    isSoundRemembered = nextTrack.id in repository.sessionStore.getSongSoundOverrides(),
                )
            }
            _positionMs.value = 0L
            applyLoudness(cachedAudio?.loudnessDb ?: nextVideoStream?.loudnessDb)

            launchArtAndLyrics(generation, nextTrack)
            onTrackStarted(generation, nextTrack, nextMode)
            if (nextMode == MediaSourceMode.Video) {
                ensureSponsorSegmentsForVideo(generation, nextTrack.id)
            }
            scheduleNextTrackPrequeue(generation)
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                val pixelRatio = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
                val ratio = (videoSize.width.toFloat() * pixelRatio) / videoSize.height.toFloat()
                _state.update {
                    it.copy(
                        videoAspectRatio = ratio,
                        currentVideoHeight = videoSize.height,
                    )
                }
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val hlsHeights = mutableListOf<Int>()
            for (group in tracks.groups) {
                if (group.type == C.TRACK_TYPE_VIDEO) {
                    for (i in 0 until group.length) {
                        val h = group.getTrackFormat(i).height
                        if (h > 0) hlsHeights += h
                    }
                }
            }
            if (hlsHeights.isNotEmpty()) {
                if (currentVideoIsHls) {
                    currentHlsHeights = (currentHlsHeights + hlsHeights).toSet()
                }
                _state.update { cur ->
                    val merged = (cur.availableVideoHeights + hlsHeights)
                        .distinct()
                        .sortedDescending()
                    cur.copy(availableVideoHeights = merged)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val cur = _state.value
            val track = cur.currentTrack
            val mediaId = cur.activeMediaId
            if (cur.isShowingVideo && track != null && mediaId != null) {
                val generation = playGeneration
                if (videoRecoveryGen != generation) {
                    videoRecoveryGen = generation
                    videoRecoveryStage = 0
                }
                if (videoRecoveryStage < 2) {
                    val stage = videoRecoveryStage++
                    val wasHls = currentVideoIsHls
                    val resumePosMs = (controller?.currentPosition ?: _positionMs.value).coerceAtLeast(0L)
                    val wasPlaying = (controller?.isPlaying ?: false) || cur.isPlaying || cur.isBuffering
                    _state.update { it.copy(isBuffering = true, error = null) }
                    switchJob?.cancel()
                    switchJob = scope.launch {
                        transitionWakeLock.withLock {
                            if (generation != playGeneration) return@withLock
                            val mc = controller?.takeIf { it.isConnected } ?: awaitController()
                            if (mc == null) {
                                if (generation == playGeneration) {
                                    _state.update {
                                        it.copy(
                                            isBuffering = false,
                                            isPlaying = false,
                                            videoSwitching = false,
                                            error = error.localizedMessage ?: "Playback failed",
                                        )
                                    }
                                }
                                return@withLock
                            }
                            videoStreamCache.keys
                                .filter { it.startsWith("$mediaId@") }
                                .forEach { videoStreamCache.remove(it) }
                            val cap = effectiveCapHeight()
                            val hlsFallback = if (stage == 0 && !wasHls) {
                                repository.resolveVideoHlsStream(mediaId, cap)
                            } else {
                                null
                            }
                            val recovered = if (hlsFallback != null && hlsFallback.isSuccess) {
                                hlsFallback
                            } else {
                                repository.resolveVideoStream(mediaId, cap)
                            }
                            if (generation != playGeneration) return@withLock
                            recovered.fold(
                                onSuccess = { stream ->
                                    startResolvedVideo(mc, mediaId, track, stream, startPosMs = resumePosMs, playNow = wasPlaying)
                                    scheduleNextTrackPrequeue(generation)
                                },
                                onFailure = {
                                    _state.update {
                                        it.copy(
                                            isBuffering = false,
                                            isPlaying = false,
                                            videoSwitching = false,
                                            error = error.localizedMessage ?: "Playback failed",
                                        )
                                    }
                                },
                            )
                        }
                    }
                    return
                }
            }
            if (!cur.isShowingVideo && track != null && mediaId != null) {
                val generation = playGeneration
                if (audioRecoveryGen != generation) {
                    audioRecoveryGen = generation
                    audioRecoveryStage = 0
                }
                if (audioRecoveryStage < 2) {
                    val stage = audioRecoveryStage++
                    val failedStreamWasHls =
                        controller?.currentMediaItem?.localConfiguration?.mimeType == MimeTypes.APPLICATION_M3U8
                    // First stage: HLS audio, which keeps playing where YouTube cuts
                    // progressive URLs off at 1 MiB (falls back to a fresh progressive URL).
                    // Second: the other kind when the first choice itself fails.
                    val preferHls = audioRecoveryPrefersHls(stage, failedStreamWasHls)
                    val resumePosMs = (controller?.currentPosition ?: _positionMs.value).coerceAtLeast(0L)
                    val wasPlaying = (controller?.playWhenReady == true) ||
                        (controller?.isPlaying == true) || cur.isPlaying || cur.isBuffering
                    _state.update { it.copy(isBuffering = true, error = null) }
                    switchJob?.cancel()
                    switchJob = scope.launch {
                        transitionWakeLock.withLock {
                            if (generation != playGeneration) return@withLock
                            val mc = controller?.takeIf { it.isConnected } ?: awaitController()
                            if (mc == null) {
                                if (generation == playGeneration) {
                                    _state.update {
                                        it.copy(
                                            isBuffering = false,
                                            isPlaying = false,
                                            error = error.localizedMessage ?: "Playback failed",
                                        )
                                    }
                                }
                                return@withLock
                            }
                            val fallback = if (preferHls) {
                                repository.resolvePlaybackStream(mediaId)
                            } else {
                                repository.resolveStream(mediaId).recoverCatching {
                                    repository.resolveHlsStream(mediaId).getOrThrow()
                                }
                            }
                            if (generation != playGeneration) return@withLock
                            fallback.fold(
                                onSuccess = { stream ->
                                    StreamHeaders.put(stream.url, stream.userAgent)
                                    applyLoudness(stream.loudnessDb)
                                    val durMs = if (stream.durationMs > 0uL) stream.durationMs.toLong() else cur.durationMs
                                    rememberResolvedAudio(mediaId, stream)
                                    _state.update {
                                        it.copy(
                                            durationMs = durMs,
                                            audioFormatLabel = stream.formatLabel,
                                            activeSourceName = stream.sourceName,
                                            error = null,
                                        )
                                    }
                                    _positionMs.value = resumePosMs
                                    mc.setMediaItem(buildAudioMediaItem(mediaId, track, stream), resumePosMs)
                                    syncPlayerRepeatMode(mc, _state.value.repeatMode)
                                    mc.prepare()
                                    if (wasPlaying) mc.play()
                                    scheduleNextTrackPrequeue(generation)
                                },
                                onFailure = {
                                    _state.update {
                                        it.copy(
                                            isBuffering = false,
                                            isPlaying = false,
                                            error = error.localizedMessage ?: "Playback failed",
                                        )
                                    }
                                },
                            )
                        }
                    }
                    return
                }
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    videoSwitching = false,
                    error = error.localizedMessage ?: "Playback failed",
                )
            }
        }
    }

    init {
        PlaybackService.transportBridge = transportBridge
        Downloads.onChanged = { _, _ ->
            _state.update { it.copy(downloadedVersion = it.downloadedVersion + 1) }
        }
        connectController()
        scope.launch {
            _positionMs.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collect { observing ->
                    uiObservingPosition = observing
                    if (observing) {
                        controller?.takeIf { it.isConnected }?.let { mc ->
                            _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
                        }
                    }
                    syncTicker(_state.value.isPlaying)
                }
        }
    }

    private fun connectController(): CompletableDeferred<MediaController> {
        controller?.takeIf { it.isConnected }?.let { connected ->
            return CompletableDeferred(connected)
        }
        controllerDeferred?.takeIf { it.isActive }?.let { active ->
            return active
        }

        PlaybackService.transportBridge = transportBridge
        val deferred = CompletableDeferred<MediaController>()
        controllerDeferred = deferred

        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token)
            .setListener(controllerListener)
            .buildAsync()
        controllerFuture = future

        future.addListener(
            {
                if (controllerFuture === future) {
                    controllerFuture = null
                }
                if (controllerDeferred === deferred) {
                    controllerDeferred = null
                }
                runCatching { future.get() }.fold(
                    onSuccess = { mc ->
                        controller = mc
                        mc.addListener(playerListener)
                        applyVideoTrackConstraints(mc, _state.value.preferredVideoQuality)
                        syncPlayerRepeatMode(mc, _state.value.repeatMode)
                        applySpeedEffects()
                        sendSoundCommand()
                        applyVolume()
                        _state.update {
                            it.copy(
                                isPlaying = mc.isPlaying,
                                isBuffering = mc.playbackState == Player.STATE_BUFFERING,
                                durationMs = mc.duration.takeIf { dur -> dur > 0L } ?: it.durationMs,
                            )
                        }
                        syncTicker(mc.isPlaying)
                        deferred.complete(mc)
                    },
                    onFailure = { err ->
                        deferred.completeExceptionally(err)
                    },
                )
            },
            ContextCompat.getMainExecutor(appContext),
        )
        return deferred
    }

    private suspend fun awaitController(): MediaController? {
        controller?.takeIf { it.isConnected }?.let { return it }
        return runCatching { connectController().await() }.getOrNull()
    }

    private fun syncPlayerRepeatMode(player: Player, repeatMode: RepeatMode) {
        player.repeatMode = if (repeatMode == RepeatMode.One) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    private fun applyVideoTrackConstraints(player: Player, quality: Int) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (quality <= 0) {
            builder
                .setMaxVideoSize(Int.MAX_VALUE, hardwareProfile.autoMaxHeight)
                .setMaxVideoFrameRate(hardwareProfile.autoMaxFps)
                .setForceHighestSupportedBitrate(false)
        } else {
            builder
                .setMaxVideoSize(Int.MAX_VALUE, quality)
                .setMaxVideoFrameRate(Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
        }
        player.trackSelectionParameters = builder.build()
    }

    private fun effectiveCapHeight(quality: Int = _state.value.preferredVideoQuality): UInt =
        if (quality <= 0) hardwareProfile.autoMaxHeight.toUInt() else quality.toUInt()

    fun setVideoQuality(height: Int) {
        val normalized = height.coerceAtLeast(0)
        repository.sessionStore.setVideoQuality(normalized)
        _state.update { it.copy(preferredVideoQuality = normalized) }

        val mc = controller?.takeIf { it.isConnected }
        if (mc == null) {
            scope.launch {
                awaitController()?.let { applyVideoTrackConstraints(it, normalized) }
            }
            return
        }
        applyVideoTrackConstraints(mc, normalized)

        val cur = _state.value
        val track = cur.currentTrack ?: return
        if (!cur.isShowingVideo) return

        val targetVideoId = cur.activeMediaId
            ?: if (track.hasVideo) track.id else cur.videoCounterpart?.video?.id
            ?: return

        if (currentVideoIsHls && (normalized == 0 || currentHlsHeights.isEmpty() || currentHlsHeights.any { it >= normalized })) {
            // Re-seek cleanly flushes lower-quality HLS buffer after TrackSelectionParameters change.
            val posMs = mc.currentPosition.coerceAtLeast(0L)
            mc.seekTo(posMs)
            return
        }

        val generation = playGeneration
        val posMs = mc.currentPosition.coerceAtLeast(0L)
        val wasPlaying = mc.isPlaying || cur.isPlaying
        switchJob?.cancel()
        _state.update { it.copy(videoSwitching = true, error = null) }

        switchJob = scope.launch {
            transitionWakeLock.withLock {
                val res = resolveVideoCachedOrFetch(targetVideoId, effectiveCapHeight(normalized))
                if (generation != playGeneration) return@withLock
                res.fold(
                    onSuccess = { stream ->
                        startResolvedVideo(mc, targetVideoId, track, stream, startPosMs = posMs, playNow = wasPlaying)
                        scheduleNextTrackPrequeue(generation)
                    },
                    onFailure = { err ->
                        _state.update {
                            it.copy(
                                videoSwitching = false,
                                error = err.localizedMessage ?: "Failed to switch video quality",
                            )
                        }
                    },
                )
            }
        }
    }

    fun getVideoPlayer(): Player? = PlaybackService.currentExoPlayer ?: controller

    fun playTracks(tracks: List<FfiTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val index = startIndex.coerceIn(0, tracks.lastIndex)
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = index,
                error = null,
            )
        }
        startTrackAt(index)
    }

    /**
     * Playback started from outside the app (Android Auto browsing or voice):
     * the session player already holds these items, so this only adopts them as
     * the app's queue. Without it the in-app queue, lyrics and the skip
     * next/previous bridge would keep following whatever the app last played
     * itself. The player itself is left alone — scheduling a prequeue here
     * would trim the very timeline the car is playing from.
     */
    fun adoptExternalQueue(tracks: List<FfiTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        scope.launch {
            val index = startIndex.coerceIn(0, tracks.lastIndex)
            val track = tracks[index]
            val generation = ++playGeneration
            playJob?.cancel()
            switchJob?.cancel()
            radioJob?.cancel()
            prefetchJob?.cancel()
            artLyricsJob?.cancel()
            queuedNextIndex = null
            queuedNextVideoStream = null
            externallyDriven = true
            lastPreviousPressAtMs = 0L
            currentVideoIsHls = false
            currentHlsHeights = emptySet()
            _state.update {
                it.copy(
                    queue = tracks,
                    currentIndex = index,
                    durationMs = (track.durationSecs ?: 0u).toLong() * 1000L,
                    sourceMode = MediaSourceMode.Song,
                    videoCounterpart = null,
                    songCounterpart = null,
                    videoLookupDone = false,
                    videoSwitching = false,
                    videoAspectRatio = 16f / 9f,
                    currentVideoHeight = 0,
                    availableVideoHeights = emptyList(),
                    activeMediaId = track.id,
                    lyrics = null,
                    lyricsLoading = true,
                    error = null,
                )
            }
            _positionMs.value = 0L
            launchArtAndLyrics(generation, track)
        }
    }

    /**
     * A song ended on its own inside a queue an outside controller owns
     * (Android Auto playing a playlist): follow the player to the song that is
     * actually playing instead of waiting for the prequeue, which never ran.
     * A queue holding the same song twice resolves to its first copy; the
     * prequeued path does not have that ambiguity, this one is only a fallback.
     */
    private fun advanceExternalQueue(mediaItem: MediaItem?) {
        val mediaId = mediaItem?.mediaId ?: return
        val queue = _state.value.queue
        val index = queue.indexOfFirst { it.id == mediaId }
        if (index < 0 || index == _state.value.currentIndex) return
        val track = queue[index]
        val generation = ++playGeneration
        playJob?.cancel()
        switchJob?.cancel()
        radioJob?.cancel()
        artLyricsJob?.cancel()
        lastPreviousPressAtMs = 0L
        _state.update {
            it.copy(
                currentIndex = index,
                durationMs = (track.durationSecs ?: 0u).toLong() * 1000L,
                sourceMode = MediaSourceMode.Song,
                videoCounterpart = null,
                songCounterpart = null,
                videoLookupDone = false,
                videoSwitching = false,
                activeMediaId = track.id,
                lyrics = null,
                lyricsLoading = true,
                error = null,
            )
        }
        _positionMs.value = 0L
        launchArtAndLyrics(generation, track)
    }

    fun playNext(track: FfiTrack) {
        val cur = _state.value
        if (cur.queue.isEmpty()) {
            playTracks(listOf(track), 0)
            return
        }
        val mutable = cur.queue.toMutableList()
        val insertAt = (cur.currentIndex + 1).coerceAtMost(mutable.size)
        mutable.add(insertAt, track)
        _state.update { it.copy(queue = mutable) }
        refreshPrequeuedNextTrack()
    }

    fun addToQueue(track: FfiTrack) {
        val cur = _state.value
        if (cur.queue.isEmpty()) {
            playTracks(listOf(track), 0)
            return
        }
        _state.update { it.copy(queue = cur.queue + track) }
        refreshPrequeuedNextTrack()
    }

    fun jumpToQueueIndex(index: Int) {
        val cur = _state.value
        if (index !in cur.queue.indices) return
        _state.update { it.copy(currentIndex = index, error = null) }
        startTrackAt(index)
    }

    fun removeFromQueue(index: Int) {
        val cur = _state.value
        if (index !in cur.queue.indices || index == cur.currentIndex) return
        val mutable = cur.queue.toMutableList()
        mutable.removeAt(index)
        val newCurrent = if (index < cur.currentIndex) cur.currentIndex - 1 else cur.currentIndex
        _state.update { it.copy(queue = mutable, currentIndex = newCurrent) }
        refreshPrequeuedNextTrack()
    }

    fun play() {
        fadePauseJob?.cancel()
        fadePauseJob = null
        val mc = controller?.takeIf { it.isConnected }
        if (mc == null) {
            if (_state.value.currentTrack != null) {
                startTrackAt(_state.value.currentIndex)
            } else {
                scope.launch { awaitController()?.play() }
            }
            return
        }
        if (mc.playbackState == Player.STATE_IDLE && _state.value.currentTrack != null) {
            startTrackAt(_state.value.currentIndex)
        } else {
            mc.play()
            if (repository.sessionStore.getFadeWhenPausing() && fadeFactor < 1f) {
                scope.launch { rampFadeTo(1f, 200) }
            }
        }
    }

    fun pause() {
        fadePause()
        saveResumeSnapshotSoon()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        controller?.seekTo(clamped)
        _positionMs.value = clamped
        saveResumeSnapshotSoon()
    }

    fun seekBy(deltaMs: Long) {
        val cur = controller?.currentPosition ?: _positionMs.value
        seekTo(cur + deltaMs)
    }

    fun skipNext() {
        if (repository.sessionStore.getFadeWhenPausing() && _state.value.isPlaying) {
            scope.launch {
                rampFadeTo(0f, 180)
                skipNextNow()
                rampFadeTo(1f, 250)
            }
        } else {
            skipNextNow()
        }
    }

    private fun skipNextNow() {
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        val hidden = repository.sessionStore.getHiddenSongs()
        if (cur.shuffle && cur.queue.size > 1) {
            val nextIdx = findShuffledPlayableIndex(cur.queue, cur.currentIndex, hidden)
            _state.update { it.copy(currentIndex = nextIdx) }
            startTrackAt(nextIdx)
            return
        }
        val nextIdx = findNextPlayableIndex(cur.queue, cur.currentIndex, cur.repeatMode, hidden)
        if (nextIdx != null) {
            _state.update { it.copy(currentIndex = nextIdx) }
            startTrackAt(nextIdx)
        } else {
            if (!repository.sessionStore.getAutoplay()) return
            val seed = cur.currentTrack ?: return
            if (radioJob?.isActive == true) return
            _state.update { it.copy(isBuffering = true) }
            radioJob = scope.launch {
                transitionWakeLock.withLock {
                    val radio = repository.fetchRadio(seed.id).getOrNull().orEmpty()
                    val latest = _state.value
                    val currentHidden = repository.sessionStore.getHiddenSongs()
                    val filtered = radio.filter { r ->
                        r.id !in currentHidden && latest.queue.none { q -> q.id == r.id }
                    }
                    if (filtered.isNotEmpty()) {
                        val targetIdx = latest.queue.size
                        val newQueue = latest.queue + filtered
                        _state.update { it.copy(queue = newQueue, currentIndex = targetIdx) }
                        startTrackAt(targetIdx)
                    } else {
                        _state.update { it.copy(isBuffering = false) }
                    }
                }
            }
        }
    }

    fun skipPrevious() {
        if (repository.sessionStore.getFadeWhenPausing() && _state.value.isPlaying) {
            scope.launch {
                rampFadeTo(0f, 180)
                skipPreviousNow()
                rampFadeTo(1f, 250)
            }
        } else {
            skipPreviousNow()
        }
    }

    private fun skipPreviousNow() {
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        val pos = controller?.currentPosition ?: _positionMs.value
        val now = SystemClock.elapsedRealtime()
        val elapsed = if (lastPreviousPressAtMs > 0L) (now - lastPreviousPressAtMs).coerceAtLeast(0L) else -1L

        when (decideSkipPreviousAction(pos, elapsed)) {
            SkipPreviousAction.RestartCurrent -> {
                lastPreviousPressAtMs = now
                seekTo(0L)
            }
            SkipPreviousAction.GoToPrevious -> {
                lastPreviousPressAtMs = 0L
                val prevIdx = when {
                    cur.currentIndex > 0 -> cur.currentIndex - 1
                    cur.repeatMode == RepeatMode.All -> cur.queue.lastIndex
                    else -> {
                        seekTo(0L)
                        return
                    }
                }
                _state.update { it.copy(currentIndex = prevIdx) }
                startTrackAt(prevIdx)
            }
        }
    }

    fun toggleShuffle() {
        val turningOn = !_state.value.shuffle
        if (!turningOn) transitionsSinceRadio = 0
        _state.update { it.copy(shuffle = turningOn) }
        refreshPrequeuedNextTrack()
    }

    /** Smart shuffle (desktop): while shuffling, a song like the playing one is mixed
     *  in after every three transitions instead of at the queue's end. */
    fun setSmartShuffle(on: Boolean) {
        repository.sessionStore.setSmartShuffle(on)
        transitionsSinceRadio = 0
        refreshPrequeuedNextTrack()
    }

    fun cycleRepeatMode() {
        var updatedRepeat = RepeatMode.Off
        _state.update {
            updatedRepeat = when (it.repeatMode) {
                RepeatMode.Off -> RepeatMode.All
                RepeatMode.All -> RepeatMode.One
                RepeatMode.One -> RepeatMode.Off
            }
            it.copy(repeatMode = updatedRepeat)
        }
        controller?.takeIf { it.isConnected }?.let { syncPlayerRepeatMode(it, updatedRepeat) }
        refreshPrequeuedNextTrack()
    }

    /** Heart tap. Returns a message for the caller to toast (safe-likes hold hint). */
    fun toggleCurrentLike(): String? {
        val track = _state.value.currentTrack ?: return null
        val likedNow = _state.value.rating == FfiSongRating.LIKE ||
            (_state.value.rating == null && track.liked)
        if (likedNow && repository.sessionStore.getHoldToRemoveLike()) {
            return "Hold the heart to remove the like"
        }
        val next = !likedNow
        updateTrackLiked(track.id, next)
        _state.update { it.copy(rating = if (next) FfiSongRating.LIKE else FfiSongRating.INDIFFERENT) }
        scope.launch {
            repository.rateTrack(track.id, next).onFailure {
                // The write didn't land: the heart goes back to how it was.
                updateTrackLiked(track.id, track.liked)
                _state.update { it.copy(rating = if (track.liked) FfiSongRating.LIKE else FfiSongRating.INDIFFERENT) }
            }
        }
        return null
    }

    /**
     * The lyrics tab just became visible: ask for the current song's lyrics now instead
     * of waiting out the settle delay for rapid skips (desktop #954).
     */
    fun ensureLyricsNow() {
        val track = _state.value.currentTrack ?: return
        if (track.id != lyricsTrackId) return
        if (_state.value.lyrics != null || !_state.value.lyricsLoading) return
        if (lyricsJob?.isActive != true) return
        lyricsJob?.cancel()
        val generation = playGeneration
        lyricsJob = scope.launch {
            fetchLyricsIntoState(generation, track)
        }
    }

    /**
     * Search every lyrics source with the listener's own metadata (desktop #794). The
     * result comes back through [onDone]; nothing is applied or saved here.
     */
    fun searchLyricsManually(
        title: String,
        artist: String,
        album: String?,
        durationSecs: UInt?,
        onDone: (Result<List<FfiLyricsSourceResult>>) -> Unit,
    ) {
        val track = _state.value.currentTrack ?: return
        val generation = playGeneration
        scope.launch {
            val res = repository.searchManualLyrics(track.id, title, artist, album, durationSecs)
            if (generation == playGeneration) onDone(res)
        }
    }

    /** Save a searched or imported source as this song's custom lyrics and show it. */
    fun saveCustomLyrics(source: FfiLyricsSourceResult, onDone: (Result<FfiLyricsResult>) -> Unit) {
        val track = _state.value.currentTrack ?: return
        val generation = playGeneration
        scope.launch {
            val res = repository.saveCustomLyrics(track.id, source)
            if (generation == playGeneration) {
                res.getOrNull()?.let { applyCustomLyrics(it, track.id) }
                onDone(res)
            }
        }
    }

    /** Parse a picked `.lrc`/text file and save it as this song's custom lyrics. */
    fun importCustomLyrics(text: String, onDone: (Result<FfiLyricsResult>) -> Unit) {
        val track = _state.value.currentTrack ?: return
        val generation = playGeneration
        val duration = track.durationSecs
        scope.launch {
            val res = repository.importCustomLyrics(track.id, text, duration)
            if (generation == playGeneration) {
                res.getOrNull()?.let { applyCustomLyrics(it, track.id) }
                onDone(res)
            }
        }
    }

    /** Forget this song's custom lyrics and show the automatic ones again. */
    fun clearCustomLyrics(onDone: (Result<FfiLyricsResult?>) -> Unit) {
        val track = _state.value.currentTrack ?: return
        val generation = playGeneration
        scope.launch {
            val res = repository.clearCustomLyrics(track)
            if (generation == playGeneration) {
                res.getOrNull()?.let { automatic ->
                    _state.update { it.copy(lyrics = automatic, lyricsLoading = false) }
                }
                onDone(res)
            }
        }
    }

    private fun applyCustomLyrics(lyrics: FfiLyricsResult, trackId: String) {
        if (_state.value.currentTrack?.id != trackId) return
        _state.update { it.copy(lyrics = lyrics, lyricsLoading = false) }
    }

    private suspend fun fetchLyricsIntoState(generation: Long, track: FfiTrack) {
        val res = repository.fetchLyrics(track)
        if (generation == playGeneration) {
            // A per-song source pin (Settings › Lyrics sources) wins over the default pick.
            val fetched = res.getOrNull()
            val pinned = fetched?.let { applyLyricsPin(it, track.id) } ?: fetched
            _state.update {
                it.copy(
                    lyrics = pinned,
                    lyricsLoading = false,
                )
            }
            if (pinned != null) maybeApplyLyricsExtras(generation, track, pinned)
        }
    }

    /** The pinned source's lyrics as the shown result, or the fetched set unchanged. */
    private fun applyLyricsPin(lyrics: FfiLyricsResult, videoId: String): FfiLyricsResult {
        val pinKey = repository.sessionStore.getLyricsPins()[videoId] ?: return lyrics
        val source = lyrics.sources.firstOrNull { it.providerKey == pinKey } ?: return lyrics
        if (source.providerKey == lyrics.providerKey) return lyrics
        return lyricsFromSource(lyrics, source)
    }

    private fun lyricsFromSource(current: FfiLyricsResult, source: uniffi.ytm_android_ffi.FfiLyricsSourceResult): FfiLyricsResult =
        current.copy(
            sourceName = source.sourceName,
            syncKind = source.syncKind,
            language = source.language,
            lines = source.lines,
            providerKey = source.providerKey,
            // Picking another source is a view choice, not a save: only the saved
            // custom set itself still counts as the listener's own lyrics.
            custom = current.custom && source.providerKey == current.providerKey,
        )

    /** Show a different source for this song (and pin it there, desktop lyric_prefs). */
    fun selectLyricsSource(providerKey: String) {
        val track = _state.value.currentTrack ?: return
        val current = _state.value.lyrics ?: return
        val source = current.sources.firstOrNull { it.providerKey == providerKey } ?: return
        if (providerKey == current.providerKey) return
        repository.sessionStore.setLyricsPin(track.id, providerKey)
        val picked = lyricsFromSource(current, source)
        _state.update { it.copy(lyrics = picked) }
        maybeApplyLyricsExtras(playGeneration, track, picked)
    }

    /** Fill in romanization/translation the chosen source didn't ship (desktop LyricsExtras). */
    private fun maybeApplyLyricsExtras(generation: Long, track: FfiTrack, lyrics: FfiLyricsResult) {
        val store = repository.sessionStore
        val needRoman = store.getLyricsRomanization()
        val skip = store.getLyricsSkipLanguages()
        val target = SessionStore.lyricsTargetLanguage(lyrics.language, store.getLyricsTargetLanguage(), store.getLyricsFallbackLanguage())
        val fallbackTarget = SessionStore.lyricsFallbackFor(lyrics.language, store.getLyricsTargetLanguage(), store.getLyricsFallbackLanguage())
        val allowTranslate = store.getLyricsTranslation() && SessionStore.shouldTranslateLyrics(lyrics.language, skip)
        // With a skip list and no language from the source, ask the service to detect it even
        // when lines arrived translated; the player hides translations for skipped languages.
        val detect = store.getLyricsTranslation() && skip.isNotEmpty()
        if (!allowTranslate && lyrics.lines.any { !it.translated.isNullOrBlank() }) {
            _state.update { state ->
                val cur = state.lyrics ?: return@update state
                if (cur.providerKey != lyrics.providerKey) return@update state
                state.copy(lyrics = cur.copy(lines = cur.lines.map { it.copy(translated = null) }))
            }
        }
        val needsExtras = lyrics.lines.any { line ->
            !line.instrumental && line.text.isNotBlank() &&
                ((needRoman && line.romanized.isNullOrBlank()) ||
                    (allowTranslate && line.translated.isNullOrBlank()))
        } || (allowTranslate && detect && lyrics.language.isNullOrBlank())
        if (!needsExtras) return
        scope.launch {
            val result = repository.fetchLyricsExtras(
                cacheKey = "${track.id}_${lyrics.providerKey}",
                lines = lyrics.lines.map { it.text },
                lang = lyrics.language,
                target = target,
                fallbackTarget = fallbackTarget,
                roman = needRoman,
                translate = allowTranslate,
                detect = detect,
            ).getOrNull() ?: return@launch
            val extras = result.lines
            val showTranslation = SessionStore.lyricsTranslationVisible(allowTranslate, result.detectedLang, skip)
            if (generation != playGeneration) return@launch
            _state.update { state ->
                val currentLyrics = state.lyrics ?: return@update state
                if (currentLyrics.providerKey != lyrics.providerKey) return@update state
                val merged = currentLyrics.lines.mapIndexed { idx, line ->
                    val extra = extras.getOrNull(idx)
                    line.copy(
                        romanized = if (needRoman) {
                            extra?.roman?.takeIf { it.isNotBlank() } ?: line.romanized
                        } else {
                            line.romanized
                        },
                        translated = if (showTranslation) {
                            extra?.trans?.takeIf { it.isNotBlank() } ?: line.translated
                        } else {
                            null
                        },
                    )
                }
                state.copy(lyrics = currentLyrics.copy(lines = merged))
            }
        }
    }

    /** Re-evaluates lyrics translation/romanization when lyrics language settings change. */
    fun refreshLyricsExtrasForCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        val current = _state.value.lyrics ?: return
        val generation = playGeneration
        val store = repository.sessionStore
        val allowTranslate = store.getLyricsTranslation() &&
            SessionStore.shouldTranslateLyrics(current.language, store.getLyricsSkipLanguages())
        if (!allowTranslate) {
            maybeApplyLyricsExtras(generation, track, current)
            return
        }
        lyricsJob?.cancel()
        lyricsJob = scope.launch { fetchLyricsIntoState(generation, track) }
    }

    // ---- ratings ----

    fun rateLike(liked: Boolean) {
        val track = _state.value.currentTrack ?: return
        scope.launch {
            repository.rateTrack(track.id, liked).onSuccess {
                _state.update { it.copy(rating = if (liked) FfiSongRating.LIKE else FfiSongRating.INDIFFERENT) }
                updateTrackLiked(track.id, liked)
            }
        }
    }

    fun rateDislike() {
        val track = _state.value.currentTrack ?: return
        scope.launch {
            repository.dislikeSong(track.id).onSuccess {
                _state.update { it.copy(rating = FfiSongRating.DISLIKE) }
                updateTrackLiked(track.id, false)
                if (repository.sessionStore.getSkipDisliked()) skipNext()
            }
        }
    }

    fun removeRating() {
        val track = _state.value.currentTrack ?: return
        scope.launch {
            repository.removeSongRating(track.id).onSuccess {
                _state.update { it.copy(rating = FfiSongRating.INDIFFERENT) }
                updateTrackLiked(track.id, false)
            }
        }
    }

    /** Heart click (desktop safe-likes: hold to remove when that setting is on). */
    fun onLikeClicked(): String? {
        return when (_state.value.rating) {
            FfiSongRating.LIKE -> {
                if (repository.sessionStore.getHoldToRemoveLike()) {
                    "Hold the heart to remove the like"
                } else {
                    rateLike(false)
                    null
                }
            }
            else -> {
                rateLike(true)
                null
            }
        }
    }

    fun onDislikeClicked() {
        if (_state.value.rating == FfiSongRating.DISLIKE) removeRating() else rateDislike()
    }

    // ---- volume, fades, normalization, EQ/reverb (service-side FX) ----

    private fun applyVolume() {
        val volume = (fadeFactor * normDownFactor * eqPreGainFactor).coerceIn(0f, 1f)
        controller?.takeIf { it.isConnected }?.volume = volume
    }

    private suspend fun rampFadeTo(target: Float, durationMs: Long) {
        val from = fadeFactor
        val steps = 8
        for (i in 1..steps) {
            fadeFactor = from + (target - from) * i / steps
            applyVolume()
            delay(durationMs / steps)
        }
        fadeFactor = target
        applyVolume()
    }

    /** Autoplay toggled: drop a prequeued radio continuation, or queue one afresh. */
    fun refreshPrequeueAfterAutoplayChange() {
        if (!repository.sessionStore.getAutoplay()) {
            prefetchJob?.cancel()
            queuedNextIndex = null
            queuedNextVideoStream = null
            controller?.takeIf { it.isConnected }?.let { mc ->
                while (mc.mediaItemCount > 1) mc.removeMediaItem(mc.mediaItemCount - 1)
            }
        } else {
            refreshPrequeuedNextTrack()
        }
    }

    fun clearCanvasClip() {
        _state.update { it.copy(canvasClipUrl = null) }
    }

    /** Re-apply the current stream's normalization after the level setting changed. */
    fun refreshNormalization() {
        applyLoudness(lastLoudnessDb)
    }

    @Volatile private var lastLoudnessDb: Float? = null

    /** Normalization for a freshly resolved stream: cuts ride `player.volume`, boosts
     *  go to the service's LoudnessEnhancer (positive gain has no headroom in volume). */
    fun applyLoudness(loudnessDb: Float?) {
        lastLoudnessDb = loudnessDb
        val mode = repository.sessionStore.getNormalization()
        if (mode == "off" || loudnessDb == null) {
            normDownFactor = 1f
            applyVolume()
            sendSoundCommand(0f)
            return
        }
        val gainDb = repository.normalizationGainDb(loudnessDb, mode)
        normDownFactor = if (gainDb < 0f) Math.pow(10.0, gainDb / 20.0).toFloat() else 1f
        applyVolume()
        sendSoundCommand(if (gainDb > 0f) gainDb else 0f)
    }

    private fun globalSound(): SongSoundOverride {
        val store = repository.sessionStore
        return SongSoundOverride(
            title = "",
            artists = "",
            eqEnabled = store.getEqEnabled(),
            eqPreset = store.getEqPreset(),
            speedPercent = store.getPlaybackSpeedPercent(),
            keepPitch = store.getKeepPitch(),
            transposeSemitones = store.getTransposeSemitones(),
            reverbPreset = store.getReverbPreset(),
        )
    }

    private fun activeSoundFor(trackId: String?): SongSoundOverride =
        trackId?.let { repository.sessionStore.getSongSoundOverrides()[it] } ?: globalSound()

    fun currentActiveSound(): SongSoundOverride =
        activeSoundFor(_state.value.currentTrack?.id)

    private fun updateActiveSound(transform: (SongSoundOverride) -> SongSoundOverride) {
        val store = repository.sessionStore
        val track = _state.value.currentTrack
        val existing = track?.let { store.getSongSoundOverrides()[it.id] }
        if (track != null && existing != null) {
            val next = transform(existing).copy(title = track.title, artists = track.artists)
            store.setSongSoundOverride(track.id, next)
        } else {
            val next = transform(globalSound())
            store.setEqEnabled(next.eqEnabled)
            store.setEqPreset(next.eqPreset)
            store.setPlaybackSpeedPercent(next.speedPercent)
            store.setKeepPitch(next.keepPitch)
            store.setTransposeSemitones(next.transposeSemitones)
            store.setReverbPreset(next.reverbPreset)
        }
    }

    /** Tell the service its audio-session effects: normalization boost, EQ, reverb. */
    fun sendSoundCommand(normBoostDb: Float = lastNormBoostDb) {
        lastNormBoostDb = normBoostDb
        val mc = controller?.takeIf { it.isConnected } ?: return
        val active = activeSoundFor(_state.value.currentTrack?.id)
        val bundle = Bundle().apply {
            putFloat(PlaybackService.KEY_NORM_BOOST_DB, normBoostDb)
            putBoolean(PlaybackService.KEY_EQ_ENABLED, active.eqEnabled)
            putString(PlaybackService.KEY_EQ_PRESET, active.eqPreset)
            putString(PlaybackService.KEY_REVERB_PRESET, active.reverbPreset)
        }
        runCatching { mc.sendCustomCommand(PlaybackService.APPLY_SOUND_COMMAND, bundle) }
        // EQ headroom: turn down by the preset's largest boost, as desktop's limiter side.
        val maxBoost = if (active.eqEnabled) SoundPresets.gainsFor(active.eqPreset).maxOrNull() ?: 0f else 0f
        eqPreGainFactor = if (maxBoost > 0f) Math.pow(10.0, -maxBoost / 20.0).toFloat() else 1f
        applyVolume()
    }

    @Volatile private var lastNormBoostDb: Float = 0f

    /** Speed, keep-pitch and transpose (desktop Settings › Speed and effects). */
    fun applySpeedEffects() {
        val mc = controller?.takeIf { it.isConnected } ?: return
        val active = activeSoundFor(_state.value.currentTrack?.id)
        val speed = active.speedPercent.coerceIn(25, 400) / 100f
        val transposeFactor = Math.pow(2.0, active.transposeSemitones / 12.0).toFloat()
        val pitch = (if (active.keepPitch) 1f else speed) * transposeFactor
        runCatching { mc.setPlaybackParameters(PlaybackParameters(speed, pitch)) }
    }

    fun setEqEnabled(on: Boolean) {
        updateActiveSound { it.copy(eqEnabled = on) }
        sendSoundCommand()
    }

    fun setEqPreset(key: String) {
        updateActiveSound { it.copy(eqPreset = key) }
        sendSoundCommand()
    }

    fun setReverbPreset(key: String) {
        updateActiveSound { it.copy(reverbPreset = key) }
        sendSoundCommand()
    }

    fun setSpeedPercent(percent: Int) {
        updateActiveSound { it.copy(speedPercent = percent.coerceIn(25, 400)) }
        applySpeedEffects()
    }

    fun setKeepPitch(on: Boolean) {
        updateActiveSound { it.copy(keepPitch = on) }
        applySpeedEffects()
    }

    fun setTransposeSemitones(semitones: Int) {
        updateActiveSound { it.copy(transposeSemitones = semitones.coerceIn(-12, 12)) }
        applySpeedEffects()
    }

    fun setRememberSoundForCurrentTrack(remember: Boolean) {
        val track = _state.value.currentTrack ?: return
        val store = repository.sessionStore
        if (remember) {
            val snap = activeSoundFor(track.id).copy(title = track.title, artists = track.artists)
            store.setSongSoundOverride(track.id, snap)
        } else {
            store.setSongSoundOverride(track.id, null)
        }
        _state.update { it.copy(isSoundRemembered = remember) }
        applySpeedEffects()
        sendSoundCommand()
    }

    fun forgetSongSound(videoId: String) {
        repository.sessionStore.setSongSoundOverride(videoId, null)
        if (_state.value.currentTrack?.id == videoId) {
            _state.update { it.copy(isSoundRemembered = false) }
            applySpeedEffects()
            sendSoundCommand()
        }
    }

    fun forgetAllSongSounds() {
        repository.sessionStore.clearSongSoundOverrides()
        _state.update { it.copy(isSoundRemembered = false) }
        applySpeedEffects()
        sendSoundCommand()
    }

    // ---- sleep timer ----

    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepAtSongEnd = false, sleepTimerEndsAtMs = 0L) }
            return
        }
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerEndsAtMs = endsAt, sleepAtSongEnd = false) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            _state.update { it.copy(sleepTimerEndsAtMs = 0L) }
            fadePause()
        }
    }

    fun setSleepAtSongEnd(on: Boolean) {
        if (on) sleepJob?.cancel()
        _state.update { it.copy(sleepAtSongEnd = on, sleepTimerEndsAtMs = if (on) 0L else it.sleepTimerEndsAtMs) }
    }

    fun clearSleepTimer() = setSleepTimerMinutes(0).also { setSleepAtSongEnd(false) }

    private fun fadePause() {
        val mc = controller?.takeIf { it.isConnected } ?: return
        fadePauseJob?.cancel()
        fadePauseJob = null
        if (!repository.sessionStore.getFadeWhenPausing()) {
            mc.pause()
            return
        }
        fadePauseJob = scope.launch {
            rampFadeTo(0f, 200)
            mc.pause()
            rampFadeTo(1f, 10)
        }
    }

    // ---- per-track start: reporting, segments, canvas, scrobble state ----

    private fun onTrackStarted(generation: Long, track: FfiTrack, sourceMode: MediaSourceMode) {
        val remembered = track.id in repository.sessionStore.getSongSoundOverrides()
        _state.update {
            it.copy(
                downloaded = downloadsStore().isCompleted(track.id),
                isSoundRemembered = remembered,
            )
        }
        transitionsSinceRadio++
        scrobbledThisTrack = false
        sponsorSegments = emptyList()
        sponsorSegmentsVideoId = null
        normDownFactor = 1f
        lastNormBoostDb = 0f
        applySpeedEffects()
        sendSoundCommand(0f)
        applyVolume()
        restartHistoryForTrack(track)
        scope.launch {
            repository.fetchPublicLikeCount(track.id).onSuccess { count ->
                if (generation == playGeneration) {
                    _state.update { it.copy(publicLikeCount = count) }
                }
            }
        }
        reportJob?.cancel()
        reportJob = scope.launch {
            repository.beginPlayReport(track.id)
            while (isActive && generation == playGeneration) {
                delay(1000L)
                val mc = controller?.takeIf { it.isConnected } ?: continue
                val posMs = mc.currentPosition.coerceAtLeast(0L)
                repository.reportWatchtimeTick(track.id, posMs / 1000.0)
                tickTrackExtras(posMs)
            }
        }
        if (repository.sessionStore.getAnimatedCovers() && repository.sessionStore.getNowPlayingCover() != "record") {
            scope.launch {
                repository.fetchCanvasClip(track).onSuccess { clip ->
                    if (generation == playGeneration && clip != null) {
                        _state.update { it.copy(canvasClipUrl = clip) }
                    }
                }
            }
        }
        if (sourceMode == MediaSourceMode.Video) {
            ensureSponsorSegmentsForVideo(generation, track.id)
        }
        saveResumeSnapshotSoon()
    }

    private fun ensureSponsorSegmentsForVideo(generation: Long, videoId: String) {
        if (!repository.sessionStore.getSkipNonMusic()) return
        if (sponsorSegmentsVideoId == videoId) return
        sponsorSegmentsVideoId = videoId
        sponsorSegments = emptyList()
        scope.launch {
            repository.fetchSegments(videoId).onSuccess { segments ->
                if (generation == playGeneration && _state.value.activeMediaId == videoId) {
                    sponsorSegments = segments
                }
            }
        }
    }

    private fun restartHistoryForTrack(track: FfiTrack) {
        val prevRow: Long?
        val prevHeard: Long
        val prevEnd: String
        synchronized(historyLock) {
            prevRow = historyRowId
            prevHeard = historyHeardMs
            prevEnd = if (historyPlayedOut) "done" else "changed"
            historyRowId = null
            historyHeardMs = 0L
            historyLastSavedMs = 0L
            historyPlayedOut = false
            historyLastTickRealtimeMs = SystemClock.elapsedRealtime()
        }
        val keep = repository.sessionStore.getKeepHistory()
        scope.launch(historyDispatcher) {
            prevRow?.let { runCatching { historyStore.finishPlay(it, prevHeard, prevEnd) } }
            if (keep) {
                val id = runCatching { historyStore.beginPlay(track, account = null) }.getOrNull()
                if (id != null) {
                    synchronized(historyLock) {
                        if (_state.value.currentTrack?.id == track.id && historyRowId == null) {
                            historyRowId = id
                        } else {
                            // Track changed before insert returned: remove stale open row.
                            runCatching { historyStore.dropPlay(id) }
                        }
                    }
                }
            }
        }
    }

    private fun markHistoryPlayedOut() {
        synchronized(historyLock) {
            historyPlayedOut = true
        }
    }

    fun onKeepHistoryChanged(enabled: Boolean) {
        if (enabled) return
        val rowToDrop: Long?
        synchronized(historyLock) {
            rowToDrop = historyRowId
            historyRowId = null
            historyHeardMs = 0L
            historyLastSavedMs = 0L
            historyPlayedOut = false
        }
        if (rowToDrop != null) {
            scope.launch(historyDispatcher) {
                runCatching { historyStore.dropPlay(rowToDrop) }
            }
        }
    }

    /** Once a second while a track plays: SponsorBlock skips, sleep-at-song-end, scrobble, history. */
    private fun tickTrackExtras(posMs: Long) {
        val state = _state.value
        val track = state.currentTrack ?: return
        val durationMs = state.durationMs
        val nowElapsed = SystemClock.elapsedRealtime()
        var rowToSave: Long? = null
        var heardToSave = 0L
        synchronized(historyLock) {
            val prevTick = historyLastTickRealtimeMs
            historyLastTickRealtimeMs = nowElapsed
            if (state.isPlaying && prevTick > 0L) {
                val delta = (nowElapsed - prevTick).coerceIn(0L, 2_000L)
                historyHeardMs += delta
                val row = historyRowId
                if (row != null && historyHeardMs - historyLastSavedMs >= 30_000L) {
                    historyLastSavedMs = historyHeardMs
                    rowToSave = row
                    heardToSave = historyHeardMs
                }
            }
        }
        if (rowToSave != null) {
            scope.launch(historyDispatcher) {
                runCatching { historyStore.updateHeard(rowToSave!!, heardToSave) }
            }
        }
        if (state.sleepAtSongEnd && durationMs > 0 && posMs >= durationMs - 300L) {
            _state.update { it.copy(sleepAtSongEnd = false) }
            fadePause()
            return
        }
        if (sponsorSegments.isNotEmpty() && state.isShowingVideo && durationMs > 0) {
            val posSecs = posMs.coerceAtLeast(0L) / 1000.0
            val seg = sponsorSegments.firstOrNull {
                posSecs >= it.startSecs && posSecs < it.endSecs &&
                    repository.segmentFits(it.videoDurationSecs, durationMs / 1000.0)
            }
            if (seg != null) {
                if (seg.endSecs >= (durationMs / 1000.0) - 1.0) {
                    markHistoryPlayedOut()
                }
                seekTo(((seg.endSecs + 0.25) * 1000).toLong())
                return
            }
        }
        val token = repository.sessionStore.getListenBrainzToken().trim()
        if (!scrobbledThisTrack && token.isNotEmpty() && durationMs > 30_000L && posMs * 2 >= durationMs) {
            scrobbledThisTrack = true
            scope.launch { scrobbleListenBrainz(token, track, posMs / 1000) }
        }
    }

    private suspend fun scrobbleListenBrainz(token: String, track: FfiTrack, listenedSecs: Long) {
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().put("listen_type", "single").put(
                    "payload",
                    JSONArray().put(
                        JSONObject().put(
                            "listened_at",
                            System.currentTimeMillis() / 1000,
                        ).put(
                            "track_metadata",
                            JSONObject()
                                .put("track_name", repository.scrobbleTitle(track.title))
                                .put("artist_name", track.artists)
                                .put("release_name", track.album ?: "")
                                .put("additional_info", JSONObject().put("listening_from", "ytm-rs-android")),
                        ),
                    ),
                ).toString()
                val conn = (java.net.URL("https://api.listenbrainz.org/1/submit-listens").openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Authorization", "Token $token")
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                conn.responseCode
                conn.disconnect()
            }
        }
    }

    // ---- downloads ----

    fun isDownloaded(videoId: String): Boolean =
        DownloadsStore.get(appContext).isCompleted(videoId)

    fun downloadsStore(): DownloadsStore = DownloadsStore.get(appContext)

    /** Queue or cancel/remove this track's download. False: blocked by the mobile-data gate. */
    fun setTrackDownloaded(track: FfiTrack, downloaded: Boolean): Boolean {
        if (downloaded) {
            if (!Downloads.isUnmetered(appContext) && !repository.sessionStore.getDownloadsOnMobileData()) {
                return false
            }
            Downloads.enqueue(appContext, track)
            // Wake the service so its foreground notification/manager start now.
            runCatching {
                ContextCompat.startForegroundService(
                    appContext,
                    android.content.Intent(appContext, YtmDownloadService::class.java).apply {
                        action = androidx.media3.exoplayer.offline.DownloadService.ACTION_INIT
                    },
                )
            }
        } else {
            Downloads.remove(appContext, track.id)
        }
        _state.update { it.copy(downloadedVersion = it.downloadedVersion + 1) }
        saveResumeSnapshotSoon()
        return true
    }

    // ---- queue reorder, resume snapshot, restore ----

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val cur = _state.value
        if (fromIndex !in cur.queue.indices || toIndex !in cur.queue.indices || fromIndex == toIndex) return
        val mutable = cur.queue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val newCurrent = when {
            cur.currentIndex == fromIndex -> toIndex
            fromIndex < cur.currentIndex && toIndex >= cur.currentIndex -> cur.currentIndex - 1
            fromIndex > cur.currentIndex && toIndex <= cur.currentIndex -> cur.currentIndex + 1
            else -> cur.currentIndex
        }
        // The timeline only ever holds the current item (plus the prequeued next):
        // drop the prequeue and let it rebuild against the new order.
        queuedNextIndex = null
        queuedNextVideoStream = null
        controller?.takeIf { it.isConnected }?.let { mc ->
            while (mc.mediaItemCount > 1) mc.removeMediaItem(mc.mediaItemCount - 1)
        }
        _state.update { it.copy(queue = mutable, currentIndex = newCurrent) }
        refreshPrequeuedNextTrack()
        saveResumeSnapshotSoon()
    }

    private fun trackToJson(t: FfiTrack): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("title", t.title)
        put("artists", t.artists)
        put("artistsDetail", JSONArray().apply {
            t.artistsDetail.forEach { link ->
                put(JSONObject().put("name", link.name).put("id", link.id ?: JSONObject.NULL))
            }
        })
        put("artistId", t.artistId ?: JSONObject.NULL)
        put("album", t.album ?: JSONObject.NULL)
        put("albumId", t.albumId ?: JSONObject.NULL)
        put("durationSecs", t.durationSecs?.toLong() ?: JSONObject.NULL)
        put("thumbUrl", t.thumbUrl ?: JSONObject.NULL)
        put("explicit", t.explicit)
        put("liked", t.liked)
        put("hasVideo", t.hasVideo)
        put("musicVideo", t.musicVideo)
        put("standsFor", t.standsFor ?: JSONObject.NULL)
    }

    private fun trackFromJson(o: JSONObject): FfiTrack? = runCatching {
        val detailJson = o.optJSONArray("artistsDetail")
        val detail = buildList {
            if (detailJson != null) {
                for (i in 0 until detailJson.length()) {
                    val l = detailJson.getJSONObject(i)
                    add(uniffi.ytm_android_ffi.FfiLink(name = l.optString("name"), id = if (l.isNull("id")) null else l.optString("id").takeIf { it.isNotEmpty() }))
                }
            }
        }
        FfiTrack(
            id = o.getString("id"),
            title = o.optString("title"),
            artists = o.optString("artists"),
            artistsDetail = detail,
            artistId = if (o.isNull("artistId")) null else o.optString("artistId").takeIf { it.isNotEmpty() },
            album = if (o.isNull("album")) null else o.optString("album"),
            albumId = if (o.isNull("albumId")) null else o.optString("albumId").takeIf { it.isNotEmpty() },
            durationSecs = if (o.isNull("durationSecs")) null else o.getLong("durationSecs").toUInt(),
            thumbUrl = if (o.isNull("thumbUrl")) null else o.optString("thumbUrl").takeIf { it.isNotEmpty() },
            explicit = o.optBoolean("explicit"),
            liked = o.optBoolean("liked"),
            hasVideo = o.optBoolean("hasVideo"),
            musicVideo = o.optBoolean("musicVideo"),
            standsFor = if (o.isNull("standsFor")) null else o.optString("standsFor").takeIf { it.isNotEmpty() },
        )
    }.getOrNull()

    /** Persist queue + position for Resume on open / after process death (debounced). */
    fun saveResumeSnapshotSoon() {
        resumeSnapshotJob?.cancel()
        resumeSnapshotJob = scope.launch {
            delay(400L)
            val state = _state.value
            if (state.queue.isEmpty() || state.currentIndex < 0) return@launch
            val pos = controller?.takeIf { it.isConnected }?.currentPosition ?: _positionMs.value
            val snapshot = JSONObject().apply {
                put("tracks", JSONArray().apply { state.queue.forEach { put(trackToJson(it)) } })
                put("index", state.currentIndex)
                put("positionMs", pos)
                put("sourceMode", state.sourceMode.name)
            }
            repository.sessionStore.setResumeSnapshot(snapshot.toString())
        }
    }

    /** Resume on open (saved queue) or pick up the queue from another device: paused. */
    fun restoreOnOpenIfNeeded() {
        val store = repository.sessionStore
        scope.launch {
            if (store.getResumeOnOpen()) {
                val snapshot = store.getResumeSnapshot()?.let { runCatching { JSONObject(it) }.getOrNull() }
                val tracksJson = snapshot?.optJSONArray("tracks")
                if (snapshot != null && tracksJson != null && tracksJson.length() > 0) {
                    val tracks = (0 until tracksJson.length()).mapNotNull { trackFromJson(tracksJson.getJSONObject(it)) }
                    if (tracks.isNotEmpty()) {
                        val index = snapshot.optInt("index", 0).coerceIn(0, tracks.lastIndex)
                        val mode = runCatching { MediaSourceMode.valueOf(snapshot.optString("sourceMode", "Song")) }.getOrDefault(MediaSourceMode.Song)
                        restorePausedQueue(tracks, index, snapshot.optLong("positionMs", 0L), mode)
                        return@launch
                    }
                }
            }
            if (store.getPickUpQueue()) {
                val serverQueue = repository.fetchServerQueue().getOrNull() ?: return@launch
                if (serverQueue.tracks.isNotEmpty()) {
                    val index = serverQueue.index.toInt().coerceIn(0, serverQueue.tracks.lastIndex)
                    restorePausedQueue(serverQueue.tracks, index, 0L, MediaSourceMode.Song)
                }
            }
        }
    }

    private suspend fun restorePausedQueue(tracks: List<FfiTrack>, index: Int, positionMs: Long, sourceMode: MediaSourceMode) {
        val generation = ++playGeneration
        val track = tracks[index]
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = index,
                isBuffering = true,
                isPlaying = false,
                durationMs = (track.durationSecs ?: 0u).toLong() * 1000L,
                sourceMode = sourceMode,
                activeMediaId = track.id,
                lyrics = null,
                lyricsLoading = true,
                rating = null,
                canvasClipUrl = null,
                error = null,
                audioFormatLabel = null,
                publicLikeCount = null,
                isSoundRemembered = track.id in repository.sessionStore.getSongSoundOverrides(),
            )
        }
        _positionMs.value = positionMs
        applySpeedEffects()
        sendSoundCommand()
        launchArtAndLyrics(generation, track)
        val mc = awaitController() ?: return
        if (generation != playGeneration) return
        val prepared = if (sourceMode == MediaSourceMode.Video) {
            resolveVideoCachedOrFetch(track.id, effectiveCapHeight()).fold(
                onSuccess = { stream ->
                    registerVideoHeaders(stream)
                    mc.setMediaItem(buildVideoMediaItem(track.id, track, stream), positionMs)
                    mc.prepare()
                    true
                },
                onFailure = { false },
            )
        } else {
            false
        }
        if (!prepared) {
            resolveTrackAudioCachedOrFetch(track).onSuccess { stream ->
                if (generation != playGeneration) return@onSuccess
                StreamHeaders.put(stream.url, stream.userAgent)
                mc.setMediaItem(buildAudioMediaItem(track.id, track, stream), positionMs)
                mc.prepare()
                _state.update {
                    it.copy(
                        durationMs = if (stream.durationMs > 0uL) stream.durationMs.toLong() else it.durationMs,
                        audioFormatLabel = stream.formatLabel,
                        activeSourceName = stream.sourceName,
                    )
                }
            }
        }
        // Paused, where it was left: nothing plays until the listener asks.
        scheduleNextTrackPrequeue(generation)
    }

    fun updateTrackLiked(videoId: String, liked: Boolean) {
        _state.update { state ->
            state.copy(
                queue = state.queue.map {
                    if (it.id == videoId) it.copy(liked = liked) else it
                },
            )
        }
    }

    /**
     * Switches playback between audio-only Song and hardware-decoded Video at the
     * aligned playback timestamp (including any `MusicVideo.offsetMs` shift).
     */
    fun setSourceMode(mode: MediaSourceMode) {
        repository.sessionStore.setPreferVideoMode(mode == MediaSourceMode.Video)
        _state.update { it.copy(preferredSourceMode = mode) }

        val cur = _state.value
        val track = cur.currentTrack ?: return
        if (cur.sourceMode == mode || cur.videoSwitching) return

        val generation = playGeneration
        val existingMc = controller?.takeIf { it.isConnected }
        val posMs = existingMc?.currentPosition?.coerceAtLeast(0L) ?: _positionMs.value
        val wasPlaying = (existingMc?.isPlaying ?: false) || cur.isPlaying

        if (mode == MediaSourceMode.Video) {
            val targetVideoId: String
            val startPosMs: Long
            if (track.hasVideo) {
                targetVideoId = track.id
                startPosMs = posMs
            } else {
                val mv = cur.videoCounterpart ?: return
                targetVideoId = mv.video.id
                startPosMs = (posMs + mv.offsetMs).coerceAtLeast(0L)
            }

            playJob?.cancel()
            switchJob?.cancel()
            _state.update { it.copy(videoSwitching = true, error = null) }

            switchJob = scope.launch {
                transitionWakeLock.withLock {
                    val mc = existingMc ?: awaitController()
                    if (mc == null) {
                        if (generation == playGeneration) {
                            _state.update { it.copy(videoSwitching = false, error = "Audio service not ready") }
                        }
                        return@withLock
                    }
                    val res = resolveVideoCachedOrFetch(targetVideoId, effectiveCapHeight())
                    if (generation != playGeneration) return@withLock
                    res.fold(
                        onSuccess = { stream ->
                            startResolvedVideo(mc, targetVideoId, track, stream, startPosMs = startPosMs, playNow = wasPlaying)
                            scheduleNextTrackPrequeue(generation)
                        },
                        onFailure = { err ->
                            _state.update {
                                it.copy(
                                    videoSwitching = false,
                                    error = err.localizedMessage ?: "Failed to load video stream",
                                )
                            }
                        },
                    )
                }
            }
        } else {
            val targetSongId: String
            val startPosMs: Long
            if (!track.hasVideo) {
                targetSongId = track.id
                val offset = cur.videoCounterpart?.offsetMs ?: 0L
                startPosMs = (posMs - offset).coerceAtLeast(0L)
            } else if (cur.songCounterpart != null) {
                targetSongId = cur.songCounterpart.id
                startPosMs = posMs
            } else {
                // Plain video upload or song counterpart unavailable: switch to audio-only stream of same ID.
                targetSongId = track.id
                startPosMs = posMs
            }

            playJob?.cancel()
            switchJob?.cancel()
            _state.update { it.copy(videoSwitching = true, error = null) }

            switchJob = scope.launch {
                transitionWakeLock.withLock {
                    val mc = existingMc ?: awaitController()
                    if (mc == null) {
                        if (generation == playGeneration) {
                            _state.update { it.copy(videoSwitching = false, error = "Audio service not ready") }
                        }
                        return@withLock
                    }
                    val res = if (!track.hasVideo || targetSongId == track.id) {
                        resolveTrackAudioCachedOrFetch(track)
                    } else {
                        resolveCachedOrFetch(targetSongId)
                    }
                    if (generation != playGeneration) return@withLock
                    res.fold(
                        onSuccess = { stream ->
                            audioRecoveryGen = -1L
                            audioRecoveryStage = 0
                            StreamHeaders.put(stream.url, stream.userAgent)
                            applyLoudness(stream.loudnessDb)
                            val item = buildAudioMediaItem(targetSongId, track, stream)
                            val durMs = if (stream.durationMs > 0uL) stream.durationMs.toLong() else cur.durationMs
                            _state.update {
                                it.copy(
                                    sourceMode = MediaSourceMode.Song,
                                    activeMediaId = targetSongId,
                                    durationMs = durMs,
                                    audioFormatLabel = stream.formatLabel,
                                    activeSourceName = stream.sourceName,
                                    videoSwitching = false,
                                    error = null,
                                )
                            }
                            _positionMs.value = startPosMs
                            prefetchJob?.cancel()
                            queuedNextIndex = null
                            queuedNextVideoStream = null
                            mc.setMediaItem(item, startPosMs)
                            syncPlayerRepeatMode(mc, _state.value.repeatMode)
                            mc.prepare()
                            if (wasPlaying) mc.play()
                            scheduleNextTrackPrequeue(generation)
                        },
                        onFailure = { err ->
                            _state.update {
                                it.copy(
                                    videoSwitching = false,
                                    error = err.localizedMessage ?: "Failed to load song stream",
                                )
                            }
                        },
                    )
                }
            }
        }
    }

    private fun handleTrackEnded() {
        markHistoryPlayedOut()
        val cur = _state.value
        if (cur.repeatMode == RepeatMode.One) {
            cur.currentTrack?.let { restartHistoryForTrack(it) }
            seekTo(0L)
            controller?.play()
        } else {
            // Natural end: no fade-out gap (the prequeue normally owns this anyway).
            skipNextNow()
        }
    }

    private fun startTrackAt(index: Int) {
        val track = _state.value.queue.getOrNull(index) ?: return
        val generation = ++playGeneration
        playJob?.cancel()
        switchJob?.cancel()
        radioJob?.cancel()
        prefetchJob?.cancel()
        artLyricsJob?.cancel()
        queuedNextIndex = null
        queuedNextVideoStream = null
        // The app is driving the timeline again; natural transitions belong to
        // the prequeue mechanism from here on.
        externallyDriven = false
        lastPreviousPressAtMs = 0L

        // A completed download plays from the cache as its song, offline included.
        val completedDownload = downloadsStore().isCompleted(track.id)
        val initialMode = if (completedDownload) {
            MediaSourceMode.Song
        } else {
            decideInitialSourceMode(track.hasVideo, _state.value.preferredSourceMode)
        }

        _state.update {
            it.copy(
                isBuffering = true,
                durationMs = (track.durationSecs ?: 0u).toLong() * 1000L,
                sourceMode = initialMode,
                videoCounterpart = null,
                songCounterpart = null,
                videoLookupDone = false,
                videoSwitching = false,
                videoAspectRatio = 16f / 9f,
                currentVideoHeight = 0,
                availableVideoHeights = emptyList(),
                activeMediaId = track.id,
                lyrics = null,
                lyricsLoading = true,
                error = null,
                rating = null,
                canvasClipUrl = null,
                audioFormatLabel = null,
                publicLikeCount = null,
                isSoundRemembered = track.id in repository.sessionStore.getSongSoundOverrides(),
            )
        }
        _positionMs.value = 0L
        currentVideoIsHls = false
        currentHlsHeights = emptySet()
        videoRecoveryGen = -1L
        videoRecoveryStage = 0
        audioRecoveryGen = -1L
        audioRecoveryStage = 0
        _state.update { it.copy(activeSourceName = null) }

        launchArtAndLyrics(generation, track)
        onTrackStarted(generation, track, initialMode)

        playJob = scope.launch {
            transitionWakeLock.withLock {
                val mc = awaitController()
                if (mc == null) {
                    if (generation == playGeneration) {
                        _state.update { it.copy(isBuffering = false, error = "Audio service not ready") }
                    }
                    return@withLock
                }

                if (initialMode == MediaSourceMode.Video) {
                    val videoResult = resolveVideoCachedOrFetch(track.id, effectiveCapHeight())
                    if (generation != playGeneration) return@withLock
                    if (videoResult.isSuccess) {
                        val stream = videoResult.getOrThrow()
                        startResolvedVideo(mc, track.id, track, stream, startPosMs = 0L, playNow = true)
                        scheduleNextTrackPrequeue(generation)
                        return@withLock
                    }
                    // Fallback to audio-only if video stream resolution failed
                    if (generation == playGeneration) {
                        _state.update { it.copy(sourceMode = MediaSourceMode.Song) }
                    }
                }

                val streamResult = if (completedDownload) {
                    Result.success(downloadedPlaceholderStream(track))
                } else {
                    resolveTrackAudioCachedOrFetch(track)
                }
                if (generation != playGeneration) return@withLock

                streamResult.fold(
                    onSuccess = { stream ->
                        StreamHeaders.put(stream.url, stream.userAgent)
                        applyLoudness(stream.loudnessDb)
                        val item = buildAudioMediaItem(track.id, track, stream)
                        val durMs = if (stream.durationMs > 0uL) stream.durationMs.toLong()
                        else (track.durationSecs ?: 0u).toLong() * 1000L
                        _state.update {
                            it.copy(
                                durationMs = durMs,
                                audioFormatLabel = stream.formatLabel,
                                activeSourceName = stream.sourceName,
                            )
                        }

                        mc.setMediaItem(item)
                        syncPlayerRepeatMode(mc, _state.value.repeatMode)
                        mc.prepare()
                        mc.play()
                        scheduleNextTrackPrequeue(generation)
                    },
                    onFailure = { err ->
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                error = err.localizedMessage ?: "Failed to resolve audio stream",
                            )
                        }
                    },
                )
            }
        }
    }

    private fun launchArtAndLyrics(generation: Long, track: FfiTrack) {
        artLyricsJob?.cancel()
        lyricsJob?.cancel()
        lyricsTrackId = track.id
        // Lyrics settle first (desktop #954): a song skipped within a couple of seconds
        // never asks the lyrics service for anything. Opening the lyrics tab asks at
        // once via ensureLyricsNow().
        lyricsJob = scope.launch {
            delay(LYRICS_SETTLE_MS)
            fetchLyricsIntoState(generation, track)
        }
        artLyricsJob = scope.launch {
            launch {
                val thumb = track.thumbUrl
                if (thumb != null) {
                    repository.processCoverArt(thumb).onSuccess { art ->
                        if (generation == playGeneration) {
                            _state.update { it.copy(art = art) }
                        }
                    }
                }
            }
            launch {
                // The heart state of a resumed/fresh track: FfiTrack.liked always arrives
                // false, so read the signed-in account's rating for this song (desktop
                // #939) and show it. Signed out: nothing to read.
                if (repository.sessionStore.getGoogleCookie() != null) {
                    repository.fetchSongRating(track.id).onSuccess { rating ->
                        if (generation == playGeneration && rating != null) {
                            _state.update { it.copy(rating = rating) }
                            updateTrackLiked(track.id, rating == FfiSongRating.LIKE)
                        }
                    }
                }
            }
            launch {
                if (!track.hasVideo) {
                    val mv = repository.findMusicVideo(track).getOrNull()
                    if (generation == playGeneration) {
                        _state.update { it.copy(videoCounterpart = mv, videoLookupDone = true) }
                    }
                } else if (track.musicVideo) {
                    // Settings › Play songs, not music videos: off plays the video as listed.
                    val song = if (repository.sessionStore.getSongsNotVideos()) {
                        repository.findSongVersion(track).getOrNull()
                    } else {
                        null
                    }
                    if (generation == playGeneration) {
                        _state.update { it.copy(songCounterpart = song, videoLookupDone = true) }
                    }
                } else {
                    if (generation == playGeneration) {
                        _state.update { it.copy(videoLookupDone = true) }
                    }
                }
            }
        }
    }

    private fun trimTrailingMediaItems(mc: MediaController) {
        val keepUntil = (mc.currentMediaItemIndex + 1).coerceAtLeast(1)
        while (mc.mediaItemCount > keepUntil) {
            mc.removeMediaItem(mc.mediaItemCount - 1)
        }
    }

    private fun refreshPrequeuedNextTrack() {
        if (_state.value.currentTrack == null) return
        if (playJob?.isActive == true) return
        scheduleNextTrackPrequeue(playGeneration)
    }

    private fun scheduleNextTrackPrequeue(generation: Long) {
        prefetchJob?.cancel()
        queuedNextIndex = null
        queuedNextVideoStream = null
        controller?.takeIf { it.isConnected }?.let(::trimTrailingMediaItems)

        val snapshot = _state.value
        val currentTrack = snapshot.currentTrack ?: return
        if (snapshot.repeatMode == RepeatMode.One) return

        prefetchJob = scope.launch {
            val hidden = repository.sessionStore.getHiddenSongs()
            val smartDue = snapshot.shuffle && repository.sessionStore.getSmartShuffle() &&
                transitionsSinceRadio >= 3 && transitionsSinceRadio > 0
            val targetIdx: Int = if (snapshot.shuffle && snapshot.queue.size > 1 && smartDue) {
                transitionsSinceRadio = 0
                val radio = repository.fetchRadio(currentTrack.id).getOrNull().orEmpty()
                if (generation != playGeneration) return@launch
                val latest = _state.value
                val currentHidden = repository.sessionStore.getHiddenSongs()
                val fresh = radio.firstOrNull { r ->
                    r.id !in currentHidden && latest.queue.none { q -> q.id == r.id }
                }
                if (fresh != null) {
                    val appendedIdx = latest.queue.size
                    _state.update { it.copy(queue = latest.queue + fresh) }
                    appendedIdx
                } else {
                    findShuffledPlayableIndex(latest.queue, latest.currentIndex, currentHidden)
                }
            } else if (snapshot.shuffle && snapshot.queue.size > 1) {
                findShuffledPlayableIndex(snapshot.queue, snapshot.currentIndex, hidden)
            } else {
                val sequentialIdx = findNextPlayableIndex(
                    queue = snapshot.queue,
                    currentIndex = snapshot.currentIndex,
                    repeatMode = snapshot.repeatMode,
                    hidden = hidden,
                )
                if (sequentialIdx != null) {
                    sequentialIdx
                } else {
                    if (!repository.sessionStore.getAutoplay()) return@launch
                    val radio = repository.fetchRadio(currentTrack.id).getOrNull().orEmpty()
                    if (generation != playGeneration) return@launch
                    val latest = _state.value
                    val currentHidden = repository.sessionStore.getHiddenSongs()
                    val filtered = radio.filter { r ->
                        r.id !in currentHidden && latest.queue.none { q -> q.id == r.id }
                    }
                    if (filtered.isEmpty()) return@launch
                    val appendedIdx = latest.queue.size
                    _state.update { it.copy(queue = latest.queue + filtered) }
                    appendedIdx
                }
            }

            val nextTrack = _state.value.queue.getOrNull(targetIdx) ?: return@launch
            val nextCompleted = downloadsStore().isCompleted(nextTrack.id)
            val desiredMode = if (nextCompleted) {
                MediaSourceMode.Song
            } else {
                decideInitialSourceMode(nextTrack.hasVideo, _state.value.preferredSourceMode)
            }

            var actualMode = MediaSourceMode.Song
            var resolvedVideoStream: FfiResolvedVideoStream? = null
            val nextItem: MediaItem = if (desiredMode == MediaSourceMode.Video) {
                val videoResult = resolveVideoCachedOrFetch(nextTrack.id, effectiveCapHeight())
                if (generation != playGeneration) return@launch
                if (videoResult.isSuccess) {
                    val stream = videoResult.getOrThrow()
                    registerVideoHeaders(stream)
                    actualMode = MediaSourceMode.Video
                    resolvedVideoStream = stream
                    buildVideoMediaItem(nextTrack.id, nextTrack, stream)
                } else {
                    val audioStream = resolveTrackAudioCachedOrFetch(nextTrack).getOrNull() ?: return@launch
                    if (generation != playGeneration) return@launch
                    StreamHeaders.put(audioStream.url, audioStream.userAgent)
                    buildAudioMediaItem(nextTrack.id, nextTrack, audioStream)
                }
            } else {
                val audioStream = if (nextCompleted) {
                    downloadedPlaceholderStream(nextTrack)
                } else {
                    resolveTrackAudioCachedOrFetch(nextTrack).getOrNull() ?: return@launch
                }
                if (generation != playGeneration) return@launch
                StreamHeaders.put(audioStream.url, audioStream.userAgent)
                buildAudioMediaItem(nextTrack.id, nextTrack, audioStream)
            }

            val mc = controller?.takeIf { it.isConnected } ?: return@launch
            if (generation != playGeneration || mc.mediaItemCount == 0) return@launch
            if (_state.value.queue.getOrNull(targetIdx)?.id != nextTrack.id) return@launch

            trimTrailingMediaItems(mc)
            queuedNextIndex = targetIdx
            queuedNextSourceMode = actualMode
            queuedNextVideoStream = resolvedVideoStream
            mc.addMediaItem(nextItem)
        }
    }

    private fun buildAudioMediaItem(mediaId: String, track: FfiTrack, stream: FfiResolvedStream): MediaItem =
        MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(stream.url)
            .apply {
                if (!stream.isDash && !stream.isHls && stream.sourceName == null) {
                    setCustomCacheKey(mediaId)
                }
                if (stream.isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
                else if (stream.isDash) setMimeType(MimeTypes.APPLICATION_MPD)
            }
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artists)
                    .setAlbumTitle(track.album)
                    .setArtworkUri(track.thumbUrl?.let(Uri::parse))
                    .build(),
            )
            .build()

    private fun buildVideoMediaItem(mediaId: String, track: FfiTrack, stream: FfiResolvedVideoStream): MediaItem {
        val extras = Bundle().apply {
            stream.audioUrl?.let { putString(PlaybackService.EXTRA_MERGE_AUDIO_URL, it) }
        }
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setCustomCacheKey(mediaId)
            .setUri(stream.videoUrl)
            .apply {
                if (stream.isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artists)
                    .setAlbumTitle(track.album)
                    .setArtworkUri(track.thumbUrl?.let(Uri::parse))
                    .setExtras(extras)
                    .build(),
            )
            .build()
    }

    private fun registerVideoHeaders(stream: FfiResolvedVideoStream) {
        StreamHeaders.put(stream.videoUrl, stream.videoUserAgent)
        val audioUrl = stream.audioUrl
        val audioUa = stream.audioUserAgent
        if (audioUrl != null && audioUa != null) {
            StreamHeaders.put(audioUrl, audioUa)
        }
    }

    private fun startResolvedVideo(
        mc: MediaController,
        mediaId: String,
        track: FfiTrack,
        stream: FfiResolvedVideoStream,
        startPosMs: Long,
        playNow: Boolean,
    ) {
        currentVideoIsHls = stream.isHls
        applyLoudness(stream.loudnessDb)
        registerVideoHeaders(stream)
        applyVideoTrackConstraints(mc, _state.value.preferredVideoQuality)
        val item = buildVideoMediaItem(mediaId, track, stream)
        val cur = _state.value
        val durMs = when {
            stream.durationMs > 0uL -> stream.durationMs.toLong()
            cur.durationMs > 0L -> cur.durationMs
            else -> (track.durationSecs ?: 0u).toLong() * 1000L
        }
        val streamHeights = stream.availableHeights.map { it.toInt() }.filter { it > 0 }.distinct().sortedDescending()
        currentHlsHeights = if (stream.isHls) streamHeights.toSet() else emptySet()
        _state.update { state ->
            state.copy(
                sourceMode = MediaSourceMode.Video,
                activeMediaId = mediaId,
                videoAspectRatio = aspectOf(stream, state.videoAspectRatio),
                currentVideoHeight = stream.height.toInt(),
                availableVideoHeights = if (streamHeights.isNotEmpty()) streamHeights else state.availableVideoHeights,
                durationMs = durMs,
                audioFormatLabel = null,
                activeSourceName = null,
                videoSwitching = false,
                error = null,
            )
        }
        _positionMs.value = startPosMs
        ensureSponsorSegmentsForVideo(playGeneration, mediaId)
        prefetchJob?.cancel()
        queuedNextIndex = null
        queuedNextVideoStream = null
        if (startPosMs > 0L) {
            mc.setMediaItem(item, startPosMs)
        } else {
            mc.setMediaItem(item)
        }
        syncPlayerRepeatMode(mc, _state.value.repeatMode)
        mc.prepare()
        if (playNow) mc.play()
    }

    private fun aspectOf(stream: FfiResolvedVideoStream, fallback: Float): Float =
        if (stream.width > 0u && stream.height > 0u) {
            stream.width.toFloat() / stream.height.toFloat()
        } else {
            fallback
        }

    fun clearStreamCaches() {
        streamCache.clear()
        videoStreamCache.clear()
    }

    fun onAudioSourcesChanged() {
        audioSourcesVersion++
        streamCache.clear()
    }

    private suspend fun resolveTrackAudioCachedOrFetch(
        track: FfiTrack,
        skipCustomSources: Boolean = false,
    ): Result<FfiResolvedStream> {
        val cacheKey = "${track.id}@v$audioSourcesVersion@${if (skipCustomSources) "yt" else "any"}"
        val now = System.currentTimeMillis()
        val cached = streamCache[cacheKey]
        if (cached != null && now - cached.first < 20 * 60_000L) {
            return Result.success(cached.second)
        }
        return repository.resolveStreamForTrack(
            track = track,
            forDownload = false,
            skipCustomSources = skipCustomSources,
            preferHls = true,
        ).onSuccess { resolved ->
            streamCache[cacheKey] = now to resolved
        }
    }

    private suspend fun resolveCachedOrFetch(videoId: String): Result<FfiResolvedStream> {
        val now = System.currentTimeMillis()
        val cached = streamCache[videoId]
        if (cached != null && now - cached.first < 20 * 60_000L) {
            return Result.success(cached.second)
        }
        return repository.resolvePlaybackStream(videoId).onSuccess { stream ->
            streamCache[videoId] = now to stream
        }
    }

    private fun rememberResolvedAudio(mediaId: String, stream: FfiResolvedStream) {
        val now = System.currentTimeMillis()
        streamCache[mediaId] = now to stream
        streamCache["$mediaId@v$audioSourcesVersion@any"] = now to stream
    }

    private suspend fun resolveVideoCachedOrFetch(videoId: String, capHeight: UInt): Result<FfiResolvedVideoStream> {
        val key = "$videoId@$capHeight"
        val now = System.currentTimeMillis()
        val cached = videoStreamCache[key]
        if (cached != null && now - cached.first < 20 * 60_000L) {
            return Result.success(cached.second)
        }
        return repository.resolveVideoStream(videoId, capHeight).onSuccess { resolved ->
            videoStreamCache[key] = now to resolved
        }
    }

    private fun syncTicker(playing: Boolean) {
        tickerJob?.cancel()
        if (!playing || !uiObservingPosition) return
        tickerJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    _positionMs.value = pos
                    val dur = mc.duration.takeIf { it > 0L }
                    if (dur != null && dur != _state.value.durationMs) {
                        _state.update { state -> state.copy(durationMs = dur) }
                    }
                }
                delay(33L) // ~30fps smooth progress & karaoke lyrics clock
            }
        }
    }

    fun release() {
        val rowToFinish: Long?
        val heardToFinish: Long
        synchronized(historyLock) {
            rowToFinish = historyRowId
            heardToFinish = historyHeardMs
            historyRowId = null
        }
        if (rowToFinish != null) {
            runCatching { historyStore.finishPlay(rowToFinish, heardToFinish, "quit") }
        }
        if (PlaybackService.transportBridge === transportBridge) {
            PlaybackService.transportBridge = null
        }
        playJob?.cancel()
        switchJob?.cancel()
        radioJob?.cancel()
        prefetchJob?.cancel()
        tickerJob?.cancel()
        artLyricsJob?.cancel()
        lyricsJob?.cancel()
        queuedNextIndex = null
        queuedNextVideoStream = null
        transitionWakeLock.releaseAll()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controllerDeferred?.cancel()
        controllerDeferred = null
    }

    companion object {
        /** How long a song is heard, its lyrics nowhere on screen, before they're asked
         *  for anyway (desktop `lyrics_ask::SETTLE`, #954). */
        private const val LYRICS_SETTLE_MS = 2_500L

        @Volatile
        private var instance: PlayerController? = null

        fun get(context: Context): PlayerController =
            instance ?: synchronized(this) {
                val appCtx = context.applicationContext
                instance ?: PlayerController(appCtx, YtmRepository.get(appCtx)).also { instance = it }
            }
    }
}

/** HLS first on every recovery; after that, switch to the other stream kind. */
internal fun audioRecoveryPrefersHls(attempt: Int, failedStreamWasHls: Boolean): Boolean =
    if (attempt == 0) true else !failedStreamWasHls

internal fun decideNextPrequeueIndex(
    queueSize: Int,
    currentIndex: Int,
    repeatMode: RepeatMode,
): Int? = when {
    queueSize <= 0 || currentIndex !in 0 until queueSize -> null
    repeatMode == RepeatMode.One -> null
    currentIndex + 1 < queueSize -> currentIndex + 1
    repeatMode == RepeatMode.All -> 0
    else -> null
}

internal fun findNextPlayableIndex(
    queue: List<FfiTrack>,
    currentIndex: Int,
    repeatMode: RepeatMode,
    hidden: Set<String>,
): Int? {
    if (queue.isEmpty() || currentIndex !in queue.indices) return null
    for (idx in (currentIndex + 1) until queue.size) {
        if (queue[idx].id !in hidden) return idx
    }
    if (repeatMode == RepeatMode.All) {
        for (idx in 0..currentIndex) {
            if (queue[idx].id !in hidden) return idx
        }
    }
    return null
}

internal fun findShuffledPlayableIndex(
    queue: List<FfiTrack>,
    currentIndex: Int,
    hidden: Set<String>,
): Int {
    val preferred = queue.indices.filter { it != currentIndex && queue[it].id !in hidden }
    if (preferred.isNotEmpty()) return preferred.random()
    return queue.indices.filter { it != currentIndex }.random()
}

internal enum class SkipPreviousAction {
    RestartCurrent,
    GoToPrevious,
}

internal fun decideSkipPreviousAction(
    positionMs: Long,
    elapsedSinceLastPressMs: Long,
    doublePressWindowMs: Long = 3_500L,
    restartThresholdMs: Long = 3_000L,
): SkipPreviousAction = when {
    elapsedSinceLastPressMs in 0L..doublePressWindowMs -> SkipPreviousAction.GoToPrevious
    positionMs <= restartThresholdMs -> SkipPreviousAction.GoToPrevious
    else -> SkipPreviousAction.RestartCurrent
}

internal fun decideInitialSourceMode(
    trackHasVideo: Boolean,
    preferredSourceMode: MediaSourceMode,
): MediaSourceMode =
    if (trackHasVideo && preferredSourceMode == MediaSourceMode.Video) MediaSourceMode.Video
    else MediaSourceMode.Song
