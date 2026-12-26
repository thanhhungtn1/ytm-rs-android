package com.ytmrs.android.media

import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.upstream.CmcdConfiguration
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.ytmrs.android.MainActivity
import com.ytmrs.android.R
import com.ytmrs.android.core.YtmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import uniffi.ytm_android_ffi.FfiResolvedStream
import uniffi.ytm_android_ffi.FfiTrack
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Background playback, MediaSession, AudioFocus, and Android Auto MediaLibraryService.
 *
 * Android Auto discovers this service through the manifest car meta-data and
 * renders its own browse/playback UI on the car screen from the media tree
 * below (see [AutoLibrary] for what the tree contains). Songs started from
 * the car are adopted by `PlayerController` so the app's queue, lyrics and
 * skip controls follow what the car is playing.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var loudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    private var equalizer: android.media.audiofx.Equalizer? = null
    private var presetReverb: android.media.audiofx.PresetReverb? = null
    private var fxSessionId: Int = 0
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var repository: YtmRepository
    private val autoCache = AutoBrowseCache()
    private val streamResolveCache = ConcurrentHashMap<String, FfiResolvedStream>()

    override fun onCreate() {
        super.onCreate()
        repository = YtmRepository.get(this)

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)

        val chunkedHttpFactory = GooglevideoRangeDataSource.Factory(httpFactory)
        val upstreamFactory = DefaultDataSource.Factory(this, chunkedHttpFactory)
        val resolvingFactory = ResolvingDataSource.Factory(upstreamFactory) { dataSpec: DataSpec ->
            val uriString = dataSpec.uri.toString()
            val ua = StreamHeaders.userAgentFor(uriString)
            if (ua != null) {
                dataSpec.buildUpon()
                    .setHttpRequestHeaders(mapOf("User-Agent" to ua))
                    .build()
            } else {
                dataSpec
            }
        }

        // Streams cache by custom cache key (the video id): a replay, or a downloaded
        // song, plays without resolving again. Misses resolve a fresh URL upstream.
        val cacheFactory = CacheDataSource.Factory()
            .setCache(mediaCache(this))
            .setUpstreamDataSourceFactory(resolvingFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                20_000, // minBufferMs
                60_000, // maxBufferMs
                1_200,  // bufferForPlaybackMs (fast startup)
                2_500,  // bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(
                MergingAwareMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory), ::resolveStreamBlocking),
            )
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player = exoPlayer
        currentExoPlayer = exoPlayer
        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val sessionPlayer = QueueAwareForwardingPlayer(exoPlayer)
        mediaLibrarySession = MediaLibrarySession.Builder(
            this,
            sessionPlayer,
            LibraryCallback(),
        )
            .setSessionActivity(sessionActivityIntent)
            .build()
    }

    /**
     * Sound settings on the player's audio session: normalization boost (positive part;
     * cuts ride `player.volume` in the controller), the EQ preset mapped onto the
     * device's bands by centre frequency, and the reverb preset. Best-effort: some
     * TVs refuse audio effects, which must never break playback.
     */
    private fun applySoundEffects(normBoostDb: Float, eqEnabled: Boolean, eqPreset: String?, reverbPreset: String?) {
        val exo = player ?: return
        val sessionId = runCatching { exo.audioSessionId }.getOrDefault(0)
        if (sessionId == 0) return
        if (sessionId != fxSessionId) {
            releaseSoundEffects()
            fxSessionId = sessionId
        }
        try {
            val enhancer = loudnessEnhancer ?: android.media.audiofx.LoudnessEnhancer(sessionId).also { loudnessEnhancer = it }
            enhancer.setTargetGain((normBoostDb * 100).toInt().coerceIn(0, 3000))
            enhancer.enabled = normBoostDb > 0.05f
        } catch (e: Exception) {
            Log.w(TAG, "loudness enhancer unavailable: ${e.message}")
        }
        try {
            val eq = equalizer ?: android.media.audiofx.Equalizer(0, sessionId).also { equalizer = it }
            eq.enabled = eqEnabled
            if (eqEnabled) {
                val range = eq.bandLevelRange
                val lo = range[0] / 100f
                val hi = range[1] / 100f
                for (band in 0 until eq.numberOfBands.toInt()) {
                    val freqHz = eq.getCenterFreq(band.toShort()) / 1000
                    val gainDb = SoundPresets.gainForFreq(eqPreset, freqHz).coerceIn(lo, hi)
                    eq.setBandLevel(band.toShort(), (gainDb * 100).toInt().toShort())
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "equalizer unavailable: ${e.message}")
        }
        try {
            val rev = presetReverb ?: android.media.audiofx.PresetReverb(0, sessionId).also { presetReverb = it }
            val preset = when (reverbPreset) {
                "room" -> android.media.audiofx.PresetReverb.PRESET_SMALLROOM
                "hall" -> android.media.audiofx.PresetReverb.PRESET_MEDIUMHALL
                "big-hall" -> android.media.audiofx.PresetReverb.PRESET_LARGEHALL
                else -> android.media.audiofx.PresetReverb.PRESET_NONE
            }
            rev.setPreset(preset.toShort())
            rev.enabled = preset != android.media.audiofx.PresetReverb.PRESET_NONE
        } catch (e: Exception) {
            Log.w(TAG, "reverb unavailable: ${e.message}")
        }
    }

    private fun releaseSoundEffects() {
        listOf(loudnessEnhancer, equalizer, presetReverb).forEach { fx ->
            runCatching { fx?.enabled = false; fx?.release() }
        }
        loudnessEnhancer = null
        equalizer = null
        presetReverb = null
        fxSessionId = 0
    }

    private fun dispatchSkipNext() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            transportBridge?.onSkipNext()
        } else {
            mainHandler.post { transportBridge?.onSkipNext() }
        }
    }

    private fun dispatchSkipPrevious() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            transportBridge?.onSkipPrevious()
        } else {
            mainHandler.post { transportBridge?.onSkipPrevious() }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        try {
            super.onUpdateNotification(session, startInForegroundRequired)
        } catch (e: IllegalStateException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "Foreground service start blocked while app is backgrounded", e)
            } else {
                throw e
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exo = player
        val keepAlive = exo != null && shouldKeepServiceAliveOnTaskRemoved(
            playWhenReady = exo.playWhenReady,
            playbackState = exo.playbackState,
            mediaItemCount = exo.mediaItemCount,
            trackTransitionInProgress = isTrackTransitionInProgress,
        )
        if (!keepAlive) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        isTrackTransitionInProgress = false
        releaseSoundEffects()
        serviceScope.cancel()
        currentExoPlayer = null
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        player = null
        super.onDestroy()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            command: SessionCommand,
            args: android.os.Bundle,
        ): ListenableFuture<SessionResult> {
            if (command == APPLY_SOUND_COMMAND) {
                val boost = args.getFloat(KEY_NORM_BOOST_DB, 0f)
                val eqOn = args.getBoolean(KEY_EQ_ENABLED, false)
                val eqPreset = args.getString(KEY_EQ_PRESET)
                val reverbPreset = args.getString(KEY_REVERB_PRESET)
                mainHandler.post { applySoundEffects(boost, eqOn, eqPreset, reverbPreset) }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, command, args)
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId(AutoLibrary.ROOT_ID)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(getString(R.string.app_name))
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .build(),
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = libraryFuture {
            // Android Auto pages through big sections; the slice happens here
            // so one fetch serves every page from the cache.
            val pageItems = AutoLibrary.pageSlice(loadAutoChildren(parentId), page, pageSize)
            LibraryResult.ofItemList(pageItems.map { it.toAutoMediaItem() }, params)
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> = libraryFuture {
            val entry = resolveAutoEntry(mediaId)
            if (entry != null) {
                LibraryResult.ofItem(entry.toAutoMediaItem(), null)
            } else {
                LibraryResult.ofError(SessionError.ERROR_BAD_VALUE, null)
            }
        }

        // Voice ("play <song>") and Assistant search land here: answer the
        // search, then hand back the matches page by page. The legacy bridge
        // Android Auto uses plays the first result itself, which is why
        // AutoLibrary.searchEntries puts the top result first.
        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<Void>> = libraryFuture {
            loadAutoSearch(query)
            LibraryResult.ofVoid(params)
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = libraryFuture {
            val pageItems = AutoLibrary.pageSlice(loadAutoSearch(query), page, pageSize)
            LibraryResult.ofItemList(pageItems.map { it.toAutoMediaItem() }, params)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val future = SettableFuture.create<MutableList<MediaItem>>()
            serviceScope.launch {
                val resolved = runCatching { resolveAutoItems(controller, mediaItems) }
                    .getOrElse { err ->
                        Log.w(TAG, "Resolving media items for ${controller.packageName} failed", err)
                        mediaItems
                    }
                future.set(resolved)
            }
            return future
        }

        override fun onMediaButtonEvent(
            mediaSession: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent,
        ): Boolean {
            val keyEvent: KeyEvent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
            }
            if (keyEvent != null) {
                when (keyEvent.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_NEXT -> {
                        if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
                            dispatchSkipNext()
                        }
                        return true
                    }
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                        if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
                            dispatchSkipPrevious()
                        }
                        return true
                    }
                }
            }
            return super.onMediaButtonEvent(mediaSession, controllerInfo, intent)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> libraryFuture(
        block: suspend () -> LibraryResult<T>,
    ): ListenableFuture<LibraryResult<T>> {
        val future = SettableFuture.create<LibraryResult<T>>()
        serviceScope.launch {
            val result = try {
                block()
            } catch (err: Exception) {
                Log.w(TAG, "Android Auto library request failed", err)
                // ofError carries no value, so its type parameter is free.
                LibraryResult.ofError<T>(SessionError.ERROR_IO) as LibraryResult<T>
            }
            future.set(result)
        }
        return future
    }

    private fun autoTitles(): AutoTitles = AutoTitles(
        home = getString(R.string.auto_home),
        explore = getString(R.string.auto_explore),
        library = getString(R.string.auto_library),
        playlists = getString(R.string.auto_playlists),
        albums = getString(R.string.auto_albums),
        artists = getString(R.string.auto_artists),
        history = getString(R.string.auto_history),
    )

    /** Children of one browse node, cached so paging and folder playback do not refetch per page. */
    private suspend fun loadAutoChildren(parentId: String): List<AutoEntry> {
        autoCache.cachedChildren(parentId)?.let { return it }
        val titles = autoTitles()
        val entries: List<AutoEntry> = when (val target = AutoLibrary.parse(parentId)) {
            AutoTarget.Root -> AutoLibrary.rootEntries(titles)
            AutoTarget.Home ->
                repository.fetchHome().getOrNull()?.let { AutoLibrary.homeEntries(it) }.orEmpty()
            AutoTarget.Explore ->
                repository.fetchExplore().getOrNull()?.let { AutoLibrary.exploreEntries(it) }.orEmpty()
            AutoTarget.Library -> AutoLibrary.libraryEntries(titles)
            AutoTarget.Playlists ->
                repository.fetchLibrary().getOrNull()?.let { AutoLibrary.cardEntries(it.playlists) }.orEmpty()
            AutoTarget.Albums ->
                repository.fetchLibrary().getOrNull()?.let { AutoLibrary.cardEntries(it.albums) }.orEmpty()
            AutoTarget.Artists ->
                repository.fetchLibrary().getOrNull()?.let { AutoLibrary.cardEntries(it.artists) }.orEmpty()
            AutoTarget.History ->
                repository.fetchLibrary().getOrNull()?.let { AutoLibrary.trackEntries(it.history) }.orEmpty()
            is AutoTarget.Collection ->
                repository.fetchCollection(target.id, target.isAlbum).getOrNull()
                    ?.let { AutoLibrary.trackEntries(it.tracks) }.orEmpty()
            is AutoTarget.Artist ->
                repository.fetchArtist(target.id).getOrNull()
                    ?.let { AutoLibrary.artistEntries(it) }.orEmpty()
            is AutoTarget.Mood ->
                repository.fetchMood(target.params).getOrNull()
                    ?.let { AutoLibrary.moodEntries(it) }.orEmpty()
            is AutoTarget.Track -> emptyList()
        }
        autoCache.putChildren(parentId, entries)
        return entries
    }

    private suspend fun loadAutoSearch(query: String): List<AutoEntry> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        autoCache.cachedSearch(trimmed)?.let { return it }
        val entries = repository.searchAll(trimmed).getOrNull()
            ?.let { AutoLibrary.searchEntries(it) }.orEmpty()
        autoCache.putSearch(trimmed, entries)
        return entries
    }

    /** One entry by id for `onGetItem`; falls back to a targeted fetch when the listing cache has never shown it. */
    private suspend fun resolveAutoEntry(mediaId: String): AutoEntry? {
        autoCache.entry(mediaId)?.let { return it }
        val titles = autoTitles()
        val statics = AutoLibrary.rootEntries(titles) + AutoLibrary.libraryEntries(titles)
        statics.firstOrNull { it.mediaId == mediaId }?.let { entry ->
            autoCache.registerEntry(entry)
            return entry
        }
        return when (val target = AutoLibrary.parse(mediaId)) {
            AutoTarget.Root -> AutoEntry(
                mediaId = AutoLibrary.ROOT_ID,
                title = getString(R.string.app_name),
                type = AutoEntryType.FOLDER_MIXED,
                browsable = true,
                playable = false,
            ).also { autoCache.registerEntry(it) }
            is AutoTarget.Collection ->
                repository.fetchCollection(target.id, target.isAlbum).getOrNull()?.let { collection ->
                    AutoEntry(
                        mediaId = mediaId,
                        title = collection.title,
                        subtitle = collection.subtitle.takeIf { it.isNotBlank() },
                        artworkUrl = collection.thumbUrl,
                        type = if (target.isAlbum) AutoEntryType.ALBUM else AutoEntryType.PLAYLIST,
                        browsable = true,
                        playable = true,
                    ).also { autoCache.registerEntry(it) }
                }
            is AutoTarget.Artist ->
                repository.fetchArtist(target.id).getOrNull()?.let { artist ->
                    AutoEntry(
                        mediaId = mediaId,
                        title = artist.name,
                        artworkUrl = artist.thumbUrl,
                        type = AutoEntryType.ARTIST,
                        browsable = true,
                        playable = true,
                    ).also { autoCache.registerEntry(it) }
                }
            is AutoTarget.Mood ->
                // A mood's title only exists on the listing that linked here;
                // without it the folder still expands by its params.
                AutoEntry(
                    mediaId = mediaId,
                    title = "",
                    type = AutoEntryType.PLAYLIST,
                    browsable = true,
                    playable = true,
                ).also { autoCache.registerEntry(it) }
            is AutoTarget.Track -> {
                val entry = autoCache.track(target.id)?.let { AutoLibrary.trackEntry(it) }
                    ?: AutoLibrary.trackEntry(AutoLibrary.syntheticTrack(id = target.id, title = target.id))
                entry.also { autoCache.registerEntry(it) }
            }
            else -> null
        }
    }

    /**
     * Turns whatever a controller asked to play into playable items: items that
     * already carry a stream URL (the app's own player) pass through, a bare
     * song id resolves its stream, and a playable folder expands to its songs.
     * Only the first unresolved song waits on a stream resolution; the rest get
     * placeholder URIs resolved lazily at load time, so starting a long
     * playlist in the car does not wait on a resolution per song.
     *
     * Playback started by anyone but this app's own controller (Android Auto,
     * the car media center, the system media controls) is also adopted as the
     * app's queue, so the phone/car-box/TV queue UI and skip controls follow
     * what is actually playing.
     */
    private suspend fun resolveAutoItems(
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
    ): MutableList<MediaItem> {
        val adoptedTracks = mutableListOf<FfiTrack>()
        val output = mutableListOf<MediaItem>()
        for (item in mediaItems) {
            val uri = item.localConfiguration?.uri
            if (uri != null && uri != Uri.EMPTY && !AutoLibrary.isStreamPlaceholder(uri.toString())) {
                output += item
                continue
            }
            val target = AutoLibrary.parse(item.mediaId)
            val tracks: List<FfiTrack> = if (target is AutoTarget.Track) {
                listOf(autoCache.track(target.id) ?: item.toAutoTrack(target.id))
            } else {
                val children = loadAutoChildren(item.mediaId)
                val byTrackId = children.mapNotNull { entry -> entry.track?.let { it.id to it } }.toMap()
                AutoLibrary.expansionTrackIds(children)
                    .mapNotNull { trackId -> byTrackId[trackId] ?: autoCache.track(trackId) }
            }
            if (tracks.isEmpty()) {
                // Unknown or empty folder: hand it back unresolved, as before.
                output += item
                continue
            }
            adoptedTracks += tracks
            tracks.forEach { track -> output += track.toAutoMediaItem() }
        }

        var eagerAssigned = false
        val resolved = output.map { item ->
            val existingUri = item.localConfiguration?.uri
            when {
                existingUri != null && existingUri != Uri.EMPTY -> item
                !eagerAssigned -> {
                    eagerAssigned = true
                    eagerResolve(item)
                }
                else -> item.buildUpon()
                    .setUri(Uri.parse(AutoLibrary.streamPlaceholderUri(item.mediaId)))
                    .build()
            }
        }.toMutableList()

        if (controller.packageName != packageName && adoptedTracks.isNotEmpty()) {
            runCatching {
                PlayerController.get(this@PlaybackService).adoptExternalQueue(adoptedTracks.toList())
            }.onFailure { err ->
                Log.w(TAG, "Adopting Android Auto queue into the app failed", err)
            }
        }
        return resolved
    }

    private suspend fun eagerResolve(item: MediaItem): MediaItem {
        val stream = resolvePlaybackStream(item.mediaId).getOrNull()
        if (stream == null) {
            return item.buildUpon()
                .setUri(Uri.parse(AutoLibrary.streamPlaceholderUri(item.mediaId)))
                .build()
        }
        streamResolveCache[item.mediaId] = stream
        StreamHeaders.put(stream.url, stream.userAgent)
        return item.buildUpon()
            .setUri(stream.url)
            .apply {
                if (stream.isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
                else if (stream.isDash) setMimeType(MimeTypes.APPLICATION_MPD)
            }
            .build()
    }

    /**
     * Blocking stream lookup for placeholder URIs, run on the player thread by
     * the media source factory when a song's turn comes. Resolution already
     * happens off the main thread for the eager path; this is the same network
     * wait, deferred. Cached, since the same song may be reached again.
     */
    private fun resolveStreamBlocking(videoId: String): FfiResolvedStream? {
        streamResolveCache[videoId]
            ?.takeIf { !PlaybackService.preferHlsAudio || it.isHls }
            ?.let { return it }
        val resolved = runBlocking { resolvePlaybackStream(videoId).getOrNull() } ?: return null
        if (streamResolveCache.size > 128) streamResolveCache.clear()
        streamResolveCache[videoId] = resolved
        return resolved
    }

    /** HLS audio once YouTube has refused progressive URLs on this network. */
    private suspend fun resolvePlaybackStream(videoId: String): Result<FfiResolvedStream> =
        if (PlaybackService.preferHlsAudio) {
            repository.resolveHlsStream(videoId).recoverCatching {
                repository.resolveStream(videoId).getOrThrow()
            }
        } else {
            repository.resolveStream(videoId)
        }

    private fun MediaItem.toAutoTrack(videoId: String): FfiTrack {
        val metadata = mediaMetadata
        return AutoLibrary.syntheticTrack(
            id = videoId,
            title = metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: videoId,
            artists = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString(),
            thumbUrl = metadata.artworkUri?.toString(),
        )
    }

    private fun FfiTrack.toAutoMediaItem(): MediaItem = AutoLibrary.trackEntry(this).toAutoMediaItem()

    private fun AutoEntry.toAutoMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(subtitle?.takeIf { it.isNotBlank() })
            .setAlbumTitle(track?.album)
            .setArtworkUri(
                artworkUrl?.takeIf { it.isNotBlank() }
                    ?.let { runCatching { Uri.parse(it) }.getOrNull() },
            )
            .setIsBrowsable(browsable)
            .setIsPlayable(playable)
            .setMediaType(
                when (type) {
                    AutoEntryType.MUSIC -> MediaMetadata.MEDIA_TYPE_MUSIC
                    AutoEntryType.PLAYLIST -> MediaMetadata.MEDIA_TYPE_PLAYLIST
                    AutoEntryType.ALBUM -> MediaMetadata.MEDIA_TYPE_ALBUM
                    AutoEntryType.ARTIST -> MediaMetadata.MEDIA_TYPE_ARTIST
                    AutoEntryType.FOLDER_MIXED -> MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
                    AutoEntryType.FOLDER_PLAYLISTS -> MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS
                    AutoEntryType.FOLDER_ALBUMS -> MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS
                    AutoEntryType.FOLDER_ARTISTS -> MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS
                },
            )
            .build()
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(metadata)
            .build()
    }

    private inner class QueueAwareForwardingPlayer(
        delegate: ExoPlayer,
    ) : ForwardingPlayer(delegate) {
        private val listenerWrappers = mutableMapOf<Player.Listener, Player.Listener>()

        override fun getAvailableCommands(): Player.Commands =
            super.getAvailableCommands()
                .buildUpon()
                .addAll(
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                )
                .build()

        override fun isCommandAvailable(command: Int): Boolean =
            when (command) {
                COMMAND_SEEK_TO_NEXT,
                COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                COMMAND_SEEK_TO_PREVIOUS,
                COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                else -> super.isCommandAvailable(command)
            }

        override fun hasNextMediaItem(): Boolean = true

        override fun hasPreviousMediaItem(): Boolean = true

        override fun addListener(listener: Player.Listener) {
            val wrapped = CommandAugmentedPlayerListener(listener) {
                this@QueueAwareForwardingPlayer.availableCommands
            }
            synchronized(listenerWrappers) {
                listenerWrappers[listener] = wrapped
            }
            super.addListener(wrapped)
        }

        override fun removeListener(listener: Player.Listener) {
            val wrapped = synchronized(listenerWrappers) {
                listenerWrappers.remove(listener)
            }
            super.removeListener(wrapped ?: listener)
        }

        override fun seekToNext() {
            dispatchSkipNext()
        }

        override fun seekToNextMediaItem() {
            dispatchSkipNext()
        }

        override fun seekToPrevious() {
            dispatchSkipPrevious()
        }

        override fun seekToPreviousMediaItem() {
            dispatchSkipPrevious()
        }
    }

    private class MergingAwareMediaSourceFactory(
        private val delegate: DefaultMediaSourceFactory,
        private val placeholderResolver: (String) -> FfiResolvedStream?,
    ) : MediaSource.Factory {
        override fun setCmcdConfigurationFactory(cmcdConfigurationFactory: CmcdConfiguration.Factory): MediaSource.Factory {
            delegate.setCmcdConfigurationFactory(cmcdConfigurationFactory)
            return this
        }

        override fun setDrmSessionManagerProvider(drmSessionManagerProvider: DrmSessionManagerProvider): MediaSource.Factory {
            delegate.setDrmSessionManagerProvider(drmSessionManagerProvider)
            return this
        }

        override fun setLoadErrorHandlingPolicy(loadErrorHandlingPolicy: LoadErrorHandlingPolicy): MediaSource.Factory {
            delegate.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
            return this
        }

        override fun experimentalParseSubtitlesDuringExtraction(parseSubtitlesDuringExtraction: Boolean): MediaSource.Factory {
            delegate.experimentalParseSubtitlesDuringExtraction(parseSubtitlesDuringExtraction)
            return this
        }

        override fun setSubtitleParserFactory(subtitleParserFactory: SubtitleParser.Factory): MediaSource.Factory {
            delegate.setSubtitleParserFactory(subtitleParserFactory)
            return this
        }

        override fun getSupportedTypes(): IntArray = delegate.supportedTypes

        override fun createMediaSource(mediaItem: MediaItem): MediaSource {
            var item = mediaItem
            val uri = item.localConfiguration?.uri
            val placeholderId = uri?.toString()?.let { AutoLibrary.streamPlaceholderId(it) }
            if (placeholderId != null) {
                // Songs past the first in a queue Android Auto started carry a
                // placeholder URI (see resolveAutoItems). Resolve the real
                // stream now that this song's turn has come; blocking briefly
                // here is the same wait the eager path does up front.
                val stream = placeholderResolver(placeholderId)
                if (stream != null) {
                    StreamHeaders.put(stream.url, stream.userAgent)
                    item = item.buildUpon()
                        .setUri(stream.url)
                        .apply {
                            if (stream.isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
                            else if (stream.isDash) setMimeType(MimeTypes.APPLICATION_MPD)
                        }
                        .build()
                }
                // Unresolved: fall through with the placeholder URI, which
                // fails as a load error for this one song instead of stalling.
            }
            val mergeAudioUrl = item.mediaMetadata.extras?.getString(EXTRA_MERGE_AUDIO_URL)
            val primary = delegate.createMediaSource(item)
            if (mergeAudioUrl.isNullOrBlank()) {
                return primary
            }
            val audioItem = MediaItem.Builder()
                .setUri(mergeAudioUrl)
                .build()
            val audioSource = delegate.createMediaSource(audioItem)
            return MergingMediaSource(true, true, primary, audioSource)
        }
    }

    interface TransportBridge {
        fun onSkipNext()
        fun onSkipPrevious()
    }

    companion object {
        const val EXTRA_MERGE_AUDIO_URL = "com.ytmrs.android.EXTRA_MERGE_AUDIO_URL"

        /** PlayerController → service: normalization boost, EQ preset, reverb preset. */
        val APPLY_SOUND_COMMAND: SessionCommand = SessionCommand("ytmrs.APPLY_SOUND", android.os.Bundle.EMPTY)
        const val KEY_NORM_BOOST_DB = "ytmrs.normBoostDb"
        const val KEY_EQ_ENABLED = "ytmrs.eqEnabled"
        const val KEY_EQ_PRESET = "ytmrs.eqPreset"
        const val KEY_REVERB_PRESET = "ytmrs.reverbPreset"

        /** The one stream cache (playback + downloads share it, keyed by video id). */
        @Volatile private var sharedCache: SimpleCache? = null

        fun mediaCache(context: android.content.Context): SimpleCache =
            sharedCache ?: synchronized(this) {
                sharedCache ?: SimpleCache(
                    File(context.cacheDir, "media_cache"),
                    LeastRecentlyUsedCacheEvictor(256L * 1024 * 1024),
                    StandaloneDatabaseProvider(context.applicationContext),
                ).also { sharedCache = it }
            }

        @Volatile
        var currentExoPlayer: ExoPlayer? = null
            private set

        @Volatile
        var transportBridge: TransportBridge? = null

        @Volatile
        var isTrackTransitionInProgress: Boolean = false

        /**
         * Set once a progressive YouTube audio URL was refused or cut off on this
         * network: later songs resolve their HLS audio rendition from the start.
         */
        @Volatile
        var preferHlsAudio: Boolean = false

        private const val TAG = "PlaybackService"
    }
}

