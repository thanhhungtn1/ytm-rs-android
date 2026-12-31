package com.ytmrs.android.ui.tv

import android.app.Activity
import android.text.format.Formatter
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.OutlinedTextField
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.ytmrs.android.updater.UpdateState
import com.ytmrs.android.updater.updateNotesVersion
import com.ytmrs.android.updater.updateStatusText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface as TvSurface
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.ytmrs.android.R
import com.ytmrs.android.auth.TvLoginServer
import com.ytmrs.android.media.MediaSourceMode
import com.ytmrs.android.media.PlaybackState
import com.ytmrs.android.media.RepeatMode
import com.ytmrs.android.ui.AppRoute
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.UiState
import com.ytmrs.android.ui.mergeSearchSuggestions
import com.ytmrs.android.ui.components.LocalSearchBarBounds
import com.ytmrs.android.ui.components.NowPlayingCover
import com.ytmrs.android.ui.components.ScopedKaraokeLyricsView
import com.ytmrs.android.ui.components.YtmVideoSurface
import com.ytmrs.android.ui.components.formatDurationMs
import com.ytmrs.android.ui.components.formatDurationSeconds
import com.ytmrs.android.ui.components.formatVideoQualityLabel
import com.ytmrs.android.ui.components.rememberUpNextListController
import com.ytmrs.android.ui.components.sharePlaylistExport
import com.ytmrs.android.core.compactCount
import com.ytmrs.android.ui.components.NewPlaylistDialog
import com.ytmrs.android.ui.components.WikiCreditText
import com.ytmrs.android.ui.theme.LyricsFontChoices
import com.ytmrs.android.ui.theme.SpinningSpeedChoices
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.ui.theme.YtmTvTypography
import com.ytmrs.android.voice.VOICE_LANGUAGE_PRESETS
import com.ytmrs.android.voice.VoiceLanguageOption
import uniffi.ytm_android_ffi.FfiAccountInfo
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiChip
import uniffi.ytm_android_ffi.FfiShelf
import uniffi.ytm_android_ffi.FfiTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val LocalTvReduceMotion = staticCompositionLocalOf { false }

/**
 * Remembers the last focused browse item so closing Now Playing can put the
 * remote back where it was instead of jumping to the top. A [FocusRequester]
 * itself does not survive the browse tree being disposed while the player is
 * open (`remember` recreates it on return), so items register their *current*
 * requester under a stable key here, and the key is what gets restored.
 * Lives in `TvApp`, so the map itself survives disposal.
 */
private class TvFocusMemory {
    var targetKey: String? = null
    val requesters = mutableMapOf<String, FocusRequester>()
}

private val LocalTvFocusMemory = staticCompositionLocalOf<TvFocusMemory?> { null }

/** Registers [requester] under [key] for [TvFocusMemory] restore while composed. */
@Composable
private fun TvFocusKey(requester: FocusRequester, key: String?) {
    val memory = LocalTvFocusMemory.current ?: return
    if (key == null) return
    DisposableEffect(key, requester) {
        memory.requesters[key] = requester
        onDispose {
            if (memory.requesters[key] == requester) {
                memory.requesters.remove(key)
            }
        }
    }
}

/** TV focus scale, disabled when the user asked for reduced motion. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun tvFocusScale(focusedScale: Float) =
    ClickableSurfaceDefaults.scale(
        focusedScale = if (LocalTvReduceMotion.current) 1f else focusedScale,
    )

/**
 * Short-tween focus zoom drawn as a plain graphicsLayer. Pair with
 * `scale = tvFocusScale(1f)` on the surface so the library's own scale
 * spring stays settled at 1. The library spring keeps animating for
 * several hundred ms after every D-pad move; on low-end TV GPUs that means
 * the highlight never settles before the next press and each tap costs a
 * dozen animating frames. A 110ms tween reads the same from across the
 * room and settles in a handful of frames.
 */
@Composable
private fun Modifier.tvFocusZoom(focusedScale: Float): Modifier {
    var focused by remember { mutableStateOf(false) }
    val reduceMotion = LocalTvReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (focused && !reduceMotion) focusedScale else 1f,
        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
        label = "tvFocusZoom",
    )
    return this
        .onFocusChanged { focused = it.hasFocus }
        .graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * D-pad focus moves make lazy lists animate a scroll to reveal the newly
 * focused item. The platform default spec keeps the whole viewport
 * redrawing for ~300ms after each press; on weak TV GPUs that is most of
 * the perceived browsing lag. 120ms keeps the motion readable while
 * settling in a few frames.
 */
@OptIn(ExperimentalFoundationApi::class)
private val tvBringIntoViewSpec = object : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = tween(120)
}

private fun AppRoute.stableKey(): String = when (this) {
    AppRoute.Home -> "home"
    AppRoute.Explore -> "explore"
    AppRoute.Search -> "search"
    AppRoute.Library -> "library"
    AppRoute.Settings -> "settings"
    is AppRoute.Mood -> "mood:$params"
    is AppRoute.Collection -> "collection:$id:$isAlbum"
    is AppRoute.Artist -> "artist:$id"
    is AppRoute.SearchSection -> "search-section:${kind}:$query"
}

/**
 * The browse item a route should put the remote on when it opens and nothing
 * else (a per-screen landing effect, or the item focused before navigating
 * away and back) has claimed it. Matches the `memoryKey`s those items
 * register with [TvFocusMemory]; routes not listed fall back to restoring
 * the previously focused item, then to the header account pill.
 */
private fun AppRoute.tvLandingKey(): String? = when (this) {
    AppRoute.Home -> "hero:play"
    AppRoute.Search -> "search:field"
    is AppRoute.Collection -> "collection:play-all"
    is AppRoute.Artist -> "artist:play-top"
    AppRoute.Settings -> "settings:account-action"
    AppRoute.Explore, AppRoute.Library, is AppRoute.Mood, is AppRoute.SearchSection -> null
}

/**
 * Android TV (10-foot D-pad) shell:
 * - Collapsible icon/label rail: fixed collapsed rail plus an overlay panel
 *   that slides in with a layout offset (browse content never relayouts or
 *   recomposes while the drawer animates)
 * - 48dp / 27dp overscan safe padding
 * - Focusable cards & track rows with dynamic sleeve accent border + scale
 * - Global media key (`MediaPlayPause`, `MediaNext`, `MediaPrevious`, `Back`) handling
 * - 16:9 Split Now Playing / 10-foot Karaoke screen with `FLAG_KEEP_SCREEN_ON`
 * - QR + LAN phone cookie handoff dialog with WebView fallback
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TvApp(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    onRequestWebViewSignIn: () -> Unit,
    onRequestVoiceSearch: (() -> Unit)? = null,
    onRequestRecognizeSong: (() -> Unit)? = null,
) {
    var showTvSignIn by remember { mutableStateOf(false) }
    var tvVideoFullscreen by remember { mutableStateOf(false) }
    // Custom overlay drawer (see TvDrawerPanel): the expanded panel is
    // composed at its final size and only moved by a layout offset,
    // so opening/closing it never relayouts or recomposes the browse content.
    // The library drawers animate the sheet width (animateContentSize +
    // per-item width animations), which on the Chromecast costs ~90-120ms
    // GPU-bound frames for the whole open/close animation.
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    val drawerProgress = remember { Animatable(0f) }
    var drawerPanelMounted by remember { mutableStateOf(false) }
    // Landing spot of last resort, on the header account pill: the header has
    // no Menu/Back buttons any more (Left opens the drawer, remote Back pops
    // the route), so this only catches routes whose own landing item has not
    // claimed the remote by the time the route-change effect below runs.
    val headerFallbackFocus = remember { FocusRequester() }
    val drawerFocus = remember { FocusRequester() }
    val browseFocusMemory = remember { TvFocusMemory() }
    val focusManager = LocalFocusManager.current
    val saveableStateHolder = rememberSaveableStateHolder()
    var rootHasFocus by remember { mutableStateOf(false) }

    // The currently composed browse item registered under [key], focused.
    fun requestFocusForKey(key: String?): Boolean =
        key?.let { browseFocusMemory.requesters[it] }?.let {
            runCatching { it.requestFocus(); true }.getOrDefault(false)
        } ?: false

    val openDrawer: () -> Unit = { drawerOpen = true }
    // Closing because focus moved into the browse content must not yank
    // the remote back (see the drawerOpen effect below); Back/Select closes
    // hand focus back to the browse item focused before the drawer opened.
    var drawerRestoreFocusOnClose by remember { mutableStateOf(true) }
    fun closeDrawer(restoreFocus: Boolean = true) {
        drawerRestoreFocusOnClose = restoreFocus
        drawerOpen = false
    }
    // Read lazily where hero rotation is decided, so opening the drawer does
    // not recompose the whole TV shell.
    val drawerOpenState = remember { derivedStateOf { drawerOpen } }

    // Always leave the remote somewhere; otherwise focus is lost after
    // Back/navigation. A per-screen landing effect (Home hero, a playlist's
    // Play all, ...) runs sooner and updates the remembered target, so only
    // step in when none did: restore the item focused before navigating away
    // (the Back case), else the new route's landing item, else the header.
    LaunchedEffect(ui.currentRoute) {
        val previousTargetKey = browseFocusMemory.targetKey
        delay(350)
        // The drawer-close effect below may have parked the remote on the
        // header account pill in the meantime; that is the fallback, not a
        // landing claiming this route, so it does not count here.
        val claimedKey = browseFocusMemory.targetKey
        if (claimedKey != previousTargetKey && claimedKey != "header:account") {
            return@LaunchedEffect
        }
        if (previousTargetKey != "header:account" && requestFocusForKey(previousTargetKey)) {
            return@LaunchedEffect
        }
        if (requestFocusForKey(ui.currentRoute.tvLandingKey())) return@LaunchedEffect
        runCatching { headerFallbackFocus.requestFocus() }
    }

    LaunchedEffect(drawerOpen) {
        if (drawerOpen) {
            drawerPanelMounted = true
            drawerProgress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        } else {
            drawerProgress.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
            drawerPanelMounted = false
        }
    }

    LaunchedEffect(drawerOpen) {
        if (drawerOpen) {
            delay(80)
            runCatching { drawerFocus.requestFocus() }
        } else if (drawerRestoreFocusOnClose) {
            // The focused drawer item is gone; hand the remote back to the
            // browse item focused before the drawer opened (drawer items
            // never replace it in the focus memory).
            // (Focus-leave closes skip this: the user just navigated into the
            // browse content themselves and the remote should stay there.)
            delay(120)
            // Selecting a route in the drawer closes it too: the remembered
            // item belongs to the previous route then, so try the new
            // route's landing item before dropping to the header fallback
            // (which the route-change effect treats as unclaimed anyway).
            if (!requestFocusForKey(browseFocusMemory.targetKey) &&
                !requestFocusForKey(ui.currentRoute.tvLandingKey())
            ) {
                runCatching { headerFallbackFocus.requestFocus() }
            }
        }
    }

    // Now Playing replaces the whole screen; its focused transport button is
    // disposed on close. Snapshot the browse item that was focused when the
    // player opened and put the remote back on it, so the user resumes
    // browsing where they left off instead of jumping to the top.
    var wasNowPlayingOpen by remember { mutableStateOf(false) }
    var focusToRestoreKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ui.nowPlayingOpen) {
        if (ui.nowPlayingOpen) {
            focusToRestoreKey = browseFocusMemory.targetKey
        } else if (wasNowPlayingOpen) {
            // Wait out the close transition and the focus system's own
            // restoration, which otherwise wins the race back to the hero.
            // By now the browse tree has recomposed and re-registered its
            // requesters under their stable keys.
            delay(500)
            val target = focusToRestoreKey?.let { browseFocusMemory.requesters[it] }
            val restored = target?.let {
                runCatching { it.requestFocus(); true }.getOrDefault(false)
            } ?: false
            if (!restored) {
                runCatching { headerFallbackFocus.requestFocus() }
            }
        }
        wasNowPlayingOpen = ui.nowPlayingOpen
    }

    LaunchedEffect(ui.nowPlayingOpen, playback.isShowingVideo) {
        if (!ui.nowPlayingOpen || !playback.isShowingVideo) {
            tvVideoFullscreen = false
        }
    }

    BackHandler(enabled = tvVideoFullscreen) {
        tvVideoFullscreen = false
    }

    val rootModifier = Modifier
        .fillMaxSize()
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> {
                    vm.player.togglePlayPause()
                    true
                }
                Key.MediaNext -> {
                    vm.player.skipNext()
                    true
                }
                Key.MediaPrevious -> {
                    vm.player.skipPrevious()
                    true
                }
                Key.Menu -> {
                    openDrawer()
                    true
                }
                Key.Back, Key.Escape -> {
                    when {
                        showTvSignIn -> {
                            showTvSignIn = false
                            true
                        }
                        tvVideoFullscreen -> {
                            tvVideoFullscreen = false
                            true
                        }
                        drawerOpen -> {
                            closeDrawer()
                            true
                        }
                        else -> vm.popBack()
                    }
                }
                else -> false
            }
        }
        .onFocusChanged { rootHasFocus = it.hasFocus }
        .onKeyEvent { event ->
            if (
                event.type != KeyEventType.KeyDown ||
                event.key != Key.DirectionLeft ||
                !rootHasFocus ||
                ui.nowPlayingOpen ||
                tvVideoFullscreen ||
                drawerOpen
            ) {
                return@onKeyEvent false
            }
            // The usual 10-foot gesture: Left at the left edge opens the nav drawer.
            if (!focusManager.moveFocus(FocusDirection.Left)) {
                openDrawer()
            }
            true
        }

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = YtmTvTypography,
    ) {
        CompositionLocalProvider(
            LocalTvReduceMotion provides ui.reduceMotion,
            LocalTvFocusMemory provides browseFocusMemory,
            LocalBringIntoViewSpec provides tvBringIntoViewSpec,
        ) {
            Box(modifier = rootModifier) {
                if (ui.nowPlayingOpen && playback.currentTrack != null) {
                    TvNowPlayingScreen(
                        vm = vm,
                        playback = playback,
                        accent = accent,
                        videoFullscreen = tvVideoFullscreen,
                        onSetVideoFullscreen = { tvVideoFullscreen = it },
                        onClose = {
                            tvVideoFullscreen = false
                            vm.setNowPlayingOpen(false)
                        },
                    )
                } else {
                    // Overlay drawer: browse content keeps a constant layout
                    // (start inset = collapsed rail + overscan) while the
                    // expanded panel slides over it. Only the panel itself
                    // moves; the browse content never relayouts.
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Start inset is the collapsed rail width plus the
                        // usual 48dp overscan inset; constant in both drawer
                        // states because the panel overlays instead of pushing.
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = TvRailWidth + 48.dp,
                                    end = 48.dp,
                                    top = 27.dp,
                                    bottom = 27.dp,
                                ),
                        ) {
                            TvHeaderBar(
                                ui = ui,
                                playback = playback,
                                accent = accent,
                                headerFallbackFocus = headerFallbackFocus,
                                onRefresh = { vm.refreshCurrent() },
                                onOpenNowPlaying = { vm.setNowPlayingOpen(true) },
                                onOpenSignIn = { showTvSignIn = true },
                                onRequestRecognizeSong = onRequestRecognizeSong,
                            )
                            Spacer(Modifier.height(14.dp))
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                saveableStateHolder.SaveableStateProvider(ui.currentRoute.stableKey()) {
                                    TvRouteBody(
                                        vm = vm,
                                        ui = ui,
                                        playback = playback,
                                        accent = accent,
                                        onRequestSignIn = { showTvSignIn = true },
                                        onRequestVoiceSearch = onRequestVoiceSearch,
                                        onRequestRecognizeSong = onRequestRecognizeSong,
                                        drawerOpen = { drawerOpenState.value },
                                    )
                                }
                            }
                            // Persistent footer player (like the phone/car mini
                            // players): visible on every browse route while a
                            // track is loaded, so Now Playing is one D-pad Down
                            // plus Select away instead of a trip to the header.
                            playback.currentTrack?.let {
                                Spacer(Modifier.height(14.dp))
                                TvNowPlayingBar(
                                    vm = vm,
                                    playback = playback,
                                    accent = accent,
                                    onOpenNowPlaying = { vm.setNowPlayingOpen(true) },
                                )
                            }
                        }

                        // Collapsed icon rail; focusing an icon opens the panel.
                        TvDrawerRail(
                            ui = ui,
                            playback = playback,
                            accent = accent,
                            drawerOpen = drawerOpen,
                            progress = drawerProgress,
                            onOpen = openDrawer,
                        )

                        if (drawerPanelMounted) {
                            TvDrawerPanel(
                                ui = ui,
                                playback = playback,
                                accent = accent,
                                panelFocusable = drawerOpen,
                                firstItemFocus = drawerFocus,
                                progress = drawerProgress,
                                onSelectRoute = { route ->
                                    vm.navigateTop(route)
                                    closeDrawer()
                                },
                                onOpenNowPlaying = {
                                    vm.setNowPlayingOpen(true)
                                    closeDrawer()
                                },
                                onFocusLeft = { closeDrawer(restoreFocus = false) },
                            )
                        }
                    }
                }
        
                ui.actionTrack?.let { track ->
                    TvTrackActionsDialog(
                        track = track,
                        accent = accent,
                        onDismiss = { vm.dismissTrackMenu() },
                        onPlay = {
                            playTrackAndOpenPlayer(vm, listOf(track), 0, playback.currentTrack?.id)
                            vm.dismissTrackMenu()
                        },
                        onPlayNext = {
                            vm.player.playNext(track)
                            vm.showToast("Playing next: ${track.title}")
                            vm.dismissTrackMenu()
                        },
                        onAddQueue = {
                            vm.player.addToQueue(track)
                            vm.showToast("Added to queue: ${track.title}")
                            vm.dismissTrackMenu()
                        },
                        onStartRadio = {
                            vm.startRadio(track)
                            vm.dismissTrackMenu()
                        },
                        onOpenArtist = track.artistId?.let { aid ->
                            {
                                vm.dismissTrackMenu()
                                vm.pushRoute(AppRoute.Artist(aid, track.artists))
                            }
                        },
                        onOpenAlbum = track.albumId?.let { alid ->
                            {
                                vm.dismissTrackMenu()
                                vm.pushRoute(AppRoute.Collection(alid, isAlbum = true, title = track.album ?: "Album"))
                            }
                        },
                        vm = vm,
                        playlistId = ui.actionPlaylistId,
                        setId = ui.actionSetId,
                        beforeSetId = ui.actionBeforeSetId,
                        afterSetId = ui.actionAfterSetId,
                    )
                }
        
                if (showTvSignIn) {
                    TvQrSignInDialog(
                        accent = accent,
                        onCookieReceived = { cookie ->
                            showTvSignIn = false
                            vm.onSignedInCookie(cookie)
                        },
                        onFallbackWebView = {
                            showTvSignIn = false
                            onRequestWebViewSignIn()
                        },
                        onDismiss = { showTvSignIn = false },
                    )
                }
            }
        }
    }
}

private val TvRailWidth = 80.dp
private val TvPanelWidth = 280.dp
private val TvDrawerBackground = Color(0xFF100D14)
private val TvDrawerItemHeight = 56.dp
private val TvDrawerItemHeightTwoLine = 64.dp

private val TvDrawerItems = listOf(
    Triple(AppRoute.Home, "Home", Icons.Rounded.Home),
    Triple(AppRoute.Explore, "Explore", Icons.Rounded.Explore),
    Triple(AppRoute.Search, "Search", Icons.Rounded.Search),
    Triple(AppRoute.Library, "Library", Icons.Rounded.LibraryMusic),
    Triple(AppRoute.Settings, "Settings", Icons.Rounded.Settings),
)

/**
 * The launcher icon at sidebar size. Draws the adaptive icon's foreground
 * PNG on the same black the adaptive background declares, clipped to a
 * rounded square, so it reads as the app icon without depending on the
 * launcher's mask shape.
 */
