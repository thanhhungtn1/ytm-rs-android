package com.ytmrs.android.ui.phone

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ytmrs.android.R
import com.ytmrs.android.media.PlaybackState
import com.ytmrs.android.media.RepeatMode
import com.ytmrs.android.ui.AppRoute
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.UiState
import com.ytmrs.android.ui.components.KaraokeLyricsView
import com.ytmrs.android.ui.components.KeepScreenOnEffect
import com.ytmrs.android.ui.components.NowPlayingCover
import com.ytmrs.android.ui.components.YtmAppBrandRow
import com.ytmrs.android.ui.components.YtmSeekTimelineStrip
import com.ytmrs.android.ui.components.YtmSideMenuContent
import com.ytmrs.android.ui.components.ScopedKaraokeLyricsView
import com.ytmrs.android.ui.components.UpNextJumpToCurrentButton
import com.ytmrs.android.ui.components.YtmSourceTogglePill
import com.ytmrs.android.ui.components.YtmTrackActionSheet
import com.ytmrs.android.ui.components.YtmVideoQualityDialog
import com.ytmrs.android.ui.components.YtmVideoSurface
import com.ytmrs.android.ui.components.formatDurationMs
import com.ytmrs.android.ui.components.formatVideoQualityLabel
import com.ytmrs.android.ui.components.rememberUpNextListController
import com.ytmrs.android.ui.screens.SharedRouteContent
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.ui.theme.accentContentColor
import com.ytmrs.android.ui.theme.accentSurface
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Android Phone portrait UI:
 * - Edge-to-edge layout
 * - Glass bottom navigation bar (Home, Explore, Library, Search)
 * - Floating swipe-up / horizontal-skip Mini Player
 * - Full-screen swipe-down Now Playing sheet with 3-page HorizontalPager (Player / Lyrics / Up Next)
 */
