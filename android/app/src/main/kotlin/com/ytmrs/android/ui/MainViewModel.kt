package com.ytmrs.android.ui

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ytmrs.android.R
import com.ytmrs.android.auth.proxyForRequest
import com.ytmrs.android.core.YtmRepository
import com.ytmrs.android.history.ListeningHistoryStore
import com.ytmrs.android.history.ListeningHistorySummary
import com.ytmrs.android.media.DownloadsStore
import com.ytmrs.android.media.PlayerController
import com.ytmrs.android.media.SongSoundOverride
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.updater.AppUpdater
import com.ytmrs.android.updater.UpdateState
import com.ytmrs.android.voice.RecognizeCaptureUnavailableException
import com.ytmrs.android.voice.RecognizeSongCapture
import com.ytmrs.android.voice.VOICE_AUTO_CANDIDATES
import com.ytmrs.android.voice.VOICE_LID_FILE
import com.ytmrs.android.voice.VOICE_VAD_FILE
import com.ytmrs.android.voice.VoiceCaptureUnavailableException
import com.ytmrs.android.voice.VoiceModelFile
import com.ytmrs.android.voice.VoiceModelStore
import com.ytmrs.android.voice.VoiceQueryCapture
import com.ytmrs.android.voice.isVoiceSearchAvailable
import com.ytmrs.android.voice.missingFilesForDetectionSetup
import com.ytmrs.android.voice.missingFilesForLanguage
import com.ytmrs.android.voice.missingFilesForPinnedLanguage
import com.ytmrs.android.voice.voiceSpecForLanguage
import com.ytmrs.android.voice.voiceSpecForPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uniffi.ytm_android_ffi.AndroidCoreInfo
import uniffi.ytm_android_ffi.FfiAccountInfo
import uniffi.ytm_android_ffi.FfiContentCountry
import uniffi.ytm_android_ffi.FfiContentLanguage
import uniffi.ytm_android_ffi.FfiContentLocale
import uniffi.ytm_android_ffi.FfiArtistPage
import uniffi.ytm_android_ffi.FfiAudioSource
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiCollection
import uniffi.ytm_android_ffi.FfiExploreFeed
import uniffi.ytm_android_ffi.FfiHomeFeed
import uniffi.ytm_android_ffi.FfiLibrary
import uniffi.ytm_android_ffi.FfiPlaylistExport
import uniffi.ytm_android_ffi.FfiReleaseSource
import uniffi.ytm_android_ffi.FfiScopedResults
import uniffi.ytm_android_ffi.FfiSearchPage
import uniffi.ytm_android_ffi.FfiRecognizeProblem
import uniffi.ytm_android_ffi.FfiRecognizedSong
import uniffi.ytm_android_ffi.FfiSearchResults
import uniffi.ytm_android_ffi.FfiSearchSuggestions
import uniffi.ytm_android_ffi.FfiShelf
import uniffi.ytm_android_ffi.FfiTargetKind
import uniffi.ytm_android_ffi.FfiTrack
import java.io.File

private const val VOICE_LOG_TAG = "VoiceSearch"

sealed interface AppRoute {
    data object Home : AppRoute
    data object Explore : AppRoute
    data class Mood(val title: String, val params: String) : AppRoute
    data object Search : AppRoute
    data object Library : AppRoute
    data class Collection(val id: String, val isAlbum: Boolean, val title: String) : AppRoute
    data class Artist(val id: String, val name: String) : AppRoute
    /** A search section opened in full ("Show all"): kind is songs/videos/albums/artists/playlists/podcasts. */
    data class SearchSection(val query: String, val kind: String) : AppRoute
    data object Settings : AppRoute
}

/** Extra artist-release cards loaded by "More releases", by shelf index. */
@Immutable
data class ReleaseOverride(val cards: List<FfiCard>, val nextSource: FfiReleaseSource?)