@Composable
private fun TvAppIcon(size: Dp, contentDescription: String? = null) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4f))
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Collapsed icon rail, always composed at a fixed 80dp width. Focusing an
 * icon opens the expanded panel (the usual 10-foot gesture).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvDrawerRail(
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    drawerOpen: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    onOpen: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(TvRailWidth)
            .fillMaxHeight()
            .background(TvDrawerBackground)
            .padding(horizontal = 12.dp, vertical = 27.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            TvAppIcon(size = 40.dp, contentDescription = "Music")
        }

        // Guard against the focus system handing focus back to a rail icon
        // while the panel is animating closed (items become unfocusable);
        // only a settled-closed rail may open the drawer on focus.
        val openOnFocus: () -> Boolean = { !drawerOpen && progress.value <= 0f }

        TvDrawerItems.forEach { (route, label, icon) ->
            val selected = !ui.nowPlayingOpen && ui.currentRoute == route
            TvDrawerIconItem(
                selected = selected,
                accent = accent,
                openOnFocus = openOnFocus,
                onOpen = onOpen,
                onClick = onOpen,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) accent else YtmTokens.TextDim,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        playback.currentTrack?.let { cur ->
            TvDrawerIconItem(
                selected = ui.nowPlayingOpen,
                accent = accent,
                height = TvDrawerItemHeightTwoLine,
                openOnFocus = openOnFocus,
                onOpen = onOpen,
                onClick = onOpen,
            ) {
                TvThumb(
                    url = cur.thumbUrl,
                    contentDescription = cur.title,
                    size = 28.dp,
                    shape = RoundedCornerShape(6.dp),
                )
            }
        }
    }
}

/**
 * Expanded drawer panel. Composed at its final size only while the drawer
 * is open or animating; the open/close animation is a layout offset of the
 * panel alone, so the browse content behind it never relayouts or
 * recomposes per frame.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvDrawerPanel(
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    panelFocusable: Boolean,
    firstItemFocus: FocusRequester,
    progress: Animatable<Float, AnimationVector1D>,
    onSelectRoute: (AppRoute) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onFocusLeft: () -> Unit,
) {
    val panelWidthPx = with(LocalDensity.current) { TvPanelWidth.toPx() }
    // Close when focus leaves the panel for the browse content (e.g. Right
    // out of the drawer), like the library drawer does. The had-focus guard
    // stops the panel's initial unfocused state (it mounts before the open
    // effect moves focus into it) from closing the drawer immediately.
    var panelHadFocus by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(TvPanelWidth)
            .fillMaxHeight()
            // Layout-phase offset, deliberately not a graphicsLayer: a
            // layer would be composited as a separate full-screen texture
            // every animation frame, which measured slower on the
            // Chromecast GPU than remeasuring this small panel subtree
            // while its (single-layer) damage stays in the left strip.
            .offset { IntOffset((-panelWidthPx * (1f - progress.value)).roundToInt(), 0) }
            .background(TvDrawerBackground)
            .padding(horizontal = 12.dp, vertical = 27.dp)
            .onFocusChanged { state ->
                if (state.hasFocus) {
                    panelHadFocus = true
                } else if (panelHadFocus && panelFocusable) {
                    onFocusLeft()
                }
            }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            TvAppIcon(size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Music",
                style = MaterialTheme.typography.titleMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        TvDrawerItems.forEach { (route, label, icon) ->
            val selected = !ui.nowPlayingOpen && ui.currentRoute == route
            TvDrawerPanelItem(
                selected = selected,
                accent = accent,
                focusable = panelFocusable,
                focusRequester = if (route == AppRoute.Home) firstItemFocus else null,
                onClick = { onSelectRoute(route) },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) accent else YtmTokens.TextDim,
                )
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }

        Spacer(Modifier.weight(1f))

        playback.currentTrack?.let { cur ->
            TvDrawerPanelItem(
                selected = ui.nowPlayingOpen,
                accent = accent,
                focusable = panelFocusable,
                focusRequester = null,
                height = TvDrawerItemHeightTwoLine,
                onClick = onOpenNowPlaying,
            ) {
                TvThumb(
                    url = cur.thumbUrl,
                    contentDescription = cur.title,
                    size = 28.dp,
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Now Playing",
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cur.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = YtmTokens.TextFaint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvDrawerIconItem(
    selected: Boolean,
    accent: Color,
    height: Dp = TvDrawerItemHeight,
    openOnFocus: () -> Boolean,
    onOpen: () -> Unit,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(999.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent,
            contentColor = YtmTokens.TextDim,
            focusedContainerColor = accent.copy(alpha = 0.24f),
            focusedContentColor = YtmTokens.Text,
        ),
        scale = tvFocusScale(1f),
        modifier = Modifier
            .width(56.dp)
            .height(height)
            .onFocusChanged { if (it.hasFocus && openOnFocus()) onOpen() },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvDrawerPanelItem(
    selected: Boolean,
    accent: Color,
    focusable: Boolean,
    focusRequester: FocusRequester?,
    height: Dp = TvDrawerItemHeight,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(999.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent,
            contentColor = YtmTokens.TextDim,
            focusedContainerColor = accent.copy(alpha = 0.24f),
            focusedContentColor = YtmTokens.Text,
        ),
        scale = tvFocusScale(1f),
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .focusProperties { canFocus = focusable }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvHeaderBar(
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    headerFallbackFocus: FocusRequester,
    onRefresh: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSignIn: () -> Unit,
    onRequestRecognizeSong: (() -> Unit)? = null,
) {
    // No Menu/Back pills: pressing Left at the left edge opens the sidebar
    // drawer (see the root key handler in TvApp) and the remote's Back key
    // pops the route, so the header only carries the title and the actions
    // that are not navigation.
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val title = when (val r = ui.currentRoute) {
            AppRoute.Home -> "Home"
            AppRoute.Explore -> "Explore"
            is AppRoute.Mood -> r.title
            AppRoute.Search -> "Search"
            AppRoute.Library -> "Library"
            is AppRoute.Collection -> r.title
            is AppRoute.Artist -> r.name
            is AppRoute.SearchSection -> r.kind.replaceFirstChar { it.titlecase() }
            AppRoute.Settings -> "Settings"
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = YtmTokens.Text,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).widthIn(min = 72.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        playback.currentTrack?.let { cur ->
            TvSurface(
                onClick = onOpenNowPlaying,
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(999.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.08f),
                    focusedContainerColor = accent.copy(alpha = 0.25f),
                    contentColor = YtmTokens.Text,
                    focusedContentColor = YtmTokens.Text,
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(BorderStroke(1.dp, YtmTokens.GlassBorder), shape = RoundedCornerShape(999.dp)),
                    focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = RoundedCornerShape(999.dp)),
                ),
                scale = tvFocusScale(1f),
                modifier = Modifier.tvFocusZoom(1.04f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (playback.isPlaying) accent else YtmTokens.TextDim,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${cur.title} - ${cur.artists}",
                        style = MaterialTheme.typography.bodySmall,
                        color = YtmTokens.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 150.dp),
                    )
                }
            }
        }

        // Recognize and Refresh are icon-only on TV so the now-playing chip
        // and the account chip always fit on screen; their labels would
        // push the account name off the right edge.
        if (onRequestRecognizeSong != null) {
            TvCircleIconBtn(
                icon = Icons.Rounded.Headphones,
                desc = stringResource(R.string.recognize_song_label),
                accent = accent,
                sizeDp = 44,
                onClick = onRequestRecognizeSong,
            )
        }

        TvCircleIconBtn(
            icon = Icons.Rounded.Refresh,
            desc = "Refresh",
            accent = accent,
            sizeDp = 44,
            onClick = onRefresh,
        )

        TvAccountPill(
            account = ui.account,
            accent = accent,
            focusRequester = headerFallbackFocus,
            onClick = onOpenSignIn,
        )
    }
}

/**
 * Persistent footer player shown on every browse route while a track is
 * loaded. The metadata area (artwork, title, artist and the "Now Playing"
 * hint) is the quick route into the full-screen player; the transport
 * buttons next to it stay usable without leaving the current screen, as on
 * the phone and car mini players. The bar itself is not one big click
 * target on purpose: on TV the focus has to land on individual controls,
 * and a focusable container would swallow the D-pad navigation between them.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvNowPlayingBar(
    vm: MainViewModel,
    playback: PlaybackState,
    accent: Color,
    onOpenNowPlaying: () -> Unit,
) {
    val track = playback.currentTrack ?: return
    val focusMemory = LocalTvFocusMemory.current
    val openFocus = remember { FocusRequester() }
    TvFocusKey(openFocus, "footer:open-now-playing")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(YtmTokens.PlayerBarShape)
            .background(Color(0xF214111A))
            .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PlayerBarShape),
    ) {
        TvFooterTopLine()
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TvSurface(
                onClick = onOpenNowPlaying,
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = accent.copy(alpha = 0.22f),
                    contentColor = YtmTokens.Text,
                    focusedContentColor = YtmTokens.Text,
                ),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = RoundedCornerShape(12.dp)),
                ),
                scale = tvFocusScale(1f),
                modifier = Modifier
                    .weight(1f)
                    .tvFocusZoom(1.02f)
                    .focusRequester(openFocus)
                    .onFocusChanged {
                        if (it.isFocused) focusMemory?.targetKey = "footer:open-now-playing"
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvThumb(
                        url = track.thumbUrl,
                        contentDescription = track.title,
                        size = 54.dp,
                        shape = YtmTokens.ThumbShape,
                        background = YtmTokens.GlassPanel,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (playback.isBuffering) {
                                // Determinate on purpose: an indeterminate
                                // spinner animates continuously while
                                // buffering, costing constant frames in browse.
                                CircularProgressIndicator(
                                    progress = { 0.75f },
                                    color = accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = if (playback.isPlaying) accent else YtmTokens.TextDim,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = YtmTokens.Text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (track.artists.isNotBlank()) {
                            Text(
                                text = track.artists,
                                style = MaterialTheme.typography.bodySmall,
                                color = YtmTokens.TextDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Open Now Playing",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            TvCircleIconBtn(
                icon = if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                desc = "Like",
                accent = accent,
                active = track.liked,
                sizeDp = 48,
            ) { vm.player.toggleCurrentLike() }

            TvCircleIconBtn(
                icon = Icons.Rounded.SkipPrevious,
                desc = "Previous",
                accent = accent,
                sizeDp = 48,
            ) { vm.player.skipPrevious() }

            TvCircleIconBtn(
                icon = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                desc = "Play/Pause",
                accent = accent,
                active = true,
                sizeDp = 54,
            ) { vm.player.togglePlayPause() }

            TvCircleIconBtn(
                icon = Icons.Rounded.SkipNext,
                desc = "Next",
                accent = accent,
                sizeDp = 48,
            ) { vm.player.skipNext() }
        }
    }
}

/**
 * Static separator line along the top edge of the footer bar.
 *
 * Deliberately shows no live progress. Measured on the Chromecast:
 * every periodic redraw here costs a full ~34ms GPU composite frame
 * on this hardware, and any redraw cadence (the ~30fps position
 * ticker, a 4Hz bucket, even a 1Hz poll) rendered idle browse while
 * music played at 13-456 frames per 12s vs 0 frames in the pre-footer
 * build — and those hitch frames land inside focus/screen animations,
 * which reads as UI lag. The footer therefore never invalidates on a
 * timer; live position stays on the Now Playing screen, which owns
 * the 30fps ticker for karaoke/seek.
 */
@Composable
private fun TvFooterTopLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(Color.White.copy(alpha = 0.12f)),
    )
}