/**
 * Explicit `Player.Listener` forwarder that injects custom available commands without
 * Kotlin `by` delegation dropping Java 8 `default` interface methods.
 */
@Suppress("OVERRIDE_DEPRECATION")
internal class CommandAugmentedPlayerListener(
    private val delegate: Player.Listener,
    private val commandsProvider: () -> Player.Commands,
) : Player.Listener {
    override fun onEvents(player: Player, events: Player.Events) =
        delegate.onEvents(player, events)

    override fun onTimelineChanged(timeline: Timeline, reason: Int) =
        delegate.onTimelineChanged(timeline, reason)

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) =
        delegate.onMediaItemTransition(mediaItem, reason)

    override fun onTracksChanged(tracks: Tracks) =
        delegate.onTracksChanged(tracks)

    override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) =
        delegate.onMediaMetadataChanged(mediaMetadata)

    override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) =
        delegate.onPlaylistMetadataChanged(mediaMetadata)

    override fun onIsLoadingChanged(isLoading: Boolean) =
        delegate.onIsLoadingChanged(isLoading)

    @Deprecated("Deprecated in Java")
    override fun onLoadingChanged(isLoading: Boolean) =
        delegate.onLoadingChanged(isLoading)

    override fun onAvailableCommandsChanged(availableCommands: Player.Commands) =
        delegate.onAvailableCommandsChanged(commandsProvider())

    override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) =
        delegate.onTrackSelectionParametersChanged(parameters)

    @Deprecated("Deprecated in Java")
    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) =
        delegate.onPlayerStateChanged(playWhenReady, playbackState)

    override fun onPlaybackStateChanged(playbackState: Int) =
        delegate.onPlaybackStateChanged(playbackState)

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) =
        delegate.onPlayWhenReadyChanged(playWhenReady, reason)

    override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) =
        delegate.onPlaybackSuppressionReasonChanged(playbackSuppressionReason)

    override fun onIsPlayingChanged(isPlaying: Boolean) =
        delegate.onIsPlayingChanged(isPlaying)

    override fun onRepeatModeChanged(repeatMode: Int) =
        delegate.onRepeatModeChanged(repeatMode)

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) =
        delegate.onShuffleModeEnabledChanged(shuffleModeEnabled)

    override fun onPlayerError(error: PlaybackException) =
        delegate.onPlayerError(error)

    override fun onPlayerErrorChanged(error: PlaybackException?) =
        delegate.onPlayerErrorChanged(error)

    @Deprecated("Deprecated in Java")
    override fun onPositionDiscontinuity(reason: Int) =
        delegate.onPositionDiscontinuity(reason)

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) = delegate.onPositionDiscontinuity(oldPosition, newPosition, reason)

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) =
        delegate.onPlaybackParametersChanged(playbackParameters)

    override fun onSeekBackIncrementChanged(seekBackIncrementMs: Long) =
        delegate.onSeekBackIncrementChanged(seekBackIncrementMs)

    override fun onSeekForwardIncrementChanged(seekForwardIncrementMs: Long) =
        delegate.onSeekForwardIncrementChanged(seekForwardIncrementMs)

    override fun onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs: Long) =
        delegate.onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs)

    override fun onAudioSessionIdChanged(audioSessionId: Int) =
        delegate.onAudioSessionIdChanged(audioSessionId)

    override fun onAudioAttributesChanged(audioAttributes: AudioAttributes) =
        delegate.onAudioAttributesChanged(audioAttributes)

    override fun onVolumeChanged(volume: Float) =
        delegate.onVolumeChanged(volume)

    override fun onSkipSilenceEnabledChanged(skipSilenceEnabled: Boolean) =
        delegate.onSkipSilenceEnabledChanged(skipSilenceEnabled)

    override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) =
        delegate.onDeviceInfoChanged(deviceInfo)

    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) =
        delegate.onDeviceVolumeChanged(volume, muted)

    override fun onVideoSizeChanged(videoSize: VideoSize) =
        delegate.onVideoSizeChanged(videoSize)

    override fun onSurfaceSizeChanged(width: Int, height: Int) =
        delegate.onSurfaceSizeChanged(width, height)

    override fun onRenderedFirstFrame() =
        delegate.onRenderedFirstFrame()

    @Deprecated("Deprecated in Java")
    override fun onCues(cues: MutableList<Cue>) =
        delegate.onCues(cues)

    override fun onCues(cueGroup: CueGroup) =
        delegate.onCues(cueGroup)

    override fun onMetadata(metadata: Metadata) =
        delegate.onMetadata(metadata)
}

internal fun shouldKeepServiceAliveOnTaskRemoved(
    playWhenReady: Boolean,
    playbackState: Int,
    mediaItemCount: Int,
    trackTransitionInProgress: Boolean,
): Boolean {
    if (trackTransitionInProgress) return true
    if (!playWhenReady || mediaItemCount <= 0) return false
    return playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING
}