@Immutable
data class UiState(
    val routeStack: List<AppRoute> = listOf(AppRoute.Home),
    val nowPlayingOpen: Boolean = false,
    val videoFullscreen: Boolean = false,
    val queueDrawerOpen: Boolean = false,
    val homeFeed: FfiHomeFeed? = null,
    val homeLoading: Boolean = true,
    val homeError: String? = null,
    val homeLoadingMore: Boolean = false,
    val selectedMoodParams: String? = null,
    val exploreFeed: FfiExploreFeed? = null,
    val exploreLoading: Boolean = false,
    val moodShelves: List<FfiShelf> = emptyList(),
    val moodParams: String? = null,
    val moodLoading: Boolean = false,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val searchFocused: Boolean = false,
    val suggestions: FfiSearchSuggestions? = null,
    val searchResults: FfiSearchResults? = null,
    val searchLoading: Boolean = false,
    val library: FfiLibrary? = null,
    val libraryLoading: Boolean = false,
    val collection: FfiCollection? = null,
    val collectionLoading: Boolean = false,
    val artist: FfiArtistPage? = null,
    val artistLoading: Boolean = false,
    val account: FfiAccountInfo = FfiAccountInfo(name = "", avatarUrl = null, signedIn = false),
    val highContrastCarMode: Boolean = false,
    val reduceMotion: Boolean = false,
    val lyricsFont: String = "inter",
    val contentLanguage: String = "en",
    val contentCountry: String = "US",
    val contentLocaleAuto: Boolean = true,
    val contentLanguageOptions: List<FfiContentLanguage> = emptyList(),
    val contentCountryOptions: List<FfiContentCountry> = emptyList(),
    val voiceSearchLanguage: String? = null,
    val systemVoiceSearchAvailable: Boolean = false,
    val onDeviceVoiceSearch: Boolean = false,
    val voiceModelsBytes: Long = 0L,
    val voiceQuery: VoiceQueryState = VoiceQueryState.Hidden,
    val voiceLanguagePickerOpen: Boolean = false,
    val actionTrack: FfiTrack? = null,
    /** The playlist this track menu was opened from (id + its setVideoId), for remove/move. */
    val actionPlaylistId: String? = null,
    val actionSetId: String? = null,
    /** Neighbours in that playlist, for Move up/down (setVideoIds). */
    val actionBeforeSetId: String? = null,
    val actionAfterSetId: String? = null,
    val toastMessage: String? = null,
    val toastActionLabel: String? = null,
    val coreInfo: AndroidCoreInfo? = null,
    val recognize: RecognizeState = RecognizeState.Hidden,
    // ---- parity-pass settings mirrors (persisted in SessionStore) ----
    val autoplay: Boolean = true,
    val smartShuffle: Boolean = false,
    val resumeOnOpen: Boolean = false,
    val pickUpQueue: Boolean = true,
    val keepScreenOn: Boolean = true,
    val hideExplicit: Boolean = false,
    val showPodcasts: Boolean = false,
    val showComments: Boolean = false,
    val restrictedMode: Boolean = false,
    val skipNonMusic: Boolean = true,
    val songsNotVideos: Boolean = true,
    val showMusicVideos: Boolean = true,
    val ambientLight: Boolean = true,
    val animatedCovers: Boolean = false,
    val nowPlayingCover: String = "record",
    val spinningSpeedSecs: Int = 60,
    val hideVideosInSearch: Boolean = false,
    val showDislikeButton: Boolean = true,
    val ratingIconsInLists: Boolean = false,
    val dimDisliked: Boolean = false,
    val skipDisliked: Boolean = false,
    val holdToRemoveLike: Boolean = false,
    val normalization: String = "normal",
    val fadeWhenPausing: Boolean = false,
    val eqEnabled: Boolean = false,
    val eqPreset: String = "flat",
    val speedPercent: Int = 100,
    val keepPitch: Boolean = true,
    val transposeSemitones: Int = 0,
    val reverbPreset: String = "off",
    val lyricsRomanization: Boolean = true,
    val lyricsRomanizedOnly: Boolean = false,
    val lyricsTranslation: Boolean = true,
    val lyricsTargetLanguage: String = "en",
    val lyricsFallbackLanguage: String? = null,
    val lyricsSkipLanguages: Set<String> = emptySet(),
    val lyricsProxyUnavailable: Boolean = false,
    val lyricsOffsetMs: Int = 0,
    val lyricsWordTrimMs: Int = 0,
    val lyricsLineTrimMs: Int = 0,
    val lyricsTextSizePercent: Int = 100,
    val lyricsLineWeight: String = "theme",
    val lyricsTranslationSizePercent: Int = 100,
    val neteaseLyrics: Boolean = false,
    val lyricsDisabledProviders: Set<String> = emptySet(),
    val accentOverride: String = "cover",
    val hiddenSongs: Set<String> = emptySet(),
    val rememberedSongSounds: Map<String, SongSoundOverride> = emptyMap(),
    val playlistSuggestions: List<FfiTrack> = emptyList(),
    val playlistSuggestionsNextToken: String? = null,
    val playlistSuggestionsLoading: Boolean = false,
    val keepListeningHistory: Boolean = true,
    val historySummary: ListeningHistorySummary = ListeningHistorySummary(0, 0, 0L, 0),
    val audioSources: List<FfiAudioSource> = emptyList(),
    val downloadFromSources: Boolean = false,
    val addingAudioSource: Boolean = false,
    val appFont: String = "inter",
    val startPage: String = "home",
    val hiddenHomeSections: Set<String> = emptySet(),
    val youtubeLinks: Boolean = false,
    val proxyMode: String = "off",
    val proxyUrl: String = "",
    val listenBrainzToken: String = "",
    val downloadsOnMobileData: Boolean = false,
    val premiumOverride: Boolean = false,
    /** The brand channel being acted as (`null`: the Google account's own). */
    val currentChannelPageId: String? = null,
    /** Completed downloads (Library › Downloads), newest first. */
    val downloadedTracks: List<FfiTrack> = emptyList(),
    val downloadedIds: Set<String> = emptySet(),
    // ---- library extras ----
    val podcasts: List<FfiCard> = emptyList(),
    val podcastsLoading: Boolean = false,
    val uploads: List<FfiTrack> = emptyList(),
    val uploadsLoading: Boolean = false,
    // ---- search scopes & sections ----
    val searchScope: String = "everywhere",
    val scopedResults: FfiScopedResults? = null,
    val scopedLoading: Boolean = false,
    val sectionTracks: List<FfiTrack> = emptyList(),
    val sectionCards: List<FfiCard> = emptyList(),
    val sectionContinuation: String? = null,
    val sectionLoading: Boolean = false,
    val sectionLoadingMore: Boolean = false,
    // ---- artist releases paging ----
    val releaseOverrides: Map<Int, ReleaseOverride> = emptyMap(),
    val releasesLoadingShelf: Int = -1,
    // ---- related / comments (now playing) ----
    val relatedForId: String? = null,
    val relatedShelves: List<FfiShelf> = emptyList(),
    val relatedLoading: Boolean = false,
    val commentsForId: String? = null,
    val commentsLoading: Boolean = false,
    val commentsLoaded: Boolean = false,
    val commentsOff: Boolean = false,
    val commentsError: String? = null,
    val commentsItems: List<com.ytmrs.android.ui.components.CommentNodeUi> = emptyList(),
    val commentsNextToken: String? = null,
    val commentsCreateParams: String? = null,
    // ---- in-app updates ----
    /** versionName of the installed app, from PackageManager. */
    val appVersion: String = "",
    val updateState: UpdateState = UpdateState.Idle,
    /** Release notes for the version [updateState] is about, when fetched. */
    val updateNotes: String? = null,
    val autoUpdate: Boolean = true,
) {
    val currentRoute: AppRoute get() = routeStack.lastOrNull() ?: AppRoute.Home
    val canGoBack: Boolean get() = routeStack.size > 1
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repository = YtmRepository.get(application)
    val player = PlayerController.get(application)
    val updater = AppUpdater.get(application)

    private val _ui = MutableStateFlow(
        UiState(
            routeStack = listOf(
                when (repository.sessionStore.getStartPage()) {
                    "library" -> AppRoute.Library
                    "search" -> AppRoute.Search
                    "explore" -> AppRoute.Explore
                    else -> AppRoute.Home
                },
            ),
            recentSearches = repository.sessionStore.getRecentSearches(),
            highContrastCarMode = repository.sessionStore.getHighContrastCar(),
            reduceMotion = repository.sessionStore.getReduceMotion(),
            lyricsFont = repository.sessionStore.getLyricsFont() ?: "inter",
            contentLanguage = repository.initialContentLocale.hl,
            contentCountry = repository.initialContentLocale.gl,
            contentLocaleAuto = repository.contentLocaleAuto,
            contentLanguageOptions = repository.contentLanguageOptions,
            contentCountryOptions = repository.contentCountryOptions,
            voiceSearchLanguage = repository.sessionStore.getVoiceSearchLanguage(),
            systemVoiceSearchAvailable = isVoiceSearchAvailable(application),
            onDeviceVoiceSearch = repository.sessionStore.getOnDeviceVoiceSearch(),
            coreInfo = repository.coreInfo,
            autoplay = repository.sessionStore.getAutoplay(),
            smartShuffle = repository.sessionStore.getSmartShuffle(),
            resumeOnOpen = repository.sessionStore.getResumeOnOpen(),
            pickUpQueue = repository.sessionStore.getPickUpQueue(),
            keepScreenOn = repository.sessionStore.getKeepScreenOn(),
            hideExplicit = repository.sessionStore.getHideExplicit(),
            showPodcasts = repository.sessionStore.getShowPodcasts(),
            showComments = repository.sessionStore.getShowComments(),
            restrictedMode = repository.sessionStore.getRestrictedMode(),
            skipNonMusic = repository.sessionStore.getSkipNonMusic(),
            songsNotVideos = repository.sessionStore.getSongsNotVideos(),
            showMusicVideos = repository.sessionStore.getShowMusicVideos(),
            ambientLight = repository.sessionStore.getAmbientLight(),
            animatedCovers = repository.sessionStore.getAnimatedCovers(),
            nowPlayingCover = repository.sessionStore.getNowPlayingCover(),
            spinningSpeedSecs = repository.sessionStore.getSpinningSpeedSecs(),
            hideVideosInSearch = repository.sessionStore.getHideVideosInSearch(),
            showDislikeButton = repository.sessionStore.getShowDislikeButton(),
            ratingIconsInLists = repository.sessionStore.getRatingIconsInLists(),
            dimDisliked = repository.sessionStore.getDimDisliked(),
            skipDisliked = repository.sessionStore.getSkipDisliked(),
            holdToRemoveLike = repository.sessionStore.getHoldToRemoveLike(),
            normalization = repository.sessionStore.getNormalization(),
            fadeWhenPausing = repository.sessionStore.getFadeWhenPausing(),
            eqEnabled = repository.sessionStore.getEqEnabled(),
            eqPreset = repository.sessionStore.getEqPreset(),
            speedPercent = repository.sessionStore.getPlaybackSpeedPercent(),
            keepPitch = repository.sessionStore.getKeepPitch(),
            transposeSemitones = repository.sessionStore.getTransposeSemitones(),
            reverbPreset = repository.sessionStore.getReverbPreset(),
            lyricsRomanization = repository.sessionStore.getLyricsRomanization(),
            lyricsRomanizedOnly = repository.sessionStore.getLyricsRomanizedOnly(),
            lyricsTranslation = repository.sessionStore.getLyricsTranslation(),
            lyricsTargetLanguage = repository.sessionStore.getLyricsTargetLanguage(),
            lyricsFallbackLanguage = repository.sessionStore.getLyricsFallbackLanguage(),
            lyricsSkipLanguages = repository.sessionStore.getLyricsSkipLanguages(),
            lyricsProxyUnavailable = repository.lyricsProxyUnavailable(),
            lyricsOffsetMs = repository.sessionStore.getLyricsOffsetMs(),
            lyricsWordTrimMs = repository.sessionStore.getLyricsWordTrimMs(),
            lyricsLineTrimMs = repository.sessionStore.getLyricsLineTrimMs(),
            lyricsTextSizePercent = repository.sessionStore.getLyricsTextSizePercent(),
            lyricsLineWeight = repository.sessionStore.getLyricsLineWeight(),
            lyricsTranslationSizePercent = repository.sessionStore.getLyricsTranslationSizePercent(),
            neteaseLyrics = repository.sessionStore.getNetEaseLyrics(),
            lyricsDisabledProviders = repository.sessionStore.getLyricsDisabledProviders(),
            accentOverride = repository.sessionStore.getAccentOverride(),
            hiddenSongs = repository.sessionStore.getHiddenSongs(),
            rememberedSongSounds = repository.sessionStore.getSongSoundOverrides(),
            appFont = repository.sessionStore.getAppFont(),
            startPage = repository.sessionStore.getStartPage(),
            hiddenHomeSections = repository.sessionStore.getHiddenHomeSections(),
            youtubeLinks = repository.sessionStore.getYoutubeLinks(),
            proxyMode = repository.sessionStore.getProxyMode(),
            proxyUrl = repository.sessionStore.getProxyUrl(),
            listenBrainzToken = repository.sessionStore.getListenBrainzToken(),
            downloadsOnMobileData = repository.sessionStore.getDownloadsOnMobileData(),
            premiumOverride = repository.sessionStore.getPremiumOverride(),
            currentChannelPageId = repository.sessionStore.getChannelPageId(),
            appVersion = updater.currentVersion,
            autoUpdate = repository.sessionStore.getAutoUpdate(),
            keepListeningHistory = repository.sessionStore.getKeepHistory(),
            audioSources = repository.sessionStore.getAudioSources(),
            downloadFromSources = repository.sessionStore.getDownloadFromSources(),
        ),
    )
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    val playback = player.state
    val positionMs: StateFlow<Long> = player.positionMs

    private var suggestJob: Job? = null
    private var recognizeJob: Job? = null
    private var toastClearJob: Job? = null
    private var pendingToastAction: (() -> Unit)? = null
    private var voiceJob: Job? = null
    private var voiceConfirm: CompletableDeferred<Boolean>? = null
    private var voiceGeneration = 0
    @Volatile private var voiceStopRequested = false
    private val voiceStore = VoiceModelStore(
        File(application.filesDir, "voice-models"),
        proxy = { proxyForRequest(application, repository.sessionStore) },
        userAgent = "ytm-rs-android/${updater.currentVersion}",
    )

    /** Playlists made here lately, with when: YouTube Music's own list takes a few seconds
     *  to have one, so a library loaded meanwhile is shown with them (#974). */
    private val madePlaylists = mutableListOf<Pair<FfiCard, Long>>()

    init {
        voiceStore.cleanPartials()
        _ui.update { it.copy(voiceModelsBytes = voiceStore.installedBytes()) }
        viewModelScope.launch {
            val account = repository.ensureSessionRestored()
            if (account != null) {
                _ui.update { it.copy(account = account) }
            }
            loadHome(null)
            if (_ui.value.currentRoute == AppRoute.Library) loadLibrary()
            // Resume on open / pick up the queue from another device, paused (desktop).
            player.restoreOnOpenIfNeeded()
            refreshDownloads()
            refreshHistorySummary()
        }
        viewModelScope.launch {
            player.state
                .map { it.downloadedVersion }
                .distinctUntilChanged()
                .collect { refreshDownloads() }
        }
        viewModelScope.launch {
            player.state
                .map { Triple(it.currentTrack?.id, it.isSoundRemembered, it.downloadedVersion) }
                .distinctUntilChanged()
                .collect { syncActiveSoundState() }
        }
        viewModelScope.launch {
            updater.state.collect { state -> _ui.update { it.copy(updateState = state) } }
        }
        viewModelScope.launch {
            updater.notes.collect { notes -> _ui.update { it.copy(updateNotes = notes) } }
        }
        viewModelScope.launch {
            // Automatic update checks: shortly after launch, then every six
            // hours while the app runs, as on the desktop.
            delay(8_000L)
            while (true) {
                if (_ui.value.autoUpdate) updater.check()
                delay(6L * 60L * 60L * 1000L)
            }
        }
    }

    /** Reload the downloads index (finished downloads, newest first). */
    fun refreshDownloads() {
        val tracks = DownloadsStore.get(getApplication()).completedTracks()
        _ui.update { it.copy(downloadedTracks = tracks, downloadedIds = tracks.map { t -> t.id }.toSet()) }
    }

    fun accentColor(): Color {
        val override = _ui.value.accentOverride
        val chosen = com.ytmrs.android.ui.theme.ACCENT_CHOICES.firstOrNull { it.first == override }
        if (chosen != null) return Color(chosen.second)
        val argb = playback.value.art?.accentArgb ?: return YtmTokens.AccentDefault
        return Color(argb.toInt())
    }

    fun navigateTop(route: AppRoute) {
        _ui.update { state ->
            state.copy(
                routeStack = listOf(route),
                nowPlayingOpen = false,
                videoFullscreen = false,
            )
        }
        when (route) {
            AppRoute.Home -> if (_ui.value.homeFeed == null) loadHome(_ui.value.selectedMoodParams)
            AppRoute.Explore -> if (_ui.value.exploreFeed == null) loadExplore()
            AppRoute.Library -> loadLibrary()
            else -> {}
        }
    }

    fun pushRoute(route: AppRoute) {
        _ui.update { state ->
            state.copy(
                routeStack = state.routeStack + route,
                nowPlayingOpen = false,
                videoFullscreen = false,
            )
        }
        when (route) {
            is AppRoute.Mood -> loadMood(route.params)
            is AppRoute.Collection -> loadCollection(route.id, route.isAlbum)
            is AppRoute.Artist -> loadArtist(route.id)
            is AppRoute.SearchSection -> loadSearchSection(route.query, route.kind)
            AppRoute.Explore -> if (_ui.value.exploreFeed == null) loadExplore()
            AppRoute.Library -> loadLibrary()
            else -> {}
        }
    }

    fun popBack(): Boolean {
        val cur = _ui.value
        if (cur.videoFullscreen) {
            setVideoFullscreen(false)
            return true
        }
        if (cur.nowPlayingOpen) {
            setNowPlayingOpen(false)
            return true
        }
        if (cur.voiceQuery !is VoiceQueryState.Hidden) {
            cancelVoiceQuery()
            return true
        }
        if (cur.voiceLanguagePickerOpen) {
            dismissVoiceLanguagePicker()
            return true
        }
        if (cur.actionTrack != null) {
            dismissTrackMenu()
            return true
        }
        if (cur.routeStack.size > 1) {
            _ui.update { it.copy(routeStack = it.routeStack.dropLast(1)) }
            return true
        }
        return false
    }

    fun setNowPlayingOpen(open: Boolean) {
        _ui.update {
            it.copy(
                nowPlayingOpen = open,
                videoFullscreen = if (open) it.videoFullscreen else false,
            )
        }
    }

    fun setVideoFullscreen(open: Boolean) {
        _ui.update { it.copy(videoFullscreen = open) }
    }

    fun toggleQueueDrawer() {
        _ui.update { it.copy(queueDrawerOpen = !it.queueDrawerOpen) }
    }

    fun loadHome(moodParams: String?) {
        _ui.update { it.copy(homeLoading = true, homeError = null, selectedMoodParams = moodParams) }
        viewModelScope.launch {
            repository.fetchHome(moodParams).fold(
                onSuccess = { feed ->
                    _ui.update { it.copy(homeFeed = feed, homeLoading = false, homeError = null) }
                },
                onFailure = { err ->
                    _ui.update { it.copy(homeLoading = false, homeError = err.localizedMessage ?: "Failed to load Home") }
                },
            )
        }
    }

    fun loadMoreHome() {
        val cur = _ui.value
        val token = cur.homeFeed?.continuation ?: return
        if (cur.homeLoadingMore || cur.homeLoading) return
        _ui.update { it.copy(homeLoadingMore = true) }
        viewModelScope.launch {
            repository.fetchHomeMore(token).fold(
                onSuccess = { more ->
                    _ui.update { state ->
                        val prev = state.homeFeed
                        state.copy(
                            homeFeed = prev?.copy(
                                shelves = prev.shelves + more.shelves,
                                continuation = more.continuation,
                            ),
                            homeLoadingMore = false,
                        )
                    }
                },
                onFailure = {
                    _ui.update { it.copy(homeLoadingMore = false) }
                },
            )
        }
    }

    fun loadExplore() {
        _ui.update { it.copy(exploreLoading = true) }
        viewModelScope.launch {
            repository.fetchExplore().fold(
                onSuccess = { exp -> _ui.update { it.copy(exploreFeed = exp, exploreLoading = false) } },
                onFailure = { err ->
                    _ui.update { it.copy(exploreLoading = false) }
                    showToast(err.localizedMessage ?: "Failed to load Explore")
                },
            )
        }
    }

    private fun loadMood(params: String) {
        // Keep the shelves on screen when refreshing the same mood (pull-to-refresh);
        // a different mood starts empty so the previous one's shelves never show under it.
        _ui.update { state ->
            state.copy(
                moodLoading = true,
                moodParams = params,
                moodShelves = if (state.moodParams == params) state.moodShelves else emptyList(),
            )
        }
        viewModelScope.launch {
            repository.fetchMood(params).fold(
                onSuccess = { shelves -> _ui.update { it.copy(moodShelves = shelves, moodLoading = false) } },
                onFailure = { _ui.update { it.copy(moodLoading = false) } },
            )
        }
    }

    fun setSearchFocused(focused: Boolean) {
        _ui.update { it.copy(searchFocused = focused) }
    }

    fun removeRecentSearch(term: String) {
        val updated = repository.sessionStore.removeRecentSearch(term)
        _ui.update { it.copy(recentSearches = updated) }
    }

    fun clearRecentSearches() {
        repository.sessionStore.clearRecentSearches()
        _ui.update { it.copy(recentSearches = emptyList()) }
    }

    fun updateSearchQuery(query: String) {
        _ui.update { it.copy(searchQuery = query, searchFocused = true) }
        suggestJob?.cancel()
        if (query.isBlank()) {
            _ui.update { it.copy(suggestions = null) }
            return
        }
        suggestJob = viewModelScope.launch {
            delay(250L)
            repository.suggestions(query).onSuccess { sug ->
                _ui.update { it.copy(suggestions = sug) }
            }
        }
    }

    fun onSpokenQuery(text: String) {
        if (_ui.value.currentRoute != AppRoute.Search) {
            navigateTop(AppRoute.Search)
        }
        submitSearch(text)
    }

    fun submitSearch(query: String = _ui.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        suggestJob?.cancel()
        val updatedHistory = repository.sessionStore.addRecentSearch(trimmed)
        _ui.update {
            it.copy(
                searchQuery = trimmed,
                recentSearches = updatedHistory,
                searchFocused = false,
                searchLoading = true,
                suggestions = null,
            )
        }
        viewModelScope.launch {
            repository.searchAll(trimmed).fold(
                onSuccess = { res -> _ui.update { it.copy(searchResults = res, searchLoading = false) } },
                onFailure = { err ->
                    _ui.update { it.copy(searchLoading = false) }
                    showToast(err.localizedMessage ?: "Search failed")
                },
            )
        }
        if (_ui.value.searchScope != "everywhere") {
            _ui.update { it.copy(scopedLoading = true) }
            loadScopedSearch(trimmed)
        }
    }

    fun loadLibrary() {
        _ui.update { it.copy(libraryLoading = true) }
        viewModelScope.launch {
            repository.fetchLibrary().fold(
                onSuccess = { lib ->
                    // One made here that YouTube Music doesn't list yet stays in (#974).
                    val merged = mergeMadePlaylists(lib.playlists, madePlaylists, System.currentTimeMillis())
                    _ui.update { it.copy(library = lib.copy(playlists = merged), libraryLoading = false) }
                },
                onFailure = { _ui.update { it.copy(libraryLoading = false) } },
            )
        }
    }

    /**
     * Make a playlist and show it in the library at once: the reload below can come back
     * without it, as YouTube Music's own list takes a few seconds to have one (#974).
     */
    fun createPlaylist(title: String) {
        val name = title.trim()
        if (name.isEmpty()) {
            showToast("Give the playlist a name first")
            return
        }
        if (!_ui.value.account.signedIn) {
            showToast("Sign in to create playlists")
            return
        }
        viewModelScope.launch {
            repository.createPlaylist(name, emptyList()).fold(
                onSuccess = { id ->
                    val card = FfiCard(
                        title = name,
                        subtitle = "",
                        thumbUrl = null,
                        targetKind = FfiTargetKind.PLAYLIST,
                        targetId = id,
                        explicit = false,
                        isRound = false,
                        songTrack = null,
                    )
                    madePlaylists += card to System.currentTimeMillis()
                    _ui.update { state ->
                        val lib = state.library ?: return@update state
                        state.copy(library = lib.copy(playlists = mergeMadePlaylists(lib.playlists, madePlaylists, System.currentTimeMillis())))
                    }
                    showToast("Playlist created")
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't create the playlist") },
            )
        }
    }

    /** New playlist starting with this song (the Add to playlist sheet's top row). */
    fun createPlaylistWithSong(title: String, videoId: String) {
        val name = title.trim()
        if (name.isEmpty() || !_ui.value.account.signedIn) return
        viewModelScope.launch {
            repository.createPlaylist(name, listOf(videoId)).fold(
                onSuccess = { id ->
                    val card = FfiCard(
                        title = name,
                        subtitle = "",
                        thumbUrl = null,
                        targetKind = FfiTargetKind.PLAYLIST,
                        targetId = id,
                        explicit = false,
                        isRound = false,
                        songTrack = null,
                    )
                    madePlaylists += card to System.currentTimeMillis()
                    _ui.update { state ->
                        val lib = state.library ?: return@update state
                        state.copy(library = lib.copy(playlists = mergeMadePlaylists(lib.playlists, madePlaylists, System.currentTimeMillis())))
                    }
                    showToast("Playlist created")
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't create the playlist") },
            )
        }
    }

    fun setLyricsFont(key: String) {
        repository.sessionStore.setLyricsFont(key)
        _ui.update { it.copy(lyricsFont = key) }
    }

    // ---- parity-pass settings (persist + apply) ----

    fun setAutoplay(on: Boolean) {
        repository.sessionStore.setAutoplay(on)
        _ui.update { it.copy(autoplay = on) }
        player.refreshPrequeueAfterAutoplayChange()
    }

    fun setSmartShuffle(on: Boolean) {
        repository.sessionStore.setSmartShuffle(on)
        _ui.update { it.copy(smartShuffle = on) }
        player.setSmartShuffle(on)
    }

    fun setResumeOnOpen(on: Boolean) {
        repository.sessionStore.setResumeOnOpen(on)
        _ui.update { it.copy(resumeOnOpen = on) }
    }

    fun setPickUpQueue(on: Boolean) {
        repository.sessionStore.setPickUpQueue(on)
        _ui.update { it.copy(pickUpQueue = on) }
    }

    fun setKeepScreenOn(on: Boolean) {
        repository.sessionStore.setKeepScreenOn(on)
        _ui.update { it.copy(keepScreenOn = on) }
    }

    fun setHideExplicit(on: Boolean) {
        repository.sessionStore.setHideExplicit(on)
        _ui.update { it.copy(hideExplicit = on) }
        // Lists already loaded were filtered at fetch time; reload what is on screen.
        loadHome(_ui.value.selectedMoodParams)
        if (_ui.value.currentRoute == AppRoute.Library) loadLibrary()
        _ui.value.collection?.let { loadCollection(it.id, it.isAlbum) }
    }

    fun setShowPodcasts(on: Boolean) {
        repository.sessionStore.setShowPodcasts(on)
        repository.setPodcastsEnabled(on)
        _ui.update { it.copy(showPodcasts = on) }
    }

    fun setShowComments(on: Boolean) {
        repository.sessionStore.setShowComments(on)
        _ui.update { it.copy(showComments = on) }
    }

    fun setRestrictedMode(on: Boolean) {
        repository.sessionStore.setRestrictedMode(on)
        repository.setRestrictedMode(on)
        _ui.update { it.copy(restrictedMode = on) }
    }

    fun setSkipNonMusic(on: Boolean) {
        repository.sessionStore.setSkipNonMusic(on)
        _ui.update { it.copy(skipNonMusic = on) }
    }

    fun setSongsNotVideos(on: Boolean) {
        repository.sessionStore.setSongsNotVideos(on)
        _ui.update { it.copy(songsNotVideos = on) }
    }

    fun setShowMusicVideos(on: Boolean) {
        repository.sessionStore.setShowMusicVideos(on)
        _ui.update { it.copy(showMusicVideos = on) }
    }

    fun setAmbientLight(on: Boolean) {
        repository.sessionStore.setAmbientLight(on)
        _ui.update { it.copy(ambientLight = on) }
    }

    fun setAnimatedCovers(on: Boolean) {
        repository.sessionStore.setAnimatedCovers(on)
        _ui.update { it.copy(animatedCovers = on) }
        if (!on) player.clearCanvasClip()
    }

    fun setNowPlayingCover(key: String) {
        val value = if (key == "record") "record" else "rounded"
        repository.sessionStore.setNowPlayingCover(value)
        _ui.update { it.copy(nowPlayingCover = value) }
        // A spinning disc and an animated canvas clip can't both own the cover.
        if (value == "record") player.clearCanvasClip()
    }

    fun setSpinningSpeedSecs(secs: Int) {
        repository.sessionStore.setSpinningSpeedSecs(secs)
        _ui.update { it.copy(spinningSpeedSecs = repository.sessionStore.getSpinningSpeedSecs()) }
    }

    fun setHideVideosInSearch(on: Boolean) {
        repository.sessionStore.setHideVideosInSearch(on)
        _ui.update { it.copy(hideVideosInSearch = on) }
    }

    fun setShowDislikeButton(on: Boolean) {
        repository.sessionStore.setShowDislikeButton(on)
        _ui.update { it.copy(showDislikeButton = on) }
    }

    fun setRatingIconsInLists(on: Boolean) {
        repository.sessionStore.setRatingIconsInLists(on)
        _ui.update { it.copy(ratingIconsInLists = on) }
    }

    fun setDimDisliked(on: Boolean) {
        repository.sessionStore.setDimDisliked(on)
        _ui.update { it.copy(dimDisliked = on) }
    }

    fun setSkipDisliked(on: Boolean) {
        repository.sessionStore.setSkipDisliked(on)
        _ui.update { it.copy(skipDisliked = on) }
    }

    fun setHoldToRemoveLike(on: Boolean) {
        repository.sessionStore.setHoldToRemoveLike(on)
        _ui.update { it.copy(holdToRemoveLike = on) }
    }

    fun setNormalization(mode: String) {
        repository.sessionStore.setNormalization(mode)
        _ui.update { it.copy(normalization = mode) }
        player.refreshNormalization()
    }

    fun setFadeWhenPausing(on: Boolean) {
        repository.sessionStore.setFadeWhenPausing(on)
        _ui.update { it.copy(fadeWhenPausing = on) }
    }

    private fun syncActiveSoundState() {
        val active = player.currentActiveSound()
        val overrides = repository.sessionStore.getSongSoundOverrides()
        _ui.update {
            it.copy(
                eqEnabled = active.eqEnabled,
                eqPreset = active.eqPreset,
                speedPercent = active.speedPercent,
                keepPitch = active.keepPitch,
                transposeSemitones = active.transposeSemitones,
                reverbPreset = active.reverbPreset,
                rememberedSongSounds = overrides,
            )
        }
    }

    fun setEqEnabled(on: Boolean) {
        player.setEqEnabled(on)
        syncActiveSoundState()
    }

    fun setEqPreset(key: String) {
        player.setEqPreset(key)
        syncActiveSoundState()
    }

    fun setSpeedPercent(percent: Int) {
        player.setSpeedPercent(percent)
        syncActiveSoundState()
    }

    fun setKeepPitch(on: Boolean) {
        player.setKeepPitch(on)
        syncActiveSoundState()
    }

    fun setTransposeSemitones(semitones: Int) {
        player.setTransposeSemitones(semitones)
        syncActiveSoundState()
    }

    fun setReverbPreset(key: String) {
        player.setReverbPreset(key)
        syncActiveSoundState()
    }

    fun refreshHistorySummary() {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                runCatching { ListeningHistoryStore.get(getApplication()).summary() }
                    .getOrDefault(ListeningHistorySummary(0, 0, 0L, 0))
            }
            _ui.update { it.copy(historySummary = summary) }
        }
    }

    fun setKeepListeningHistory(on: Boolean) {
        repository.sessionStore.setKeepHistory(on)
        _ui.update { it.copy(keepListeningHistory = on) }
        player.onKeepHistoryChanged(on)
        refreshHistorySummary()
    }

    fun clearListeningHistory() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ListeningHistoryStore.get(getApplication()).clear()
            }
            _ui.update { it.copy(historySummary = ListeningHistorySummary(0, 0, 0L, 0)) }
            showToast("Listening history cleared")
        }
    }

    fun exportListeningHistory(onDone: (Result<Pair<Int, String>>) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { ListeningHistoryStore.get(getApplication()).exportJsonLines() }
            }
            onDone(res)
        }
    }

    private fun saveAudioSourcesList(next: List<FfiAudioSource>, allowDownloads: Boolean = _ui.value.downloadFromSources) {
        repository.sessionStore.setAudioSources(next)
        repository.setAudioSources(next, allowDownloads)
        _ui.update { it.copy(audioSources = next, downloadFromSources = allowDownloads) }
        player.onAudioSourcesChanged()
    }

    fun setDownloadFromSources(on: Boolean) {
        repository.sessionStore.setDownloadFromSources(on)
        val current = _ui.value.audioSources
        repository.setAudioSources(current, on)
        _ui.update { it.copy(downloadFromSources = on) }
    }

    fun addAudioSource(pastedUrl: String, onResult: (Result<FfiAudioSource>) -> Unit) {
        if (_ui.value.addingAudioSource) return
        _ui.update { it.copy(addingAudioSource = true) }
        viewModelScope.launch {
            val res = repository.checkAudioSource(pastedUrl)
            _ui.update { it.copy(addingAudioSource = false) }
            res.fold(
                onSuccess = { src ->
                    val existing = _ui.value.audioSources
                    if (existing.any { it.url == src.url }) {
                        onResult(Result.failure(IllegalStateException("That audio source is already added")))
                        return@fold
                    }
                    saveAudioSourcesList(existing + src)
                    showToast("Added ${src.name}")
                    onResult(Result.success(src))
                },
                onFailure = { err -> onResult(Result.failure(err)) },
            )
        }
    }

    fun toggleAudioSourceEnabled(index: Int) {
        val current = _ui.value.audioSources.toMutableList()
        val item = current.getOrNull(index) ?: return
        current[index] = item.copy(enabled = !item.enabled)
        saveAudioSourcesList(current)
    }

    fun toggleAudioSourceDownloads(index: Int) {
        val current = _ui.value.audioSources.toMutableList()
        val item = current.getOrNull(index) ?: return
        current[index] = item.copy(allowDownloads = !item.allowDownloads)
        saveAudioSourcesList(current)
    }

    fun moveAudioSource(index: Int, delta: Int) {
        val target = index + delta
        val current = _ui.value.audioSources.toMutableList()
        if (index !in current.indices || target !in current.indices) return
        val item = current.removeAt(index)
        current.add(target, item)
        saveAudioSourcesList(current)
    }

    fun removeAudioSource(index: Int) {
        val current = _ui.value.audioSources.toMutableList()
        if (index !in current.indices) return
        val previous = current.toList()
        val removed = current.removeAt(index)
        saveAudioSourcesList(current)
        showToast("Removed ${removed.name}", actionLabel = "Undo") {
            saveAudioSourcesList(previous)
        }
    }

    fun setRememberSoundForCurrentTrack(remember: Boolean) {
        player.setRememberSoundForCurrentTrack(remember)
        syncActiveSoundState()
        showToast(if (remember) "Remembered sound settings for this song" else "Using global sound settings")
    }

    fun forgetSongSound(videoId: String) {
        player.forgetSongSound(videoId)
        syncActiveSoundState()
        showToast("Forgot per-song sound settings")
    }

    fun forgetAllSongSounds() {
        player.forgetAllSongSounds()
        syncActiveSoundState()
        showToast("Cleared remembered song sound settings")
    }

    fun toggleHideSong(track: FfiTrack) {
        val wasHidden = track.id in repository.sessionStore.getHiddenSongs()
        val nextHidden = !wasHidden
        repository.sessionStore.setSongHidden(track.id, nextHidden)
        _ui.update { it.copy(hiddenSongs = repository.sessionStore.getHiddenSongs()) }
        showToast(if (nextHidden) "Hidden from playback" else "Shown in playback again")
        if (nextHidden && player.state.value.currentTrack?.id == track.id) {
            player.skipNext()
        }
    }

    fun unhideAllSongs() {
        val previous = _ui.value.hiddenSongs
        if (previous.isEmpty()) return
        repository.sessionStore.clearHiddenSongs()
        _ui.update { it.copy(hiddenSongs = emptySet()) }
        showToast("Unhid all songs", actionLabel = "Undo") {
            previous.forEach { id -> repository.sessionStore.setSongHidden(id, true) }
            _ui.update { it.copy(hiddenSongs = previous) }
        }
    }

    fun setLyricsRomanization(on: Boolean) {
        repository.sessionStore.setLyricsRomanization(on)
        _ui.update { it.copy(lyricsRomanization = on) }
        player.refreshLyricsExtrasForCurrentTrack()
    }

    fun setLyricsRomanizedOnly(on: Boolean) {
        repository.sessionStore.setLyricsRomanizedOnly(on)
        _ui.update { it.copy(lyricsRomanizedOnly = on) }
    }

    fun setLyricsTranslation(on: Boolean) {
        repository.sessionStore.setLyricsTranslation(on)
        _ui.update { it.copy(lyricsTranslation = on) }
        player.refreshLyricsExtrasForCurrentTrack()
    }

    fun setLyricsTargetLanguage(code: String) {
        repository.sessionStore.setLyricsTargetLanguage(code)
        _ui.update { it.copy(lyricsTargetLanguage = code) }
        player.refreshLyricsExtrasForCurrentTrack()
    }

    fun setLyricsFallbackLanguage(code: String?) {
        repository.sessionStore.setLyricsFallbackLanguage(code)
        _ui.update { it.copy(lyricsFallbackLanguage = code?.trim()?.takeIf { v -> v.isNotEmpty() }) }
        player.refreshLyricsExtrasForCurrentTrack()
    }

    fun toggleLyricsSkipLanguage(code: String) {
        val base = com.ytmrs.android.auth.SessionStore.normalizeLangBase(code) ?: return
        val updated = repository.sessionStore.getLyricsSkipLanguages().toMutableSet()
        if (!updated.add(base)) updated.remove(base)
        repository.sessionStore.setLyricsSkipLanguages(updated)
        _ui.update { it.copy(lyricsSkipLanguages = repository.sessionStore.getLyricsSkipLanguages()) }
        player.refreshLyricsExtrasForCurrentTrack()
    }

    fun setLyricsOffsets(globalMs: Int, wordMs: Int, lineMs: Int) {
        repository.sessionStore.setLyricsOffsets(globalMs, wordMs, lineMs)
        _ui.update { it.copy(lyricsOffsetMs = globalMs, lyricsWordTrimMs = wordMs, lyricsLineTrimMs = lineMs) }
    }

    fun setLyricsTextSizePercent(percent: Int) {
        repository.sessionStore.setLyricsTextSizePercent(percent)
        _ui.update { it.copy(lyricsTextSizePercent = percent) }
    }

    fun setLyricsLineWeight(weight: String) {
        repository.sessionStore.setLyricsLineWeight(weight)
        _ui.update { it.copy(lyricsLineWeight = weight) }
    }

    fun setLyricsTranslationSizePercent(percent: Int) {
        repository.sessionStore.setLyricsTranslationSizePercent(percent)
        _ui.update { it.copy(lyricsTranslationSizePercent = percent) }
    }

    fun setNetEaseLyrics(on: Boolean) {
        repository.sessionStore.setNetEaseLyrics(on)
        repository.setNetEaseLyrics(on)
        _ui.update { it.copy(neteaseLyrics = on) }
    }

    fun setLyricsProviderEnabled(providerKey: String, enabled: Boolean) {
        val disabled = _ui.value.lyricsDisabledProviders.toMutableSet()
        if (enabled) disabled.remove(providerKey) else disabled.add(providerKey)
        repository.sessionStore.setLyricsDisabledProviders(disabled)
        _ui.update { it.copy(lyricsDisabledProviders = disabled) }
    }

    fun setAccentOverride(key: String) {
        repository.sessionStore.setAccentOverride(key)
        _ui.update { it.copy(accentOverride = key) }
    }

    fun setAppFont(key: String) {
        repository.sessionStore.setAppFont(key)
        _ui.update { it.copy(appFont = key) }
    }

    fun setStartPage(page: String) {
        repository.sessionStore.setStartPage(page)
        _ui.update { it.copy(startPage = page) }
    }

    fun hideHomeSection(title: String) {
        val hidden = _ui.value.hiddenHomeSections + title
        repository.sessionStore.setHiddenHomeSections(hidden)
        _ui.update { it.copy(hiddenHomeSections = hidden) }
        showToast("Hidden \u201C$title\u201D on Home", actionLabel = "Undo") {
            showHomeSection(title)
        }
    }

    fun showHomeSection(title: String) {
        val hidden = _ui.value.hiddenHomeSections - title
        repository.sessionStore.setHiddenHomeSections(hidden)
        _ui.update { it.copy(hiddenHomeSections = hidden) }
    }

    fun setYoutubeLinks(on: Boolean) {
        repository.sessionStore.setYoutubeLinks(on)
        _ui.update { it.copy(youtubeLinks = on) }
    }

    fun setProxy(mode: String, url: String) {
        repository.sessionStore.setProxyMode(mode)
        repository.sessionStore.setProxyUrl(url)
        _ui.update { it.copy(proxyMode = mode, proxyUrl = url) }
        showToast("Proxy applies on restart")
    }

    fun setListenBrainzToken(token: String) {
        repository.sessionStore.setListenBrainzToken(token)
        _ui.update { it.copy(listenBrainzToken = token) }
    }

    fun setPremiumOverride(on: Boolean) {
        repository.setPremiumOverride(on)
        player.clearStreamCaches()
        _ui.update { it.copy(premiumOverride = on) }
    }

    /** Act as another of the account's channels (Settings › Channel, desktop). */
    fun switchChannel(pageId: String?, name: String) {
        viewModelScope.launch {
            repository.switchChannel(pageId).fold(
                onSuccess = {
                    repository.sessionStore.setChannelPageId(pageId)
                    _ui.update {
                        it.copy(
                            currentChannelPageId = pageId,
                            library = null,
                            artist = null,
                            collection = null,
                        )
                    }
                    showToast("Acting as $name")
                    loadHome(_ui.value.selectedMoodParams)
                    if (_ui.value.currentRoute == AppRoute.Library) loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't switch channel") },
            )
        }
    }

    /**
     * Import a playlist file (this app's CSV/JSON export, or a plain title/artist CSV):
     * rows with a video id are taken as-is, the rest are matched by search (desktop
     * transfer matching, duration-checked). Creates the playlist and adds what matched.
     */
    fun importPlaylistText(nameHint: String, text: String) {
        if (!_ui.value.account.signedIn) {
            showToast("Sign in to import playlists")
            return
        }
        viewModelScope.launch {
            val rows = parsePlaylistImport(text)
            if (rows.isEmpty()) {
                showToast("No songs found in that file")
                return@launch
            }
            showToast("Importing ${rows.size} songs…")
            val ids = mutableListOf<String>()
            for (row in rows) {
                val direct = row.videoId?.takeIf { it.length == 11 }
                if (direct != null) {
                    ids += direct
                    continue
                }
                val query = listOf(row.title, row.artists).filter { it.isNotBlank() }.joinToString(" ")
                if (query.isBlank()) continue
                val songs = repository.searchAll(query).getOrNull()?.songs.orEmpty()
                val match = songs.firstOrNull { song ->
                    row.durationSecs == null || song.durationSecs == null ||
                        kotlin.math.abs(song.durationSecs!!.toInt() - row.durationSecs) <= 5
                } ?: songs.firstOrNull()
                if (match != null) ids += match.id
            }
            if (ids.isEmpty()) {
                showToast("No songs matched")
                return@launch
            }
            val title = nameHint.substringBeforeLast('.').ifBlank { "Imported playlist" }
            repository.createPlaylist(title, ids).fold(
                onSuccess = {
                    showToast("Imported ${ids.size} songs")
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Import failed") },
            )
        }
    }

    fun setDownloadsOnMobileData(on: Boolean) {
        repository.sessionStore.setDownloadsOnMobileData(on)
        _ui.update { it.copy(downloadsOnMobileData = on) }
    }

    // ---- in-app updates ----

    /** Check GitHub for a newer release and download it (desktop behavior). */
    fun checkForUpdate() = updater.check()

    /** Install the downloaded update; Android asks for confirmation. */
    fun installUpdate() = updater.install()

    fun setAutoUpdate(on: Boolean) {
        repository.sessionStore.setAutoUpdate(on)
        _ui.update { it.copy(autoUpdate = on) }
        if (on) updater.check()
    }

    // ---- library extras: podcasts & uploads ----

    fun loadPodcasts() {
        if (_ui.value.podcastsLoading) return
        _ui.update { it.copy(podcastsLoading = true) }
        viewModelScope.launch {
            repository.fetchPodcasts().fold(
                onSuccess = { podcasts -> _ui.update { it.copy(podcasts = podcasts, podcastsLoading = false) } },
                onFailure = { _ui.update { it.copy(podcastsLoading = false) } },
            )
        }
    }

    fun loadUploads() {
        if (_ui.value.uploadsLoading) return
        _ui.update { it.copy(uploadsLoading = true) }
        viewModelScope.launch {
            repository.fetchUploads().fold(
                onSuccess = { uploads -> _ui.update { it.copy(uploads = uploads, uploadsLoading = false) } },
                onFailure = { err ->
                    _ui.update { it.copy(uploadsLoading = false) }
                    showToast(err.localizedMessage ?: "Couldn't load your uploads")
                },
            )
        }
    }

    fun deleteUpload(track: FfiTrack) {
        viewModelScope.launch {
            val entity = repository.fetchUploadEntityFor(track.id).getOrNull()
            if (entity == null) {
                showToast("Couldn't find that upload's delete target")
                return@launch
            }
            repository.deleteUpload(entity).fold(
                onSuccess = {
                    _ui.update { it.copy(uploads = it.uploads.filter { u -> u.id != track.id }) }
                    showToast("Upload deleted")
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't delete that upload") },
            )
        }
    }

    /** Copy a picked audio file to a readable path and upload it (Library › Uploads). */
    fun uploadTrackFile(path: String) {
        viewModelScope.launch {
            showToast("Uploading\u2026")
            repository.uploadTrack(path).fold(
                onSuccess = {
                    showToast("Upload complete")
                    loadUploads()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Upload failed") },
            )
        }
    }

    // ---- artist page actions ----

    fun toggleSubscribe(artist: FfiArtistPage) {
        val on = !artist.subscribed
        _ui.update { it.copy(artist = artist.copy(subscribed = on)) }
        viewModelScope.launch {
            repository.setArtistSubscribed(artist.id, on).fold(
                onSuccess = { showToast(if (on) "Subscribed to ${artist.name}" else "Unsubscribed from ${artist.name}") },
                onFailure = { err ->
                    _ui.update { it.copy(artist = artist) }
                    showToast(err.localizedMessage ?: "Couldn't change subscription")
                },
            )
        }
    }

    fun loadMoreReleases(artist: FfiArtistPage, shelfIndex: Int, source: FfiReleaseSource) {
        if (_ui.value.releasesLoadingShelf >= 0) return
        _ui.update { it.copy(releasesLoadingShelf = shelfIndex) }
        viewModelScope.launch {
            repository.fetchArtistReleasesPage(source, artist.id, artist.name).fold(
                onSuccess = { page ->
                    _ui.update { state ->
                        val prev = state.releaseOverrides[shelfIndex]
                        state.copy(
                            releasesLoadingShelf = -1,
                            releaseOverrides = state.releaseOverrides + (shelfIndex to ReleaseOverride(
                                cards = (prev?.cards.orEmpty() + page.cards).distinctBy { it.targetId },
                                nextSource = page.nextSource,
                            )),
                        )
                    }
                },
                onFailure = { err ->
                    _ui.update { it.copy(releasesLoadingShelf = -1) }
                    showToast(err.localizedMessage ?: "Couldn't load more releases")
                },
            )
        }
    }

    // ---- collection save state ----

    /** Saved to the library: the core's last word, or membership in a loaded library. */
    fun collectionSaved(col: FfiCollection): Boolean {
        if (col.saved) return true
        val lib = _ui.value.library ?: return false
        val ids = (lib.albums + lib.playlists).map { it.targetId }.toSet()
        return col.id in ids || col.saveId?.let { it in ids } == true
    }

    fun toggleCollectionSaved(col: FfiCollection) {
        val playlistId = col.saveId ?: col.id
        val save = !collectionSaved(col)
        viewModelScope.launch {
            repository.saveCollectionToLibrary(playlistId, save).fold(
                onSuccess = {
                    if (save) {
                        showToast("Saved to your library")
                    } else {
                        showToast("Removed from your library", actionLabel = "Undo") {
                            toggleCollectionSaved(col.copy(saved = false))
                        }
                    }
                    _ui.update { it.copy(collection = it.collection?.copy(saved = save)) }
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't change your library") },
            )
        }
    }

    // ---- search scopes & sections ----

    fun setSearchScope(scope: String) {
        _ui.update { it.copy(searchScope = scope, scopedResults = null, scopedLoading = scope != "everywhere") }
        if (scope != "everywhere") loadScopedSearch()
    }

    private fun loadScopedSearch(query: String = _ui.value.searchQuery) {
        val scope = _ui.value.searchScope
        if (scope == "everywhere" || query.isBlank()) {
            _ui.update { it.copy(scopedLoading = false, scopedResults = null) }
            return
        }
        viewModelScope.launch {
            repository.searchInScope(query, scope).fold(
                onSuccess = { results ->
                    if (_ui.value.searchQuery == query && _ui.value.searchScope == scope) {
                        _ui.update { it.copy(scopedResults = results, scopedLoading = false) }
                    }
                },
                onFailure = {
                    if (_ui.value.searchQuery == query) _ui.update { it.copy(scopedLoading = false) }
                },
            )
        }
    }

    fun openSearchSection(query: String, kind: String) {
        pushRoute(AppRoute.SearchSection(query, kind))
    }

    fun loadSearchSection(query: String, kind: String) {
        _ui.update { it.copy(sectionLoading = true, sectionTracks = emptyList(), sectionCards = emptyList(), sectionContinuation = null) }
        viewModelScope.launch {
            val result: Result<FfiSearchPage> = when (kind) {
                "songs" -> repository.searchTracksPage(query, videos = false)
                "videos" -> repository.searchTracksPage(query, videos = true)
                else -> repository.searchCardsAll(query, kind).map { FfiSearchPage(tracks = emptyList(), cards = it, continuation = null) }
            }
            result.fold(
                onSuccess = { page ->
                    _ui.update {
                        it.copy(
                            sectionLoading = false,
                            sectionTracks = page.tracks,
                            sectionCards = page.cards,
                            sectionContinuation = page.continuation,
                        )
                    }
                },
                onFailure = { err ->
                    _ui.update { it.copy(sectionLoading = false) }
                    showToast(err.localizedMessage ?: "Couldn't load that section")
                },
            )
        }
    }

    fun loadMoreSearchSection() {
        val token = _ui.value.sectionContinuation ?: return
        if (_ui.value.sectionLoadingMore) return
        _ui.update { it.copy(sectionLoadingMore = true) }
        viewModelScope.launch {
            repository.searchMore(token).fold(
                onSuccess = { page ->
                    _ui.update {
                        it.copy(
                            sectionLoadingMore = false,
                            sectionTracks = it.sectionTracks + page.tracks,
                            sectionContinuation = page.continuation,
                        )
                    }
                },
                onFailure = { err ->
                    _ui.update { it.copy(sectionLoadingMore = false) }
                    showToast(err.localizedMessage ?: "Couldn't load more")
                },
            )
        }
    }

    // ---- related & comments ----

    fun loadRelated(videoId: String) {
        if (_ui.value.relatedForId == videoId && _ui.value.relatedShelves.isNotEmpty()) return
        _ui.update { it.copy(relatedForId = videoId, relatedLoading = true, relatedShelves = emptyList()) }
        viewModelScope.launch {
            repository.fetchRelated(videoId).fold(
                onSuccess = { shelves ->
                    if (_ui.value.relatedForId == videoId) {
                        _ui.update { it.copy(relatedShelves = shelves, relatedLoading = false) }
                    }
                },
                onFailure = {
                    if (_ui.value.relatedForId == videoId) _ui.update { it.copy(relatedLoading = false) }
                },
            )
        }
    }

    fun loadComments(videoId: String) {
        if (_ui.value.commentsForId == videoId && _ui.value.commentsLoaded) return
        _ui.update {
            it.copy(
                commentsForId = videoId, commentsLoading = true, commentsLoaded = false,
                commentsOff = false, commentsError = null, commentsItems = emptyList(),
                commentsNextToken = null, commentsCreateParams = null,
            )
        }
        viewModelScope.launch {
            repository.fetchComments(videoId).fold(
                onSuccess = { json ->
                    if (_ui.value.commentsForId != videoId) return@fold
                    if (json == null) {
                        _ui.update { it.copy(commentsLoading = false, commentsLoaded = true, commentsError = "Couldn't load comments") }
                        return@fold
                    }
                    val page = com.ytmrs.android.ui.components.parseCommentsPage(json)
                    _ui.update {
                        it.copy(
                            commentsLoading = false, commentsLoaded = true, commentsOff = page.off,
                            commentsItems = page.items, commentsNextToken = page.nextToken,
                            commentsCreateParams = page.createParams,
                        )
                    }
                },
                onFailure = { err ->
                    if (_ui.value.commentsForId == videoId) {
                        _ui.update { it.copy(commentsLoading = false, commentsLoaded = true, commentsError = err.localizedMessage) }
                    }
                },
            )
        }
    }

    fun refreshComments(videoId: String) {
        _ui.update { it.copy(commentsLoaded = false, commentsForId = null) }
        loadComments(videoId)
    }

    fun loadMoreComments() {
        val token = _ui.value.commentsNextToken ?: return
        if (_ui.value.commentsLoading) return
        val videoId = _ui.value.commentsForId ?: return
        _ui.update { it.copy(commentsLoading = true) }
        viewModelScope.launch {
            repository.fetchCommentsPage(token).fold(
                onSuccess = { json ->
                    if (_ui.value.commentsForId != videoId || json == null) {
                        _ui.update { it.copy(commentsLoading = false) }
                        return@fold
                    }
                    val page = com.ytmrs.android.ui.components.parseCommentsPage(json)
                    _ui.update {
                        it.copy(
                            commentsLoading = false,
                            commentsItems = it.commentsItems + page.items,
                            commentsNextToken = page.nextToken,
                        )
                    }
                },
                onFailure = { _ui.update { it.copy(commentsLoading = false) } },
            )
        }
    }

    // ---- playlist suite (track menu + collection page) ----

    /** Remove this entry from the playlist it was opened from, then reload that page. */
    fun removeFromPlaylistAction(playlistId: String, track: FfiTrack, setId: String?) {
        viewModelScope.launch {
            repository.removeFromPlaylist(playlistId, listOf(track.id), listOf(setId)).fold(
                onSuccess = {
                    showToast("Removed from this playlist", actionLabel = "Undo") {
                        viewModelScope.launch {
                            repository.addToPlaylist(playlistId, listOf(track.id), "force").fold(
                                onSuccess = {
                                    showToast("Added back to playlist")
                                    _ui.value.collection?.let { if (it.id == playlistId) loadCollection(it.id, it.isAlbum) }
                                    loadLibrary()
                                },
                                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't undo removal") },
                            )
                        }
                    }
                    _ui.value.collection?.let { if (it.id == playlistId) loadCollection(it.id, it.isAlbum) }
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't remove that song") },
            )
        }
    }

    /** Move an entry to just before `beforeSetId` (or to the end), then reload. */
    fun moveTrackInPlaylist(playlistId: String, setId: String, beforeSetId: String?) {
        viewModelScope.launch {
            repository.moveInPlaylist(playlistId, setId, beforeSetId).fold(
                onSuccess = {
                    _ui.value.collection?.let { if (it.id == playlistId) loadCollection(it.id, it.isAlbum) }
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't move that song") },
            )
        }
    }

    fun saveSongToggle(track: FfiTrack, save: Boolean, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.saveSongToLibrary(track.id, save).fold(
                onSuccess = {
                    if (save) {
                        showToast("Saved to your library")
                    } else {
                        showToast("Removed from your library", actionLabel = "Undo") {
                            saveSongToggle(track, true, onDone)
                        }
                    }
                    onDone(save)
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't change your library") },
            )
        }
    }

    fun setSpeedDial(kind: String, id: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.setSpeedDialPinned(kind, id, pinned).fold(
                onSuccess = { showToast(if (pinned) "Pinned to Speed dial" else "Removed from Speed dial") },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't change Speed dial") },
            )
        }
    }

    fun editPlaylist(id: String, title: String, description: String, privacy: String?) {
        viewModelScope.launch {
            repository.editPlaylist(id, title, description, privacy).fold(
                onSuccess = {
                    showToast("Playlist updated")
                    _ui.value.collection?.let { if (it.id == id) loadCollection(it.id, it.isAlbum) }
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't update the playlist") },
            )
        }
    }

    fun setPlaylistCover(id: String, jpeg: ByteArray) {
        viewModelScope.launch {
            repository.setPlaylistCover(id, jpeg).fold(
                onSuccess = {
                    showToast("Cover updated")
                    _ui.value.collection?.let { if (it.id == id) loadCollection(it.id, it.isAlbum) }
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't change the picture") },
            )
        }
    }

    fun removePlaylistCover(id: String) {
        viewModelScope.launch {
            repository.removePlaylistCover(id).fold(
                onSuccess = {
                    showToast("Cover removed")
                    _ui.value.collection?.let { if (it.id == id) loadCollection(it.id, it.isAlbum) }
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't remove the picture") },
            )
        }
    }

    fun sortPlaylist(id: String, actionsJson: String, name: String) {
        viewModelScope.launch {
            repository.sortPlaylist(id, actionsJson).fold(
                onSuccess = {
                    showToast("Sorted by $name")
                    _ui.value.collection?.let { if (it.id == id) loadCollection(it.id, it.isAlbum) }
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't sort the playlist") },
            )
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            repository.deletePlaylist(id).fold(
                onSuccess = {
                    showToast("Playlist deleted")
                    madePlaylists.removeAll { it.first.targetId == id }
                    loadLibrary()
                    popBackRoute()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't delete the playlist") },
            )
        }
    }

    private fun popBackRoute() {
        if (_ui.value.routeStack.size > 1) {
            _ui.update { it.copy(routeStack = it.routeStack.dropLast(1)) }
        }
    }

    fun setCollaboration(playlistId: String, on: Boolean? = null, allow: Boolean? = null) {
        viewModelScope.launch {
            val result = when {
                on != null -> repository.setCollaborationOn(playlistId, on)
                allow != null -> repository.setCollaborationAllow(playlistId, allow)
                else -> return@launch
            }
            result.fold(
                onSuccess = { showToast("Collaboration updated") },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't update collaboration") },
            )
        }
    }

    /** Load a comment thread's replies page onto its parent comment. */
    fun loadCommentReplies(parentId: String, token: String) {
        viewModelScope.launch {
            repository.fetchCommentsPage(token).fold(
                onSuccess = { json ->
                    if (json == null) return@fold
                    val page = com.ytmrs.android.ui.components.parseCommentsPage(json)
                    _ui.update { state ->
                        state.copy(commentsItems = state.commentsItems.map { node ->
                            if (node.id == parentId) node.copy(replies = node.replies + page.items, repliesToken = page.nextToken) else node
                        })
                    }
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't load replies") },
            )
        }
    }

    fun actOnComment(endpoint: String, bodyJson: String, thenReloadVideoId: String? = null) {
        viewModelScope.launch {
            repository.commentAction(endpoint, bodyJson).fold(
                onSuccess = {
                    if (thenReloadVideoId != null) {
                        _ui.update { it.copy(commentsLoaded = false) }
                        loadComments(thenReloadVideoId)
                    }
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "That didn't go through") },
            )
        }
    }

    /** An unlinked album credit was tapped: resolve it from the song's own credits (#944). */
    fun resolveArtistCredit(videoId: String, name: String) {
        viewModelScope.launch {
            repository.resolveSongArtist(videoId, name).fold(
                onSuccess = { id ->
                    if (id != null) pushRoute(AppRoute.Artist(id, name))
                    else showToast("No artist page for $name")
                },
                onFailure = { showToast("Couldn't look up $name") },
            )
        }
    }

    private fun loadCollection(id: String, isAlbum: Boolean) {
        // Keep the tracks on screen when refreshing the same collection (pull-to-refresh);
        // a different one starts empty so its loading state shows instead of the old list.
        _ui.update { state ->
            val current = state.collection
            val same = current != null && current.id == id && current.isAlbum == isAlbum
            state.copy(
                collectionLoading = true,
                collection = if (same) current else null,
                playlistSuggestions = if (same) state.playlistSuggestions else emptyList(),
                playlistSuggestionsNextToken = if (same) state.playlistSuggestionsNextToken else null,
                playlistSuggestionsLoading = false,
            )
        }
        viewModelScope.launch {
            repository.fetchCollection(id, isAlbum).fold(
                onSuccess = { col ->
                    _ui.update { it.copy(collection = col, collectionLoading = false) }
                    val token = col.suggestionsToken
                    if (col.owned && !col.isAlbum && !token.isNullOrBlank()) {
                        loadPlaylistSuggestions(token, refresh = false)
                    }
                },
                onFailure = { err ->
                    _ui.update { it.copy(collectionLoading = false) }
                    showToast(err.localizedMessage ?: "Failed to load collection")
                },
            )
        }
    }

    private fun loadPlaylistSuggestions(token: String, refresh: Boolean) {
        _ui.update { it.copy(playlistSuggestionsLoading = true) }
        viewModelScope.launch {
            repository.fetchPlaylistSuggestions(token, refresh).fold(
                onSuccess = { res ->
                    _ui.update {
                        it.copy(
                            playlistSuggestions = res.tracks,
                            playlistSuggestionsNextToken = res.nextToken,
                            playlistSuggestionsLoading = false,
                        )
                    }
                },
                onFailure = {
                    _ui.update { it.copy(playlistSuggestionsLoading = false) }
                },
            )
        }
    }

    fun refreshPlaylistSuggestions() {
        val token = _ui.value.playlistSuggestionsNextToken
            ?: _ui.value.collection?.suggestionsToken
            ?: return
        loadPlaylistSuggestions(token, refresh = true)
    }

    fun addSuggestedToPlaylist(playlistId: String, track: FfiTrack) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, listOf(track.id), "skip").fold(
                onSuccess = {
                    _ui.update {
                        it.copy(playlistSuggestions = it.playlistSuggestions.filterNot { t -> t.id == track.id })
                    }
                    showToast("Added to playlist")
                    loadCollection(playlistId, isAlbum = false)
                    loadLibrary()
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Couldn't add song") },
            )
        }
    }

    private fun loadArtist(id: String) {
        // Keep the page on screen when refreshing the same artist (pull-to-refresh);
        // a different one starts empty so its loading state shows instead of the old page.
        _ui.update { state ->
            val same = state.artist?.id == id
            state.copy(artistLoading = true, artist = if (same) state.artist else null)
        }
        viewModelScope.launch {
            repository.fetchArtist(id).fold(
                onSuccess = { page -> _ui.update { it.copy(artist = page, artistLoading = false) } },
                onFailure = { err ->
                    _ui.update { it.copy(artistLoading = false) }
                    showToast(err.localizedMessage ?: "Failed to load artist")
                },
            )
        }
    }

    /** Phone/tablet only: tapping a song starts it in the full-screen player. TV
     *  passes no flag (its D-pad flow stays on the shelf), so the default is closed. */
    fun playTracksAndOpenNowPlaying(tracks: List<FfiTrack>, index: Int) {
        if (tracks.isEmpty()) return
        player.playTracks(tracks, index.coerceIn(0, tracks.lastIndex))
        setNowPlayingOpen(true)
    }

    fun openCard(card: FfiCard, openNowPlaying: Boolean = false) {
        when (card.targetKind) {
            FfiTargetKind.SONG -> {
                val track = card.songTrack ?: FfiTrack(
                    id = card.targetId,
                    title = card.title,
                    artists = card.subtitle,
                    artistsDetail = emptyList(),
                    artistId = null,
                    album = null,
                    albumId = null,
                    durationSecs = null,
                    thumbUrl = card.thumbUrl,
                    explicit = card.explicit,
                    liked = false,
                    hasVideo = false,
                    musicVideo = false,
                    standsFor = null,
                )
                player.playTracks(listOf(track), 0)
                if (openNowPlaying) setNowPlayingOpen(true)
            }
            FfiTargetKind.ALBUM -> pushRoute(AppRoute.Collection(card.targetId, isAlbum = true, title = card.title))
            FfiTargetKind.PLAYLIST -> pushRoute(AppRoute.Collection(card.targetId, isAlbum = false, title = card.title))
            FfiTargetKind.ARTIST -> pushRoute(AppRoute.Artist(card.targetId, name = card.title))
            FfiTargetKind.MOOD -> pushRoute(AppRoute.Mood(title = card.title, params = card.targetId))
            FfiTargetKind.SEARCH -> {
                navigateTop(AppRoute.Search)
                submitSearch(card.targetId)
            }
        }
    }

    fun startRadio(track: FfiTrack) {
        showToast("Starting radio from ${track.title}...")
        viewModelScope.launch {
            repository.fetchRadio(track.id).fold(
                onSuccess = { radio ->
                    val list = if (radio.any { it.id == track.id }) radio else listOf(track) + radio
                    player.playTracks(list, 0)
                },
                onFailure = { err -> showToast(err.localizedMessage ?: "Radio failed") },
            )
        }
    }

    fun onSignedInCookie(cookie: String) {
        viewModelScope.launch {
            repository.signIn(cookie).fold(
                onSuccess = { acc ->
                    _ui.update { it.copy(account = acc) }
                    showToast("Signed in as ${acc.name}")
                    loadHome(null)
                    if (_ui.value.currentRoute == AppRoute.Library) loadLibrary()
                },
                onFailure = { err ->
                    showToast(err.localizedMessage ?: "Sign-in failed")
                },
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutAccount()
            _ui.update {
                it.copy(
                    account = FfiAccountInfo(name = "", avatarUrl = null, signedIn = false),
                    library = null,
                    podcasts = emptyList(),
                    uploads = emptyList(),
                    scopedResults = null,
                    artist = null,
                )
            }
            showToast("Signed out")
            loadHome(null)
        }
    }

    fun setHighContrastCarMode(enabled: Boolean) {
        repository.sessionStore.setHighContrastCar(enabled)
        _ui.update { it.copy(highContrastCarMode = enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        repository.sessionStore.setReduceMotion(enabled)
        _ui.update { it.copy(reduceMotion = enabled) }
    }

    fun setVideoQuality(height: Int) {
        player.setVideoQuality(height)
    }

    fun setVoiceSearchLanguage(languageTag: String?) {
        val normalized = languageTag?.trim()?.takeIf { it.isNotEmpty() }
        repository.sessionStore.setVoiceSearchLanguage(normalized)
        _ui.update { it.copy(voiceSearchLanguage = normalized) }
    }

    fun setOnDeviceVoiceSearch(enabled: Boolean) {
        repository.sessionStore.setOnDeviceVoiceSearch(enabled)
        _ui.update { it.copy(onDeviceVoiceSearch = enabled) }
    }

    fun deleteVoiceModels() {
        cancelVoiceQuery()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { voiceStore.deleteAll() }
            repository.releaseVoiceModels()
            refreshVoiceModelsBytes()
        }
    }

    fun confirmVoiceDownload() {
        voiceConfirm?.complete(true)
    }

    fun stopVoiceListening() {
        voiceStopRequested = true
    }

    fun cancelVoiceQuery() {
        voiceGeneration++
        voiceConfirm?.complete(false)
        voiceConfirm = null
        voiceJob?.cancel()
        voiceJob = null
        _ui.update { it.copy(voiceQuery = VoiceQueryState.Hidden) }
    }

    private fun refreshVoiceModelsBytes() {
        _ui.update { it.copy(voiceModelsBytes = voiceStore.installedBytes()) }
    }

    private suspend fun ensureVoiceFiles(
        generation: Int,
        target: VoiceDownloadTarget,
        files: List<VoiceModelFile>,
    ): Boolean {
        if (files.isEmpty()) return true
        val total = files.sumOf { it.compressedBytes }
        var first = true
        while (true) {
            val decision = CompletableDeferred<Boolean>()
            voiceConfirm = decision
            if (first && generation == voiceGeneration) {
                _ui.update {
                    it.copy(voiceQuery = VoiceQueryState.Download(target, totalBytes = total))
                }
            }
            if (!decision.await() || generation != voiceGeneration) return false
            first = false
            _ui.update { state ->
                if (generation == voiceGeneration) {
                    state.copy(voiceQuery = VoiceQueryState.Download(target, totalBytes = total, downloadedBytes = 0))
                } else {
                    state
                }
            }
            val result = voiceStore.ensure(files) { done, _ ->
                if (generation == voiceGeneration) {
                    _ui.update { state ->
                        if (state.voiceQuery is VoiceQueryState.Download) {
                            state.copy(
                                voiceQuery = VoiceQueryState.Download(
                                    target = target,
                                    totalBytes = total,
                                    downloadedBytes = done,
                                ),
                            )
                        } else {
                            state
                        }
                    }
                }
            }
            if (result.isSuccess) {
                refreshVoiceModelsBytes()
                return true
            }
            if (generation != voiceGeneration) return false
            _ui.update { state ->
                if (generation == voiceGeneration) {
                    state.copy(
                        voiceQuery = VoiceQueryState.Download(
                            target = target,
                            totalBytes = total,
                            downloadedBytes = total,
                            failed = true,
                        ),
                    )
                } else {
                    state
                }
            }
        }
    }

    /** Listens, detects the language when none is pinned, and searches for what was said. */
    fun startVoiceSearch() {
        if (voiceJob?.isActive == true) return
        dismissRecognize()
        val generation = ++voiceGeneration
        voiceStopRequested = false
        voiceJob = viewModelScope.launch {
            var pausedTrackId: String? = null
            fun resumePlayback() {
                val id = pausedTrackId ?: return
                pausedTrackId = null
                if (player.state.value.currentTrack?.id == id) {
                    player.play()
                }
            }
            fun updateState(transform: (VoiceQueryState) -> VoiceQueryState) {
                if (generation == voiceGeneration) {
                    _ui.update { it.copy(voiceQuery = transform(it.voiceQuery)) }
                }
            }
            try {
                val pinned = voiceSpecForPreset(_ui.value.voiceSearchLanguage)
                if (pinned != null) {
                    val missing = missingFilesForPinnedLanguage(pinned) { id -> voiceStore.isInstalled(id) }
                    if (missing.isNotEmpty() && !ensureVoiceFiles(
                            generation,
                            VoiceDownloadTarget.LanguagePack(pinned.languageCode, pinned.languageLabel),
                            missing,
                        )
                    ) {
                        return@launch
                    }
                } else {
                    val missing = missingFilesForDetectionSetup { id -> voiceStore.isInstalled(id) }
                    if (missing.isNotEmpty() && !ensureVoiceFiles(generation, VoiceDownloadTarget.DetectionSetup, missing)) {
                        return@launch
                    }
                }
                if (generation != voiceGeneration) return@launch

                val vad = voiceStore.fileFor(VOICE_VAD_FILE).absolutePath
                val lid = voiceStore.fileFor(VOICE_LID_FILE).absolutePath
                val pinnedPack = pinned?.let { voiceStore.fileFor(it.pack).absolutePath }

                val current = player.state.value
                val currentTrack = current.currentTrack
                if (current.isPlaying && currentTrack != null) {
                    pausedTrackId = currentTrack.id
                    player.pause()
                }
                updateState { VoiceQueryState.Listening(0f, false) }
                val preloadJob = launch(Dispatchers.IO) {
                    try {
                        val started = SystemClock.elapsedRealtime()
                        if (pinnedPack != null) repository.preloadVoiceModel(pinnedPack, vad)
                        else repository.preloadVoiceLanguageId(lid, vad)
                        Log.i(VOICE_LOG_TAG, "preload ${SystemClock.elapsedRealtime() - started}ms")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.i(VOICE_LOG_TAG, "preload failed: ${e.message}")
                    }
                }
                val clip = VoiceQueryCapture.record(
                    shouldStop = { voiceStopRequested },
                    onLevel = { level, hearing ->
                        if (generation == voiceGeneration) {
                            _ui.update { state ->
                                if (state.voiceQuery is VoiceQueryState.Listening) {
                                    state.copy(voiceQuery = VoiceQueryState.Listening(level, hearing))
                                } else {
                                    state
                                }
                            }
                        }
                    },
                )
                preloadJob.join()
                if (generation != voiceGeneration) return@launch
                if (!clip.heard) {
                    showToast(getString(R.string.voice_search_nothing_heard))
                    return@launch
                }

                val code: String
                val label: String?
                val packFile: VoiceModelFile
                if (pinned != null) {
                    code = pinned.languageCode
                    label = pinned.languageLabel
                    packFile = pinned.pack
                } else {
                    updateState { VoiceQueryState.Transcribing(null) }
                    val started = SystemClock.elapsedRealtime()
                    val guess = repository.detectVoiceLanguage(
                        clip.pcm,
                        clip.sampleRate,
                        lid,
                        vad,
                        VOICE_AUTO_CANDIDATES,
                    ).getOrElse {
                        showToast(getString(R.string.voice_search_failed))
                        return@launch
                    }
                    if (guess == null) {
                        showToast(getString(R.string.voice_search_nothing_heard))
                        return@launch
                    }
                    Log.i(
                        VOICE_LOG_TAG,
                        "detect ${SystemClock.elapsedRealtime() - started}ms ${guess.languageCode} ${guess.probability}",
                    )
                    val spec = voiceSpecForLanguage(guess.languageCode)
                    if (spec == null) {
                        showToast(getString(R.string.voice_search_failed))
                        return@launch
                    }
                    if (!voiceStore.isInstalled(spec.pack)) {
                        val missing = missingFilesForLanguage(spec.languageCode) { id -> voiceStore.isInstalled(id) }
                        if (!ensureVoiceFiles(
                                generation,
                                VoiceDownloadTarget.LanguagePack(spec.languageCode, spec.languageLabel),
                                missing,
                            )
                        ) {
                            return@launch
                        }
                    }
                    code = spec.languageCode
                    label = spec.languageLabel
                    packFile = spec.pack
                }
                updateState { VoiceQueryState.Transcribing(label) }
                val started = SystemClock.elapsedRealtime()
                val text = repository.transcribeVoiceQuery(
                    pcm = clip.pcm,
                    sampleRate = clip.sampleRate,
                    packPath = voiceStore.fileFor(packFile).absolutePath,
                    vadPath = vad,
                    languageCode = code,
                    beam = 4,
                ).getOrElse { err ->
                    showToast(err.localizedMessage ?: getString(R.string.voice_search_failed))
                    return@launch
                }
                Log.i(VOICE_LOG_TAG, "transcribe ${SystemClock.elapsedRealtime() - started}ms ${text.length} chars")
                val query = text.trim()
                if (query.isEmpty()) {
                    showToast(getString(R.string.voice_search_nothing_heard))
                    return@launch
                }
                if (generation == voiceGeneration) {
                    _ui.update { it.copy(voiceQuery = VoiceQueryState.Hidden) }
                    resumePlayback()
                    onSpokenQuery(query)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: VoiceCaptureUnavailableException) {
                showToast(getString(R.string.voice_search_mic_unavailable))
            } catch (e: Exception) {
                showToast(e.localizedMessage ?: getString(R.string.voice_search_failed))
            } finally {
                resumePlayback()
                voiceConfirm = null
                if (generation == voiceGeneration) {
                    _ui.update { it.copy(voiceQuery = VoiceQueryState.Hidden) }
                }
            }
        }
    }

    fun showVoiceLanguagePicker() {
        _ui.update { if (it.voiceLanguagePickerOpen) it else it.copy(voiceLanguagePickerOpen = true) }
    }

    fun dismissVoiceLanguagePicker() {
        _ui.update { if (it.voiceLanguagePickerOpen) it.copy(voiceLanguagePickerOpen = false) else it }
    }

    fun setContentLanguage(languageCode: String) =
        setContentLocale(languageCode, _ui.value.contentCountry)

    fun setContentCountry(countryCode: String) =
        setContentLocale(_ui.value.contentLanguage, countryCode)

    fun useAutoContentLocale() {
        if (_ui.value.contentLocaleAuto) return
        viewModelScope.launch {
            repository.useAutoContentLocale().fold(
                onSuccess = { applied -> applyContentLocale(applied, auto = true) },
                onFailure = { err -> showToast(err.localizedMessage ?: "Song info language failed") },
            )
        }
    }

    private fun setContentLocale(languageCode: String, countryCode: String) {
        val cur = _ui.value
        if (!cur.contentLocaleAuto && cur.contentLanguage == languageCode && cur.contentCountry == countryCode) return
        viewModelScope.launch {
            repository.setContentLocale(languageCode, countryCode).fold(
                onSuccess = { applied -> applyContentLocale(applied, auto = false) },
                onFailure = { err -> showToast(err.localizedMessage ?: "Song info language failed") },
            )
        }
    }

    /** Desktop applies Song info at once: what's on screen is asked for again, in the new language. */
    private fun applyContentLocale(applied: FfiContentLocale, auto: Boolean) {
        _ui.update {
            it.copy(
                contentLanguage = applied.hl,
                contentCountry = applied.gl,
                contentLocaleAuto = auto,
                homeFeed = null,
                exploreFeed = null,
                moodShelves = emptyList(),
                moodParams = null,
                searchResults = null,
                suggestions = null,
                library = null,
                collection = null,
                artist = null,
            )
        }
        if (_ui.value.currentRoute == AppRoute.Settings) {
            loadHome(_ui.value.selectedMoodParams)
        } else {
            refreshCurrent()
        }
    }

    /** Records a clip from the microphone and asks Shazam, then YouTube Music. */
    fun recognizeSong() {
        cancelVoiceQuery()
        if (recognizeJob?.isActive == true) return
        _ui.update { it.copy(recognize = RecognizeState.Listening(level = 0f, hearing = false)) }
        recognizeJob = viewModelScope.launch {
            try {
                val clip = RecognizeSongCapture.record { level, hearing ->
                    _ui.update { state ->
                        if (state.recognize is RecognizeState.Listening) {
                            state.copy(recognize = RecognizeState.Listening(level, hearing))
                        } else {
                            state
                        }
                    }
                }
                _ui.update { state ->
                    if (state.recognize is RecognizeState.Listening) {
                        state.copy(recognize = if (clip.heard) RecognizeState.Identifying else RecognizeState.NothingHeard)
                    } else {
                        state
                    }
                }
                if (!clip.heard) return@launch
                repository.recognizeSong(clip.pcm, clip.sampleRate).fold(
                    onSuccess = { result -> _ui.update { it.copy(recognize = result.toState()) } },
                    onFailure = { err ->
                        _ui.update {
                            it.copy(recognize = RecognizeState.Failed(err.localizedMessage ?: getString(R.string.recognize_failed)))
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: RecognizeCaptureUnavailableException) {
                _ui.update { it.copy(recognize = RecognizeState.Failed(getString(R.string.recognize_unavailable))) }
            } catch (e: Exception) {
                _ui.update { it.copy(recognize = RecognizeState.Failed(e.localizedMessage ?: getString(R.string.recognize_failed))) }
            }
        }
    }

    fun dismissRecognize() {
        recognizeJob?.cancel()
        recognizeJob = null
        _ui.update { it.copy(recognize = RecognizeState.Hidden) }
    }

    private fun FfiRecognizedSong.toState(): RecognizeState {
        when (problem) {
            FfiRecognizeProblem.OFFLINE -> return RecognizeState.Failed(getString(R.string.recognize_offline))
            FfiRecognizeProblem.NO_ANSWER -> return RecognizeState.Failed(getString(R.string.recognize_no_answer))
            FfiRecognizeProblem.RATE_LIMITED ->
                return RecognizeState.Failed(getString(R.string.recognize_rate_limited, (rateLimitedSeconds ?: 60uL).toLong()))
            null -> {}
        }
        val title = heardTitle
        if (title.isNullOrBlank()) return RecognizeState.NoMatch
        val match = track
        return if (sure && match != null) RecognizeState.Found(match) else RecognizeState.Unsure(title, heardArtist.orEmpty(), match)
    }

    private fun getString(id: Int, vararg args: Any): String = getApplication<Application>().getString(id, *args)

    fun openTrackMenu(
        track: FfiTrack,
        playlistId: String? = null,
        setId: String? = null,
        beforeSetId: String? = null,
        afterSetId: String? = null,
    ) {
        _ui.update {
            it.copy(
                actionTrack = track,
                actionPlaylistId = playlistId,
                actionSetId = setId,
                actionBeforeSetId = beforeSetId,
                actionAfterSetId = afterSetId,
            )
        }
    }

    fun dismissTrackMenu() {
        _ui.update {
            it.copy(
                actionTrack = null, actionPlaylistId = null, actionSetId = null,
                actionBeforeSetId = null, actionAfterSetId = null,
            )
        }
    }

    /** Open a shared/opened link (deep links): play a song, or push its page. */
    fun openLink(url: String) {
        viewModelScope.launch {
            repository.resolveLink(url).fold(
                onSuccess = { link ->
                    if (link == null) {
                        showToast("Couldn't open that link")
                        return@fold
                    }
                    when (link.kind) {
                        FfiTargetKind.SONG -> {
                            val track = link.track
                            if (track != null) playTracksAndOpenNowPlaying(listOf(track), 0)
                        }
                        FfiTargetKind.ALBUM -> pushRoute(AppRoute.Collection(link.id, isAlbum = true, title = link.title))
                        FfiTargetKind.PLAYLIST -> pushRoute(AppRoute.Collection(link.id, isAlbum = false, title = link.title))
                        FfiTargetKind.ARTIST -> pushRoute(AppRoute.Artist(link.id, link.title))
                        FfiTargetKind.MOOD -> {
                            showToast("Couldn't open that link")
                        }
                        FfiTargetKind.SEARCH -> {
                            navigateTop(AppRoute.Search)
                            submitSearch(link.id)
                        }
                    }
                },
                onFailure = { showToast("Couldn't open that link") },
            )
        }
    }

    /** A song's share link (Settings › Copy as YouTube links picks the host). */
    fun songLink(videoId: String): String =
        if (_ui.value.youtubeLinks) "https://www.youtube.com/watch?v=$videoId"
        else "https://music.youtube.com/watch?v=$videoId"

    fun openLinkUrl(url: String) {
        val context = getApplication<android.app.Application>()
        runCatching {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /** Fetch a playlist's whole track list as CSV or JSON (desktop #882), for the
     *  caller to share or save. Runs on the ViewModel scope; result on the main thread. */
    fun exportCollection(id: String, csv: Boolean, onDone: (Result<FfiPlaylistExport>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.exportPlaylist(id, csv))
        }
    }

    fun showToast(msg: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        toastClearJob?.cancel()
        pendingToastAction = if (actionLabel != null) onAction else null
        _ui.update { it.copy(toastMessage = msg, toastActionLabel = actionLabel) }
        toastClearJob = viewModelScope.launch {
            delay(if (actionLabel != null) 6_500L else 2_800L)
            pendingToastAction = null
            _ui.update { state ->
                if (state.toastMessage == msg) state.copy(toastMessage = null, toastActionLabel = null) else state
            }
        }
    }

    fun triggerToastAction() {
        val action = pendingToastAction ?: return
        toastClearJob?.cancel()
        pendingToastAction = null
        _ui.update { it.copy(toastMessage = null, toastActionLabel = null) }
        action()
    }

    fun refreshCurrent() {
        when (val r = _ui.value.currentRoute) {
            AppRoute.Home -> loadHome(_ui.value.selectedMoodParams)
            AppRoute.Explore -> loadExplore()
            AppRoute.Library -> loadLibrary()
            is AppRoute.Mood -> loadMood(r.params)
            is AppRoute.Collection -> loadCollection(r.id, r.isAlbum)
            is AppRoute.Artist -> loadArtist(r.id)
            is AppRoute.SearchSection -> loadSearchSection(r.query, r.kind)
            AppRoute.Search -> submitSearch()
            AppRoute.Settings -> {}
        }
    }

    override fun onCleared() {
        voiceJob?.cancel()
        recognizeJob?.cancel()
        super.onCleared()
    }
}

data class SearchSuggestionItem(
    val text: String,
    val isHistory: Boolean,
)

internal fun mergeSearchSuggestions(
    query: String,
    recentSearches: List<String>,
    remoteTerms: List<String>,
): List<SearchSuggestionItem> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        return recentSearches.map { SearchSuggestionItem(text = it, isHistory = true) }
    }
    val qLower = trimmed.lowercase()
    val matchingHistory = recentSearches
        .filter { it.lowercase().contains(qLower) }
        .sortedBy { if (it.lowercase().startsWith(qLower)) 0 else 1 }

    val seen = HashSet<String>(matchingHistory.size + remoteTerms.size)
    val result = ArrayList<SearchSuggestionItem>(matchingHistory.size + remoteTerms.size)
    matchingHistory.forEach { term ->
        val key = term.trim().lowercase()
        if (key.isNotEmpty() && seen.add(key)) {
            result.add(SearchSuggestionItem(text = term, isHistory = true))
        }
    }
    remoteTerms.forEach { term ->
        val key = term.trim().lowercase()
        if (key.isNotEmpty() && seen.add(key)) {
            result.add(SearchSuggestionItem(text = term, isHistory = false))
        }
    }
    return result
}

/** One importable playlist row (title/artists/duration as written, video id when the file has one). */
internal data class ImportRow(val title: String, val artists: String, val durationSecs: Int?, val videoId: String?)

/** Parse our CSV/JSON playlist export (and plain title,artist CSVs) into import rows. */
internal fun parsePlaylistImport(text: String): List<ImportRow> {
    val trimmed = text.trim().trimStart('\uFEFF')
    if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
        val root = runCatching { org.json.JSONObject(trimmed) }.getOrNull()
        val tracks = root?.optJSONArray("tracks")
        if (tracks != null) {
            return buildList {
                for (i in 0 until tracks.length()) {
                    val t = tracks.optJSONObject(i) ?: continue
                    val artistsValue = t.opt("artists")
                    val artists = when (artistsValue) {
                        is org.json.JSONArray -> (0 until artistsValue.length()).mapNotNull { artistsValue.optString(it).takeIf { s -> s.isNotBlank() } }.joinToString(", ")
                        is String -> artistsValue
                        else -> ""
                    }
                    add(
                        ImportRow(
                            title = t.optString("title"),
                            artists = artists,
                            durationSecs = if (t.isNull("durationSeconds")) null else t.optInt("durationSeconds").takeIf { it > 0 },
                            videoId = t.optString("videoId").takeIf { it.isNotBlank() },
                        ),
                    )
                }
            }
        }
    }
    // CSV: quoted fields per our export (position,title,artists,album,durationSeconds,videoId,url);
    // foreign files with fewer columns read as title,artists[,duration].
    val rows = mutableListOf<ImportRow>()
    var fields = mutableListOf<String>()
    var field = StringBuilder()
    var inQuotes = false
    var sawAny = false
    fun endField() {
        fields += field.toString()
        field = StringBuilder()
    }
    fun endRow() {
        endField()
        val cols = fields.map { it.trim().trimStart('\'') }
        fields = mutableListOf()
        if (cols.isEmpty() || cols.all { it.isBlank() }) return
        if (cols.firstOrNull()?.lowercase() == "position" || cols.firstOrNull()?.lowercase() == "title") return
        val hasVideoIdCol = cols.size >= 7
        val titleIdx = if (hasVideoIdCol) 1 else 0
        val artistsIdx = if (hasVideoIdCol) 2 else 1
        val duration = cols.getOrNull(if (hasVideoIdCol) 4 else 2)?.toIntOrNull()
        val videoId = cols.getOrNull(if (hasVideoIdCol) 5 else -1)?.takeIf { it.length == 11 }
        val title = cols.getOrNull(titleIdx).orEmpty()
        if (title.isNotBlank() || videoId != null) {
            rows += ImportRow(title, cols.getOrNull(artistsIdx).orEmpty(), duration, videoId)
        }
    }
    var i = 0
    while (i < trimmed.length) {
        val c = trimmed[i]
        if (inQuotes) {
            when {
                c == '"' && i + 1 < trimmed.length && trimmed[i + 1] == '"' -> {
                    field.append('"')
                    i++
                }
                c == '"' -> inQuotes = false
                else -> field.append(c)
            }
        } else {
            when (c) {
                '"' -> if (field.isEmpty()) inQuotes = true else field.append(c)
                ',' -> endField()
                '\n', '\r' -> {
                    if (sawAny || field.isNotEmpty() || fields.isNotEmpty()) endRow()
                    sawAny = false
                    if (c == '\r' && i + 1 < trimmed.length && trimmed[i + 1] == '\n') i++
                }
                else -> {
                    field.append(c)
                    sawAny = true
                }
            }
        }
        i++
    }
    if (sawAny || field.isNotEmpty() || fields.isNotEmpty()) endRow()
    return rows
}

/** How long a playlist made here is kept in the library's list when YouTube Music's own
 *  list doesn't have it yet (desktop #974). */
internal const val MADE_PLAYLIST_KEEP_MS: Long = 120_000L

/**
 * [listed] with the playlists made here lately ([made], card to created-at ms) that it
 * lacks, newest first, ahead of the listener's other playlists and after Liked Music.
 * [made] forgets the ones [listed] has by itself, and the old ones. Pure: callers pass
 * the list to keep (mutated in place) and the clock reading.
 */
internal fun mergeMadePlaylists(
    listed: List<FfiCard>,
    made: MutableList<Pair<FfiCard, Long>>,
    nowMs: Long,
): List<FfiCard> {
    fun sameCard(a: FfiCard, b: FfiCard) = a.targetKind == b.targetKind && a.targetId == b.targetId
    made.retainAll { (card, at) -> nowMs - at < MADE_PLAYLIST_KEEP_MS && listed.none { sameCard(it, card) } }
    val result = listed.toMutableList()
    val at = result.indexOfFirst { it.targetKind == FfiTargetKind.PLAYLIST && it.targetId.startsWith("PL") }
        .let { if (it < 0) result.size else it }
    for ((card, _) in made) {
        if (result.none { sameCard(it, card) }) result.add(at, card)
    }
    return result
}