@Composable
fun PhoneApp(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    onRequestSignIn: () -> Unit,
    onRequestVoiceSearch: (() -> Unit)? = null,
    onRequestRecognizeSong: (() -> Unit)? = null,
) {
    val hasTrack = playback.currentTrack != null
    // Reserve the full floating chrome (mini player + bottom nav) plus the system
    // navigation-bar inset, so the last list card can always scroll clear of it.
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = (if (hasTrack) 188.dp else 80.dp) + navBarBottom

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Compact phone top bar. Settings owns its page title (and back arrow), so
            // this bar is skipped there instead of stacking a second "Settings" header.
            if (ui.currentRoute != AppRoute.Settings) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (ui.canGoBack) {
                            IconButton(onClick = { vm.popBack() }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = YtmTokens.Text)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        if (ui.currentRoute == AppRoute.Home) {
                            YtmAppBrandRow()
                        } else {
                            Text(
                                text = when (val route = ui.currentRoute) {
                                    AppRoute.Home -> "Music"
                                    AppRoute.Explore -> "Explore"
                                    is AppRoute.Mood -> route.title
                                    AppRoute.Search -> "Search"
                                    AppRoute.Library -> "Library"
                                    is AppRoute.Collection -> route.title
                                    is AppRoute.Artist -> route.name
                                    is AppRoute.SearchSection -> route.kind.replaceFirstChar { it.titlecase() }
                                    AppRoute.Settings -> "Settings"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onRequestRecognizeSong != null) {
                            IconButton(
                                onClick = onRequestRecognizeSong,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(YtmTokens.GlassBar),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = stringResource(R.string.recognize_song_label),
                                    tint = YtmTokens.Text,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = { vm.pushRoute(AppRoute.Settings) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(YtmTokens.GlassBar),
                        ) {
                            if (ui.account.signedIn && !ui.account.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ui.account.avatarUrl,
                                    contentDescription = "Account",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = if (ui.account.signedIn) Icons.Rounded.Person else Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = YtmTokens.Text,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            SharedRouteContent(
                vm = vm,
                ui = ui,
                playback = playback,
                accent = accent,
                cardWidth = 148.dp,
                bottomPadding = bottomClearance,
                showInlineSearchBar = true,
                isCarBox = false,
                onRequestSignIn = onRequestSignIn,
                modifier = Modifier.weight(1f),
                onRequestVoiceSearch = onRequestVoiceSearch,
                onRequestRecognizeSong = onRequestRecognizeSong,
            )
        }

        // Bottom Chrome: Floating Mini Player + Glass Bottom Navigation.
        // Hidden while the full-screen player is open (its sticky bar replaces it).
        if (!ui.nowPlayingOpen) Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            val track = playback.currentTrack
            if (track != null) {
                PhoneMiniPlayer(
                    track = track,
                    playback = playback,
                    positionMsFlow = vm.positionMs,
                    accent = accent,
                    onExpand = { vm.setNowPlayingOpen(true) },
                    onPlayPause = vm.player::togglePlayPause,
                    onNext = vm.player::skipNext,
                    onPrev = vm.player::skipPrevious,
                    onLike = vm.player::toggleCurrentLike,
                    onSeek = vm.player::seekTo,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            PhoneBottomNav(
                current = ui.currentRoute,
                accent = accent,
                onNavigate = vm::navigateTop,
            )
        }

        // Gesture blocker: while Now Playing is open, no swipe may reach (and scroll)
        // the main section underneath the sheet.
        if (ui.nowPlayingOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, _ -> change.consume() }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ -> change.consume() }
                    }
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) {},
            )
        }

        // Full-Screen Now Playing Sheet
        AnimatedVisibility(
            visible = ui.nowPlayingOpen && playback.currentTrack != null,
            enter = slideInVertically(tween(280)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            PhoneNowPlayingSheet(
                vm = vm,
                playback = playback,
                accent = accent,
                videoFullscreen = ui.videoFullscreen,
                onEnterVideoFullscreen = { vm.setVideoFullscreen(true) },
                onDismiss = { vm.setNowPlayingOpen(false) },
            )
        }

        val menuTrack = ui.actionTrack
        if (menuTrack != null) {
            YtmTrackActionSheet(
                track = menuTrack,
                accent = accent,
                onDismiss = vm::dismissTrackMenu,
                onPlayNow = { vm.playTracksAndOpenNowPlaying(listOf(menuTrack), 0) },
                onPlayNext = { vm.player.playNext(menuTrack) },
                onAddToQueue = { vm.player.addToQueue(menuTrack) },
                onStartRadio = { vm.startRadio(menuTrack) },
                onOpenAlbum = { id, title -> vm.pushRoute(AppRoute.Collection(id, true, title)) },
                onOpenArtist = { id, name -> vm.pushRoute(AppRoute.Artist(id, name)) },
                vm = vm,
                playlistId = ui.actionPlaylistId,
                setId = ui.actionSetId,
                beforeSetId = ui.actionBeforeSetId,
                afterSetId = ui.actionAfterSetId,
            )
        }
    }
}

@Composable
private fun PhoneBottomNav(
    current: AppRoute,
    accent: Color,
    onNavigate: (AppRoute) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(Color(0xFF16121C))
            .border(width = 0.5.dp, color = YtmTokens.GlassBorder)
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhoneNavButton(Icons.Rounded.Home, "Home", current == AppRoute.Home, accent) { onNavigate(AppRoute.Home) }
        PhoneNavButton(Icons.Rounded.Explore, "Explore", current == AppRoute.Explore, accent) { onNavigate(AppRoute.Explore) }
        PhoneNavButton(Icons.Rounded.LibraryMusic, "Library", current == AppRoute.Library, accent) { onNavigate(AppRoute.Library) }
        PhoneNavButton(Icons.Rounded.Search, "Search", current == AppRoute.Search, accent) { onNavigate(AppRoute.Search) }
    }
}

@Composable
private fun PhoneNavButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 56.dp)
            .clip(YtmTokens.CardShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else YtmTokens.TextDim,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) YtmTokens.Text else YtmTokens.TextDim,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
        )
    }
}