/**
 * Account chip for the TV header: avatar (photo or initial) plus the account
 * name ellipsized inside a fixed budget, so long names shorten gracefully
 * instead of being pushed off screen by the other header items.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvAccountPill(
    account: FfiAccountInfo,
    accent: Color,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val focusMemory = LocalTvFocusMemory.current
    val defaultFocus = remember { FocusRequester() }
    val pillFocus = focusRequester ?: defaultFocus
    TvFocusKey(pillFocus, "header:account")
    val signedIn = account.signedIn
    val name = account.name.ifBlank { if (signedIn) "Account" else "Sign in" }
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(999.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor = accent.copy(alpha = 0.34f),
            contentColor = YtmTokens.Text,
            focusedContentColor = YtmTokens.Text,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, YtmTokens.GlassBorder), shape = RoundedCornerShape(999.dp)),
            focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = RoundedCornerShape(999.dp)),
        ),
        scale = tvFocusScale(1f),
        modifier = Modifier
            .tvFocusZoom(1.05f)
            .focusRequester(pillFocus)
            .onFocusChanged {
                if (it.isFocused) focusMemory?.targetKey = "header:account"
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val avatarUrl = account.avatarUrl
            if (signedIn && !avatarUrl.isNullOrBlank()) {
                TvThumb(
                    url = avatarUrl,
                    contentDescription = name,
                    size = 30.dp,
                    shape = CircleShape,
                )
            } else if (signedIn) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = name.firstOrNull()?.uppercase() ?: "A",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = YtmTokens.TextDim,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = YtmTokens.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvActionPill(
    label: String,
    icon: ImageVector?,
    accent: Color,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    memoryKey: String? = null,
    onClick: () -> Unit,
) {
    val focusMemory = LocalTvFocusMemory.current
    val defaultFocus = remember { FocusRequester() }
    val pillFocus = focusRequester ?: defaultFocus
    TvFocusKey(pillFocus, memoryKey)
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(999.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = accent.copy(alpha = 0.34f),
            contentColor = YtmTokens.Text,
            focusedContentColor = YtmTokens.Text,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(1.dp, if (selected) accent else YtmTokens.GlassBorder),
                shape = RoundedCornerShape(999.dp),
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = RoundedCornerShape(999.dp)),
        ),
        scale = tvFocusScale(1f),
        modifier = modifier
            .tvFocusZoom(1.05f)
            .focusRequester(pillFocus)
            .onFocusChanged {
                if (it.isFocused && memoryKey != null) focusMemory?.targetKey = memoryKey
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TvRouteBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    onRequestSignIn: () -> Unit,
    onRequestVoiceSearch: (() -> Unit)?,
    onRequestRecognizeSong: (() -> Unit)?,
    drawerOpen: () -> Boolean = { false },
) {
    when (val route = ui.currentRoute) {
        AppRoute.Home -> TvHomeBody(vm, ui, playback, accent, drawerOpen)
        AppRoute.Explore -> TvExploreBody(vm, ui, playback, accent)
        is AppRoute.Mood -> TvMoodBody(vm, ui, playback, accent, route.params)
        AppRoute.Search -> TvSearchBody(vm, ui, playback, accent, onRequestVoiceSearch, onRequestRecognizeSong)
        AppRoute.Library -> TvLibraryBody(vm, ui, playback, accent, onRequestSignIn)
        is AppRoute.Collection -> TvCollectionBody(vm, ui, playback, accent)
        is AppRoute.Artist -> TvArtistBody(vm, ui, playback, accent)
        is AppRoute.SearchSection -> TvSearchSectionBody(vm, ui, playback, accent)
        AppRoute.Settings -> TvSettingsBody(vm, ui, playback, accent, onRequestSignIn)
    }
}

@Composable
private fun TvHomeBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    drawerOpen: () -> Boolean = { false },
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Hero rotation must not fight the user for frames while they browse:
    // a crossfade over the 720p artwork costs a burst of full-width redraws
    // exactly when focus/scroll animations need them. Pause it while the
    // list is scrolling or the hero has been scrolled past the first item.
    val heroRotationPaused by remember(listState, drawerOpen) {
        derivedStateOf {
            listState.isScrollInProgress || listState.firstVisibleItemIndex > 0 || drawerOpen()
        }
    }
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
    }
    LaunchedEffect(shouldLoadMore, ui.homeFeed?.continuation) {
        if (shouldLoadMore && ui.homeFeed?.continuation != null) {
            vm.loadMoreHome()
        }
    }

    if (ui.homeLoading && ui.homeFeed == null) {
        TvLoadingBox(accent)
        return
    }
    val err = ui.homeError
    if (err != null && ui.homeFeed == null) {
        TvErrorBox(err, accent) { vm.loadHome(ui.selectedMoodParams) }
        return
    }
    val feed = ui.homeFeed ?: return
    val heroes = remember(feed) { buildTvHeroes(feed.shelves) }
    val heroPlayFocus = remember { FocusRequester() }
    // Saveable so returning from Now Playing (which disposes this tree) does
    // not re-run the landing effect, steal focus to the hero, and scroll the
    // feed back to the very top.
    var heroFocusRequested by rememberSaveable { mutableStateOf(false) }

    // Landing on Home should put the remote straight on the banner's Play
    // action. The hero's own focus handling scrolls the feed to the very
    // top so the whole banner stays in frame (see TvHomeHero).
    LaunchedEffect(heroes.isNotEmpty()) {
        if (heroes.isEmpty() || heroFocusRequested) return@LaunchedEffect
        heroFocusRequested = true
        delay(180)
        runCatching { heroPlayFocus.requestFocus() }
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        if (heroes.isNotEmpty()) {
            item(key = "hero", contentType = "hero") {
                TvHomeHero(
                    heroes = heroes,
                    accent = accent,
                    playFocus = heroPlayFocus,
                    pauseRotation = { heroRotationPaused },
                    onActionFocused = {
                        scope.launch { listState.scrollToItem(0, 0) }
                    },
                    onPlay = { hero ->
                        val track = hero.track
                        if (track != null) {
                            playTrackAndOpenPlayer(vm, listOf(track), 0, playback.currentTrack?.id)
                        } else {
                            hero.card?.let(vm::openCard)
                        }
                    },
                    onOpen = { hero ->
                        val card = hero.card
                        val track = hero.track
                        val albumId = track?.albumId
                        val artistId = track?.artistId
                        when {
                            card != null -> vm.openCard(card)
                            albumId != null -> vm.pushRoute(
                                AppRoute.Collection(albumId, isAlbum = true, title = track.album ?: "Album"),
                            )
                            artistId != null -> vm.pushRoute(
                                AppRoute.Artist(artistId, track.artists),
                            )
                        }
                    },
                )
            }
        }
        if (feed.chips.isNotEmpty()) {
            item(key = "chips", contentType = "chips") {
                TvMoodChipsRow(feed.chips, accent) { chip -> vm.loadHome(chip.params) }
            }
        }
        tvShelfItems(
            feed.shelves.filter { it.title !in ui.hiddenHomeSections },
            playback.currentTrack?.id,
            accent,
            vm,
            "home",
            onHideSection = vm::hideHomeSection,
        )
        if (ui.homeLoadingMore) {
            item(key = "loading-more", contentType = "loading") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}

private data class TvHeroItem(
    val key: String,
    val kicker: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val explicit: Boolean,
    val card: FfiCard?,
    val track: FfiTrack?,
) {
    val hasDetails: Boolean
        get() = card != null || track?.albumId != null || track?.artistId != null
}

/**
 * Picks a handful of things to feature from the top of Home. Shelf titles are
 * localized, so this goes by position: the first cards from the first shelves
 * (Listen again / mixes / new releases) plus the first songs shelf (Quick picks).
 */
private fun buildTvHeroes(shelves: List<FfiShelf>): List<TvHeroItem> {
    val out = mutableListOf<TvHeroItem>()
    shelves.filter { it.cards.isNotEmpty() }.take(3).forEach { shelf ->
        shelf.cards.take(2).forEach { card ->
            val key = "card:${card.targetKind}:${card.targetId}"
            if (out.size < 6 && out.none { it.key == key }) {
                // Some first-shelf cards carry no title, only a descriptive
                // subtitle (or a playable song). Prefer a real title for the
                // big hero text and drop the subtitle rather than repeating it.
                val songTitle = card.songTrack?.title?.takeIf { it.isNotBlank() }
                val heroTitle = card.title.ifBlank { songTitle ?: card.subtitle }
                val heroSubtitle = if (card.title.isBlank()) "" else card.subtitle
                out += TvHeroItem(
                    key = key,
                    kicker = shelf.title,
                    title = heroTitle,
                    subtitle = heroSubtitle,
                    imageUrl = card.thumbUrl ?: card.songTrack?.thumbUrl,
                    explicit = card.explicit,
                    card = card,
                    track = card.songTrack,
                )
            }
        }
    }
    val trackShelf = shelves.firstOrNull { it.tracks.isNotEmpty() }
    trackShelf?.tracks?.take(2)?.forEach { track ->
        val duplicate = out.any { it.key == "track:${track.id}" || it.track?.id == track.id }
        if (out.size < 6 && !duplicate) {
            out += TvHeroItem(
                key = "track:${track.id}",
                kicker = trackShelf.title,
                title = track.title,
                subtitle = track.artists,
                imageUrl = track.thumbUrl,
                explicit = track.explicit,
                card = null,
                track = track,
            )
        }
    }
    return out
}

private fun heroImageUrl(url: String?): String? {
    if (url == null) return null
    if (!url.contains("googleusercontent.com") && !url.contains("ggpht.com")) return url
    val cut = url.lastIndexOf('=')
    if (cut <= 0) return url
    return url.substring(0, cut) + "=w1280-h720-l90-rj"
}

@Composable
private fun TvHomeHero(
    heroes: List<TvHeroItem>,
    accent: Color,
    playFocus: FocusRequester,
    pauseRotation: () -> Boolean = { false },
    onActionFocused: () -> Unit = {},
    onPlay: (TvHeroItem) -> Unit,
    onOpen: (TvHeroItem) -> Unit,
) {
    if (heroes.isEmpty()) return
    var index by remember(heroes) { mutableIntStateOf(0) }
    var focusPaused by remember { mutableStateOf(false) }
    var focusedAction by remember { mutableIntStateOf(0) }
    val reduceMotion = LocalTvReduceMotion.current
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow
        .collectAsStateWithLifecycle()
    // Scrims are identical for every slide, so build them once and draw them
    // above the crossfade instead of once per animating layer.
    val horizontalScrim = remember {
        Brush.horizontalGradient(
            0f to YtmTokens.Bg.copy(alpha = 0.96f),
            0.46f to YtmTokens.Bg.copy(alpha = 0.72f),
            1f to Color.Transparent,
        )
    }
    val verticalScrim = remember {
        Brush.verticalGradient(
            0.55f to Color.Transparent,
            1f to YtmTokens.Bg.copy(alpha = 0.78f),
        )
    }
    val canRotate = heroes.size > 1 && !reduceMotion && !focusPaused && !pauseRotation() &&
        lifecycleState == Lifecycle.State.RESUMED

    LaunchedEffect(canRotate, heroes) {
        if (!canRotate) return@LaunchedEffect
        while (true) {
            delay(7_000)
            index = (index + 1) % heroes.size
        }
    }

    val hero = heroes[index.coerceIn(0, heroes.lastIndex)]

    // Fetch only the upcoming slide ahead of time, not the whole pool.
    LaunchedEffect(index, heroes) {
        if (heroes.size < 2) return@LaunchedEffect
        val nextUrl = heroImageUrl(heroes[(index + 1) % heroes.size].imageUrl) ?: return@LaunchedEffect
        context.imageLoader.enqueue(
            ImageRequest.Builder(context).data(nextUrl).size(1280, 720).build(),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(YtmTokens.PanelShape)
            .onFocusChanged { focusPaused = it.hasFocus }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || heroes.size < 2) {
                    return@onPreviewKeyEvent false
                }
                val lastAction = if (hero.hasDetails) 1 else 0
                val previous = event.key == Key.DirectionLeft && focusedAction == 0
                val next = event.key == Key.DirectionRight && focusedAction == lastAction
                if (!previous && !next) return@onPreviewKeyEvent false
                index = if (previous) {
                    (index - 1 + heroes.size) % heroes.size
                } else {
                    (index + 1) % heroes.size
                }
                // The Details action can disappear on the next slide; keep the
                // remote on Play instead of dropping focus.
                focusedAction = 0
                runCatching { playFocus.requestFocus() }
                true
            },
    ) {
        // Only the artwork crossfades; copy and action buttons live outside
        // the animation so a slide change can never clip them or destroy the
        // focused node.
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                // Shorter crossfade: two stacked 720p artworks plus gradients
                // are among the most expensive frames on low-end TV GPUs.
                fadeIn(tween(if (reduceMotion) 0 else 220)) togetherWith
                    fadeOut(tween(if (reduceMotion) 0 else 220))
            },
            label = "tv_hero",
        ) { shown ->
            val item = heroes[shown.coerceIn(0, heroes.lastIndex)]
            val request = remember(item.imageUrl) {
                ImageRequest.Builder(context)
                    .data(heroImageUrl(item.imageUrl))
                    .size(1280, 720)
                    .crossfade(false)
                    .build()
            }
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = request,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Static scrims over the crossfading artwork. Keeping them out of the
        // animation halves the full-screen gradient work on every fade frame.
        Box(modifier = Modifier.fillMaxSize().background(horizontalScrim))
        Box(modifier = Modifier.fillMaxSize().background(verticalScrim))

        // Copy lives outside the artwork animation (like the action buttons)
        // so a slide change can never clip it; it simply fades back in.
        val textFade = remember { Animatable(1f) }
        LaunchedEffect(index) {
            textFade.snapTo(0f)
            textFade.animateTo(1f, animationSpec = tween(if (reduceMotion) 0 else 220))
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 30.dp, top = 22.dp, end = 30.dp)
                .widthIn(max = 640.dp)
                .graphicsLayer { alpha = textFade.value },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hero.kicker.isNotBlank()) {
                Text(
                    text = hero.kicker.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = hero.title,
                style = MaterialTheme.typography.headlineMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (hero.subtitle.isNotBlank()) {
                Text(
                    text = hero.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 30.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvActionPill(
                label = if (hero.track != null) "Play" else "Open",
                icon = if (hero.track != null) Icons.Rounded.PlayArrow else null,
                accent = accent,
                selected = true,
                focusRequester = playFocus,
                memoryKey = "hero:play",
                modifier = Modifier.onFocusChanged {
                    if (it.isFocused) {
                        focusedAction = 0
                        // Keep the whole banner in frame: without this the
                        // lazy list scrolls just enough to show the pill,
                        // cropping the copy at the top under the header.
                        onActionFocused()
                    }
                },
                onClick = { onPlay(hero) },
            )
            if (hero.hasDetails) {
                TvActionPill(
                    label = "Details",
                    icon = null,
                    accent = accent,
                    memoryKey = "hero:details",
                    modifier = Modifier.onFocusChanged {
                        if (it.isFocused) {
                            focusedAction = 1
                            onActionFocused()
                        }
                    },
                    onClick = { onOpen(hero) },
                )
            }
            if (hero.explicit) {
                Text(
                    text = "Explicit",
                    style = MaterialTheme.typography.labelSmall,
                    color = YtmTokens.TextFaint,
                )
            }
        }

        if (heroes.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                heroes.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .size(if (i == index) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (i == index) accent else Color.White.copy(alpha = 0.35f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun TvExploreBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
) {
    if (ui.exploreLoading && ui.exploreFeed == null) {
        TvLoadingBox(accent)
        return
    }
    val exp = ui.exploreFeed ?: run {
        TvErrorBox("Unable to load Explore.", accent) { vm.loadExplore() }
        return
    }
    // Desktop order: New releases, Top songs, Charts, then each Moods & genres group.
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(22.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        if (exp.newReleases.isNotEmpty()) {
            item {
                TvCardRowSection(
                    if (ui.account.signedIn) "New releases for you" else "New releases",
                    exp.newReleases,
                    accent,
                ) { vm.openCard(it) }
            }
        }
        if (exp.chartsSongs.isNotEmpty()) {
            item(key = "top-songs-header") {
                Text("Top songs", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
            }
            itemsIndexed(
                items = exp.chartsSongs.take(15),
                key = { idx, track -> "chart-${track.id}-$idx" },
                contentType = { _, _ -> "track-row" },
            ) { idx, track ->
                TvTrackRow(
                    track = track,
                    index = idx + 1,
                    isPlaying = playback.currentTrack?.id == track.id,
                    accent = accent,
                    onClick = { playTrackAndOpenPlayer(vm, exp.chartsSongs, idx, playback.currentTrack?.id) },
                    onMore = { vm.openTrackMenu(track) },
                )
            }
        }
        if (exp.chartsPlaylists.isNotEmpty()) {
            item {
                TvCardRowSection("Charts", exp.chartsPlaylists, accent) { vm.openCard(it) }
            }
        }
        for (group in exp.moods) {
            item(key = "mood-group-${group.title}") {
                TvMoodGroupSection(group = group, accent = accent) { mood ->
                    vm.pushRoute(AppRoute.Mood(mood.title, mood.params))
                }
            }
        }
    }
}

/** One Moods & genres group on TV: heading, then category buttons with their colour stripe. */
@Composable
private fun TvMoodGroupSection(
    group: uniffi.ytm_android_ffi.FfiMoodGroup,
    accent: Color,
    onMoodClick: (uniffi.ytm_android_ffi.FfiMood) -> Unit,
) {
    Column {
        Text(group.title, style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            group.moods.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { mood ->
                        TvSurface(
                            onClick = { onMoodClick(mood) },
                            shape = ClickableSurfaceDefaults.shape(YtmTokens.CardShape),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color.White.copy(alpha = 0.05f),
                                focusedContainerColor = accent.copy(alpha = 0.25f),
                                contentColor = YtmTokens.Text,
                                focusedContentColor = YtmTokens.Text,
                            ),
                            border = ClickableSurfaceDefaults.border(
                                focusedBorder = Border(BorderStroke(2.dp, accent), shape = YtmTokens.CardShape),
                            ),
                            modifier = Modifier.width(230.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height(48.dp)
                                        .background(Color(mood.colorArgb.toLong())),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    mood.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = YtmTokens.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMoodBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    params: String,
) {
    if (ui.moodLoading) {
        TvLoadingBox(accent)
        return
    }
    if (ui.moodShelves.isEmpty()) {
        TvErrorBox("No shelves returned for this mood.", accent) { vm.refreshCurrent() }
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        tvShelfItems(ui.moodShelves, playback.currentTrack?.id, accent, vm, "mood")
    }
}

@Composable
private fun TvSearchBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    onRequestVoiceSearch: (() -> Unit)?,
    onRequestRecognizeSong: (() -> Unit)?,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val boundsHolder = LocalSearchBarBounds.current
    val searchFieldFocus = remember { FocusRequester() }
    TvFocusKey(searchFieldFocus, "search:field")
    val submitAndUnfocus: (String?) -> Unit = { overrideQuery ->
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        if (overrideQuery != null) vm.submitSearch(overrideQuery) else vm.submitSearch()
    }
    DisposableEffect(boundsHolder) {
        onDispose { boundsHolder?.boundsInRoot = Rect.Zero }
    }
    val mergedTerms = remember(ui.searchQuery, ui.recentSearches, ui.suggestions) {
        mergeSearchSuggestions(
            query = ui.searchQuery,
            recentSearches = ui.recentSearches,
            remoteTerms = ui.suggestions?.terms.orEmpty(),
        )
    }
    val showSuggestionsPanel = ui.searchFocused || (ui.searchResults == null && !ui.searchLoading)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { boundsHolder?.boundsInRoot = it.boundsInRoot() }
                .height(48.dp)
                .clip(YtmTokens.SearchPillShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.SearchPillShape)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = YtmTokens.TextDim)
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (ui.searchQuery.isEmpty()) {
                    Text(
                        text = "Search songs, albums, artists...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = YtmTokens.TextFaint,
                    )
                }
                BasicTextField(
                    value = ui.searchQuery,
                    onValueChange = { vm.updateSearchQuery(it) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = YtmTokens.Text),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { submitAndUnfocus(null) },
                        onDone = { submitAndUnfocus(null) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFieldFocus)
                        .onFocusChanged { vm.setSearchFocused(it.isFocused) },
                )
            }
            if (ui.searchQuery.isNotEmpty()) {
                TvActionPill("Go", null, accent) { submitAndUnfocus(null) }
                if (onRequestVoiceSearch != null) {
                    Spacer(Modifier.width(8.dp))
                }
            }
            if (onRequestVoiceSearch != null) {
                TvActionPill(stringResource(R.string.voice_search_label), Icons.Rounded.Mic, accent) {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onRequestVoiceSearch()
                }
            }
            if (onRequestRecognizeSong != null) {
                if (onRequestVoiceSearch != null) {
                    Spacer(Modifier.width(8.dp))
                }
                TvActionPill(stringResource(R.string.recognize_song_label), Icons.Rounded.Headphones, accent) {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onRequestRecognizeSong()
                }
            }
        }

        if (ui.searchLoading) {
            TvLoadingBox(accent)
        } else if (showSuggestionsPanel) {
            val hits = ui.suggestions?.hits.orEmpty()
            if (mergedTerms.isNotEmpty() || (ui.searchQuery.isNotBlank() && hits.isNotEmpty())) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (ui.searchQuery.isBlank() && ui.recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Recent searches",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = YtmTokens.TextDim,
                                )
                                TvActionPill("Clear history", Icons.Rounded.Close, accent) {
                                    vm.clearRecentSearches()
                                }
                            }
                        }
                    }
                    itemsIndexed(
                        items = mergedTerms,
                        key = { idx, item -> "suggest-${item.isHistory}-${item.text}-$idx" },
                        contentType = { _, _ -> "icon-row" },
                    ) { _, item ->
                        TvIconRow(
                            text = item.text,
                            accent = accent,
                            leadingIcon = if (item.isHistory) Icons.Rounded.History else Icons.Rounded.Search,
                            onClick = { submitAndUnfocus(item.text) },
                        )
                    }
                    if (ui.searchQuery.isNotBlank() && hits.isNotEmpty()) {
                        item {
                            TvCardRowSection("Top matches", hits, accent) { card ->
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                vm.openCard(card)
                            }
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Use the TV keyboard or voice remote in the search bar above.",
                        color = YtmTokens.TextDim,
                    )
                }
            }
        } else {
            val res = ui.searchResults
            if (res == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Use the TV keyboard or voice remote in the search bar above.",
                        color = YtmTokens.TextDim,
                    )
                }
            } else {
                val visibleVideos = if (ui.hideVideosInSearch) emptyList() else res.videos
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    if (ui.account.signedIn) {
                        item(key = "search-scopes") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                for ((scope, label) in listOf("everywhere" to "Everywhere", "library" to "Your library", "uploads" to "Your uploads")) {
                                    TvActionPill(label, null, accent, selected = ui.searchScope == scope, memoryKey = "search-scope-$scope") {
                                        vm.setSearchScope(scope)
                                    }
                                }
                            }
                        }
                    }
                    if (ui.searchScope != "everywhere") {
                        val scoped = ui.scopedResults
                        if (ui.scopedLoading && scoped == null) {
                            item(key = "search-scoped-loading") { TvLoadingBox(accent) }
                        } else if (scoped != null) {
                            val scopedTracks = scoped.tracks + scoped.episodes
                            if (scoped.cards.isNotEmpty()) {
                                item { TvCardRowSection("Pages", scoped.cards, accent) { vm.openCard(it) } }
                            }
                            itemsIndexed(
                                items = scopedTracks,
                                key = { idx, track -> "search-scoped-${track.id}-$idx" },
                                contentType = { _, _ -> "track-row" },
                            ) { idx, track ->
                                TvTrackRow(
                                    track = track,
                                    index = idx + 1,
                                    isPlaying = playback.currentTrack?.id == track.id,
                                    accent = accent,
                                    onClick = { playTrackAndOpenPlayer(vm, scopedTracks, idx, playback.currentTrack?.id) },
                                    onMore = { vm.openTrackMenu(track) },
                                )
                            }
                            if (scopedTracks.isEmpty() && scoped.cards.isEmpty() && !ui.scopedLoading) {
                                item(key = "search-scoped-empty") {
                                    Text("Nothing found in ${if (ui.searchScope == "uploads") "your uploads" else "your library"}", color = YtmTokens.TextDim)
                                }
                            }
                        }
                    } else {
                    // YouTube Music's own lead for the words typed (desktop #962).
                    if (res.showingFor != null) {
                        item(key = "search-showing-for") {
                            Text(
                                "Showing results for \"${res.showingFor}\"",
                                color = YtmTokens.TextDim,
                            )
                        }
                    } else if (res.didYouMean != null) {
                        item(key = "search-did-you-mean") {
                            TvActionPill("Did you mean: ${res.didYouMean}", null, accent, memoryKey = "search-did-you-mean") {
                                vm.submitSearch(res.didYouMean!!)
                            }
                        }
                    }
                    if (res.top != null) {
                        item(key = "search-top") {
                            TvCardRowSection("Top result", listOf(res.top!!), accent) { vm.openCard(it) }
                        }
                    }
                    if (res.songs.isNotEmpty()) {
                        item(key = "search-songs-header") {
                            Text("Songs", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
                        }
                        itemsIndexed(
                            items = res.songs,
                            key = { idx, track -> "search-song-${track.id}-$idx" },
                            contentType = { _, _ -> "track-row" },
                        ) { idx, track ->
                            TvTrackRow(
                                track = track,
                                index = idx + 1,
                                isPlaying = playback.currentTrack?.id == track.id,
                                accent = accent,
                                onClick = { playTrackAndOpenPlayer(vm, res.songs, idx, playback.currentTrack?.id) },
                                onMore = { vm.openTrackMenu(track) },
                            )
                        }
                    }
                    if (res.albums.isNotEmpty()) {
                        item { TvCardRowSection("Albums", res.albums, accent) { vm.openCard(it) } }
                        item(key = "search-albums-all") {
                            TvActionPill("Show all albums", null, accent, memoryKey = "search:all-albums") {
                                vm.openSearchSection(ui.searchQuery, "albums")
                            }
                        }
                    }
                    if (res.artists.isNotEmpty()) {
                        item { TvCardRowSection("Artists", res.artists, accent) { vm.openCard(it) } }
                        item(key = "search-artists-all") {
                            TvActionPill("Show all artists", null, accent, memoryKey = "search:all-artists") {
                                vm.openSearchSection(ui.searchQuery, "artists")
                            }
                        }
                    }
                    if (res.playlists.isNotEmpty()) {
                        item { TvCardRowSection("Playlists", res.playlists, accent) { vm.openCard(it) } }
                        item(key = "search-playlists-all") {
                            TvActionPill("Show all playlists", null, accent, memoryKey = "search:all-playlists") {
                                vm.openSearchSection(ui.searchQuery, "playlists")
                            }
                        }
                    }
                    if (visibleVideos.isNotEmpty()) {
                        item(key = "search-videos-header") {
                            Text("Videos", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
                        }
                        itemsIndexed(
                            items = visibleVideos,
                            key = { idx, track -> "search-video-${track.id}-$idx" },
                            contentType = { _, _ -> "track-row" },
                        ) { idx, track ->
                            TvTrackRow(
                                track = track,
                                index = idx + 1,
                                isPlaying = playback.currentTrack?.id == track.id,
                                accent = accent,
                                onClick = { playTrackAndOpenPlayer(vm, visibleVideos, idx, playback.currentTrack?.id) },
                                onMore = { vm.openTrackMenu(track) },
                            )
                        }
                        item(key = "search-videos-all") {
                            TvActionPill("Show all videos", null, accent, memoryKey = "search:all-videos") {
                                vm.openSearchSection(ui.searchQuery, "videos")
                            }
                        }
                    }
                    item(key = "search-songs-all") {
                        TvActionPill("Show all songs", null, accent, memoryKey = "search:all-songs") {
                            vm.openSearchSection(ui.searchQuery, "songs")
                        }
                    }
                    } // everywhere scope
                }
            }
        }
    }
}

