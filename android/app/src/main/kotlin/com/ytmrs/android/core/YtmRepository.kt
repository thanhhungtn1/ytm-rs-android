package com.ytmrs.android.core

import android.content.Context
import com.ytmrs.android.auth.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.ytm_android_ffi.AndroidCoreInfo
import uniffi.ytm_android_ffi.FfiAccountInfo
import uniffi.ytm_android_ffi.FfiContentCountry
import uniffi.ytm_android_ffi.FfiContentLanguage
import uniffi.ytm_android_ffi.FfiContentLocale
import uniffi.ytm_android_ffi.FfiArtResult
import uniffi.ytm_android_ffi.FfiArtistPage
import uniffi.ytm_android_ffi.FfiAudioSource
import uniffi.ytm_android_ffi.FfiChip
import uniffi.ytm_android_ffi.FfiCollection
import uniffi.ytm_android_ffi.FfiExploreFeed
import uniffi.ytm_android_ffi.FfiHomeFeed
import uniffi.ytm_android_ffi.FfiLibrary
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiChannel
import uniffi.ytm_android_ffi.FfiCollaboration
import uniffi.ytm_android_ffi.FfiCredit
import uniffi.ytm_android_ffi.FfiLyricsExtras
import uniffi.ytm_android_ffi.FfiLyricsResult
import uniffi.ytm_android_ffi.FfiLyricsSourceResult
import uniffi.ytm_android_ffi.FfiReleasePage
import uniffi.ytm_android_ffi.FfiReleaseSource
import uniffi.ytm_android_ffi.FfiResolvedLink
import uniffi.ytm_android_ffi.FfiScopedResults
import uniffi.ytm_android_ffi.FfiSearchPage
import uniffi.ytm_android_ffi.FfiSegment
import uniffi.ytm_android_ffi.FfiSuggestedSongs
import uniffi.ytm_android_ffi.FfiServerQueue
import uniffi.ytm_android_ffi.FfiMusicVideo
import uniffi.ytm_android_ffi.FfiPlaylistExport
import uniffi.ytm_android_ffi.FfiRecognizedSong
import uniffi.ytm_android_ffi.FfiResolvedStream
import uniffi.ytm_android_ffi.FfiResolvedVideoStream
import uniffi.ytm_android_ffi.FfiSearchResults
import uniffi.ytm_android_ffi.FfiSearchSuggestions
import uniffi.ytm_android_ffi.FfiShelf
import uniffi.ytm_android_ffi.FfiSongRating
import uniffi.ytm_android_ffi.FfiTrack
import uniffi.ytm_android_ffi.VoiceLanguageGuess
import uniffi.ytm_android_ffi.contentCountries
import uniffi.ytm_android_ffi.contentLanguages
import uniffi.ytm_android_ffi.corePing
import uniffi.ytm_android_ffi.exportPlaylist
import uniffi.ytm_android_ffi.fetchArtist
import uniffi.ytm_android_ffi.fetchCollection
import uniffi.ytm_android_ffi.fetchExplore
import uniffi.ytm_android_ffi.fetchHome
import uniffi.ytm_android_ffi.fetchHomeMore
import uniffi.ytm_android_ffi.fetchLibrary
import uniffi.ytm_android_ffi.fetchLyrics
import uniffi.ytm_android_ffi.fetchMood
import uniffi.ytm_android_ffi.fetchRadio
import uniffi.ytm_android_ffi.fetchSongRating
import uniffi.ytm_android_ffi.getAccountInfo
import uniffi.ytm_android_ffi.initCore
import uniffi.ytm_android_ffi.processCoverArt
import uniffi.ytm_android_ffi.rateTrack
import uniffi.ytm_android_ffi.resolveStream
import uniffi.ytm_android_ffi.search
import uniffi.ytm_android_ffi.searchSuggestions
import uniffi.ytm_android_ffi.signInWithCookie
import uniffi.ytm_android_ffi.signOut

/**
 * Thread-safe singleton repository wrapping `ytm-core` UniFFI exports on `Dispatchers.IO`.
 */