@Composable
private fun PhoneMiniPlayer(
    track: uniffi.ytm_android_ffi.FfiTrack,
    playback: PlaybackState,
    positionMsFlow: StateFlow<Long>,
    accent: Color,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onLike: () -> Unit,
    onSeek: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1B1624))
            .border(1.dp, YtmTokens.GlassBorder, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onVerticalDrag = { _, amount -> dragY += amount },
                    onDragEnd = { if (dragY < -50f) onExpand() },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragX = 0f },
                    onHorizontalDrag = { _, amount -> dragX += amount },
                    onDragEnd = {
                        if (dragX < -90f) onNext()
                        else if (dragX > 90f) onPrev()
                    },
                )
            }
            .clickable(onClick = onExpand),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = track.thumbUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(YtmTokens.ThumbShape)
                    .background(YtmTokens.GlassPanel),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artists,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onLike, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (track.liked) accent else YtmTokens.TextDim,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(46.dp)) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = YtmTokens.Text,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        YtmSeekTimelineStrip(
            positionMsFlow = positionMsFlow,
            durationMs = playback.durationMs,
            accent = accent,
            onSeek = onSeek,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneNowPlayingSheet(
    vm: MainViewModel,
    playback: PlaybackState,
    accent: Color,
    videoFullscreen: Boolean,
    onEnterVideoFullscreen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val track = playback.currentTrack ?: return
    val uiState by vm.ui.collectAsStateWithLifecycle()
    val pagerPages = listOf("Player", "Lyrics", "Up Next", "Related") + if (uiState.showComments) listOf("Comments") else emptyList()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pagerPages.size })
    val coroutineScope = rememberCoroutineScope()
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val sheetOffset = remember { Animatable(0f) }
    var sideMenuOpen by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    LaunchedEffect(track.id, pagerState.currentPage) {
        if (pagerPages.getOrNull(pagerState.currentPage) == "Related") vm.loadRelated(track.id)
    }

    // Keep awake while a video plays, while music plays, and while the listener is
    // reading the Lyrics page (even paused).
    KeepScreenOnEffect(
        enabled = uiState.keepScreenOn &&
            (playback.isShowingVideo || playback.isPlaying || pagerPages.getOrNull(pagerState.currentPage) == "Lyrics"),
    )

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14101B))
            .offset { IntOffset(0, sheetOffset.value.roundToInt()) }
            .pointerInput(Unit) {
                val threshold = 140.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { dragTotal = 0f },
                    onVerticalDrag = { change, amount ->
                        dragTotal += amount
                        if (dragTotal > 0f) {
                            change.consume()
                            coroutineScope.launch { sheetOffset.snapTo(dragTotal) }
                        }
                    },
                    onDragEnd = {
                        if (dragTotal > threshold) {
                            onDismiss()
                        } else {
                            dragTotal = 0f
                            coroutineScope.launch { sheetOffset.animateTo(0f, spring()) }
                        }
                    },
                    onDragCancel = {
                        dragTotal = 0f
                        coroutineScope.launch { sheetOffset.animateTo(0f, spring()) }
                    },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header: menu/close and track options stay on their own compact row...
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { sideMenuOpen = true }) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = YtmTokens.Text, modifier = Modifier.size(26.dp))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = YtmTokens.Text, modifier = Modifier.size(28.dp))
                }
            }
            IconButton(onClick = { vm.openTrackMenu(track) }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = YtmTokens.Text)
            }
        }

        // ...and the destinations get their own full-width, scrollable tab strip with
        // edge fades. The selected tab is scrolled fully into view with a neighbor visible.
        val pillsState = rememberLazyListState()
        LaunchedEffect(pagerState.currentPage, pagerPages.size) {
            val target = (pagerState.currentPage - 1).coerceAtLeast(0)
            runCatching { pillsState.animateScrollToItem(target) }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                state = pillsState,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(pagerPages) { idx, label ->
                    val sel = pagerState.currentPage == idx
                    val surface = accentSurface(accent)
                    val shape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .background(if (sel) surface.container else YtmTokens.GlassBar)
                            .border(1.dp, if (sel) Color.Transparent else YtmTokens.GlassBorder, shape)
                            .selectable(
                                selected = sel,
                                role = Role.Tab,
                            ) {
                                coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (sel) surface.content else YtmTokens.TextDim,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            if (pillsState.canScrollBackward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(28.dp)
                        .height(48.dp)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF14101B), Color.Transparent))),
                )
            }
            if (pillsState.canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(28.dp)
                        .height(48.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF14101B)))),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            when (page) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (playback.canSwitchSource) {
                                YtmSourceTogglePill(
                                    mode = playback.sourceMode,
                                    loading = playback.videoSwitching,
                                    accent = accent,
                                    onSelect = vm.player::setSourceMode,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (playback.isShowingVideo && !videoFullscreen) {
                                    YtmVideoSurface(
                                        player = vm.player.getVideoPlayer(),
                                        aspectRatio = playback.videoAspectRatio,
                                        useSurfaceView = false,
                                        qualityLabel = formatVideoQualityLabel(playback.preferredVideoQuality, playback.currentVideoHeight),
                                        onClickQuality = { showQualityDialog = true },
                                        onToggleFullscreen = onEnterVideoFullscreen,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val coverSide = minOf(maxWidth * 0.90f, maxHeight)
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
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = 22.sp,
                                            lineHeight = 27.sp,
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = track.artists,
                                        style = MaterialTheme.typography.bodyLarge.copy(color = YtmTokens.TextDim),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (uiState.showDislikeButton) {
                                    IconButton(onClick = { vm.player.onDislikeClicked() }) {
                                        Icon(
                                            if (playback.rating == uniffi.ytm_android_ffi.FfiSongRating.DISLIKE) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbDownOffAlt,
                                            contentDescription = "Dislike",
                                            tint = if (playback.rating == uniffi.ytm_android_ffi.FfiSongRating.DISLIKE) accent else YtmTokens.TextDim,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    vm.player.toggleCurrentLike()?.let { vm.showToast(it) }
                                }) {
                                    Icon(
                                        if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (track.liked) accent else YtmTokens.TextDim,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }

                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                    ) {
                        ScopedKaraokeLyricsView(
                            vm = vm,
                            playback = playback,
                            accent = accent,
                            isTvMode = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                2 -> {
                    // Opens on the playing song and follows it as playback
                    // advances, until the listener scrolls away to browse.
                    val upNext = rememberUpNextListController(
                        currentIndex = playback.currentIndex,
                        currentTrackId = playback.currentTrack?.id,
                        queueSize = playback.queue.size,
                        visible = pagerState.currentPage == 2,
                    )
                    Column(modifier = Modifier.fillMaxSize()) {
                        val sleepActive = playback.sleepAtSongEnd || playback.sleepTimerEndsAtMs > 0L
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            UpNextControlChip(
                                icon = Icons.Rounded.Bedtime,
                                label = when {
                                    playback.sleepAtSongEnd -> "Sleep: end of song"
                                    playback.sleepTimerEndsAtMs > 0L -> {
                                        val mins = ((playback.sleepTimerEndsAtMs - System.currentTimeMillis() + 59_999) / 60_000).toInt()
                                        "Sleep: ${mins}m"
                                    }
                                    else -> "Sleep timer"
                                },
                                active = sleepActive,
                                accent = accent,
                                onClick = { showSleepDialog = true },
                            )
                            UpNextControlChip(
                                icon = Icons.Rounded.Speed,
                                label = "Speed: ${uiState.speedPercent / 100.0}×",
                                active = uiState.speedPercent != 100,
                                accent = accent,
                                onClick = { showSpeedDialog = true },
                            )
                        }
                        Text(
                            text = "Swipe a song to remove · Hold and drag to reorder",
                            style = MaterialTheme.typography.bodySmall.copy(color = YtmTokens.TextFaint),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            LazyColumn(
                                state = upNext.listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(upNext.userScrollConnection)
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 68.dp),
                            ) {
                                itemsIndexed(
                                    items = playback.queue,
                                    key = { idx, qTrack -> "queue-${qTrack.id}-$idx" },
                                    contentType = { _, _ -> "track-row" },
                                ) { idx, qTrack ->
                                    val isCurrent = idx == playback.currentIndex
                                    var dragOffsetY by remember(idx) { mutableFloatStateOf(0f) }
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                                vm.player.removeFromQueue(idx)
                                                true
                                            } else {
                                                false
                                            }
                                        },
                                    )
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = false,
                                        backgroundContent = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(YtmTokens.CardShape)
                                                    .background(Color(0xFFB3261E)),
                                                contentAlignment = Alignment.CenterEnd,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "Remove",
                                                    tint = YtmTokens.Text,
                                                    modifier = Modifier
                                                        .padding(end = 20.dp)
                                                        .size(22.dp),
                                                )
                                            }
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer { translationY = dragOffsetY }
                                                .pointerInput(idx, playback.queue.size) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDrag = { change, amount ->
                                                            change.consume()
                                                            dragOffsetY += amount.y
                                                        },
                                                        onDragEnd = {
                                                            val stepPx = 64.dp.toPx()
                                                            val steps = (dragOffsetY / stepPx).roundToInt()
                                                            dragOffsetY = 0f
                                                            if (steps != 0) {
                                                                vm.player.moveQueueItem(idx, (idx + steps).coerceIn(0, playback.queue.lastIndex))
                                                            }
                                                        },
                                                        onDragCancel = { dragOffsetY = 0f },
                                                    )
                                                }
                                                .clip(YtmTokens.CardShape)
                                                // Opaque row fill hides the red swipe-to-remove layer at rest.
                                                .background(
                                                    if (isCurrent) lerp(Color(0xFF14101B), accent, 0.16f)
                                                    else Color(0xFF14101B),
                                                )
                                                .clickable { vm.player.jumpToQueueIndex(idx) }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AsyncImage(
                                                model = qTrack.thumbUrl,
                                                contentDescription = qTrack.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(YtmTokens.ThumbShape),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    qTrack.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        color = if (isCurrent) accent else YtmTokens.Text,
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    qTrack.artists,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            UpNextJumpToCurrentButton(
                                visible = !upNext.followingCurrent && !upNext.currentVisible &&
                                    playback.currentIndex in playback.queue.indices,
                                accent = accent,
                                onClick = upNext::jumpToCurrent,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                            )
                        }
                    }
                }
                3 -> {
                    if (uiState.relatedLoading && uiState.relatedShelves.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accent)
                        }
                    } else if (uiState.relatedShelves.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "Nothing related found",
                                style = MaterialTheme.typography.bodyLarge,
                                color = YtmTokens.TextDim,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            items(uiState.relatedShelves) { shelf ->
                                com.ytmrs.android.ui.screens.ShelfSection(
                                    shelf = shelf,
                                    playback = playback,
                                    accent = accent,
                                    cardWidth = 160.dp,
                                    onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                                    onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
                                    onMoreTrack = vm::openTrackMenu,
                                )
                            }
                        }
                    }
                }
                else -> {
                    com.ytmrs.android.ui.components.CommentsTab(
                        vm = vm,
                        ui = uiState,
                        playback = playback,
                        accent = accent,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        PhoneStickyPlayerBar(vm = vm, playback = playback, accent = accent)
    }

    if (sideMenuOpen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                ) { sideMenuOpen = false },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) {},
            ) {
                YtmSideMenuContent(
                    current = vm.ui.value.currentRoute,
                    accent = accent,
                    accountLabel = if (vm.ui.value.account.signedIn && vm.ui.value.account.name.isNotBlank()) {
                        vm.ui.value.account.name
                    } else {
                        "Settings"
                    },
                    onNavigate = { route ->
                        sideMenuOpen = false
                        vm.navigateTop(route)
                    },
                )
            }
        }
    }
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

    if (showQualityDialog) {
        YtmVideoQualityDialog(
            selectedQuality = playback.preferredVideoQuality,
            currentHeight = playback.currentVideoHeight,
            availableHeights = playback.availableVideoHeights,
            accent = accent,
            onSelect = vm.player::setVideoQuality,
            onDismiss = { showQualityDialog = false },
        )
    }
}