@Composable
private fun TvLibraryBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    onRequestSignIn: () -> Unit,
) {
    if (!ui.account.signedIn) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sign in to access your YouTube Music library", style = MaterialTheme.typography.titleLarge, color = YtmTokens.Text)
                Spacer(Modifier.height(10.dp))
                Text("Scan a QR code from your phone on the same Wi-Fi — no password typing on TV.", color = YtmTokens.TextDim)
                Spacer(Modifier.height(18.dp))
                TvActionPill("Sign in with Phone QR", null, accent, selected = true, onClick = onRequestSignIn)
            }
        }
        return
    }
    if (ui.libraryLoading && ui.library == null) {
        TvLoadingBox(accent)
        return
    }
    val lib = ui.library ?: run {
        TvErrorBox("Library empty or failed to load.", accent) { vm.loadLibrary() }
        return
    }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (ui.showPodcasts) vm.loadPodcasts()
        vm.loadUploads()
    }
    LaunchedEffect(playback.downloadedVersion) {
        vm.refreshDownloads()
    }
    val uploadContext = LocalContext.current
    val uploadScope = rememberCoroutineScope()
    val importPlaylistLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            uploadScope.launch {
                val picked = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        var displayName = "Imported playlist"
                        uploadContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                            }
                        }
                        val bytes = uploadContext.contentResolver.openInputStream(uri)?.readBytes() ?: return@runCatching null
                        if (bytes.size > 2 * 1024 * 1024) null else displayName to bytes.toString(Charsets.UTF_8)
                    }.getOrNull()
                }
                if (picked != null) {
                    vm.importPlaylistText(picked.first, picked.second)
                } else {
                    vm.showToast("Couldn't read that file")
                }
            }
        }
    }
    val uploadLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            uploadScope.launch {
                val path = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        var displayName = "upload"
                        uploadContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                            }
                        }
                        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "upload" }
                        val dest = java.io.File(uploadContext.cacheDir, "upload_$safeName")
                        uploadContext.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { input.copyTo(it) }
                        } ?: return@runCatching null
                        dest.absolutePath
                    }.getOrNull()
                }
                if (path != null) vm.uploadTrackFile(path) else vm.showToast("Couldn't read that file")
            }
        }
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "library-new-playlist") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvActionPill("New playlist", null, accent, memoryKey = "library:new-playlist") {
                    showCreatePlaylist = true
                }
                TvActionPill("Import playlist", null, accent, memoryKey = "library:import-playlist") {
                    importPlaylistLauncher.launch(arrayOf("text/*", "application/json", "text/csv"))
                }
            }
        }
        if (lib.playlists.isNotEmpty()) {
            item { TvCardRowSection("Playlists", lib.playlists, accent) { vm.openCard(it) } }
        }
        if (lib.albums.isNotEmpty()) {
            item { TvCardRowSection("Saved albums", lib.albums, accent) { vm.openCard(it) } }
        }
        if (lib.artists.isNotEmpty()) {
            item { TvCardRowSection("Artists", lib.artists, accent) { vm.openCard(it) } }
        }
        if (ui.showPodcasts) {
            if (ui.podcastsLoading && ui.podcasts.isEmpty()) {
                item(key = "library-podcasts-loading") { TvLoadingBox(accent) }
            } else if (ui.podcasts.isNotEmpty()) {
                item { TvCardRowSection("Podcasts", ui.podcasts, accent) { vm.openCard(it) } }
            }
        }
        item(key = "library-uploads-header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your uploads", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TvActionPill("Upload music", null, accent, memoryKey = "library:upload") {
                    uploadLauncher.launch(arrayOf("audio/*"))
                }
            }
        }
        if (ui.uploads.isEmpty() && !ui.uploadsLoading) {
            item(key = "library-uploads-empty") {
                Text("Nothing uploaded yet", color = YtmTokens.TextDim)
            }
        }
        itemsIndexed(
            items = ui.uploads,
            key = { idx, track -> "library-upload-${track.id}-$idx" },
            contentType = { _, _ -> "track-row" },
        ) { idx, track ->
            TvTrackRow(
                track = track,
                index = idx + 1,
                isPlaying = playback.currentTrack?.id == track.id,
                accent = accent,
                onClick = { playTrackAndOpenPlayer(vm, ui.uploads, idx, playback.currentTrack?.id) },
                onMore = { vm.openTrackMenu(track, playlistId = "uploads") },
            )
        }
        if (ui.downloadedTracks.isNotEmpty()) {
            item(key = "library-downloads-header") {
                Text("Downloads", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            }
            itemsIndexed(
                items = ui.downloadedTracks,
                key = { idx, track -> "library-download-${track.id}-$idx" },
                contentType = { _, _ -> "track-row" },
            ) { idx, track ->
                TvTrackRow(
                    track = track,
                    index = idx + 1,
                    isPlaying = playback.currentTrack?.id == track.id,
                    accent = accent,
                    onClick = { playTrackAndOpenPlayer(vm, ui.downloadedTracks, idx, playback.currentTrack?.id) },
                    onMore = { vm.openTrackMenu(track) },
                    downloaded = true,
                )
            }
        }
        if (lib.history.isEmpty()) {
            item(key = "library-history-empty") {
                Column {
                    Text("Recent history", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
                    Spacer(Modifier.height(6.dp))
                    Text("Nothing here yet", color = YtmTokens.TextDim)
                }
            }
        }
        if (lib.history.isNotEmpty()) {
            item(key = "library-history-header") {
                Text("Recent history", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
            }
            itemsIndexed(
                items = lib.history,
                key = { idx, track -> "library-history-${track.id}-$idx" },
                contentType = { _, _ -> "track-row" },
            ) { idx, track ->
                TvTrackRow(
                    track = track,
                    index = idx + 1,
                    isPlaying = playback.currentTrack?.id == track.id,
                    accent = accent,
                    onClick = { playTrackAndOpenPlayer(vm, lib.history, idx, playback.currentTrack?.id) },
                    onMore = { vm.openTrackMenu(track) },
                )
            }
        }
    }
    if (showCreatePlaylist) {
        NewPlaylistDialog(
            accent = accent,
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name ->
                showCreatePlaylist = false
                vm.createPlaylist(name)
            },
        )
    }
}

@Composable
private fun TvCollectionBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
) {
    if (ui.collectionLoading && ui.collection == null) {
        TvLoadingBox(accent)
        return
    }
    val col = ui.collection ?: return
    var showExport by remember(col.id) { mutableStateOf(false) }
    var showEdit by remember(col.id) { mutableStateOf(false) }
    var showSort by remember(col.id) { mutableStateOf(false) }
    var showCollaborate by remember(col.id) { mutableStateOf(false) }
    var showDelete by remember(col.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val playAllFocus = remember { FocusRequester() }
    // Saveable so returning from Now Playing (which disposes this tree) does
    // not steal the remote back from where browsing resumed (see TvHomeBody).
    var playAllLandingRequested by rememberSaveable { mutableStateOf(false) }
    // Opening a playlist lands the remote on Play all, so one Select press
    // starts it instead of hunting through the header first.
    LaunchedEffect(col.id, col.tracks.isNotEmpty()) {
        if (col.tracks.isEmpty() || playAllLandingRequested) return@LaunchedEffect
        playAllLandingRequested = true
        delay(180)
        runCatching { playAllFocus.requestFocus() }
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvThumb(
                    url = col.thumbUrl,
                    contentDescription = col.title,
                    size = 156.dp,
                    shape = YtmTokens.CoverShape,
                )
                Spacer(Modifier.width(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(col.title, style = MaterialTheme.typography.headlineSmall, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
                    if (col.subtitle.isNotBlank()) {
                        Text(col.subtitle, style = MaterialTheme.typography.bodyMedium, color = YtmTokens.TextDim)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionPill("Play all", Icons.Rounded.PlayArrow, accent, selected = true, focusRequester = playAllFocus, memoryKey = "collection:play-all") {
                            if (col.tracks.isNotEmpty()) {
                                playTrackAndOpenPlayer(vm, col.tracks, 0, playback.currentTrack?.id)
                            }
                        }
                        TvActionPill("Shuffle", Icons.Rounded.Shuffle, accent, memoryKey = "collection:shuffle") {
                            if (col.tracks.isNotEmpty()) {
                                vm.player.playTracks(col.tracks.shuffled(), 0)
                                vm.setNowPlayingOpen(true)
                            }
                        }
                        if (!col.isAlbum) {
                            TvActionPill("Export", Icons.Rounded.Share, accent, memoryKey = "collection:export") {
                                showExport = true
                            }
                        }
                        if (ui.account.signedIn) {
                            val saved = vm.collectionSaved(col)
                            TvActionPill(
                                label = if (saved) "Saved" else "Save",
                                icon = if (saved) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircle,
                                accent = accent,
                                selected = saved,
                                memoryKey = "collection:save",
                            ) {
                                vm.toggleCollectionSaved(col)
                            }
                        }
                    }
                    if (col.owned && !col.isAlbum) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TvActionPill("Edit", null, accent, memoryKey = "collection:edit") { showEdit = true }
                            if (col.sorts.isNotEmpty()) {
                                TvActionPill("Sort", null, accent, memoryKey = "collection:sort") { showSort = true }
                            }
                            TvActionPill("Collaborate", null, accent, memoryKey = "collection:collaborate") { showCollaborate = true }
                            TvActionPill("Delete", null, accent, memoryKey = "collection:delete") { showDelete = true }
                        }
                    }
                }
            }
        }
        itemsIndexed(
            items = col.tracks,
            key = { idx, track -> "collection-${track.id}-$idx" },
            contentType = { _, _ -> "track-row" },
        ) { idx, track ->
            TvTrackRow(
                track = track,
                index = idx + 1,
                isPlaying = playback.currentTrack?.id == track.id,
                accent = accent,
                onClick = { playTrackAndOpenPlayer(vm, col.tracks, idx, playback.currentTrack?.id) },
                onMore = {
                    if (col.owned && !col.isAlbum) {
                        vm.openTrackMenu(
                            track = track,
                            playlistId = col.id,
                            setId = col.setIds.getOrNull(idx),
                            beforeSetId = col.setIds.getOrNull(idx - 1),
                            afterSetId = col.setIds.getOrNull(idx + 2),
                        )
                    } else {
                        vm.openTrackMenu(track)
                    }
                },
            )
        }
        if (col.owned && !col.isAlbum && (ui.playlistSuggestions.isNotEmpty() || ui.playlistSuggestionsLoading || !col.suggestionsToken.isNullOrBlank())) {
            item(key = "tv-suggestions-header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                ) {
                    Text(
                        text = "Suggested songs",
                        style = MaterialTheme.typography.titleMedium,
                        color = YtmTokens.Text,
                    )
                    TvActionPill(
                        label = if (ui.playlistSuggestionsLoading) "Loading..." else "Refresh",
                        icon = null,
                        accent = accent,
                        memoryKey = "collection:suggestions-refresh",
                    ) {
                        if (!ui.playlistSuggestionsLoading) vm.refreshPlaylistSuggestions()
                    }
                }
            }
            itemsIndexed(
                items = ui.playlistSuggestions,
                key = { idx, track -> "tv-suggestion-${track.id}-$idx" },
                contentType = { _, _ -> "track-row" },
            ) { idx, track ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        TvTrackRow(
                            track = track,
                            index = idx + 1,
                            isPlaying = playback.currentTrack?.id == track.id,
                            accent = accent,
                            onClick = { playTrackAndOpenPlayer(vm, ui.playlistSuggestions, idx, playback.currentTrack?.id) },
                            onMore = { vm.openTrackMenu(track) },
                        )
                    }
                    TvActionPill(
                        label = "Add",
                        icon = null,
                        accent = accent,
                        memoryKey = "collection:sug-add-${track.id}",
                    ) {
                        vm.addSuggestedToPlaylist(col.id, track)
                    }
                }
            }
        }
    }

    if (showEdit) {
        com.ytmrs.android.ui.screens.EditPlaylistDialog(
            vm = vm,
            col = col,
            accent = accent,
            onDismiss = { showEdit = false },
        )
    }
    if (showSort) {
        com.ytmrs.android.ui.screens.SortPlaylistDialog(
            sorts = col.sorts,
            accent = accent,
            onDismiss = { showSort = false },
            onSelect = { sort ->
                showSort = false
                vm.sortPlaylist(col.id, sort.actionsJson, sort.name)
            },
        )
    }
    if (showCollaborate) {
        com.ytmrs.android.ui.screens.CollaborateDialog(
            vm = vm,
            playlistId = col.id,
            accent = accent,
            onDismiss = { showCollaborate = false },
        )
    }
    if (showDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete this playlist?") },
            text = { Text("“${col.title}” will be deleted from your library. This can't be undone.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showDelete = false
                    vm.deletePlaylist(col.id)
                }) {
                    Text("Delete", color = Color(0xFFFF6B6B))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDelete = false }) {
                    Text("Cancel", color = YtmTokens.TextDim)
                }
            },
        )
    }

    if (showExport) {
        TvExportDialog(
            title = col.title,
            accent = accent,
            onSelect = { csv ->
                showExport = false
                vm.exportCollection(col.id, csv) { result ->
                    result.fold(
                        onSuccess = { export -> sharePlaylistExport(context, export) },
                        onFailure = { vm.showToast("Couldn't export this playlist") },
                    )
                }
            },
            onDismiss = { showExport = false },
        )
    }
}