class YtmRepository private constructor(context: Context) {

    val sessionStore = SessionStore(context.applicationContext)
    val coreInfo: AndroidCoreInfo = initCoreWithPrefs(context)

    val deviceLocale: DeviceContentLocale = deviceContentLocale(context.applicationContext)
    val contentLanguageOptions: List<FfiContentLanguage> = contentLanguages()
    val contentCountryOptions: List<FfiContentCountry> = contentCountries()

    // Settings â€º Song info: a saved hand pick wins; otherwise the device's own
    // language/region (re-read next launch, never saved) instead of desktop's
    // en/US default.
    val contentLocaleAuto: Boolean
    val initialContentLocale: FfiContentLocale

    init {
        val savedLanguage = sessionStore.getContentLanguage()
        val savedCountry = sessionStore.getContentCountry()
        contentLocaleAuto = initialContentLocaleIsAuto(savedLanguage, savedCountry)
        initialContentLocale = if (contentLocaleAuto) {
            uniffi.ytm_android_ffi.setDeviceContentLocale(deviceLocale.languageTag, deviceLocale.country)
        } else {
            uniffi.ytm_android_ffi.setContentLocale(savedLanguage, savedCountry)
        }
    }

    /** Startup-only core choices (before the first HTTP client exists): the proxy
     *  (Settings â€º Proxy, restart to apply), NetEase lyrics, Restricted Mode, podcasts. */
    private fun initCoreWithPrefs(context: Context): AndroidCoreInfo {
        val proxyUrl = when (sessionStore.getProxyMode()) {
            "custom" -> sessionStore.getProxyUrl().trim().takeIf { it.isNotEmpty() }
            "system" -> systemProxyUrl(context)
            else -> null
        }
        runCatching { uniffi.ytm_android_ffi.setStartupProxy(proxyUrl) }
        runCatching { uniffi.ytm_android_ffi.setNeteaseLyricsEnabled(sessionStore.getNetEaseLyrics()) }
        runCatching { uniffi.ytm_android_ffi.setRestrictedMode(sessionStore.getRestrictedMode()) }
        runCatching { uniffi.ytm_android_ffi.setPodcastsEnabled(sessionStore.getShowPodcasts()) }
        runCatching { uniffi.ytm_android_ffi.setPremiumOverride(sessionStore.getPremiumOverride()) }
        val info = initCore(
            context.filesDir.absolutePath,
            context.cacheDir.absolutePath,
        )
        runCatching {
            uniffi.ytm_android_ffi.setAudioSources(
                sessionStore.getAudioSources(),
                sessionStore.getDownloadFromSources(),
            )
        }
        return info
    }