@Composable
private fun UpNextControlChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val surface = accentSurface(accent)
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (active) surface.container else YtmTokens.GlassBar)
            .border(1.dp, if (active) Color.Transparent else YtmTokens.GlassBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) surface.content else YtmTokens.TextDim,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (active) surface.content else YtmTokens.Text,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PhoneStickyPlayerBar(vm: MainViewModel, playback: PlaybackState, accent: Color) {
    val positionMs by vm.positionMs.collectAsStateWithLifecycle()
    // Compact bar: thin timeline with inline times and smaller transports, so the
    // cover and lyrics keep as much vertical space as possible.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1B1624))
            .border(width = 0.5.dp, color = YtmTokens.GlassBorder)
            .padding(horizontal = 12.dp)
            .padding(top = 0.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatDurationMs(positionMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, color = YtmTokens.TextDim),
            )
            Spacer(modifier = Modifier.width(8.dp))
            YtmSeekTimelineStrip(
                positionMsFlow = vm.positionMs,
                durationMs = playback.durationMs,
                accent = accent,
                onSeek = vm.player::seekTo,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                formatDurationMs(playback.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, color = YtmTokens.TextDim),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = vm.player::toggleShuffle, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (playback.shuffle) accent else YtmTokens.TextDim, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = vm.player::skipPrevious, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = YtmTokens.Text, modifier = Modifier.size(28.dp))
            }
            IconButton(
                onClick = vm.player::togglePlayPause,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(YtmTokens.Text),
            ) {
                Icon(
                    if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    "Play/Pause",
                    tint = YtmTokens.Bg,
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = vm.player::skipNext, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.SkipNext, "Next", tint = YtmTokens.Text, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = vm.player::cycleRepeatMode, modifier = Modifier.size(40.dp)) {
                val icon = if (playback.repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                Icon(icon, "Repeat", tint = if (playback.repeatMode != RepeatMode.Off) accent else YtmTokens.TextDim, modifier = Modifier.size(20.dp))
            }
        }
    }
}