@Composable
private fun TvArtistBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
) {
    if (ui.artistLoading && ui.artist == null) {
        TvLoadingBox(accent)
        return
    }
    val artist = ui.artist ?: return
    val playTopSongsFocus = remember { FocusRequester() }
    var playTopLandingRequested by rememberSaveable { mutableStateOf(false) }
    // Same landing as a playlist's Play all: open the artist, press Select.
    LaunchedEffect(artist.id, artist.topSongs.isNotEmpty()) {
        if (artist.topSongs.isEmpty() || playTopLandingRequested) return@LaunchedEffect
        playTopLandingRequested = true
        delay(180)
        runCatching { playTopSongsFocus.requestFocus() }
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TvThumb(
                    url = artist.thumbUrl,
                    contentDescription = artist.name,
                    size = 132.dp,
                    shape = CircleShape,
                )
                Spacer(Modifier.width(24.dp))
                Column {
                    Text(artist.name, style = MaterialTheme.typography.headlineSmall, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
                    val counts = listOfNotNull(
                        artist.subscribers?.let { "${compactCount(it, ui.contentLanguage)} subscribers" },
                        artist.monthlyAudience?.let { "${compactCount(it, ui.contentLanguage)} monthly listeners" },
                    )
                    if (counts.isNotEmpty()) {
                        Text(counts.joinToString(" • "), style = MaterialTheme.typography.bodyMedium, color = YtmTokens.TextDim)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (artist.topSongs.isNotEmpty()) {
                        TvActionPill("Play top songs", Icons.Rounded.PlayArrow, accent, selected = true, focusRequester = playTopSongsFocus, memoryKey = "artist:play-top") {
                            playTrackAndOpenPlayer(vm, artist.topSongs, 0, playback.currentTrack?.id)
                        }
                    }
                    if (ui.account.signedIn) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            TvActionPill(
                                label = if (artist.subscribed) "Subscribed" else "Subscribe",
                                icon = if (artist.subscribed) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                                accent = accent,
                                selected = artist.subscribed,
                                memoryKey = "artist:subscribe",
                            ) { vm.toggleSubscribe(artist) }
                            var pinned by remember(artist.id) { mutableStateOf<Boolean?>(null) }
                            LaunchedEffect(artist.id) {
                                vm.repository.fetchSpeedDialPinned("artist", artist.id).onSuccess { pinned = it }
                            }
                            TvCircleIconBtn(
                                icon = Icons.Rounded.PushPin,
                                desc = if (pinned == true) "Unpin from Speed dial" else "Pin to Speed dial",
                                accent = accent,
                                active = pinned == true,
                            ) {
                                val nowPinned = pinned != true
                                vm.setSpeedDial("artist", artist.id, nowPinned)
                                pinned = nowPinned
                            }
                        }
                    }
                }
            }
        }
        if (artist.topSongs.isNotEmpty()) {
            item(key = "artist-top-header") {
                Text("Top songs", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
            }
            itemsIndexed(
                items = artist.topSongs,
                key = { idx, track -> "artist-top-${track.id}-$idx" },
                contentType = { _, _ -> "track-row" },
            ) { idx, track ->
                TvTrackRow(
                    track = track,
                    index = idx + 1,
                    isPlaying = playback.currentTrack?.id == track.id,
                    accent = accent,
                    onClick = { playTrackAndOpenPlayer(vm, artist.topSongs, idx, playback.currentTrack?.id) },
                    onMore = { vm.openTrackMenu(track) },
                )
            }
        }
        tvShelfItems(
            artist.shelves,
            playback.currentTrack?.id,
            accent,
            vm,
            "artist",
            releaseOverrides = ui.releaseOverrides,
            releasesLoadingShelf = ui.releasesLoadingShelf,
            onMoreReleases = { idx, source -> vm.loadMoreReleases(artist, idx, source) },
        )
        val about = artist.description?.takeIf { it.isNotBlank() }
        if (about != null) {
            item(key = "artist-about") {
                Column {
                    Text("About", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
                    Spacer(Modifier.height(8.dp))
                    WikiCreditText(text = about)
                }
            }
        }
    }
}

@Composable
private fun TvSearchSectionBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
) {
    if (ui.sectionLoading && ui.sectionTracks.isEmpty() && ui.sectionCards.isEmpty()) {
        TvLoadingBox(accent)
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        if (ui.sectionCards.isNotEmpty()) {
            item(key = "section-cards") {
                TvCardRowSection("", ui.sectionCards, accent) { vm.openCard(it) }
            }
        }
        itemsIndexed(
            items = ui.sectionTracks,
            key = { idx, track -> "section-${track.id}-$idx" },
            contentType = { _, _ -> "track-row" },
        ) { idx, track ->
            TvTrackRow(
                track = track,
                index = idx + 1,
                isPlaying = playback.currentTrack?.id == track.id,
                accent = accent,
                onClick = { playTrackAndOpenPlayer(vm, ui.sectionTracks, idx, playback.currentTrack?.id) },
                onMore = { vm.openTrackMenu(track) },
            )
        }
        if (ui.sectionTracks.isEmpty() && ui.sectionCards.isEmpty() && !ui.sectionLoading) {
            item(key = "section-empty") {
                Text("Nothing found", color = YtmTokens.TextDim)
            }
        }
        if (ui.sectionContinuation != null) {
            item(key = "section-more") {
                TvActionPill(
                    label = if (ui.sectionLoadingMore) "Loading…" else "Load more",
                    icon = null,
                    accent = accent,
                    memoryKey = "section:load-more",
                ) {
                    vm.loadMoreSearchSection()
                }
            }
        }
    }
}

@Composable
private fun TvTogglePill(
    label: String,
    checked: Boolean,
    accent: Color,
    memoryKey: String? = null,
    onToggle: () -> Unit,
) {
    TvActionPill(
        label = "$label: ${if (checked) "ON" else "OFF"}",
        icon = null,
        accent = accent,
        selected = checked,
        memoryKey = memoryKey,
    ) { onToggle() }
}

@Composable
private fun TvPickerRow(
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String?,
    accent: Color,
    onSelect: (String) -> Unit,
) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(items = options, key = { "picker-${it.first}" }, contentType = { "pill" }) { (key, label) ->
            TvActionPill(
                label = label,
                icon = null,
                accent = accent,
                selected = selectedKey == key,
            ) { onSelect(key) }
        }
    }
}

@Composable
private fun TvStepperRow(
    title: String,
    valueLabel: String,
    accent: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvActionPill("−", null, accent) { onMinus() }
        Text(valueLabel, style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text, fontWeight = FontWeight.SemiBold)
        TvActionPill("+", null, accent) { onPlus() }
    }
}

@Composable
private fun TvTextInputDialog(
    title: String,
    initial: String,
    accent: Color,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF5151219))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvActionPill("Save", null, accent, selected = true) { onSave(text) }
                TvActionPill("Cancel", null, accent) { onDismiss() }
            }
        }
    }
}

private suspend fun measureTvCache(context: android.content.Context): String =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val total = listOfNotNull(
            context.cacheDir,
            java.io.File(context.filesDir, "lyrics_cache"),
            java.io.File(context.filesDir, "translations"),
        ).sumOf { dir -> dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
        val label = when {
            total < 1024 -> "$total B"
            total < 1024 * 1024 -> "${total / 1024} KB"
            total < 1024 * 1024 * 1024 -> String.format("%.1f MB", total / (1024.0 * 1024))
            else -> String.format("%.2f GB", total / (1024.0 * 1024 * 1024))
        }
        "Cache: $label"
    }