    private fun systemProxyUrl(context: Context): String? = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        @Suppress("DEPRECATION")
        val proxy = cm.defaultProxy ?: return null
        val host = proxy.host ?: return null
        if (proxy.port > 0) "http://$host:${proxy.port}" else null
    }.getOrNull()

    suspend fun ensureSessionRestored(): FfiAccountInfo? = withContext(Dispatchers.IO) {
        val current = runCatching { getAccountInfo() }.getOrNull()
        if (current?.signedIn == true) return@withContext current
        val cookie = sessionStore.getGoogleCookie() ?: return@withContext current
        runCatching { signInWithCookie(cookie) }.getOrNull()
    }

    suspend fun ping(): String = withContext(Dispatchers.IO) { corePing() }

    /** A hand-picked Song info. Saves the codes the core applied (its fallbacks included). */
    suspend fun setContentLocale(languageCode: String, countryCode: String): Result<FfiContentLocale> =
        ioRun {
            val applied = uniffi.ytm_android_ffi.setContentLocale(languageCode, countryCode)
            sessionStore.setContentLanguage(applied.hl)
            sessionStore.setContentCountry(applied.gl)
            applied
        }

    /** Song info automatic again: forget the hand pick, ask the device's locale. */
    suspend fun useAutoContentLocale(): Result<FfiContentLocale> =
        ioRun {
            sessionStore.setContentLanguage(null)
            sessionStore.setContentCountry(null)
            uniffi.ytm_android_ffi.setDeviceContentLocale(deviceLocale.languageTag, deviceLocale.country)
        }

    /** Settings â€º Hide explicit songs: marked songs leave lists/search/queue feeds
     *  (one already playing finishes, as desktop does). */
    private fun List<FfiTrack>.hideExplicit(): List<FfiTrack> =
        if (sessionStore.getHideExplicit()) filter { !it.explicit } else this

    private fun FfiHomeFeed.hideExplicitTracks(): FfiHomeFeed =
        copy(shelves = shelves.map { it.copy(tracks = it.tracks.hideExplicit()) })

    suspend fun fetchHome(moodParams: String? = null): Result<FfiHomeFeed> =
        ioRun { uniffi.ytm_android_ffi.fetchHome(moodParams) }.map { it.hideExplicitTracks() }

    suspend fun fetchHomeMore(token: String): Result<FfiHomeFeed> =
        ioRun { uniffi.ytm_android_ffi.fetchHomeMore(token) }.map { it.hideExplicitTracks() }

    suspend fun fetchExplore(): Result<FfiExploreFeed> =
        ioRun { uniffi.ytm_android_ffi.fetchExplore() }.map { it.copy(chartsSongs = it.chartsSongs.hideExplicit()) }

    suspend fun fetchMood(params: String): Result<List<FfiShelf>> =
        ioRun { uniffi.ytm_android_ffi.fetchMood(params) }.map { shelves -> shelves.map { it.copy(tracks = it.tracks.hideExplicit()) } }

    suspend fun searchAll(query: String): Result<FfiSearchResults> =
        ioRun { search(query) }.map {
            it.copy(
                songs = it.songs.hideExplicit(),
                videos = it.videos.hideExplicit(),
                top = if (sessionStore.getHideExplicit() && it.top?.explicit == true) null else it.top,
            )
        }

    suspend fun recognizeSong(pcm: ByteArray, sampleRate: Int): Result<FfiRecognizedSong> =
        ioRun { uniffi.ytm_android_ffi.recognizeSong(pcm, sampleRate.toUInt()) }

    suspend fun preloadVoiceModel(packPath: String, vadPath: String) {
        withContext(Dispatchers.IO) {
            runCatching { uniffi.ytm_android_ffi.preloadVoiceModel(packPath, vadPath) }
        }
    }

    suspend fun preloadVoiceLanguageId(lidPath: String, vadPath: String) {
        withContext(Dispatchers.IO) {
            runCatching { uniffi.ytm_android_ffi.preloadVoiceLanguageId(lidPath, vadPath) }
        }
    }

    suspend fun detectVoiceLanguage(
        pcm: ByteArray,
        sampleRate: Int,
        lidPath: String,
        vadPath: String,
        candidates: List<String>,
    ): Result<VoiceLanguageGuess?> =
        ioRun {
            uniffi.ytm_android_ffi.detectVoiceLanguage(
                pcm,
                sampleRate.toUInt(),
                lidPath,
                vadPath,
                candidates,
            )
        }

    suspend fun transcribeVoiceQuery(
        pcm: ByteArray,
        sampleRate: Int,
        packPath: String,
        vadPath: String,
        languageCode: String,
        beam: Int = 4,
    ): Result<String> =
        ioRun {
            uniffi.ytm_android_ffi.transcribeVoiceQuery(
                pcm,
                sampleRate.toUInt(),
                packPath,
                vadPath,
                languageCode,
                beam.toUInt(),
            )
        }

    suspend fun releaseVoiceModels() {
        withContext(Dispatchers.IO) {
            runCatching { uniffi.ytm_android_ffi.releaseVoiceModels() }
        }
    }

    suspend fun suggestions(query: String): Result<FfiSearchSuggestions> =
        ioRun { searchSuggestions(query) }

    suspend fun fetchCollection(id: String, isAlbum: Boolean): Result<FfiCollection> =
        ioRun { uniffi.ytm_android_ffi.fetchCollection(id, isAlbum) }.map { col ->
            if (!sessionStore.getHideExplicit()) {
                col
            } else {
                // Keep set-id / credit-video alignment with the filtered tracks.
                val kept = col.tracks.indices.filter { !col.tracks[it].explicit }
                col.copy(
                    tracks = kept.map { col.tracks[it] },
                    setIds = kept.map { col.setIds.getOrNull(it) },
                    artistCreditVideos = kept.map { col.artistCreditVideos.getOrNull(it) },
                )
            }
        }

    suspend fun fetchArtist(id: String): Result<FfiArtistPage> =
        ioRun { uniffi.ytm_android_ffi.fetchArtist(id) }.map { it.copy(topSongs = it.topSongs.hideExplicit()) }

    suspend fun fetchLibrary(): Result<FfiLibrary> =
        ioRun { uniffi.ytm_android_ffi.fetchLibrary() }

    suspend fun fetchRadio(videoId: String, mixId: String? = null): Result<List<FfiTrack>> =
        ioRun { uniffi.ytm_android_ffi.fetchRadio(videoId, mixId) }.map { it.hideExplicit() }

    suspend fun resolveStream(videoId: String): Result<FfiResolvedStream> =
        ioRun { uniffi.ytm_android_ffi.resolveStream(videoId) }

    suspend fun resolveHlsStream(videoId: String): Result<FfiResolvedStream> =
        ioRun { uniffi.ytm_android_ffi.resolveHlsStream(videoId) }

    /** Playback starts on HLS (no 1 MiB progressive cutoff), then falls back to a file URL. */
    suspend fun resolvePlaybackStream(videoId: String): Result<FfiResolvedStream> =
        resolveHlsStream(videoId).recoverCatching { resolveStream(videoId).getOrThrow() }

    suspend fun resolveStreamForTrack(
        track: FfiTrack,
        forDownload: Boolean = false,
        skipCustomSources: Boolean = false,
        preferHls: Boolean = false,
    ): Result<FfiResolvedStream> {
        val artists = track.artistsDetail
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { track.artists.split(",").map { it.trim() }.filter { it.isNotEmpty() } }
        return ioRun {
            uniffi.ytm_android_ffi.resolveStreamForTrack(
                videoId = track.id,
                title = track.title,
                artists = artists,
                durationSecs = track.durationSecs,
                hasVideo = track.hasVideo,
                forDownload = forDownload,
                skipCustomSources = skipCustomSources,
                preferHls = preferHls,
            )
        }
    }

    fun setAudioSources(sources: List<FfiAudioSource>, allowDownloads: Boolean) {
        runCatching { uniffi.ytm_android_ffi.setAudioSources(sources, allowDownloads) }
    }

    suspend fun checkAudioSource(url: String): Result<FfiAudioSource> =
        ioRun { uniffi.ytm_android_ffi.checkAudioSource(url) }

    suspend fun testAudioSource(url: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.testAudioSource(url) }

    suspend fun resolveVideoStream(videoId: String, maxHeight: UInt = 720u): Result<FfiResolvedVideoStream> =
        ioRun { uniffi.ytm_android_ffi.resolveVideoStream(videoId, maxHeight) }

    suspend fun resolveVideoHlsStream(videoId: String, maxHeight: UInt = 720u): Result<FfiResolvedVideoStream> =
        ioRun { uniffi.ytm_android_ffi.resolveVideoHlsStream(videoId, maxHeight) }

    suspend fun findMusicVideo(song: FfiTrack): Result<FfiMusicVideo?> =
        ioRun { uniffi.ytm_android_ffi.findMusicVideo(song) }

    suspend fun findSongVersion(video: FfiTrack): Result<FfiTrack?> =
        ioRun { uniffi.ytm_android_ffi.findSongVersion(video) }

    suspend fun fetchLyrics(track: FfiTrack): Result<FfiLyricsResult?> =
        ioRun { uniffi.ytm_android_ffi.fetchLyrics(track) }

    suspend fun searchManualLyrics(videoId: String, title: String, artist: String, album: String?, durationSecs: UInt?): Result<List<FfiLyricsSourceResult>> =
        ioRun { uniffi.ytm_android_ffi.searchManualLyrics(videoId, title, artist, album, durationSecs) }

    suspend fun saveCustomLyrics(videoId: String, source: FfiLyricsSourceResult): Result<FfiLyricsResult> =
        ioRun { uniffi.ytm_android_ffi.saveCustomLyrics(videoId, source) }

    suspend fun importCustomLyrics(videoId: String, text: String, durationSecs: UInt?): Result<FfiLyricsResult> =
        ioRun { uniffi.ytm_android_ffi.importCustomLyrics(videoId, text, durationSecs) }

    suspend fun clearCustomLyrics(track: FfiTrack): Result<FfiLyricsResult?> =
        ioRun { uniffi.ytm_android_ffi.clearCustomLyrics(track) }

    /** Parse a typed duration (`mm:ss` etc.); `null` when it doesn't parse. */
    fun parseLyricsDuration(input: String): UInt? =
        runCatching { uniffi.ytm_android_ffi.parseLyricsDuration(input) }.getOrNull()

    suspend fun createPlaylist(title: String, videoIds: List<String>): Result<String> =
        ioRun { uniffi.ytm_android_ffi.createPlaylist(title, videoIds) }

    /** The artist profile an unlinked album credit names, from the song's own credits. */
    suspend fun resolveSongArtist(videoId: String, name: String): Result<String?> =
        ioRun { uniffi.ytm_android_ffi.resolveSongArtist(videoId, name) }

    suspend fun processCoverArt(url: String): Result<FfiArtResult> =
        ioRun { uniffi.ytm_android_ffi.processCoverArt(url) }

    suspend fun signIn(cookie: String): Result<FfiAccountInfo> =
        ioRun {
            val info = signInWithCookie(cookie)
            sessionStore.setGoogleCookie(cookie)
            info
        }

    suspend fun signOutAccount(): Result<Unit> =
        ioRun {
            signOut()
            sessionStore.setGoogleCookie(null)
        }

    suspend fun accountInfo(): Result<FfiAccountInfo> =
        ioRun { getAccountInfo() }

    suspend fun rateTrack(videoId: String, liked: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.rateTrack(videoId, liked) }

    suspend fun fetchSongRating(videoId: String): Result<FfiSongRating?> =
        ioRun { uniffi.ytm_android_ffi.fetchSongRating(videoId) }

    suspend fun exportPlaylist(id: String, csv: Boolean): Result<FfiPlaylistExport> =
        ioRun { uniffi.ytm_android_ffi.exportPlaylist(id, csv) }

    // ---- ratings, reporting, library (added with the full desktop-parity pass) ----

    suspend fun dislikeSong(videoId: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.dislikeSong(videoId) }

    suspend fun removeSongRating(videoId: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.removeSongRating(videoId) }

    suspend fun beginPlayReport(videoId: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.beginPlayReport(videoId) }

    suspend fun reportWatchtimeTick(videoId: String, positionSecs: Double): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.reportWatchtimeTick(videoId, positionSecs) }

    suspend fun endPlayReport(videoId: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.endPlayReport(videoId) }

    fun normalizationGainDb(loudnessDb: Float, level: String): Float =
        runCatching { uniffi.ytm_android_ffi.normalizationGainDb(loudnessDb, level) }.getOrDefault(0f)

    fun scrobbleTitle(title: String): String =
        runCatching { uniffi.ytm_android_ffi.scrobbleTitle(title) }.getOrDefault(title)

    suspend fun fetchRelated(videoId: String): Result<List<FfiShelf>> =
        ioRun { uniffi.ytm_android_ffi.fetchRelated(videoId) }

    suspend fun setArtistSubscribed(channelId: String, on: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.setArtistSubscribed(channelId, on) }

    suspend fun fetchSongSaved(videoId: String): Result<Boolean?> =
        ioRun { uniffi.ytm_android_ffi.fetchSongSaved(videoId) }

    suspend fun saveSongToLibrary(videoId: String, save: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.saveSongToLibrary(videoId, save) }

    suspend fun saveCollectionToLibrary(playlistId: String, save: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.saveCollectionToLibrary(playlistId, save) }

    suspend fun fetchChannels(): Result<List<FfiChannel>> =
        ioRun { uniffi.ytm_android_ffi.fetchChannels() }

    suspend fun switchChannel(pageId: String?): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.switchChannel(pageId) }

    suspend fun fetchServerQueue(): Result<FfiServerQueue?> =
        ioRun { uniffi.ytm_android_ffi.fetchServerQueue() }

    suspend fun fetchSpeedDialPinned(kind: String, id: String): Result<Boolean?> =
        ioRun { uniffi.ytm_android_ffi.fetchSpeedDialPinned(kind, id) }

    suspend fun setSpeedDialPinned(kind: String, id: String, pinned: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.setSpeedDialPinned(kind, id, pinned) }

    suspend fun fetchPodcasts(): Result<List<FfiCard>> =
        ioRun { uniffi.ytm_android_ffi.fetchPodcasts() }

    suspend fun fetchUploads(): Result<List<FfiTrack>> =
        ioRun { uniffi.ytm_android_ffi.fetchUploads() }

    suspend fun deleteUpload(entity: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.deleteUpload(entity) }

    suspend fun fetchUploadEntityFor(videoId: String): Result<String?> =
        ioRun { uniffi.ytm_android_ffi.fetchUploadEntity(videoId) }

    suspend fun uploadTrack(path: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.uploadTrack(path) }

    suspend fun addToPlaylist(playlistId: String, videoIds: List<String>, mode: String): Result<Boolean> =
        ioRun { uniffi.ytm_android_ffi.addToPlaylist(playlistId, videoIds, mode) }

    suspend fun fetchPlaylistsWith(videoId: String): Result<List<String>> =
        ioRun { uniffi.ytm_android_ffi.fetchPlaylistsWith(videoId) }

    suspend fun editPlaylist(id: String, title: String, description: String, privacy: String?): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.editPlaylist(id, title, description, privacy) }

    suspend fun setPlaylistCover(id: String, jpeg: ByteArray): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.setPlaylistCover(id, jpeg) }

    suspend fun removePlaylistCover(id: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.removePlaylistCover(id) }

    suspend fun removeFromPlaylist(playlistId: String, videoIds: List<String>, setIds: List<String?>): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.removeFromPlaylist(playlistId, videoIds, setIds) }

    suspend fun moveInPlaylist(playlistId: String, setId: String, before: String?): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.moveInPlaylist(playlistId, setId, before) }

    suspend fun sortPlaylist(id: String, actionsJson: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.sortPlaylist(id, actionsJson) }

    suspend fun deletePlaylist(id: String): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.deletePlaylist(id) }

    suspend fun fetchCollaboration(playlistId: String): Result<FfiCollaboration> =
        ioRun { uniffi.ytm_android_ffi.fetchCollaboration(playlistId) }

    suspend fun setCollaborationOn(playlistId: String, on: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.setCollaborationOn(playlistId, on) }

    suspend fun setCollaborationAllow(playlistId: String, allow: Boolean): Result<Unit> =
        ioRun { uniffi.ytm_android_ffi.setCollaborationAllow(playlistId, allow) }

    suspend fun resolveLink(url: String): Result<FfiResolvedLink?> =
        ioRun { uniffi.ytm_android_ffi.resolveLink(url) }

    suspend fun fetchSongCredits(videoId: String): Result<List<FfiCredit>> =
        ioRun { uniffi.ytm_android_ffi.fetchSongCredits(videoId) }

    suspend fun fetchComments(videoId: String): Result<String?> =
        ioRun { uniffi.ytm_android_ffi.fetchComments(videoId) }

    suspend fun fetchCommentsPage(token: String): Result<String?> =
        ioRun { uniffi.ytm_android_ffi.fetchCommentsPage(token) }

    suspend fun commentAction(endpoint: String, bodyJson: String): Result<String> =
        ioRun { uniffi.ytm_android_ffi.commentAction(endpoint, bodyJson) }

    suspend fun searchMore(token: String): Result<FfiSearchPage> =
        ioRun { uniffi.ytm_android_ffi.searchMore(token) }

    suspend fun searchTracksPage(query: String, videos: Boolean): Result<FfiSearchPage> =
        ioRun { uniffi.ytm_android_ffi.searchTracksPage(query, videos) }

    suspend fun searchCardsAll(query: String, kind: String): Result<List<FfiCard>> =
        ioRun { uniffi.ytm_android_ffi.searchCardsAll(query, kind) }

    suspend fun searchInScope(query: String, scope: String): Result<FfiScopedResults> =
        ioRun { uniffi.ytm_android_ffi.searchInScope(query, scope) }

    suspend fun fetchArtistReleasesPage(source: FfiReleaseSource, artistId: String, artistName: String): Result<FfiReleasePage> =
        ioRun { uniffi.ytm_android_ffi.fetchArtistReleasesPage(source, artistId, artistName) }

    suspend fun fetchSegments(videoId: String): Result<List<FfiSegment>> =
        ioRun { uniffi.ytm_android_ffi.fetchSegments(videoId) }

    fun segmentFits(videoDurationSecs: Double, durationSecs: Double): Boolean =
        runCatching { uniffi.ytm_android_ffi.segmentFits(videoDurationSecs, durationSecs) }.getOrDefault(true)

    suspend fun fetchCanvasClip(track: FfiTrack): Result<String?> =
        ioRun { uniffi.ytm_android_ffi.fetchCanvasClip(track) }

    suspend fun fetchLyricsExtras(
        cacheKey: String,
        lines: List<String>,
        lang: String?,
        target: String,
        fallbackTarget: String? = null,
        roman: Boolean = false,
        translate: Boolean = true,
        detect: Boolean = false,
    ): Result<FfiLyricsExtras> =
        ioRun { uniffi.ytm_android_ffi.fetchLyricsExtras(cacheKey, lines, lang, target, fallbackTarget, roman, translate, detect) }

    suspend fun fetchPublicLikeCount(videoId: String): Result<ULong?> =
        ioRun { uniffi.ytm_android_ffi.fetchPublicLikeCount(videoId) }

    suspend fun fetchUploadDate(videoId: String): Result<Long?> =
        ioRun { uniffi.ytm_android_ffi.fetchUploadDate(videoId) }

    suspend fun fetchSongPlays(track: FfiTrack): Result<ULong?> =
        ioRun { uniffi.ytm_android_ffi.fetchSongPlays(track) }

    fun lyricsProxyUnavailable(): Boolean =
        runCatching { uniffi.ytm_android_ffi.lyricsProxyUnavailable() }.getOrDefault(false)

    suspend fun fetchPlaylistSuggestions(token: String, refresh: Boolean): Result<FfiSuggestedSongs> =
        ioRun { uniffi.ytm_android_ffi.fetchPlaylistSuggestions(token, refresh) }

    fun setRestrictedMode(on: Boolean) {
        runCatching { uniffi.ytm_android_ffi.setRestrictedMode(on) }
    }

    fun setPodcastsEnabled(on: Boolean) {
        runCatching { uniffi.ytm_android_ffi.setPodcastsEnabled(on) }
    }

    fun setNetEaseLyrics(on: Boolean) {
        runCatching { uniffi.ytm_android_ffi.setNeteaseLyricsEnabled(on) }
    }

    fun setPremiumOverride(on: Boolean) {
        sessionStore.setPremiumOverride(on)
        runCatching { uniffi.ytm_android_ffi.setPremiumOverride(on) }
    }

    private suspend inline fun <T> ioRun(crossinline block: () -> T): Result<T> =
        withContext(Dispatchers.IO) { runCatching(block) }

    companion object {
        @Volatile
        private var instance: YtmRepository? = null

        fun get(context: Context): YtmRepository =
            instance ?: synchronized(this) {
                instance ?: YtmRepository(context.applicationContext).also { instance = it }
            }
    }
}