private fun clearTvCaches(context: android.content.Context) {
    Thread {
        listOfNotNull(
            java.io.File(context.filesDir, "lyrics_cache"),
            java.io.File(context.filesDir, "translations"),
        ).forEach { dir -> dir.listFiles()?.forEach { it.delete() } }
        runCatching {
            val loader = coil.Coil.imageLoader(context.applicationContext)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
    }.start()
}

@Composable
private fun TvSettingsBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    onRequestSignIn: () -> Unit,
) {
    // Scrollable so the rows below the fold (voice search, Song info) can take
    // D-pad focus and scroll into view instead of hiding behind the mini-player.
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Account", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        if (ui.account.signedIn) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Signed in as ${ui.account.name}", color = YtmTokens.TextDim)
                TvActionPill("Sign out", null, accent, memoryKey = "settings:account-action") { vm.signOut() }
            }
            TvTogglePill(
                label = "YouTube Music Premium",
                checked = ui.premiumOverride,
                accent = accent,
                memoryKey = "settings:premium-override",
            ) {
                vm.setPremiumOverride(!ui.premiumOverride)
            }
        } else {
            TvActionPill("Sign in (QR / Phone)", null, accent, selected = true, memoryKey = "settings:account-action", onClick = onRequestSignIn)
        }

        Spacer(Modifier.height(8.dp))
        Text("Appearance", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvPickerRow(
            title = "Accent color",
            options = listOf("cover" to "Cover art") + com.ytmrs.android.ui.theme.ACCENT_CHOICES.map { it.first to (com.ytmrs.android.ui.theme.ACCENT_LABELS[it.first] ?: it.first) },
            selectedKey = ui.accentOverride,
            accent = accent,
            onSelect = vm::setAccentOverride,
        )
        TvPickerRow(
            title = "App font",
            options = LyricsFontChoices,
            selectedKey = ui.appFont,
            accent = accent,
            onSelect = vm::setAppFont,
        )
        TvPickerRow(
            title = "Now playing cover",
            options = com.ytmrs.android.ui.theme.NowPlayingCoverChoices,
            selectedKey = ui.nowPlayingCover,
            accent = accent,
            onSelect = vm::setNowPlayingCover,
        )
        if (ui.nowPlayingCover == "record") {
            TvPickerRow(
                title = "Spinning speed",
                options = SpinningSpeedChoices.map { it.first.toString() to it.second },
                selectedKey = ui.spinningSpeedSecs.toString(),
                accent = accent,
                onSelect = { vm.setSpinningSpeedSecs(it.toIntOrNull() ?: 60) },
            )
        }
        TvTogglePill("Ambient light", ui.ambientLight, accent, "settings:ambient") { vm.setAmbientLight(!ui.ambientLight) }
        TvTogglePill("Animated covers", ui.animatedCovers, accent, "settings:animated-covers") { vm.setAnimatedCovers(!ui.animatedCovers) }
        TvActionPill(
            label = if (ui.reduceMotion) "Reduce motion: ON" else "Reduce motion: OFF",
            icon = null,
            accent = accent,
            selected = ui.reduceMotion,
        ) {
            vm.setReduceMotion(!ui.reduceMotion)
        }

        Spacer(Modifier.height(8.dp))
        Text("Playback", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvTogglePill("Autoplay", ui.autoplay, accent, "settings:autoplay") { vm.setAutoplay(!ui.autoplay) }
        TvTogglePill("Smart shuffle", ui.smartShuffle, accent, "settings:smart-shuffle") { vm.setSmartShuffle(!ui.smartShuffle) }
        TvTogglePill("Resume on open", ui.resumeOnOpen, accent, "settings:resume") { vm.setResumeOnOpen(!ui.resumeOnOpen) }
        TvTogglePill("Pick up queue from other devices", ui.pickUpQueue, accent, "settings:pickup") { vm.setPickUpQueue(!ui.pickUpQueue) }
        TvTogglePill("Fade when pausing", ui.fadeWhenPausing, accent, "settings:fade-pause") { vm.setFadeWhenPausing(!ui.fadeWhenPausing) }
        TvTogglePill("Keep screen on", ui.keepScreenOn, accent, "settings:keep-screen") { vm.setKeepScreenOn(!ui.keepScreenOn) }
        TvTogglePill("Hide explicit songs", ui.hideExplicit, accent, "settings:hide-explicit") { vm.setHideExplicit(!ui.hideExplicit) }
        TvTogglePill("Show podcasts", ui.showPodcasts, accent, "settings:podcasts") { vm.setShowPodcasts(!ui.showPodcasts) }
        TvTogglePill("Show comments", ui.showComments, accent, "settings:comments") { vm.setShowComments(!ui.showComments) }
        TvTogglePill("Restricted Mode", ui.restrictedMode, accent, "settings:restricted") { vm.setRestrictedMode(!ui.restrictedMode) }
        if (ui.hiddenSongs.isNotEmpty()) {
            TvActionPill("Unhide ${ui.hiddenSongs.size} hidden song(s)", null, accent, memoryKey = "settings:unhide-all") {
                vm.unhideAllSongs()
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Song ratings", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvTogglePill("Dislike button", ui.showDislikeButton, accent, "settings:dislike-button") { vm.setShowDislikeButton(!ui.showDislikeButton) }
        TvTogglePill("Rating icons in lists", ui.ratingIconsInLists, accent, "settings:rating-icons") { vm.setRatingIconsInLists(!ui.ratingIconsInLists) }
        TvTogglePill("Dim disliked songs", ui.dimDisliked, accent, "settings:dim-disliked") { vm.setDimDisliked(!ui.dimDisliked) }
        TvTogglePill("Dislike skips to next", ui.skipDisliked, accent, "settings:skip-disliked") { vm.setSkipDisliked(!ui.skipDisliked) }
        TvTogglePill("Hold to remove like", ui.holdToRemoveLike, accent, "settings:hold-like") { vm.setHoldToRemoveLike(!ui.holdToRemoveLike) }

        Spacer(Modifier.height(8.dp))
        Text("Sound", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvPickerRow(
            title = "Volume normalization",
            options = listOf("off" to "Off", "normal" to "Normal", "loud" to "Loud", "quiet" to "Quiet"),
            selectedKey = ui.normalization,
            accent = accent,
            onSelect = vm::setNormalization,
        )
        TvTogglePill("Equalizer", ui.eqEnabled, accent, "settings:eq") { vm.setEqEnabled(!ui.eqEnabled) }
        if (ui.eqEnabled) {
            TvPickerRow(
                title = "EQ preset",
                options = com.ytmrs.android.media.SoundPresets.PRESETS.map { it.first to it.second },
                selectedKey = ui.eqPreset,
                accent = accent,
                onSelect = vm::setEqPreset,
            )
        }
        TvPickerRow(
            title = "Speed",
            options = listOf(50, 75, 90, 100, 110, 125, 150, 175, 200).map { it.toString() to "${it / 100.0}×" },
            selectedKey = ui.speedPercent.toString(),
            accent = accent,
            onSelect = { vm.setSpeedPercent(it.toIntOrNull() ?: 100) },
        )
        TvTogglePill("Keep pitch", ui.keepPitch, accent, "settings:keep-pitch") { vm.setKeepPitch(!ui.keepPitch) }
        TvStepperRow("Transpose", "${ui.transposeSemitones} st", accent, { vm.setTransposeSemitones(ui.transposeSemitones - 1) }, { vm.setTransposeSemitones(ui.transposeSemitones + 1) })
        TvPickerRow(
            title = "Reverb",
            options = com.ytmrs.android.media.SoundPresets.REVERB_PRESETS,
            selectedKey = ui.reverbPreset,
            accent = accent,
            onSelect = vm::setReverbPreset,
        )
        if (ui.rememberedSongSounds.isNotEmpty()) {
            Text(
                text = "Remembered song sound (${ui.rememberedSongSounds.size})",
                style = MaterialTheme.typography.titleSmall,
                color = YtmTokens.TextDim,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "tv-forget-all-sound") {
                    TvActionPill("Forget all", null, accent, memoryKey = "settings:forget-all-sound") {
                        vm.forgetAllSongSounds()
                    }
                }
                items(
                    items = ui.rememberedSongSounds.entries.toList(),
                    key = { (id, _) -> "tv-forget-sound-$id" },
                ) { (id, ov) ->
                    TvActionPill("Forget: ${ov.title}", null, accent, memoryKey = "settings:forget-sound-$id") {
                        vm.forgetSongSound(id)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Audio sources", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        var showAddSourceDialog by remember { mutableStateOf(false) }
        TvTogglePill(
            label = "Download from sources",
            checked = ui.downloadFromSources,
            accent = accent,
            memoryKey = "settings:download-from-sources",
        ) {
            vm.setDownloadFromSources(!ui.downloadFromSources)
        }
        TvActionPill(
            label = if (ui.addingAudioSource) "Adding audio source..." else "Add audio source",
            icon = null,
            accent = accent,
            memoryKey = "settings:add-audio-source",
        ) {
            if (!ui.addingAudioSource) showAddSourceDialog = true
        }
        if (ui.audioSources.isNotEmpty()) {
            ui.audioSources.forEachIndexed { idx, src ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TvTogglePill(
                        label = "${src.name} (${src.host})",
                        checked = src.enabled,
                        accent = accent,
                        memoryKey = "settings:source-toggle-$idx",
                    ) {
                        vm.toggleAudioSourceEnabled(idx)
                    }
                    TvActionPill(
                        label = "Remove",
                        icon = null,
                        accent = accent,
                        memoryKey = "settings:source-remove-$idx",
                    ) {
                        vm.removeAudioSource(idx)
                    }
                }
            }
        }
        if (showAddSourceDialog) {
            TvTextInputDialog(
                title = "Audio source URL (https://…)",
                initial = "",
                accent = accent,
                onSave = { url ->
                    showAddSourceDialog = false
                    if (url.isNotBlank()) {
                        vm.addAudioSource(url) { res ->
                            res.onFailure { err ->
                                vm.showToast(err.localizedMessage ?: "Couldn't add source")
                            }
                        }
                    }
                },
                onDismiss = { showAddSourceDialog = false },
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("Video", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvTogglePill("Play songs, not music videos", ui.songsNotVideos, accent, "settings:songs-not-videos") { vm.setSongsNotVideos(!ui.songsNotVideos) }
        TvTogglePill("Show music videos", ui.showMusicVideos, accent, "settings:show-music-videos") { vm.setShowMusicVideos(!ui.showMusicVideos) }
        Text("Video quality", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val presets = listOf(
                0 to "Auto (1080p)",
                2160 to "2160p (4K)",
                1440 to "1440p",
                1080 to "1080p",
                720 to "720p",
                480 to "480p",
                360 to "360p",
            )
            items(
                items = presets,
                key = { "quality-${it.first}" },
                contentType = { "pill" },
            ) { (h, label) ->
                TvActionPill(
                    label = label,
                    icon = null,
                    accent = accent,
                    selected = playback.preferredVideoQuality == h,
                ) {
                    vm.setVideoQuality(h)
                }
            }
        }
        TvTogglePill("Hide videos in search", ui.hideVideosInSearch, accent, "settings:hide-videos") { vm.setHideVideosInSearch(!ui.hideVideosInSearch) }
        TvTogglePill("Skip non-music parts", ui.skipNonMusic, accent, "settings:skip-non-music") { vm.setSkipNonMusic(!ui.skipNonMusic) }

        Spacer(Modifier.height(8.dp))
        Text("Lyrics", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        Text("Lyrics font", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(
                items = LyricsFontChoices,
                key = { "lyrics-font-${it.first}" },
                contentType = { "pill" },
            ) { (key, label) ->
                TvActionPill(
                    label = label,
                    icon = null,
                    accent = accent,
                    selected = ui.lyricsFont == key,
                ) {
                    vm.setLyricsFont(key)
                }
            }
        }
        TvTogglePill("Romanization", ui.lyricsRomanization, accent, "settings:romanization") { vm.setLyricsRomanization(!ui.lyricsRomanization) }
        TvTogglePill("Romanized lines only", ui.lyricsRomanizedOnly, accent, "settings:romanized-only") { vm.setLyricsRomanizedOnly(!ui.lyricsRomanizedOnly) }
        TvTogglePill("Translation", ui.lyricsTranslation, accent, "settings:translation") { vm.setLyricsTranslation(!ui.lyricsTranslation) }
        TvPickerRow(
            title = "Translate into",
            options = ui.contentLanguageOptions.map { it.code to it.label },
            selectedKey = ui.lyricsTargetLanguage,
            accent = accent,
            onSelect = vm::setLyricsTargetLanguage,
        )
        TvPickerRow(
            title = "Fallback translation language",
            options = listOf("" to "None") + ui.contentLanguageOptions.map { it.code to it.label },
            selectedKey = ui.lyricsFallbackLanguage ?: "",
            accent = accent,
            onSelect = { code -> vm.setLyricsFallbackLanguage(code.ifEmpty { null }) },
        )
        if (ui.contentLanguageOptions.isNotEmpty()) {
            Text("Skip translation for", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
            val langOptions = remember(ui.contentLanguageOptions) {
                ui.contentLanguageOptions.distinctBy {
                    com.ytmrs.android.auth.SessionStore.normalizeLangBase(it.code) ?: it.code
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(
                    items = langOptions,
                    key = { "tv-skip-lang-${it.code}" },
                ) { opt ->
                    val base = com.ytmrs.android.auth.SessionStore.normalizeLangBase(opt.code)
                    val selected = base != null && base in ui.lyricsSkipLanguages
                    TvActionPill(
                        label = opt.label,
                        icon = null,
                        accent = accent,
                        selected = selected,
                        memoryKey = "settings:skip-lang-${opt.code}",
                    ) {
                        vm.toggleLyricsSkipLanguage(opt.code)
                    }
                }
            }
        }
        TvTogglePill("NetEase lyrics", ui.neteaseLyrics, accent, "settings:netease") { vm.setNetEaseLyrics(!ui.neteaseLyrics) }
        TvStepperRow("Lyrics text size", "${ui.lyricsTextSizePercent}%", accent, { vm.setLyricsTextSizePercent(ui.lyricsTextSizePercent - 10) }, { vm.setLyricsTextSizePercent(ui.lyricsTextSizePercent + 10) })
        TvPickerRow(
            title = "Line weight",
            options = listOf(
                "theme" to "App default", "light" to "Light", "regular" to "Regular",
                "medium" to "Medium", "semibold" to "Semibold", "bold" to "Bold", "extra-bold" to "Extra bold",
            ),
            selectedKey = ui.lyricsLineWeight,
            accent = accent,
            onSelect = vm::setLyricsLineWeight,
        )
        TvStepperRow("Translation size", "${ui.lyricsTranslationSizePercent}%", accent, { vm.setLyricsTranslationSizePercent(ui.lyricsTranslationSizePercent - 10) }, { vm.setLyricsTranslationSizePercent(ui.lyricsTranslationSizePercent + 10) })
        fun tvOffsetLabel(ms: Int): String = if (ms == 0) "0s" else String.format("%+.1fs", ms / 1000.0)
        TvStepperRow("Timing offset", tvOffsetLabel(ui.lyricsOffsetMs), accent, { vm.setLyricsOffsets(ui.lyricsOffsetMs - 100, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs) }, { vm.setLyricsOffsets(ui.lyricsOffsetMs + 100, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs) })
        TvStepperRow("Word-synced trim", tvOffsetLabel(ui.lyricsWordTrimMs), accent, { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs - 100, ui.lyricsLineTrimMs) }, { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs + 100, ui.lyricsLineTrimMs) })
        TvStepperRow("Line-synced trim", tvOffsetLabel(ui.lyricsLineTrimMs), accent, { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs - 100) }, { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs + 100) })
        Text("Lyrics sources", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        if (ui.lyricsProxyUnavailable) {
            Text(
                "Better Lyrics, BiniLyrics, QQ Music (Portato) and KuGou (Legato) need a lyrics proxy key. The other sources work here too.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
        }
        for ((key, label) in listOf(
            "bLyrics-richsynced" to "Better Lyrics (rich)", "unison-richsynced" to "Unison (rich)",
            "binimum-richsynced" to "BiniLyrics (rich)", "unison-wordsynced" to "Unison (word)",
            "portato-richsynced" to "QQ Music (Portato)", "netease-wordsynced" to "NetEase (word)",
            "lrclib-wordsynced" to "LRCLib (word)",
            "bLyrics-synced" to "Better Lyrics (synced)", "unison-synced" to "Unison (synced)",
            "binimum-synced" to "BiniLyrics (synced)", "lrclib-synced" to "LRCLib (synced)",
            "legato-synced" to "KuGou (Legato)", "netease-synced" to "NetEase (synced)",
            "original-retimed" to "Original (retimed)", "yt-synced" to "YouTube Music (synced)",
            "unison-plain" to "Unison (plain)",
            "lrclib-plain" to "LRCLib (plain)", "netease-plain" to "NetEase (plain)", "yt-lyrics" to "YouTube Music",
        )) {
            TvTogglePill(label, key !in ui.lyricsDisabledProviders, accent, "settings:lyrics-source-$key") {
                vm.setLyricsProviderEnabled(key, key in ui.lyricsDisabledProviders)
            }
        }

        Text(
            text = stringResource(R.string.voice_search_language_title),
            style = MaterialTheme.typography.titleMedium,
            color = YtmTokens.Text,
        )
        val autoLabel = stringResource(R.string.voice_search_language_auto)
        val voiceOptions = remember(autoLabel) {
            listOf(VoiceLanguageOption(null, autoLabel)) + VOICE_LANGUAGE_PRESETS
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(
                items = voiceOptions,
                key = { "voice-${it.tag ?: "auto"}" },
                contentType = { "pill" },
            ) { option ->
                TvActionPill(
                    label = option.label,
                    icon = null,
                    accent = accent,
                    selected = ui.voiceSearchLanguage == option.tag,
                ) {
                    vm.setVoiceSearchLanguage(option.tag)
                }
            }
        }
        TvTogglePill(
            label = stringResource(R.string.voice_search_on_device_title),
            checked = ui.onDeviceVoiceSearch || !ui.systemVoiceSearchAvailable,
            accent = accent,
            memoryKey = "settings:on-device-voice",
        ) {
            if (ui.systemVoiceSearchAvailable) {
                vm.setOnDeviceVoiceSearch(!ui.onDeviceVoiceSearch)
            }
        }
        if (!ui.systemVoiceSearchAvailable) {
            Text(
                text = stringResource(R.string.voice_search_on_device_required),
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
        }
        if (ui.voiceModelsBytes > 0) {
            var confirmDelete by remember { mutableStateOf(false) }
            val size = Formatter.formatShortFileSize(LocalContext.current, ui.voiceModelsBytes)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.voice_search_models_title)} · $size",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                )
                TvActionPill(
                    label = stringResource(R.string.voice_search_models_delete),
                    icon = null,
                    accent = accent,
                    memoryKey = "settings:voice-models-delete",
                ) { confirmDelete = true }
            }
            if (confirmDelete) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text(stringResource(R.string.voice_search_models_delete_title)) },
                    text = { Text(stringResource(R.string.voice_search_models_delete_message)) },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            confirmDelete = false
                            vm.deleteVoiceModels()
                        }) {
                            Text(stringResource(R.string.voice_search_models_delete))
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) {
                            Text(stringResource(R.string.voice_search_cancel))
                        }
                    },
                )
            }
        }

        Text(stringResource(R.string.song_info_title), style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)

        val languageLabel = ui.contentLanguageOptions.firstOrNull { it.code == ui.contentLanguage }?.label
            ?: ui.contentLanguage
        val countryLabel = ui.contentCountryOptions.firstOrNull { it.code == ui.contentCountry }?.label
            ?: ui.contentCountry
        val autoText = stringResource(R.string.song_info_auto)
        val autoLanguageLabel = if (ui.contentLocaleAuto) "$autoText — $languageLabel" else autoText
        val autoCountryLabel = if (ui.contentLocaleAuto) "$autoText — $countryLabel" else autoText
        val songLanguageOptions = listOf(null to autoLanguageLabel) +
            ui.contentLanguageOptions.map { it.code to it.label }
        val songCountryOptions = listOf(null to autoCountryLabel) +
            ui.contentCountryOptions.map { it.code to it.label }
        val selectedLanguageCode = if (ui.contentLocaleAuto) null else ui.contentLanguage
        val selectedCountryCode = if (ui.contentLocaleAuto) null else ui.contentCountry

        Text(
            text = stringResource(R.string.song_info_language_title),
            style = MaterialTheme.typography.titleMedium,
            color = YtmTokens.Text,
        )
        LazyRow(
            state = rememberLazyListState(
                initialFirstVisibleItemIndex = songLanguageOptions.indexOfFirst { it.first == selectedLanguageCode }.coerceAtLeast(0),
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = songLanguageOptions,
                key = { "song-language-${it.first ?: "auto"}" },
                contentType = { "pill" },
            ) { (code, label) ->
                TvActionPill(
                    label = label,
                    icon = null,
                    accent = accent,
                    selected = code == selectedLanguageCode,
                ) {
                    if (code == null) vm.useAutoContentLocale() else vm.setContentLanguage(code)
                }
            }
        }

        Text(
            text = stringResource(R.string.song_info_country_title),
            style = MaterialTheme.typography.titleMedium,
            color = YtmTokens.Text,
        )
        LazyRow(
            state = rememberLazyListState(
                initialFirstVisibleItemIndex = songCountryOptions.indexOfFirst { it.first == selectedCountryCode }.coerceAtLeast(0),
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = songCountryOptions,
                key = { "song-country-${it.first ?: "auto"}" },
                contentType = { "pill" },
            ) { (code, label) ->
                TvActionPill(
                    label = label,
                    icon = null,
                    accent = accent,
                    selected = code == selectedCountryCode,
                ) {
                    if (code == null) vm.useAutoContentLocale() else vm.setContentCountry(code)
                }
            }
        }

        if (ui.account.signedIn) {
            Spacer(Modifier.height(8.dp))
            Text("Channel", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
            var channels by remember { mutableStateOf<List<uniffi.ytm_android_ffi.FfiChannel>>(emptyList()) }
            LaunchedEffect(Unit) {
                vm.repository.fetchChannels().onSuccess { channels = it }
            }
            if (channels.isEmpty()) {
                Text("Couldn't list your channels", color = YtmTokens.TextFaint)
            } else {
                for (channel in channels) {
                    val isCurrent = channel.pageId == ui.currentChannelPageId ||
                        (channel.pageId == null && ui.currentChannelPageId == null)
                    TvActionPill(
                        label = (if (isCurrent) "● " else "") + channel.name + (channel.handle?.let { " ($it)" } ?: ""),
                        icon = null,
                        accent = accent,
                        selected = isCurrent,
                        memoryKey = "settings:channel-${channel.pageId ?: "own"}",
                    ) {
                        if (!isCurrent) vm.switchChannel(channel.pageId, channel.name)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Connections", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        var showLbDialog by remember { mutableStateOf(false) }
        TvActionPill(
            label = if (ui.listenBrainzToken.isBlank()) "ListenBrainz: connect" else "ListenBrainz: connected — change token",
            icon = null,
            accent = accent,
            memoryKey = "settings:listenbrainz",
        ) { showLbDialog = true }
        if (showLbDialog) {
            TvTextInputDialog(
                title = "ListenBrainz user token",
                initial = ui.listenBrainzToken,
                accent = accent,
                onSave = { token ->
                    vm.setListenBrainzToken(token.trim())
                    vm.showToast(if (token.isBlank()) "ListenBrainz disconnected" else "ListenBrainz connected")
                    showLbDialog = false
                },
                onDismiss = { showLbDialog = false },
            )
        }
        TvPickerRow(
            title = "Proxy (restart to apply)",
            options = listOf("off" to "Off", "system" to "System", "custom" to "Custom"),
            selectedKey = ui.proxyMode,
            accent = accent,
            onSelect = { vm.setProxy(it, ui.proxyUrl) },
        )
        if (ui.proxyMode == "custom") {
            var showProxyDialog by remember { mutableStateOf(false) }
            TvActionPill("Proxy address: ${ui.proxyUrl.ifBlank { "not set" }}", null, accent, memoryKey = "settings:proxy-url") {
                showProxyDialog = true
            }
            if (showProxyDialog) {
                TvTextInputDialog(
                    title = "Proxy address",
                    initial = ui.proxyUrl,
                    accent = accent,
                    onSave = { url ->
                        vm.setProxy("custom", url.trim())
                        showProxyDialog = false
                    },
                    onDismiss = { showProxyDialog = false },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("General", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvPickerRow(
            title = "Open on",
            options = listOf("home" to "Home", "library" to "Library", "search" to "Search", "explore" to "Explore"),
            selectedKey = ui.startPage,
            accent = accent,
            onSelect = vm::setStartPage,
        )
        TvTogglePill("Copy as YouTube links", ui.youtubeLinks, accent, "settings:youtube-links") { vm.setYoutubeLinks(!ui.youtubeLinks) }
        if (ui.hiddenHomeSections.isNotEmpty()) {
            Text("Hidden on Home", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
            for (title in ui.hiddenHomeSections.sorted()) {
                TvActionPill("Show $title", null, accent, memoryKey = "settings:unhide-$title") {
                    vm.showHomeSection(title)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Advanced", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvTogglePill("Download on mobile data", ui.downloadsOnMobileData, accent, "settings:downloads-mobile") { vm.setDownloadsOnMobileData(!ui.downloadsOnMobileData) }
        var cacheLabel by remember { mutableStateOf("Cache: measuring") }
        val cacheContext = LocalContext.current
        LaunchedEffect(Unit) {
            cacheLabel = measureTvCache(cacheContext)
        }
        Text(cacheLabel, color = YtmTokens.TextFaint)
        TvActionPill("Clear cache", null, accent, memoryKey = "settings:clear-cache") {
            clearTvCaches(cacheContext)
            vm.showToast("Cache cleared")
            cacheLabel = "Cache: cleared"
        }

        Spacer(Modifier.height(8.dp))
        Text("Listening history", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        TvTogglePill(
            label = "Keep listening history",
            checked = ui.keepListeningHistory,
            accent = accent,
            memoryKey = "settings:keep-history",
        ) {
            vm.setKeepListeningHistory(!ui.keepListeningHistory)
        }
        val tvHist = ui.historySummary
        Text(
            text = "${tvHist.countedPlays} plays · ${com.ytmrs.android.history.ListeningHistoryStore.formatListeningDuration(tvHist.totalHeardMs)} · ${tvHist.uniqueSongs} songs",
            color = YtmTokens.TextDim,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvActionPill("Export history", null, accent, memoryKey = "settings:export-history") {
                vm.exportListeningHistory { res ->
                    res.fold(
                        onSuccess = { (count, jsonl) ->
                            if (count == 0) {
                                vm.showToast("No listening history to export")
                            } else {
                                com.ytmrs.android.ui.components.shareTextExport(
                                    context = cacheContext,
                                    fileName = "ytm-history.jsonl",
                                    mime = "application/x-ndjson",
                                    chooserTitle = "Export listening history",
                                    contents = jsonl,
                                )
                            }
                        },
                        onFailure = { err -> vm.showToast(err.localizedMessage ?: "Export failed") },
                    )
                }
            }
            TvActionPill("Clear history", null, accent, memoryKey = "settings:clear-history") {
                vm.clearListeningHistory()
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Updates", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text)
        Text(updateStatusText(ui.updateState, ui.appVersion), color = YtmTokens.TextDim)
        val updateDownloading = ui.updateState as? UpdateState.Downloading
        if (updateDownloading != null) {
            LinearProgressIndicator(
                progress = { updateDownloading.percent / 100f },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .height(6.dp),
            )
        }
        val updateNotes = ui.updateNotes
        val updateNotesFor = updateNotesVersion(ui.updateState, ui.appVersion)
        if (!updateNotes.isNullOrBlank() && updateNotesFor != ui.appVersion) {
            Text("What's new in $updateNotesFor", color = YtmTokens.Text)
            Text(
                text = updateNotes,
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (ui.updateState) {
            is UpdateState.Ready, is UpdateState.NeedsPermission -> TvActionPill(
                label = "Install update",
                icon = null,
                accent = accent,
                selected = true,
                memoryKey = "settings:install-update",
            ) { vm.installUpdate() }
            is UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> {}
            else -> TvActionPill(
                label = "Check for updates",
                icon = null,
                accent = accent,
                memoryKey = "settings:check-updates",
            ) { vm.checkForUpdate() }
        }
        TvTogglePill(
            "Check for updates automatically",
            ui.autoUpdate,
            accent,
            "settings:auto-update",
        ) { vm.setAutoUpdate(!ui.autoUpdate) }

        ui.coreInfo?.let { info ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Core: ytm-core v${info.coreVersion} (${info.targetArch})",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
        }
    }
}

@Composable
private fun TvMoodChipsRow(
    chips: List<FfiChip>,
    accent: Color,
    onClick: (FfiChip) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(
            items = chips,
            key = { idx, chip -> "chip-${chip.title}-${chip.params}-$idx" },
            contentType = { _, _ -> "pill" },
        ) { _, chip ->
            TvActionPill(
                label = chip.title,
                icon = null,
                accent = accent,
                selected = chip.selected,
                onClick = { onClick(chip) },
            )
        }
    }
}

private fun LazyListScope.tvShelfItems(
    shelves: List<FfiShelf>,
    playingTrackId: String?,
    accent: Color,
    vm: MainViewModel,
    keyPrefix: String,
    releaseOverrides: Map<Int, com.ytmrs.android.ui.ReleaseOverride> = emptyMap(),
    releasesLoadingShelf: Int = -1,
    onMoreReleases: ((Int, uniffi.ytm_android_ffi.FfiReleaseSource) -> Unit)? = null,
    onHideSection: ((String) -> Unit)? = null,
) {
    shelves.forEachIndexed { shelfIndex, shelf ->
        val prefix = "$keyPrefix-$shelfIndex"
        val override = releaseOverrides[shelfIndex]
        val effectiveSource = override?.nextSource ?: shelf.releaseSource
        val strap = if (shelf.own) null else shelf.strapline
        val strapThumb = if (shelf.own) null else shelf.strapThumbUrl
        if (shelf.title.isNotBlank() || strap != null) {
            item(key = "$prefix-header", contentType = "shelf-header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (strapThumb != null) {
                        TvThumb(
                            url = strapThumb,
                            contentDescription = null,
                            size = 34.dp,
                            shape = CircleShape,
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (strap != null) {
                            Text(
                                text = strap,
                                style = MaterialTheme.typography.labelSmall,
                                color = YtmTokens.TextFaint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (shelf.title.isNotBlank()) {
                            Text(
                                text = shelf.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = YtmTokens.Text,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = if (strap == null) 14.dp else 0.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (onHideSection != null) {
                        TvCircleIconBtn(
                            icon = Icons.Rounded.VisibilityOff,
                            desc = "Hide section",
                            accent = accent,
                        ) { onHideSection(shelf.title) }
                    }
                }
            }
        }
        val effectiveCards = shelf.cards + override?.cards.orEmpty()
        if (effectiveCards.isNotEmpty()) {
            item(key = "$prefix-cards", contentType = "card-row") {
                if (shelf.speedDial) {
                    // Two rows of cards, columns scrolling sideways (desktop speed_dial_shelf).
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(
                            items = effectiveCards.chunked(2),
                            key = { idx, _ -> "$prefix-speed-col-$idx" },
                            contentType = { _, _ -> "speed-dial-column" },
                        ) { _, pair ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                pair.forEach { card ->
                                    TvMediaCard(card = card, accent = accent) { vm.openCard(card) }
                                }
                            }
                        }
                    }
                } else {
                    TvCardRow(effectiveCards, accent) { vm.openCard(it) }
                }
            }
        }
        itemsIndexed(
            items = shelf.tracks,
            key = { idx, track -> "$prefix-track-${track.id}-$idx" },
            contentType = { _, _ -> "track-row" },
        ) { idx, track ->
            TvTrackRow(
                track = track,
                index = idx + 1,
                isPlaying = playingTrackId == track.id,
                accent = accent,
                onClick = { playTrackAndOpenPlayer(vm, shelf.tracks, idx, playingTrackId) },
                onMore = { vm.openTrackMenu(track) },
            )
        }
        if (onMoreReleases != null && effectiveSource != null) {
            item(key = "$prefix-more-releases", contentType = "pill") {
                TvActionPill(
                    label = if (releasesLoadingShelf == shelfIndex) "Loading…" else "More releases",
                    icon = null,
                    accent = accent,
                    memoryKey = "$prefix-more-releases",
                ) {
                    onMoreReleases(shelfIndex, effectiveSource)
                }
            }
        }
    }
}

@Composable
private fun TvCardRow(
    cards: List<FfiCard>,
    accent: Color,
    onCardClick: (FfiCard) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        itemsIndexed(
            items = cards,
            // A shelf can repeat a target, so the position is part of the key.
            key = { idx, card -> "${card.targetKind}:${card.targetId}:$idx" },
            contentType = { _, _ -> "media-card" },
        ) { _, card ->
            TvMediaCard(card = card, accent = accent) { onCardClick(card) }
        }
    }
}

@Composable
private fun TvCardRowSection(
    title: String,
    cards: List<FfiCard>,
    accent: Color,
    onCardClick: (FfiCard) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = YtmTokens.Text,
            fontWeight = FontWeight.Bold,
        )
        TvCardRow(cards, accent, onCardClick)
    }
}

@Composable
private fun TvThumb(
    url: String?,
    contentDescription: String?,
    size: Dp,
    shape: Shape = YtmTokens.ThumbShape,
    background: Color? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val request = remember(url, px) {
        ImageRequest.Builder(context)
            .data(url)
            .size(px)
            .crossfade(false)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(if (background != null) Modifier.background(background) else Modifier),
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvMediaCard(
    card: FfiCard,
    accent: Color,
    onClick: () -> Unit,
) {
    val coverShape = if (card.isRound) CircleShape else YtmTokens.CardShape
    val focusMemory = LocalTvFocusMemory.current
    val cardFocus = remember { FocusRequester() }
    val cardKey = "card:${card.targetKind}:${card.targetId}"
    TvFocusKey(cardFocus, cardKey)
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(YtmTokens.CardShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.04f),
            focusedContainerColor = Color.White.copy(alpha = 0.14f),
            contentColor = YtmTokens.Text,
            focusedContentColor = YtmTokens.Text,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.Transparent), shape = YtmTokens.CardShape),
            focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = YtmTokens.CardShape),
        ),
        scale = tvFocusScale(1f),
        modifier = Modifier
            .tvFocusZoom(1.06f)
            .width(180.dp)
            .focusRequester(cardFocus)
            .onFocusChanged {
                if (it.isFocused) focusMemory?.targetKey = cardKey
            },
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            TvThumb(
                url = card.thumbUrl,
                contentDescription = card.title,
                size = 160.dp,
                shape = coverShape,
                background = Color.White.copy(alpha = 0.06f),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleSmall,
                color = YtmTokens.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.subtitle.isNotBlank()) {
                Text(
                    text = card.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Selecting a song on TV plays it and opens the player view, so the remote
 * lands on the transport controls and lyrics instead of a background list.
 * Re-selecting the track that is already playing just opens the player
 * without restarting it.
 */
private fun playTrackAndOpenPlayer(
    vm: MainViewModel,
    tracks: List<FfiTrack>,
    index: Int,
    currentTrackId: String?,
) {
    val track = tracks.getOrNull(index) ?: return
    if (track.id != currentTrackId) {
        vm.player.playTracks(tracks, index)
    }
    vm.setNowPlayingOpen(true)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvTrackRow(
    track: FfiTrack,
    index: Int,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onMore: () -> Unit,
    downloaded: Boolean = false,
) {
    val focusMemory = LocalTvFocusMemory.current
    val rowFocus = remember(track.id) { FocusRequester() }
    val moreFocus = remember(track.id) { FocusRequester() }
    val rowKey = "track:${track.id}:$index"
    val moreKey = "$rowKey:more"
    TvFocusKey(rowFocus, rowKey)
    TvFocusKey(moreFocus, moreKey)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TvSurface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(YtmTokens.CardShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (isPlaying) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                focusedContainerColor = accent.copy(alpha = 0.25f),
                contentColor = YtmTokens.Text,
                focusedContentColor = YtmTokens.Text,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    BorderStroke(1.dp, if (isPlaying) accent.copy(alpha = 0.4f) else Color.Transparent),
                    shape = YtmTokens.CardShape,
                ),
                focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = YtmTokens.CardShape),
            ),
            scale = tvFocusScale(1f),
            modifier = Modifier
                .weight(1f)
                .tvFocusZoom(1.015f)
                .focusRequester(rowFocus)
                .onFocusChanged {
                    if (it.isFocused) focusMemory?.targetKey = rowKey
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                    if (isPlaying) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    } else {
                        Text("$index", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextFaint)
                    }
                }
                Spacer(Modifier.width(10.dp))
                TvThumb(
                    url = track.thumbUrl,
                    contentDescription = track.title,
                    size = 46.dp,
                    shape = YtmTokens.ThumbShape,
                    background = YtmTokens.GlassPanel,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isPlaying) accent else YtmTokens.Text,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artists,
                        style = MaterialTheme.typography.bodySmall,
                        color = YtmTokens.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (downloaded) {
                    Icon(Icons.Rounded.Download, contentDescription = "Downloaded", tint = YtmTokens.TextFaint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                formatDurationSeconds(track.durationSecs).takeIf { it.isNotEmpty() }?.let { dur ->
                    Text(dur, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextFaint)
                }
            }
        }

        TvSurface(
            onClick = onMore,
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.White.copy(alpha = 0.06f),
                focusedContainerColor = accent.copy(alpha = 0.30f),
                contentColor = YtmTokens.TextDim,
                focusedContentColor = YtmTokens.Text,
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.5.dp, accent), shape = CircleShape),
            ),
            scale = tvFocusScale(1f),
            modifier = Modifier
                .tvFocusZoom(1.08f)
                .focusRequester(moreFocus)
                .onFocusChanged {
                    if (it.isFocused) focusMemory?.targetKey = moreKey
                },
        ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Track options", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun TvSimpleRow(
    text: String,
    accent: Color,
    onClick: () -> Unit,
) = TvIconRow(text = text, accent = accent, leadingIcon = null, onClick = onClick)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvIconRow(
    text: String,
    accent: Color,
    leadingIcon: ImageVector?,
    onClick: () -> Unit,
) {
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(YtmTokens.CardShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.05f),
            focusedContainerColor = accent.copy(alpha = 0.25f),
            contentColor = YtmTokens.Text,
            focusedContentColor = YtmTokens.Text,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, accent), shape = YtmTokens.CardShape),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvNowPlayingScreen(
    vm: MainViewModel,
    playback: PlaybackState,
    accent: Color,
    videoFullscreen: Boolean,
    onSetVideoFullscreen: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by vm.ui.collectAsStateWithLifecycle()
    DisposableEffect(context, uiState.keepScreenOn) {
        val window = context.findActivity()?.window
        if (uiState.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val track = playback.currentTrack ?: return
    val panelTabs = listOf("Lyrics", "Up Next", "Related") + if (uiState.showComments) listOf("Comments") else emptyList()
    var rightTab by remember { mutableIntStateOf(0) } // index into panelTabs
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    LaunchedEffect(track.id, rightTab) {
        if (panelTabs.getOrNull(rightTab) == "Related") vm.loadRelated(track.id)
    }
    val playPauseFocus = remember { FocusRequester() }
    val fullscreenFocus = remember { FocusRequester() }

    // Now Playing replaces the whole screen, so the previous focus owner is gone.
    LaunchedEffect(videoFullscreen, playback.isShowingVideo) {
        delay(120)
        runCatching {
            if (videoFullscreen) fullscreenFocus.requestFocus() else playPauseFocus.requestFocus()
        }
    }

    if (videoFullscreen && playback.isShowingVideo) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (ev.key) {
                        Key.Back, Key.Escape -> {
                            onSetVideoFullscreen(false)
                            true
                        }
                        Key.DirectionLeft -> {
                            vm.player.seekBy(-10_000L)
                            true
                        }
                        Key.DirectionRight -> {
                            vm.player.seekBy(10_000L)
                            true
                        }
                        else -> false
                    }
                },
        ) {
            YtmVideoSurface(
                player = vm.player.getVideoPlayer(),
                aspectRatio = playback.videoAspectRatio,
                cornerShape = RoundedCornerShape(0.dp),
                isFullscreen = true,
                modifier = Modifier.fillMaxSize(),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 48.dp, vertical = 27.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TvActionPill(
                    label = if (playback.isPlaying) "Pause" else "Play",
                    icon = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    accent = accent,
                ) { vm.player.togglePlayPause() }
                TvActionPill(
                    label = formatVideoQualityLabel(playback.preferredVideoQuality, playback.currentVideoHeight),
                    icon = Icons.Rounded.HighQuality,
                    accent = accent,
                ) { showQualityDialog = true }
                TvActionPill(
                    label = "Song",
                    icon = Icons.Rounded.MusicNote,
                    accent = accent,
                ) {
                    vm.player.setSourceMode(MediaSourceMode.Song)
                    onSetVideoFullscreen(false)
                }
                TvActionPill(
                    label = "Exit fullscreen",
                    icon = Icons.Rounded.FullscreenExit,
                    accent = accent,
                    selected = true,
                    modifier = Modifier.focusRequester(fullscreenFocus),
                ) { onSetVideoFullscreen(false) }
            }
        }
        if (showQualityDialog) {
            TvVideoQualityDialog(
                selectedQuality = playback.preferredVideoQuality,
                currentHeight = playback.currentVideoHeight,
                availableHeights = playback.availableVideoHeights,
                accent = accent,
                onSelect = vm.player::setVideoQuality,
                onDismiss = { showQualityDialog = false },
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 27.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left 40%: Cover / Video + metadata. The seek bar and transport
            // live in the full-width play bar below this row.
            Column(
                modifier = Modifier.weight(0.42f).fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (playback.isShowingVideo) {
                        YtmVideoSurface(
                            player = vm.player.getVideoPlayer(),
                            aspectRatio = playback.videoAspectRatio,
                            useSurfaceView = false,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val coverSide = minOf(maxWidth, maxHeight, 270.dp)
                            val recordCover = uiState.nowPlayingCover == "record"
                            NowPlayingCover(
                                url = track.thumbUrl,
                                contentDescription = track.title,
                                spinning = recordCover,
                                isPlaying = playback.isPlaying,
                                reduceMotion = uiState.reduceMotion,
                                spinSecs = uiState.spinningSpeedSecs,
                                modifier = Modifier.size(coverSide),
                            )
                            val canvasUrl = if (recordCover) null else playback.canvasClipUrl
                            if (canvasUrl != null) {
                                com.ytmrs.android.ui.components.CanvasCover(
                                    clipUrl = canvasUrl,
                                    modifier = Modifier
                                        .size(coverSide)
                                        .clip(YtmTokens.CoverShape),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = YtmTokens.Text,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artists,
                    style = MaterialTheme.typography.bodyLarge,
                    color = YtmTokens.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Right 58%: panel title + Close, then 10-foot Karaoke Lyrics or
            // Queue. Switching panels and switching Song/Video both live in the
            // play bar below, next to the transport controls.
            Column(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (panelTabs.getOrNull(rightTab)) {
                            "Up Next" -> "Up Next (${playback.queue.size})"
                            null -> "Lyrics"
                            else -> panelTabs[rightTab]
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = YtmTokens.Text,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    TvActionPill("Close", Icons.Rounded.Close, accent, onClick = onClose)
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(YtmTokens.PanelShape)
                        .background(YtmTokens.GlassPanel)
                        .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape),
                ) {
                    when (panelTabs.getOrNull(rightTab)) {
                        "Related" -> {
                            if (uiState.relatedLoading && uiState.relatedShelves.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    TvLoadingBox(accent)
                                }
                            } else if (uiState.relatedShelves.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Nothing related found", color = YtmTokens.TextDim)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    tvShelfItems(uiState.relatedShelves, playback.currentTrack?.id, accent, vm, "related")
                                }
                            }
                        }
                        "Comments" -> {
                            com.ytmrs.android.ui.components.CommentsTab(
                                vm = vm,
                                ui = uiState,
                                playback = playback,
                                accent = accent,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        "Up Next" -> {
                        // Opens on the playing song and follows it as playback
                        // advances. No hand-scroll pause or jump pill here: the
                        // remote navigates by focus, which the follow state
                        // deliberately does not treat as browsing away.
                        val upNext = rememberUpNextListController(
                            currentIndex = playback.currentIndex,
                            currentTrackId = playback.currentTrack?.id,
                            queueSize = playback.queue.size,
                            visible = true,
                        )
                        LazyColumn(
                            state = upNext.listState,
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(
                                items = playback.queue,
                                key = { idx, track -> "queue-${track.id}-$idx" },
                                contentType = { _, _ -> "track-row" },
                            ) { idx, qTrack ->
                                TvTrackRow(
                                    track = qTrack,
                                    index = idx + 1,
                                    isPlaying = idx == playback.currentIndex,
                                    accent = accent,
                                    onClick = { vm.player.jumpToQueueIndex(idx) },
                                    onMore = { vm.openTrackMenu(qTrack) },
                                )
                            }
                        }
                        }
                        else -> {
                            ScopedKaraokeLyricsView(
                                vm = vm,
                                playback = playback,
                                accent = accent,
                                isTvMode = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Full-width play bar: seek, transport, the Song/Video switcher and
        // the Up Next toggle in one strip, so every playback control is a
        // short D-pad run from Play/Pause. The weighted side boxes keep the
        // transport centered; the switcher pills take the left box and the
        // video-only extras (quality, fullscreen) take the right one with
        // Up Next, so neither side overflows into the transport.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PlayerBarShape)
                .background(Color(0xF214111A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PlayerBarShape)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // D-pad focusable seek bar (Left/Right jumps +/-10s)
            TvSurface(
                onClick = { vm.player.togglePlayPause() },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                ),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, accent), shape = RoundedCornerShape(10.dp)),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (ev.key) {
                            Key.DirectionLeft -> {
                                vm.player.seekBy(-10_000L)
                                true
                            }
                            Key.DirectionRight -> {
                                vm.player.seekBy(10_000L)
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                TvNowPlayingProgressBlock(
                    vm = vm,
                    durationMs = playback.durationMs,
                    accent = accent,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (playback.canSwitchSource) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TvActionPill(
                                label = "Song",
                                icon = Icons.Rounded.MusicNote,
                                accent = accent,
                                selected = playback.sourceMode == MediaSourceMode.Song,
                            ) { vm.player.setSourceMode(MediaSourceMode.Song) }
                            TvActionPill(
                                label = if (playback.videoSwitching) "Video..." else "Video",
                                icon = Icons.Rounded.Videocam,
                                accent = accent,
                                selected = playback.sourceMode == MediaSourceMode.Video,
                            ) { vm.player.setSourceMode(MediaSourceMode.Video) }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvCircleIconBtn(
                        icon = Icons.Rounded.Shuffle,
                        desc = "Shuffle",
                        accent = accent,
                        active = playback.shuffle,
                    ) { vm.player.toggleShuffle() }

                    TvCircleIconBtn(
                        icon = Icons.Rounded.SkipPrevious,
                        desc = "Previous",
                        accent = accent,
                    ) { vm.player.skipPrevious() }

                    TvCircleIconBtn(
                        icon = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        desc = "Play/Pause",
                        accent = accent,
                        active = true,
                        sizeDp = 60,
                        modifier = Modifier.focusRequester(playPauseFocus),
                    ) { vm.player.togglePlayPause() }

                    TvCircleIconBtn(
                        icon = Icons.Rounded.SkipNext,
                        desc = "Next",
                        accent = accent,
                    ) { vm.player.skipNext() }

                    TvCircleIconBtn(
                        icon = if (playback.repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        desc = "Repeat",
                        accent = accent,
                        active = playback.repeatMode != RepeatMode.Off,
                    ) { vm.player.cycleRepeatMode() }

                    if (uiState.showDislikeButton) {
                        TvCircleIconBtn(
                            icon = Icons.Rounded.ThumbDown,
                            desc = "Dislike",
                            accent = accent,
                            active = playback.rating == uniffi.ytm_android_ffi.FfiSongRating.DISLIKE,
                        ) { vm.player.onDislikeClicked() }
                    }

                    TvCircleIconBtn(
                        icon = if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        desc = "Like",
                        accent = accent,
                        active = track.liked,
                    ) {
                        vm.player.toggleCurrentLike()?.let { vm.showToast(it) }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Video-only extras sit here rather than with the
                        // Song/Video pills: four pills would overflow the
                        // left third into the transport row. They are
                        // icon-only for the same reason on the right: the
                        // labeled quality pill plus Up Next is wider than
                        // the side box at TV dp widths and pushed Up Next
                        // off the bar.
                        if (playback.canSwitchSource && playback.isShowingVideo) {
                            TvCircleIconBtn(
                                icon = Icons.Rounded.HighQuality,
                                desc = formatVideoQualityLabel(playback.preferredVideoQuality, playback.currentVideoHeight),
                                accent = accent,
                            ) { showQualityDialog = true }
                            TvCircleIconBtn(
                                icon = Icons.Rounded.Fullscreen,
                                desc = "Full",
                                accent = accent,
                            ) { onSetVideoFullscreen(true) }
                        }
                        TvCircleIconBtn(
                            icon = Icons.Rounded.Bedtime,
                            desc = "Sleep timer",
                            accent = accent,
                            active = playback.sleepTimerEndsAtMs > 0L || playback.sleepAtSongEnd,
                        ) { showSleepDialog = true }
                        TvCircleIconBtn(
                            icon = Icons.Rounded.Speed,
                            desc = "Speed ${uiState.speedPercent / 100.0}×",
                            accent = accent,
                            active = uiState.speedPercent != 100,
                        ) { showSpeedDialog = true }
                        // Cycles the side panel: Lyrics → Up Next → Related → Comments.
                        TvCircleIconBtn(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            desc = panelTabs.getOrNull((rightTab + 1) % panelTabs.size) ?: "Up Next",
                            accent = accent,
                            active = rightTab != 0,
                        ) { rightTab = (rightTab + 1) % panelTabs.size }
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        TvVideoQualityDialog(
            selectedQuality = playback.preferredVideoQuality,
            currentHeight = playback.currentVideoHeight,
            availableHeights = playback.availableVideoHeights,
            accent = accent,
            onSelect = vm.player::setVideoQuality,
            onDismiss = { showQualityDialog = false },
        )
    }
    if (showSleepDialog) {
        com.ytmrs.android.ui.components.SleepTimerDialog(
            vm = vm,
            playback = playback,
            accent = accent,
            onDismiss = { showSleepDialog = false },
        )
    }
    if (showSpeedDialog) {
        com.ytmrs.android.ui.components.SpeedEffectsDialog(
            vm = vm,
            ui = uiState,
            accent = accent,
            onDismiss = { showSpeedDialog = false },
        )
    }
}

@Composable
private fun TvExportDialog(
    title: String,
    accent: Color,
    onSelect: (csv: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF5151219))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Export playlist", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            TvSimpleRow("Export as CSV", accent) { onSelect(true) }
            TvSimpleRow("Export as JSON", accent) { onSelect(false) }
            TvSimpleRow("Cancel", accent, onDismiss)
        }
    }
}

@Composable
private fun TvVideoQualityDialog(
    selectedQuality: Int,
    currentHeight: Int,
    availableHeights: List<Int>,
    accent: Color,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val heights = (availableHeights.ifEmpty { listOf(1080, 720, 480, 360) })
        .filter { it > 0 }
        .distinct()
        .sortedDescending()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF5151219))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Video quality",
                style = MaterialTheme.typography.titleMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.Bold,
            )
            if (currentHeight > 0) {
                Text(
                    text = "Playing at ${currentHeight}p",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextDim,
                )
            }
            Spacer(Modifier.height(4.dp))

            val autoLabel = if (selectedQuality <= 0) {
                if (currentHeight > 0) "• Auto (up to 1080p • ${currentHeight}p)" else "• Auto (up to 1080p)"
            } else {
                "Auto (up to 1080p)"
            }
            TvSimpleRow(autoLabel, accent) {
                onSelect(0)
                onDismiss()
            }
            heights.forEach { h ->
                val base = formatVideoQualityLabel(h, h)
                val label = if (selectedQuality == h) "• $base" else base
                TvSimpleRow(label, accent) {
                    onSelect(h)
                    onDismiss()
                }
            }
            TvSimpleRow("Cancel", accent, onDismiss)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvCircleIconBtn(
    icon: ImageVector,
    desc: String,
    accent: Color,
    active: Boolean = false,
    sizeDp: Int = 46,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    TvSurface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (active) accent else Color.White.copy(alpha = 0.10f),
            focusedContainerColor = accent.copy(alpha = 0.85f),
            contentColor = if (active) Color.Black else YtmTokens.Text,
            focusedContentColor = Color.Black,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = CircleShape),
        ),
        scale = tvFocusScale(1f),
        modifier = modifier.tvFocusZoom(1.12f),
    ) {
        Box(modifier = Modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, modifier = Modifier.size((sizeDp / 2).dp))
        }
    }
}

@Composable
private fun TvTrackActionsDialog(
    track: FfiTrack,
    accent: Color,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddQueue: () -> Unit,
    onStartRadio: () -> Unit,
    onOpenArtist: (() -> Unit)?,
    onOpenAlbum: (() -> Unit)?,
    vm: MainViewModel? = null,
    playlistId: String? = null,
    setId: String? = null,
    beforeSetId: String? = null,
    afterSetId: String? = null,
) {
    var showAddToPlaylist by remember(track.id) { mutableStateOf(false) }
    var showCredits by remember(track.id) { mutableStateOf(false) }
    var songSaved by remember(track.id) { mutableStateOf<Boolean?>(null) }
    var speedPinned by remember(track.id) { mutableStateOf<Boolean?>(null) }
    var downloadState by remember(track.id) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    LaunchedEffect(track.id, vm) {
        if (vm == null) return@LaunchedEffect
        vm.repository.fetchSongSaved(track.id).onSuccess { songSaved = it }
        vm.repository.fetchSpeedDialPinned("song", track.id).onSuccess { speedPinned = it }
        val store = vm.player.downloadsStore()
        downloadState = when {
            store.isCompleted(track.id) -> "done"
            store.contains(track.id) -> "pending"
            else -> null
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF0151219))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artists, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            TvSimpleRow("Play now", accent, onPlay)
            TvSimpleRow("Play next", accent, onPlayNext)
            TvSimpleRow("Add to queue", accent, onAddQueue)
            TvSimpleRow("Start radio", accent, onStartRadio)
            onOpenArtist?.let { TvSimpleRow("Go to artist", accent, it) }
            onOpenAlbum?.let { TvSimpleRow("Go to album", accent, it) }
            if (vm != null) {
                TvSimpleRow("Add to playlist", accent) { showAddToPlaylist = true }
                if (songSaved != null) {
                    TvSimpleRow(if (songSaved == true) "Saved to library" else "Save to library", accent) {
                        vm.saveSongToggle(track, songSaved != true) { saved -> songSaved = saved }
                    }
                }
                if (speedPinned != null) {
                    TvSimpleRow(if (speedPinned == true) "Unpin from Speed dial" else "Pin to Speed dial", accent) {
                        val nowPinned = speedPinned != true
                        vm.setSpeedDial("song", track.id, nowPinned)
                        speedPinned = nowPinned
                    }
                }
                TvSimpleRow(
                    when (downloadState) {
                        "done" -> "Remove download"
                        "pending" -> "Downloading… (cancel)"
                        else -> "Download"
                    },
                    accent,
                ) {
                    if (downloadState != null) {
                        vm.player.setTrackDownloaded(track, downloaded = false)
                        downloadState = null
                    } else if (vm.player.setTrackDownloaded(track, downloaded = true)) {
                        downloadState = "pending"
                    } else {
                        vm.showToast("Downloads are off on mobile data — turn it on in Settings › Advanced")
                    }
                }
                TvSimpleRow("Song credits", accent) { showCredits = true }
                TvSimpleRow("Share", accent) {
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, vm.songLink(track.id))
                                },
                                "Share",
                            ),
                        )
                    }
                    onDismiss()
                }
                if (playlistId != null && playlistId != "uploads" && setId != null) {
                    TvSimpleRow("Move up", accent) {
                        vm.moveTrackInPlaylist(playlistId, setId, beforeSetId)
                        onDismiss()
                    }
                    TvSimpleRow("Move down", accent) {
                        vm.moveTrackInPlaylist(playlistId, setId, afterSetId)
                        onDismiss()
                    }
                    TvSimpleRow("Remove from this playlist", accent) {
                        vm.removeFromPlaylistAction(playlistId, track, setId)
                        onDismiss()
                    }
                }
                if (playlistId == "uploads") {
                    TvSimpleRow("Delete upload", accent) {
                        vm.deleteUpload(track)
                        onDismiss()
                    }
                }
            }
            TvSimpleRow("Cancel", accent, onDismiss)
        }
    }
    if (vm != null && showAddToPlaylist) {
        com.ytmrs.android.ui.components.AddToPlaylistSheet(
            vm = vm,
            track = track,
            onDismiss = { showAddToPlaylist = false },
        )
    }
    if (vm != null && showCredits) {
        com.ytmrs.android.ui.components.SongCreditsDialog(
            vm = vm,
            track = track,
            onDismiss = { showCredits = false },
        )
    }
}

@Composable
private fun TvQrSignInDialog(
    accent: Color,
    onCookieReceived: (String) -> Unit,
    onFallbackWebView: () -> Unit,
    onDismiss: () -> Unit,
) {
    var handoffUrl by remember { mutableStateOf<String?>(null) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val server = TvLoginServer { cookie ->
            scope.launch(Dispatchers.Main) {
                onCookieReceived(cookie)
            }
        }
        val url = server.start()
        handoffUrl = url
        qrBitmap = url?.let { TvLoginServer.generateQrBitmap(it, 320) }
        onDispose {
            server.stop()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Row(
            modifier = Modifier
                .width(720.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF5141118))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(28.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                qrBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "QR code for phone login",
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                    )
                } ?: Text("No Wi-Fi LAN IP found", color = Color.Black, style = MaterialTheme.typography.bodySmall)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Sign in to YouTube Music",
                    style = MaterialTheme.typography.headlineSmall,
                    color = YtmTokens.Text,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "1. Scan this QR code on your phone (same Wi-Fi).\n2. Open music.youtube.com, copy your session Cookie header, and paste it on the page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                    lineHeight = 22.sp,
                )
                handoffUrl?.let { url ->
                    Text(
                        text = url,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionPill("Sign in on TV (WebView)", null, accent, onClick = onFallbackWebView)
                    TvActionPill("Cancel", null, accent, onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun TvLoadingBox(accent: Color) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = accent)
    }
}

@Composable
private fun TvErrorBox(
    message: String,
    accent: Color,
    onRetry: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = YtmTokens.TextDim)
            Spacer(Modifier.height(14.dp))
            TvActionPill("Retry", Icons.Rounded.Refresh, accent, selected = true, onClick = onRetry)
        }
    }
}

@Composable
private fun TvNowPlayingProgressBlock(
    vm: MainViewModel,
    durationMs: Long,
    accent: Color,
) {
    // The position clock ticks at ~30fps, but this block shows a slow-moving
    // bar and a seconds-resolution label. Ten updates a second is plenty and
    // leaves the GPU to the lyrics beside it.
    val positionFlow = remember(vm) {
        vm.positionMs
            .map { (it / 100L) * 100L }
            .distinctUntilChanged()
    }
    val positionMs by positionFlow.collectAsStateWithLifecycle(initialValue = 0L)
    val progress = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.18f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall, color = YtmTokens.TextDim)
            Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelSmall, color = YtmTokens.TextDim)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
