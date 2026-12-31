package com.ytmrs.android.ui.screens

import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ytmrs.android.R
import com.ytmrs.android.media.PlaybackState
import com.ytmrs.android.ui.AppRoute
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.UiState
import com.ytmrs.android.ui.mergeSearchSuggestions
import com.ytmrs.android.ui.components.YtmErrorRetry
import com.ytmrs.android.ui.components.YtmExportDialog
import com.ytmrs.android.ui.components.sharePlaylistExport
import com.ytmrs.android.ui.components.shareTextExport
import com.ytmrs.android.ui.components.YtmLoadingCenter
import com.ytmrs.android.ui.components.YtmMediaCard
import com.ytmrs.android.ui.components.YtmMoodChipsRow
import com.ytmrs.android.ui.components.YtmSearchPill
import com.ytmrs.android.ui.components.YtmTrackRow
import com.ytmrs.android.ui.components.NewPlaylistDialog
import com.ytmrs.android.ui.components.WikiCreditText
import com.ytmrs.android.ui.theme.LyricsFontChoices
import com.ytmrs.android.ui.theme.SpinningSpeedChoices
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.ui.theme.accentButtonColors
import com.ytmrs.android.ui.theme.accentContentColor
import com.ytmrs.android.ui.theme.accentSurface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import com.ytmrs.android.updater.UpdateState
import com.ytmrs.android.updater.updateNotesVersion
import com.ytmrs.android.updater.updateStatusText
import com.ytmrs.android.core.compactCount
import com.ytmrs.android.history.ListeningHistoryStore
import com.ytmrs.android.voice.VOICE_LANGUAGE_PRESETS
import com.ytmrs.android.voice.VoiceLanguageOption
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiShelf
import uniffi.ytm_android_ffi.FfiTrack

/**
 * Shared page bodies for Phone & Car Box shells (TV uses focused `TvApp` shelves/rows).
 *
 * Pull-to-refresh wraps every page but Settings (nothing to reload there) and a
 * search with no results yet (nothing to search again). The indicator only spins
 * while existing content is being reloaded; first loads keep their centered
 * spinner and errors keep their retry button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedRouteContent(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    showInlineSearchBar: Boolean,
    isCarBox: Boolean,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    onRequestVoiceSearch: (() -> Unit)? = null,
    onRequestRecognizeSong: (() -> Unit)? = null,
) {
    val pullEnabled = ui.currentRoute != AppRoute.Settings &&
        (ui.currentRoute != AppRoute.Search ||
            (ui.searchQuery.isNotBlank() && ui.searchResults != null))
    if (!pullEnabled) {
        SharedRouteContentBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            showInlineSearchBar = showInlineSearchBar,
            isCarBox = isCarBox,
            onRequestSignIn = onRequestSignIn,
            modifier = modifier,
            onRequestVoiceSearch = onRequestVoiceSearch,
            onRequestRecognizeSong = onRequestRecognizeSong,
        )
        return
    }
    PullToRefreshBox(
        isRefreshing = ui.isRefreshingCurrent(),
        onRefresh = vm::refreshCurrent,
        modifier = modifier,
    ) {
        SharedRouteContentBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            showInlineSearchBar = showInlineSearchBar,
            isCarBox = isCarBox,
            onRequestSignIn = onRequestSignIn,
            modifier = Modifier.fillMaxSize(),
            onRequestVoiceSearch = onRequestVoiceSearch,
            onRequestRecognizeSong = onRequestRecognizeSong,
        )
    }
}

/** Whether the page on screen is reloading over content already shown. */
private fun UiState.isRefreshingCurrent(): Boolean = when (currentRoute) {
    AppRoute.Home -> homeLoading && homeFeed != null
    AppRoute.Explore -> exploreLoading && exploreFeed != null
    is AppRoute.Mood -> moodLoading && moodShelves.isNotEmpty()
    AppRoute.Search -> searchLoading && searchResults != null
    AppRoute.Library -> libraryLoading && library != null
    is AppRoute.Collection -> collectionLoading && collection != null
    is AppRoute.Artist -> artistLoading && artist != null
    is AppRoute.SearchSection -> sectionLoading && (sectionTracks.isNotEmpty() || sectionCards.isNotEmpty())
    AppRoute.Settings -> false
}

@Composable
private fun SharedRouteContentBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    showInlineSearchBar: Boolean,
    isCarBox: Boolean,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    onRequestVoiceSearch: (() -> Unit)? = null,
    onRequestRecognizeSong: (() -> Unit)? = null,
) {
    when (val route = ui.currentRoute) {
        AppRoute.Home -> HomeScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
        AppRoute.Explore -> ExploreScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
        is AppRoute.Mood -> MoodScreenBody(
            title = route.title,
            shelves = ui.moodShelves,
            loading = ui.moodLoading,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
            onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
            onMoreTrack = vm::openTrackMenu,
            modifier = modifier,
        )
        AppRoute.Search -> SearchScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            showInlineSearchBar = showInlineSearchBar,
            onRequestVoiceSearch = onRequestVoiceSearch,
            onRequestRecognizeSong = onRequestRecognizeSong,
            modifier = modifier,
        )
        AppRoute.Library -> LibraryScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            onRequestSignIn = onRequestSignIn,
            modifier = modifier,
        )
        is AppRoute.Collection -> CollectionScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
        is AppRoute.Artist -> ArtistScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
        is AppRoute.SearchSection -> SearchSectionScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            cardWidth = cardWidth,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
        AppRoute.Settings -> SettingsScreenBody(
            vm = vm,
            ui = ui,
            playback = playback,
            accent = accent,
            bottomPadding = bottomPadding,
            isCarBox = isCarBox,
            onRequestSignIn = onRequestSignIn,
            modifier = modifier,
        )
    }
}

@Composable
private fun HomeScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val feed = ui.homeFeed
    if (ui.homeLoading && feed == null) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    if (ui.homeError != null && feed == null) {
        YtmErrorRetry(ui.homeError, accent, onRetry = { vm.loadHome(ui.selectedMoodParams) }, modifier = modifier)
        return
    }
    if (feed == null) return

    val listState = rememberLazyListState()
    val nearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 2
        }
    }
    LaunchedEffect(nearBottom) {
        if (nearBottom) vm.loadMoreHome()
    }

    // Curated card shelves lead; long track-only shelves follow, capped at 5
    // rows with a "Show all" list so they cannot bury Today's Hits.
    val visibleShelves = remember(feed.shelves, ui.hiddenHomeSections) {
        feed.shelves
            .filter { it.title !in ui.hiddenHomeSections }
            .sortedBy { if (it.cards.isNotEmpty()) 0 else 1 }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (feed.chips.isNotEmpty()) {
            item {
                YtmMoodChipsRow(
                    chips = feed.chips,
                    accent = accent,
                    onChipClick = { chip -> vm.loadHome(chip.params) },
                )
            }
        }
        items(visibleShelves) { shelf ->
            ShelfSection(
                shelf = shelf,
                playback = playback,
                accent = accent,
                cardWidth = cardWidth,
                onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
                onMoreTrack = vm::openTrackMenu,
                onHideSection = vm::hideHomeSection,
                maxTracks = 5,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfSection(
    shelf: FfiShelf,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    onCardClick: (FfiCard) -> Unit,
    onPlayTrack: (List<FfiTrack>, Int) -> Unit,
    onMoreTrack: (FfiTrack) -> Unit,
    onHideSection: ((String) -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    maxTracks: Int? = null,
) {
    var showAllTracks by remember(shelf.title, shelf.tracks.size) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        // Strapline eyebrow + channel thumb, suppressed on the account's own shelf
        // (desktop `shelf_header` with `own`).
        val strap = if (shelf.own) null else shelf.strapline
        val strapThumb = if (shelf.own) null else shelf.strapThumbUrl
        if (shelf.title.isNotBlank() || strap != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                if (strapThumb != null) {
                    AsyncImage(
                        model = strapThumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(YtmTokens.GlassPanel),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (strap != null) {
                        Text(
                            text = strap,
                            style = MaterialTheme.typography.labelSmall.copy(color = YtmTokens.TextFaint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (shelf.title.isNotBlank()) {
                        Text(
                            text = shelf.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onHideSection != null) {
                    IconButton(onClick = { onHideSection(shelf.title) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide section", tint = YtmTokens.TextDim, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        if (shelf.cards.isNotEmpty()) {
            if (shelf.speedDial) {
                // The Speed dial shelf: the same cards in two rows, columns paging sideways.
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(shelf.cards.chunked(2)) { pair ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { card ->
                                YtmMediaCard(
                                    card = card,
                                    cardWidth = cardWidth,
                                    onClick = { onCardClick(card) },
                                )
                            }
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(shelf.cards) { card ->
                        YtmMediaCard(
                            card = card,
                            cardWidth = cardWidth,
                            onClick = { onCardClick(card) },
                        )
                    }
                }
            }
        }
        if (shelf.tracks.isNotEmpty()) {
            val shownTracks = if (maxTracks != null) shelf.tracks.take(maxTracks) else shelf.tracks
            Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                shownTracks.forEachIndexed { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { onPlayTrack(shelf.tracks, idx) },
                        onMoreClick = { onMoreTrack(track) },
                    )
                }
            }
            if (maxTracks != null && shelf.tracks.size > maxTracks) {
                TextButton(
                    onClick = { showAllTracks = true },
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = "Show all (${shelf.tracks.size})",
                        color = accent,
                    )
                }
            }
        }
        footer?.invoke()
    }
    if (showAllTracks) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAllTracks = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1A1622),
            contentColor = YtmTokens.Text,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = shelf.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(
                        items = shelf.tracks,
                        key = { idx, track -> "shelf-all-${track.id}-$idx" },
                    ) { idx, track ->
                        YtmTrackRow(
                            track = track,
                            isPlayingThis = playback.currentTrack?.id == track.id,
                            accent = accent,
                            onClick = {
                                showAllTracks = false
                                onPlayTrack(shelf.tracks, idx)
                            },
                            onMoreClick = { onMoreTrack(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val exp = ui.exploreFeed
    if (ui.exploreLoading && exp == null) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    if (exp == null) {
        YtmErrorRetry("Could not load Explore", accent, onRetry = vm::loadExplore, modifier = modifier)
        return
    }

    // Desktop order: New releases, Top songs, Charts, then each Moods & genres group.
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (exp.newReleases.isNotEmpty()) {
            item {
                ShelfSection(
                    shelf = FfiShelf(
                        if (ui.account.signedIn) "New releases for you" else "New releases",
                        exp.newReleases, emptyList(), null, null, null, false, false,
                    ),
                    playback = playback,
                    accent = accent,
                    cardWidth = cardWidth,
                    onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                    onPlayTrack = { _, _ -> },
                    onMoreTrack = vm::openTrackMenu,
                )
            }
        }
        if (exp.chartsSongs.isNotEmpty()) {
            item {
                Text(
                    text = "Top songs",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            itemsIndexed(exp.chartsSongs) { idx, track ->
                YtmTrackRow(
                    track = track,
                    isPlayingThis = playback.currentTrack?.id == track.id,
                    accent = accent,
                    indexNumber = idx + 1,
                    onClick = { vm.playTracksAndOpenNowPlaying(exp.chartsSongs, idx) },
                    onMoreClick = { vm.openTrackMenu(track) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
        if (exp.chartsPlaylists.isNotEmpty()) {
            item {
                ShelfSection(
                    shelf = FfiShelf("Charts", exp.chartsPlaylists, emptyList(), null, null, null, false, false),
                    playback = playback,
                    accent = accent,
                    cardWidth = cardWidth,
                    onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                    onPlayTrack = { _, _ -> },
                    onMoreTrack = vm::openTrackMenu,
                )
            }
        }
        for (group in exp.moods) {
            item {
                com.ytmrs.android.ui.components.MoodGroupSection(
                    group = group,
                    onMoodClick = { mood -> vm.pushRoute(AppRoute.Mood(mood.title, mood.params)) },
                )
            }
        }
    }
}

@Composable
private fun MoodScreenBody(
    title: String,
    shelves: List<FfiShelf>,
    loading: Boolean,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    onCardClick: (FfiCard) -> Unit,
    onPlayTrack: (List<FfiTrack>, Int) -> Unit,
    onMoreTrack: (FfiTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    // On a pull-to-refresh the shelves stay up under the indicator; the centered
    // spinner is only for a mood with nothing shown yet.
    if (loading && shelves.isEmpty()) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(shelves) { shelf ->
            ShelfSection(shelf, playback, accent, cardWidth, onCardClick, onPlayTrack, onMoreTrack)
        }
    }
}

@Composable
private fun SearchScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    showInlineSearchBar: Boolean,
    onRequestVoiceSearch: (() -> Unit)?,
    onRequestRecognizeSong: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }

    LaunchedEffect(ui.searchLoading) {
        if (ui.searchLoading) {
            dismissKeyboard()
        }
    }

    val mergedTerms = remember(ui.searchQuery, ui.recentSearches, ui.suggestions) {
        mergeSearchSuggestions(
            query = ui.searchQuery,
            recentSearches = ui.recentSearches,
            remoteTerms = ui.suggestions?.terms.orEmpty(),
        )
    }
    val showSuggestionsPanel = ui.searchFocused || (ui.searchResults == null && !ui.searchLoading)

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (showInlineSearchBar) {
            item {
                YtmSearchPill(
                    query = ui.searchQuery,
                    onQueryChange = vm::updateSearchQuery,
                    onSubmit = { vm.submitSearch() },
                    accent = accent,
                    onFocusChanged = vm::setSearchFocused,
                    onRequestVoiceSearch = onRequestVoiceSearch,
                    onRequestRecognizeSong = onRequestRecognizeSong,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
        }

        if (showSuggestionsPanel) {
            if (ui.searchQuery.isBlank() && mergedTerms.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Recent searches",
                            style = MaterialTheme.typography.titleMedium,
                            color = YtmTokens.TextDim,
                        )
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge.copy(color = accent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { vm.clearRecentSearches() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (mergedTerms.isNotEmpty()) {
                items(mergedTerms) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                dismissKeyboard()
                                vm.submitSearch(item.text)
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (item.isHistory) Icons.Rounded.History else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (item.isHistory) accent else YtmTokens.TextDim,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (item.isHistory) {
                            IconButton(
                                onClick = { vm.removeRecentSearch(item.text) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove recent search",
                                    tint = YtmTokens.TextFaint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            val hits = ui.suggestions?.hits.orEmpty()
            if (ui.searchQuery.isNotBlank() && hits.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(hits) { card ->
                            YtmMediaCard(
                                card = card,
                                cardWidth = 132.dp,
                                onClick = {
                                    dismissKeyboard()
                                    vm.openCard(card, openNowPlaying = true)
                                },
                            )
                        }
                    }
                }
            }
        }

        if (ui.account.signedIn && !showSuggestionsPanel) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup()
                        .padding(horizontal = 16.dp),
                ) {
                    for ((scope, label) in listOf("everywhere" to "Everywhere", "library" to "Your library", "uploads" to "Your uploads")) {
                        val selected = ui.searchScope == scope
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) YtmTokens.Text else YtmTokens.GlassBar)
                                .selectable(selected = selected, role = Role.Tab) { vm.setSearchScope(scope) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) YtmTokens.Bg else YtmTokens.Text,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }
        }

        if (!showSuggestionsPanel && ui.searchScope != "everywhere") {
            val scoped = ui.scopedResults
            if (ui.scopedLoading && scoped == null) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }
            } else if (scoped != null) {
                val scopedTracks = scoped.tracks + scoped.episodes
                if (scopedTracks.isNotEmpty()) {
                    itemsIndexed(scopedTracks) { idx, track ->
                        YtmTrackRow(
                            track = track,
                            isPlayingThis = playback.currentTrack?.id == track.id,
                            accent = accent,
                            onClick = { vm.playTracksAndOpenNowPlaying(scopedTracks, idx) },
                            onMoreClick = { vm.openTrackMenu(track) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
                if (scoped.cards.isNotEmpty()) {
                    item {
                        ShelfSection(
                            FfiShelf("Pages", scoped.cards, emptyList(), null, null, null, false, false),
                            playback,
                            accent,
                            cardWidth,
                            { card -> vm.openCard(card, openNowPlaying = true) },
                            { _, _ -> },
                            vm::openTrackMenu,
                        )
                    }
                }
                if (scopedTracks.isEmpty() && scoped.cards.isEmpty() && !ui.scopedLoading) {
                    item {
                        Text(
                            text = "Nothing found in ${if (ui.searchScope == "uploads") "your uploads" else "your library"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = YtmTokens.TextDim,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }

        // Only for a search with no results yet; a refresh keeps its results up
        // under the pull-to-refresh indicator instead of pushing them down.
        if (ui.searchLoading && ui.searchResults == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    YtmLoadingCenter(accent)
                }
            }
        }

        val res = ui.searchResults
        val visibleVideos = res?.let { if (ui.hideVideosInSearch) emptyList() else it.videos }.orEmpty()
        if (!showSuggestionsPanel && res != null && ui.searchScope == "everywhere") {
            // YouTube Music's own lead for the words typed (desktop #962): the spelling
            // it went by, and its Top result above the searches of each kind.
            if (res.showingFor != null) {
                item {
                    Text(
                        text = "Showing results for \"${res.showingFor}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtmTokens.TextDim,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            } else if (res.didYouMean != null) {
                item {
                    Text(
                        text = "Did you mean: ${res.didYouMean}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = accent, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .clickable { vm.submitSearch(res.didYouMean!!) }
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            if (res.top != null) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Text(
                            text = "Top result",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                        YtmMediaCard(
                            card = res.top!!,
                            cardWidth = 176.dp,
                            onClick = { vm.openCard(res.top!!, openNowPlaying = true) },
                        )
                    }
                }
            }
            if (res.songs.isNotEmpty()) {
                item {
                    Text(
                        text = "Songs",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                itemsIndexed(res.songs.take(15)) { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { vm.playTracksAndOpenNowPlaying(res.songs, idx) },
                        onMoreClick = { vm.openTrackMenu(track) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                item {
                    TextButton(onClick = { vm.openSearchSection(ui.searchQuery, "songs") }, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Show all songs", color = accent)
                    }
                }
            }
            if (res.albums.isNotEmpty()) {
                item {
                    ShelfSection(
                        FfiShelf("Albums", res.albums, emptyList(), null, null, null, false, false),
                        playback,
                        accent,
                        cardWidth,
                        { card -> vm.openCard(card, openNowPlaying = true) },
                        { _, _ -> },
                        vm::openTrackMenu,
                        footer = {
                            TextButton(onClick = { vm.openSearchSection(ui.searchQuery, "albums") }, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text("Show all albums", color = accent)
                            }
                        },
                    )
                }
            }
            if (res.artists.isNotEmpty()) {
                item {
                    ShelfSection(
                        FfiShelf("Artists", res.artists, emptyList(), null, null, null, false, false),
                        playback,
                        accent,
                        cardWidth,
                        { card -> vm.openCard(card, openNowPlaying = true) },
                        { _, _ -> },
                        vm::openTrackMenu,
                        footer = {
                            TextButton(onClick = { vm.openSearchSection(ui.searchQuery, "artists") }, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text("Show all artists", color = accent)
                            }
                        },
                    )
                }
            }
            if (res.playlists.isNotEmpty()) {
                item {
                    ShelfSection(
                        FfiShelf("Playlists", res.playlists, emptyList(), null, null, null, false, false),
                        playback,
                        accent,
                        cardWidth,
                        { card -> vm.openCard(card, openNowPlaying = true) },
                        { _, _ -> },
                        vm::openTrackMenu,
                        footer = {
                            TextButton(onClick = { vm.openSearchSection(ui.searchQuery, "playlists") }, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text("Show all playlists", color = accent)
                            }
                        },
                    )
                }
            }
            if (visibleVideos.isNotEmpty()) {
                item {
                    Text(
                        text = "Videos",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                itemsIndexed(visibleVideos.take(10)) { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { vm.playTracksAndOpenNowPlaying(visibleVideos, idx) },
                        onMoreClick = { vm.openTrackMenu(track) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                item {
                    TextButton(onClick = { vm.openSearchSection(ui.searchQuery, "videos") }, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Show all videos", color = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val route = ui.currentRoute as? AppRoute.SearchSection ?: return
    if (ui.sectionLoading && ui.sectionTracks.isEmpty() && ui.sectionCards.isEmpty()) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = route.kind.replaceFirstChar { it.titlecase() },
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Text(
                text = route.query,
                style = MaterialTheme.typography.bodyMedium,
                color = YtmTokens.TextDim,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (ui.sectionCards.isNotEmpty()) {
            item {
                CardGridSection(ui.sectionCards, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
            }
        }
        itemsIndexed(ui.sectionTracks) { idx, track ->
            YtmTrackRow(
                track = track,
                isPlayingThis = playback.currentTrack?.id == track.id,
                accent = accent,
                onClick = { vm.playTracksAndOpenNowPlaying(ui.sectionTracks, idx) },
                onMoreClick = { vm.openTrackMenu(track) },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        if (ui.sectionTracks.isEmpty() && ui.sectionCards.isEmpty() && !ui.sectionLoading) {
            item {
                Text(
                    text = "Nothing found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
        if (ui.sectionContinuation != null) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (ui.sectionLoadingMore) {
                        CircularProgressIndicator(color = accent)
                    } else {
                        OutlinedButton(onClick = { vm.loadMoreSearchSection() }) {
                            Text("Load more", color = YtmTokens.Text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!ui.account.signedIn) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = bottomPadding),
        ) {
            Text(
                text = "Sign in to see your library",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Playlists, liked songs, albums, and listening history sync with your YouTube Music account.",
                style = MaterialTheme.typography.bodyLarge.copy(color = YtmTokens.TextDim),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Sign-in opens Google's own page. Your cookie is stored encrypted on this device. ytm-rs is an unofficial client, not affiliated with YouTube or Google.",
                style = MaterialTheme.typography.bodySmall.copy(color = YtmTokens.TextDim),
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onRequestSignIn,
                colors = accentButtonColors(accent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign in with Google")
            }

            Spacer(modifier = Modifier.height(30.dp))
            Text(
                text = "On this device",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Downloads play without an account and stay on this device.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (ui.downloadedTracks.isNotEmpty()) {
                ui.downloadedTracks.forEachIndexed { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { vm.playTracksAndOpenNowPlaying(ui.downloadedTracks, idx) },
                        onMoreClick = { vm.openTrackMenu(track) },
                        downloaded = true,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YtmTokens.PanelShape)
                        .background(YtmTokens.GlassPanel)
                        .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                        .padding(16.dp),
                ) {
                    Text(text = "No downloads yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Open a song's menu and choose Download to keep it here for offline listening.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.navigateTop(AppRoute.Search) }) {
                            Text("Search music", color = YtmTokens.Text)
                        }
                        OutlinedButton(onClick = { vm.navigateTop(AppRoute.Explore) }) {
                            Text("Explore", color = YtmTokens.Text)
                        }
                    }
                }
            }
        }
        return
    }

    val lib = ui.library
    if (ui.libraryLoading && lib == null) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    if (lib == null) return

    var tab by remember { mutableStateOf("Playlists") }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    val tabs = buildList {
        add("Playlists")
        add("Albums")
        add("Artists")
        if (ui.showPodcasts) add("Podcasts")
        add("Uploads")
        add("Downloads")
        add("History")
    }
    LaunchedEffect(tab) {
        when (tab) {
            "Podcasts" -> vm.loadPodcasts()
            "Uploads" -> vm.loadUploads()
        }
    }
    val uploadScope = rememberCoroutineScope()
    val uploadContext = LocalContext.current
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
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.selectableGroup(),
            ) {
                itemsIndexed(tabs) { _, title ->
                    val selected = title == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) YtmTokens.Text else YtmTokens.GlassBar)
                            .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(18.dp))
                            .selectable(selected = selected, role = Role.Tab) { tab = title }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (selected) YtmTokens.Bg else YtmTokens.Text,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }

        when (tab) {
            "Playlists" -> item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
                        OutlinedButton(onClick = { showCreatePlaylist = true }) {
                            Icon(Icons.Rounded.Add, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New playlist", color = YtmTokens.Text)
                        }
                        OutlinedButton(onClick = { importPlaylistLauncher.launch(arrayOf("text/*", "application/json", "text/csv")) }) {
                            Icon(Icons.Rounded.Upload, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import playlist", color = YtmTokens.Text)
                        }
                    }
                    CardGridSection(lib.playlists, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
                }
            }
            "Albums" -> item {
                CardGridSection(lib.albums, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
            }
            "Artists" -> item {
                CardGridSection(lib.artists, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
            }
            "Podcasts" -> item {
                if (ui.podcastsLoading && ui.podcasts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                } else {
                    CardGridSection(ui.podcasts, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
                }
            }
            "Uploads" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { uploadLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (ui.uploadsLoading) "Loading uploads…" else "Upload music", color = YtmTokens.Text)
                        }
                        if (ui.uploads.isEmpty() && !ui.uploadsLoading) {
                            Text(
                                text = "Nothing uploaded yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = YtmTokens.TextDim,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
                itemsIndexed(ui.uploads) { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { vm.playTracksAndOpenNowPlaying(ui.uploads, idx) },
                        onMoreClick = { vm.openTrackMenu(track, playlistId = "uploads") },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
            "Downloads" -> {
                if (ui.downloadedTracks.isEmpty()) {
                    item {
                        Text(
                            text = "Nothing downloaded yet. Use Download in a song's menu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = YtmTokens.TextDim,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    itemsIndexed(ui.downloadedTracks) { idx, track ->
                        YtmTrackRow(
                            track = track,
                            isPlayingThis = playback.currentTrack?.id == track.id,
                            accent = accent,
                            onClick = { vm.playTracksAndOpenNowPlaying(ui.downloadedTracks, idx) },
                            onMoreClick = { vm.openTrackMenu(track) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                            downloaded = true,
                        )
                    }
                }
            }
            else -> if (lib.history.isEmpty()) {
                item {
                    Text(
                        text = "Nothing here yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtmTokens.TextDim,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            } else {
                itemsIndexed(lib.history) { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { vm.playTracksAndOpenNowPlaying(lib.history, idx) },
                        onMoreClick = { vm.openTrackMenu(track) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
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
private fun CardGridSection(
    cards: List<FfiCard>,
    cardWidth: Dp,
    onCardClick: (FfiCard) -> Unit,
) {
    if (cards.isEmpty()) {
        Text(
            text = "Nothing here yet",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        cards.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { card ->
                    YtmMediaCard(
                        card = card,
                        cardWidth = cardWidth,
                        onClick = { onCardClick(card) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CollectionScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val col = ui.collection
    if (ui.collectionLoading && col == null) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    if (col == null) return

    var showExport by remember(col.id) { mutableStateOf(false) }
    var showEditPlaylist by remember(col.id) { mutableStateOf(false) }
    var showSortPlaylist by remember(col.id) { mutableStateOf(false) }
    var showCollaborate by remember(col.id) { mutableStateOf(false) }
    var showDeletePlaylist by remember(col.id) { mutableStateOf(false) }
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = col.thumbUrl,
                    contentDescription = col.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(YtmTokens.CoverShape)
                        .background(YtmTokens.GlassPanel),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = col.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = col.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        Button(
                            onClick = { vm.playTracksAndOpenNowPlaying(col.tracks, 0) },
                            colors = accentButtonColors(accent),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play")
                        }
                        OutlinedButton(
                            onClick = {
                                if (col.tracks.isNotEmpty()) {
                                    vm.playTracksAndOpenNowPlaying(col.tracks.shuffled(), 0)
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Shuffle", color = YtmTokens.Text)
                        }
                        if (!col.isAlbum) {
                            OutlinedButton(onClick = { showExport = true }) {
                                Icon(Icons.Rounded.Share, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export", color = YtmTokens.Text)
                            }
                        }
                        if (ui.account.signedIn) {
                            val saved = vm.collectionSaved(col)
                            OutlinedButton(onClick = { vm.toggleCollectionSaved(col) }) {
                                Icon(
                                    if (saved) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircle,
                                    null,
                                    tint = YtmTokens.Text,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (saved) "Saved" else "Save", color = YtmTokens.Text)
                            }
                        }
                    }
                    if (col.owned && !col.isAlbum) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            OutlinedButton(onClick = { showEditPlaylist = true }) {
                                Text("Edit", color = YtmTokens.Text)
                            }
                            if (col.sorts.isNotEmpty()) {
                                OutlinedButton(onClick = { showSortPlaylist = true }) {
                                    Text("Sort", color = YtmTokens.Text)
                                }
                            }
                            OutlinedButton(onClick = { showCollaborate = true }) {
                                Text("Collaborate", color = YtmTokens.Text)
                            }
                            OutlinedButton(onClick = { showDeletePlaylist = true }) {
                                Text("Delete", color = Color(0xFFFF6B6B))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val description = col.description?.takeIf { it.isNotBlank() }
        if (description != null) {
            item {
                WikiCreditText(
                    text = description,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }

        itemsIndexed(col.tracks) { idx, track ->
            YtmTrackRow(
                track = track,
                isPlayingThis = playback.currentTrack?.id == track.id,
                accent = accent,
                indexNumber = if (col.isAlbum) idx + 1 else null,
                onClick = { vm.playTracksAndOpenNowPlaying(col.tracks, idx) },
                downloaded = track.id in ui.downloadedIds,
                rating = if ((ui.ratingIconsInLists || ui.dimDisliked) && track.id == playback.currentTrack?.id) playback.rating else null,
                dimDisliked = ui.dimDisliked,
                onMoreClick = {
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
                modifier = Modifier.padding(horizontal = 12.dp),
                onArtistClick = { name, id ->
                    if (id != null) {
                        vm.pushRoute(AppRoute.Artist(id, name))
                    } else {
                        // Unlinked on the album: resolve it from the song's own credits (#944).
                        val creditVideo = col.artistCreditVideos.getOrNull(idx) ?: track.id
                        vm.resolveArtistCredit(creditVideo, name)
                    }
                },
            )
        }
        if (col.owned && !col.isAlbum && (ui.playlistSuggestions.isNotEmpty() || ui.playlistSuggestionsLoading || !col.suggestionsToken.isNullOrBlank())) {
            item(key = "suggestions-header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Suggested songs",
                        style = MaterialTheme.typography.titleMedium,
                        color = YtmTokens.Text,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { vm.refreshPlaylistSuggestions() },
                        enabled = !ui.playlistSuggestionsLoading,
                    ) {
                        Text(
                            text = if (ui.playlistSuggestionsLoading) "Loading..." else "Refresh",
                            color = accent,
                        )
                    }
                }
            }
            if (ui.playlistSuggestionsLoading && ui.playlistSuggestions.isEmpty()) {
                item(key = "suggestions-loading") {
                    Text(
                        text = "Finding suggestions...",
                        style = MaterialTheme.typography.bodySmall,
                        color = YtmTokens.TextDim,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                itemsIndexed(
                    items = ui.playlistSuggestions,
                    key = { idx, track -> "suggestion-${track.id}-$idx" },
                ) { idx, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YtmTrackRow(
                            track = track,
                            isPlayingThis = playback.currentTrack?.id == track.id,
                            accent = accent,
                            onClick = { vm.playTracksAndOpenNowPlaying(ui.playlistSuggestions, idx) },
                            downloaded = track.id in ui.downloadedIds,
                            onMoreClick = { vm.openTrackMenu(track) },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { vm.addSuggestedToPlaylist(col.id, track) }) {
                            Icon(
                                imageVector = Icons.Rounded.AddCircle,
                                contentDescription = "Add to playlist",
                                tint = accent,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExport) {
        YtmExportDialog(
            title = col.title,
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

    if (showEditPlaylist) {
        EditPlaylistDialog(
            vm = vm,
            col = col,
            accent = accent,
            onDismiss = { showEditPlaylist = false },
        )
    }
    if (showSortPlaylist) {
        SortPlaylistDialog(
            sorts = col.sorts,
            accent = accent,
            onDismiss = { showSortPlaylist = false },
            onSelect = { sort ->
                showSortPlaylist = false
                vm.sortPlaylist(col.id, sort.actionsJson, sort.name)
            },
        )
    }
    if (showCollaborate) {
        CollaborateDialog(
            vm = vm,
            playlistId = col.id,
            accent = accent,
            onDismiss = { showCollaborate = false },
        )
    }
    if (showDeletePlaylist) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeletePlaylist = false },
            title = { Text("Delete this playlist?") },
            text = { Text("“${col.title}” and its songs' place in it will be deleted from your library. This can't be undone.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showDeletePlaylist = false
                    vm.deletePlaylist(col.id)
                }) {
                    Text("Delete", color = Color(0xFFFF6B6B))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeletePlaylist = false }) {
                    Text("Cancel", color = YtmTokens.TextDim)
                }
            },
        )
    }
}

@Composable
fun EditPlaylistDialog(
    vm: MainViewModel,
    col: uniffi.ytm_android_ffi.FfiCollection,
    accent: Color,
    onDismiss: () -> Unit,
) {
    var name by remember(col.id) { mutableStateOf(col.title) }
    var description by remember(col.id) { mutableStateOf(col.description ?: "") }
    var privacy by remember(col.id) { mutableStateOf<String?>(null) }
    var pendingCover by remember(col.id) { mutableStateOf<ByteArray?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val coverPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jpeg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val bmp = android.graphics.BitmapFactory.decodeStream(input) ?: return@runCatching null
                            val side = minOf(bmp.width, bmp.height)
                            val cropped = android.graphics.Bitmap.createBitmap(
                                bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side,
                            )
                            val scaled = if (side > 1200) {
                                android.graphics.Bitmap.createScaledBitmap(cropped, 1200, 1200, true)
                            } else {
                                cropped
                            }
                            val out = java.io.ByteArrayOutputStream()
                            scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                            out.toByteArray()
                        }
                    }.getOrNull()
                }
                if (jpeg != null) pendingCover = jpeg else vm.showToast("Couldn't read that picture")
            }
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Edit playlist", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
            )
            Text("Privacy", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                for ((value, label) in listOf(null to "Keep current", "PRIVATE" to "Private", "UNLISTED" to "Unlisted", "PUBLIC" to "Public")) {
                    val selected = privacy == value
                    val surface = accentSurface(accent)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) surface.container else Color.White.copy(alpha = 0.08f))
                            .selectable(selected = selected, role = Role.RadioButton) { privacy = value }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) surface.content else YtmTokens.Text)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { coverPicker.launch("image/*") }) {
                    Text(if (pendingCover != null) "Picture chosen ✓" else "Change picture", color = YtmTokens.Text)
                }
                OutlinedButton(onClick = {
                    pendingCover = null
                    vm.removePlaylistCover(col.id)
                }) {
                    Text("Remove picture", color = YtmTokens.Text)
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = YtmTokens.TextDim) }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        vm.editPlaylist(col.id, name.trim(), description, privacy)
                        pendingCover?.let { vm.setPlaylistCover(col.id, it) }
                        onDismiss()
                    },
                    colors = accentButtonColors(accent),
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
fun SortPlaylistDialog(
    sorts: List<uniffi.ytm_android_ffi.FfiPlaylistSort>,
    accent: Color,
    onDismiss: () -> Unit,
    onSelect: (uniffi.ytm_android_ffi.FfiPlaylistSort) -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Sort playlist", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            Text(
                "Picking one saves it to the playlist, as YouTube Music does.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
            for (sort in sorts) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YtmTokens.CardShape)
                        .background(if (sort.on) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                        .clickable { onSelect(sort) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text(sort.name, style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text, modifier = Modifier.weight(1f))
                    if (sort.on) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CollaborateDialog(
    vm: MainViewModel,
    playlistId: String,
    accent: Color,
    onDismiss: () -> Unit,
) {
    var state by remember(playlistId) { mutableStateOf<uniffi.ytm_android_ffi.FfiCollaboration?>(null) }
    var failed by remember(playlistId) { mutableStateOf(false) }
    LaunchedEffect(playlistId) {
        vm.repository.fetchCollaboration(playlistId).fold(
            onSuccess = { state = it },
            onFailure = { failed = true },
        )
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Collaborate", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            val collab = state
            when {
                failed -> Text("Couldn't load collaboration settings.", style = MaterialTheme.typography.bodyMedium, color = YtmTokens.TextDim)
                collab == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = accent)
                    Spacer(Modifier.width(10.dp))
                    Text("Loading…", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Let others add songs", style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                            if (collab.private) {
                                Text("Private playlists can't be collaborative — make it unlisted or public first.", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                            }
                        }
                        androidx.compose.material3.Switch(
                            checked = collab.on,
                            enabled = !collab.private,
                            onCheckedChange = { on ->
                                state = collab.copy(on = on)
                                vm.setCollaboration(playlistId, on = on)
                            },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anyone with the link can add", style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                            Text("Off: only people you invited.", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                        }
                        androidx.compose.material3.Switch(
                            checked = collab.allowNew,
                            enabled = collab.on && !collab.private,
                            onCheckedChange = { allow ->
                                state = collab.copy(allowNew = allow)
                                vm.setCollaboration(playlistId, allow = allow)
                            },
                        )
                    }
                    val inviteLink = collab.inviteLink
                    if (inviteLink != null) {
                        Text(
                            inviteLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = YtmTokens.TextDim,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (collab.collaborators.isNotEmpty()) {
                        Text(
                            "Collaborators: " + collab.collaborators.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = YtmTokens.TextDim,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Close", color = YtmTokens.TextDim) }
            }
        }
    }
}

@Composable
private fun ArtistScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    cardWidth: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val artist = ui.artist
    if (ui.artistLoading && artist == null) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    if (artist == null) return

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = artist.thumbUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(YtmTokens.GlassPanel),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = artist.name, style = MaterialTheme.typography.headlineMedium)
                    val counts = listOfNotNull(
                        artist.subscribers?.let { "${compactCount(it, ui.contentLanguage)} subscribers" },
                        artist.monthlyAudience?.let { "${compactCount(it, ui.contentLanguage)} monthly listeners" },
                    )
                    if (counts.isNotEmpty()) {
                        Text(
                            text = counts.joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (artist.topSongs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { vm.playTracksAndOpenNowPlaying(artist.topSongs, 0) },
                            colors = accentButtonColors(accent),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play top songs")
                        }
                    }
                    if (ui.account.signedIn) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { vm.toggleSubscribe(artist) }) {
                                Icon(
                                    if (artist.subscribed) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                                    null,
                                    tint = YtmTokens.Text,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (artist.subscribed) "Subscribed" else "Subscribe", color = YtmTokens.Text)
                            }
                            var pinned by remember(artist.id) { mutableStateOf<Boolean?>(null) }
                            LaunchedEffect(artist.id) {
                                vm.repository.fetchSpeedDialPinned("artist", artist.id).onSuccess { pinned = it }
                            }
                            IconButton(
                                onClick = {
                                    val nowPinned = pinned != true
                                    vm.setSpeedDial("artist", artist.id, nowPinned)
                                    pinned = nowPinned
                                },
                            ) {
                                Icon(
                                    if (pinned == true) Icons.Rounded.PushPin else Icons.Rounded.PushPin,
                                    contentDescription = if (pinned == true) "Unpin from Speed dial" else "Pin to Speed dial",
                                    tint = if (pinned == true) accent else YtmTokens.TextDim,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (artist.topSongs.isNotEmpty()) {
            item {
                Text(
                    text = "Top songs",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            itemsIndexed(artist.topSongs.take(10)) { idx, track ->
                YtmTrackRow(
                    track = track,
                    isPlayingThis = playback.currentTrack?.id == track.id,
                    accent = accent,
                    onClick = { vm.playTracksAndOpenNowPlaying(artist.topSongs, idx) },
                    onMoreClick = { vm.openTrackMenu(track) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }

        itemsIndexed(artist.shelves) { shelfIdx, shelf ->
            val override = ui.releaseOverrides[shelfIdx]
            val effective = shelf.copy(
                cards = shelf.cards + override?.cards.orEmpty(),
                releaseSource = override?.nextSource ?: shelf.releaseSource,
            )
            ShelfSection(
                shelf = effective,
                playback = playback,
                accent = accent,
                cardWidth = cardWidth,
                onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
                onMoreTrack = vm::openTrackMenu,
                footer = {
                    val source = effective.releaseSource
                    if (source != null) {
                        val loading = ui.releasesLoadingShelf == shelfIdx
                        TextButton(
                            onClick = { vm.loadMoreReleases(artist, shelfIdx, source) },
                            enabled = ui.releasesLoadingShelf < 0,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(if (loading) "Loading…" else "More releases", color = accent)
                        }
                    }
                },
            )
        }

        val about = artist.description?.takeIf { it.isNotBlank() }
        if (about != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(text = "About", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    WikiCreditText(text = about)
                }
            }
        }
    }
}

private enum class SettingsCategory(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    ACCOUNT("account", "Account", "Google account and Premium status", Icons.Rounded.AccountCircle),
    PLAYBACK("playback", "Playback", "Queue, video, ratings, and sound effects", Icons.Rounded.GraphicEq),
    APPEARANCE("appearance", "Appearance", "Accent color, covers, and motion", Icons.Rounded.Palette),
    LYRICS("lyrics", "Lyrics", "Display, timing, translation, and sources", Icons.Rounded.Lyrics),
    LANGUAGE("language", "Language & region", "Song info and voice search", Icons.Rounded.Language),
    CONNECTIONS("connections", "Connections", "ListenBrainz, proxy, and audio sources", Icons.Rounded.Link),
    ADVANCED("advanced", "Advanced", "General, storage, history, and updates", Icons.Rounded.Tune),
    ABOUT("about", "About", "App version and diagnostics", Icons.Rounded.Info),
}

private enum class SettingsPage(val key: String, val title: String, val parentKey: String?) {
    INDEX("index", "Settings", null),
    ACCOUNT("account", "Account", "index"),
    PLAYBACK("playback", "Playback", "index"),
    SOUND_EFFECTS("playback/sound", "Sound & effects", "playback"),
    APPEARANCE("appearance", "Appearance", "index"),
    LYRICS("lyrics", "Lyrics", "index"),
    LYRICS_TIMING("lyrics/timing", "Lyrics timing", "lyrics"),
    LYRICS_SOURCES("lyrics/sources", "Lyrics sources", "lyrics"),
    LANGUAGE("language", "Language & region", "index"),
    CONNECTIONS("connections", "Connections", "index"),
    AUDIO_SOURCES("connections/sources", "Audio sources", "connections"),
    ADVANCED("advanced", "Advanced", "index"),
    ADVANCED_GENERAL("advanced/general", "General", "advanced"),
    ADVANCED_STORAGE("advanced/storage", "Storage & downloads", "advanced"),
    ADVANCED_HISTORY("advanced/history", "Listening history", "advanced"),
    ADVANCED_UPDATES("advanced/updates", "Updates", "advanced"),
    ABOUT("about", "About", "index"),
    ;

    companion object {
        fun fromKey(key: String): SettingsPage = entries.firstOrNull { it.key == key } ?: INDEX
    }
}

private data class SettingsSearchEntry(
    val title: String,
    val category: SettingsCategory,
    val page: SettingsPage,
    val subtitle: String? = null,
    val keywords: String = "",
)

@Composable
private fun SettingsScreenBody(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    bottomPadding: Dp,
    isCarBox: Boolean,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var pageKey by remember { mutableStateOf(SettingsPage.INDEX.key) }
    val page = SettingsPage.fromKey(pageKey)
    val goBack = {
        pageKey = page.parentKey ?: SettingsPage.INDEX.key
    }
    BackHandler(enabled = page != SettingsPage.INDEX || query.isNotEmpty()) {
        if (page != SettingsPage.INDEX) goBack() else query = ""
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (page == SettingsPage.INDEX) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (ui.canGoBack) {
                        IconButton(onClick = { vm.popBack() }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = YtmTokens.Text,
                            )
                        }
                    }
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(start = if (ui.canGoBack) 4.dp else 8.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search settings") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = YtmTokens.TextDim)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = YtmTokens.TextDim)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = goBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = YtmTokens.Text,
                    )
                }
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }

        if (page == SettingsPage.INDEX && query.isNotBlank()) {
            val results = settingsSearchEntries(ui, playback, isCarBox).filter { entry ->
                val haystack = "${entry.title} ${entry.category.title} ${entry.subtitle.orEmpty()} ${entry.keywords}".lowercase()
                query.trim().lowercase().split(Regex("\\s+")).all { token -> haystack.contains(token) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (results.isEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(vertical = 24.dp)) {
                            Text(
                                text = "No settings match \u201C${query.trim()}\u201D",
                                style = MaterialTheme.typography.bodyLarge,
                                color = YtmTokens.TextDim,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { query = "" }) {
                                Text("Clear search", color = accent)
                            }
                        }
                    }
                } else {
                    itemsIndexed(results) { _, entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(YtmTokens.GlassPanel)
                                .border(1.dp, YtmTokens.GlassBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    query = ""
                                    pageKey = entry.page.key
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            Text(
                                text = entry.category.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = YtmTokens.TextFaint,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = YtmTokens.TextDim,
                                )
                            }
                            entry.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YtmTokens.TextDim,
                                )
                            }
                        }
                    }
                }
            }
        } else if (page == SettingsPage.INDEX) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
            ) {
                item {
                    SettingsCard {
                        SettingsCategory.entries.forEachIndexed { idx, category ->
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(YtmTokens.GlassBorder),
                                )
                            }
                            SettingsCategoryRow(category, accent) {
                                pageKey = category.key
                            }
                        }
                    }
                }
            }
        } else {
            when (page) {
                SettingsPage.ACCOUNT -> SettingsAccountPage(vm, ui, accent, bottomPadding, onRequestSignIn)
                SettingsPage.PLAYBACK -> SettingsPlaybackPage(vm, ui, playback, accent, bottomPadding) { pageKey = it.key }
                SettingsPage.SOUND_EFFECTS -> SettingsSoundEffectsPage(vm, ui, accent, bottomPadding)
                SettingsPage.APPEARANCE -> SettingsAppearancePage(vm, ui, accent, bottomPadding, isCarBox)
                SettingsPage.LYRICS -> SettingsLyricsPage(vm, ui, accent, bottomPadding) { pageKey = it.key }
                SettingsPage.LYRICS_TIMING -> SettingsLyricsTimingPage(vm, ui, bottomPadding)
                SettingsPage.LYRICS_SOURCES -> SettingsLyricsSourcesPage(vm, ui, accent, bottomPadding)
                SettingsPage.LANGUAGE -> SettingsLanguagePage(vm, ui, accent, bottomPadding)
                SettingsPage.CONNECTIONS -> SettingsConnectionsPage(vm, ui, accent, bottomPadding) { pageKey = it.key }
                SettingsPage.AUDIO_SOURCES -> SettingsAudioSourcesPage(vm, ui, accent, bottomPadding)
                SettingsPage.ADVANCED -> SettingsAdvancedPage(ui, accent, bottomPadding) { pageKey = it.key }
                SettingsPage.ADVANCED_GENERAL -> SettingsAdvancedGeneralPage(vm, ui, accent, bottomPadding)
                SettingsPage.ADVANCED_STORAGE -> SettingsAdvancedStoragePage(vm, ui, accent, bottomPadding)
                SettingsPage.ADVANCED_HISTORY -> SettingsAdvancedHistoryPage(vm, ui, accent, bottomPadding)
                SettingsPage.ADVANCED_UPDATES -> SettingsAdvancedUpdatesPage(vm, ui, accent, bottomPadding)
                SettingsPage.ABOUT -> SettingsAboutPage(ui, bottomPadding)
                SettingsPage.INDEX -> Unit
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    category: SettingsCategory,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = category.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = category.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = YtmTokens.TextDim,
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    accent: Color,
    value: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
            }
        }
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 110.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = YtmTokens.TextDim,
        )
    }
}

@Composable
private fun SettingsPageScroll(
    bottomPadding: Dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun DestructiveConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1622),
        titleContentColor = YtmTokens.Text,
        textContentColor = YtmTokens.TextDim,
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmLabel, color = Color(0xFFFF6B6B), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = YtmTokens.TextDim)
            }
        },
    )
}

@Composable
private fun SettingsAccountPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
    onRequestSignIn: () -> Unit,
) {
    var confirmSignOut by remember { mutableStateOf(false) }
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "Google account", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            if (ui.account.signedIn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = ui.account.name, style = MaterialTheme.typography.bodyLarge)
                        Text(text = "Signed in with Google", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { confirmSignOut = true }) {
                        Text("Sign out", color = Color(0xFFFF6B6B))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "My account has YouTube Music Premium",
                    subtitle = "Use the built-in signed-in player if your membership isn't recognized automatically",
                    checked = ui.premiumOverride,
                    accent = accent,
                    onCheckedChange = vm::setPremiumOverride,
                )
            } else {
                Text(
                    text = "Sign in to access your feed, playlists, and library. Sign-in opens Google's own page and your cookie is stored encrypted on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onRequestSignIn,
                    colors = accentButtonColors(accent),
                ) {
                    Text("Sign in with Google")
                }
            }
        }
    }
    if (confirmSignOut) {
        DestructiveConfirmDialog(
            title = "Sign out?",
            message = "You'll need to sign in with Google again to see your feed, playlists, and library on this device.",
            confirmLabel = "Sign out",
            onConfirm = {
                confirmSignOut = false
                vm.signOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}

@Composable
private fun SettingsPlaybackPage(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    bottomPadding: Dp,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "Queue & playback", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            SettingsToggleRow(
                title = "Autoplay",
                checked = ui.autoplay,
                accent = accent,
                onCheckedChange = vm::setAutoplay,
            )
            SettingsToggleRow(
                title = "Smart shuffle",
                checked = ui.smartShuffle,
                accent = accent,
                onCheckedChange = vm::setSmartShuffle,
            )
            SettingsToggleRow(
                title = "Resume playback when the app opens",
                checked = ui.resumeOnOpen,
                accent = accent,
                onCheckedChange = vm::setResumeOnOpen,
            )
            SettingsToggleRow(
                title = "Pick up the queue from other devices",
                checked = ui.pickUpQueue,
                accent = accent,
                onCheckedChange = vm::setPickUpQueue,
            )
            SettingsToggleRow(
                title = "Fade when pausing",
                checked = ui.fadeWhenPausing,
                accent = accent,
                onCheckedChange = vm::setFadeWhenPausing,
            )
            SettingsToggleRow(
                title = "Keep the screen on while music plays",
                checked = ui.keepScreenOn,
                accent = accent,
                onCheckedChange = vm::setKeepScreenOn,
            )
            SettingsToggleRow(
                title = "Hide explicit songs",
                checked = ui.hideExplicit,
                accent = accent,
                onCheckedChange = vm::setHideExplicit,
            )
            SettingsToggleRow(
                title = "Show podcasts",
                checked = ui.showPodcasts,
                accent = accent,
                onCheckedChange = vm::setShowPodcasts,
            )
            SettingsToggleRow(
                title = "Show comments",
                checked = ui.showComments,
                accent = accent,
                onCheckedChange = vm::setShowComments,
            )
            SettingsToggleRow(
                title = "Restricted Mode",
                checked = ui.restrictedMode,
                accent = accent,
                onCheckedChange = vm::setRestrictedMode,
            )
            if (ui.hiddenSongs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hidden songs (${ui.hiddenSongs.size})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = YtmTokens.Text,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = vm::unhideAllSongs) {
                        Text("Unhide all", color = accent)
                    }
                }
            }
        }

        SettingsCard {
            SettingsNavRow(
                title = "Sound & effects",
                subtitle = "Volume normalization, equalizer, speed, pitch, transpose, and reverb",
                accent = accent,
                icon = Icons.Rounded.GraphicEq,
                onClick = { onOpenPage(SettingsPage.SOUND_EFFECTS) },
            )
        }

        SettingsCard {
            Text(text = "Song ratings", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            SettingsToggleRow(
                title = "Dislike button in the player",
                checked = ui.showDislikeButton,
                accent = accent,
                onCheckedChange = vm::setShowDislikeButton,
            )
            SettingsToggleRow(
                title = "Rating icons in song lists",
                checked = ui.ratingIconsInLists,
                accent = accent,
                onCheckedChange = vm::setRatingIconsInLists,
            )
            SettingsToggleRow(
                title = "Dim disliked songs",
                checked = ui.dimDisliked,
                accent = accent,
                onCheckedChange = vm::setDimDisliked,
            )
            SettingsToggleRow(
                title = "Dislike skips to the next track",
                checked = ui.skipDisliked,
                accent = accent,
                onCheckedChange = vm::setSkipDisliked,
            )
            SettingsToggleRow(
                title = "Hold to remove like",
                checked = ui.holdToRemoveLike,
                accent = accent,
                onCheckedChange = vm::setHoldToRemoveLike,
            )
        }

        SettingsCard {
            Text(text = "Video", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            SettingsToggleRow(
                title = "Play songs, not music videos",
                checked = ui.songsNotVideos,
                accent = accent,
                onCheckedChange = vm::setSongsNotVideos,
            )
            SettingsToggleRow(
                title = "Show music videos",
                checked = ui.showMusicVideos,
                accent = accent,
                onCheckedChange = vm::setShowMusicVideos,
            )
            SettingsToggleRow(
                title = "Hide videos in search",
                checked = ui.hideVideosInSearch,
                accent = accent,
                onCheckedChange = vm::setHideVideosInSearch,
            )
            SettingsToggleRow(
                title = "Skip non-music parts",
                checked = ui.skipNonMusic,
                accent = accent,
                onCheckedChange = vm::setSkipNonMusic,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Video quality", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
            Spacer(modifier = Modifier.height(6.dp))
            val presets = listOf(
                0 to "Auto (1080p)",
                2160 to "2160p (4K)",
                1440 to "1440p",
                1080 to "1080p",
                720 to "720p",
                480 to "480p",
                360 to "360p",
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.selectableGroup(),
            ) {
                items(presets) { (h, label) ->
                    val selected = playback.preferredVideoQuality == h
                    val surface = accentSurface(accent)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) surface.container else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (selected) surface.container else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                            .selectable(selected = selected, role = Role.RadioButton) { vm.setVideoQuality(h) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (selected) surface.content else YtmTokens.Text,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSoundEffectsPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    var confirmForgetAll by remember { mutableStateOf(false) }
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "Volume & equalizer", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            SongInfoPickerRow(
                title = "Volume normalization",
                currentLabel = when (ui.normalization) {
                    "loud" -> "Loud"
                    "quiet" -> "Quiet"
                    "off" -> "Off"
                    else -> "Normal"
                },
                options = listOf("off" to "Off", "normal" to "Normal", "loud" to "Loud", "quiet" to "Quiet"),
                selectedCode = ui.normalization,
                accent = accent,
                onSelect = { code -> vm.setNormalization(code ?: "normal") },
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Equalizer",
                checked = ui.eqEnabled,
                accent = accent,
                onCheckedChange = vm::setEqEnabled,
            )
            if (ui.eqEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                SongInfoPickerRow(
                    title = "EQ preset",
                    currentLabel = com.ytmrs.android.media.SoundPresets.labelFor(ui.eqPreset),
                    options = com.ytmrs.android.media.SoundPresets.PRESETS.map { it.first to it.second },
                    selectedCode = ui.eqPreset,
                    accent = accent,
                    onSelect = { code -> vm.setEqPreset(code ?: "flat") },
                )
            }
        }

        SettingsCard {
            Text(text = "Speed and effects", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Lyrics stay in time.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.selectableGroup(),
            ) {
                items(listOf(50, 75, 90, 100, 110, 125, 150, 175, 200)) { pct ->
                    val selected = ui.speedPercent == pct
                    val surface = accentSurface(accent)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) surface.container else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (selected) surface.container else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                            .selectable(selected = selected, role = Role.RadioButton) { vm.setSpeedPercent(pct) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "${pct / 100.0}×",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (selected) surface.content else YtmTokens.Text,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Keep the pitch",
                checked = ui.keepPitch,
                accent = accent,
                onCheckedChange = vm::setKeepPitch,
            )
            SettingsStepperRow(
                title = "Transpose",
                valueLabel = "${ui.transposeSemitones} st",
                onMinus = { vm.setTransposeSemitones(ui.transposeSemitones - 1) },
                onPlus = { vm.setTransposeSemitones(ui.transposeSemitones + 1) },
            )
            SongInfoPickerRow(
                title = "Reverb",
                currentLabel = com.ytmrs.android.media.SoundPresets.REVERB_PRESETS.firstOrNull { it.first == ui.reverbPreset }?.second ?: "Off",
                options = com.ytmrs.android.media.SoundPresets.REVERB_PRESETS,
                selectedCode = ui.reverbPreset,
                accent = accent,
                onSelect = { code -> vm.setReverbPreset(code ?: "off") },
            )
        }

        if (ui.rememberedSongSounds.isNotEmpty()) {
            SettingsCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Remembered songs (${ui.rememberedSongSounds.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = YtmTokens.TextDim,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { confirmForgetAll = true }) {
                        Text("Forget all", color = Color(0xFFFF6B6B))
                    }
                }
                ui.rememberedSongSounds.forEach { (id, ov) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ov.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = YtmTokens.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (ov.artists.isNotBlank()) {
                                Text(
                                    text = ov.artists,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YtmTokens.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(onClick = { vm.forgetSongSound(id) }) {
                            Text("Forget", color = YtmTokens.TextDim)
                        }
                    }
                }
            }
        }
    }
    if (confirmForgetAll) {
        DestructiveConfirmDialog(
            title = "Forget remembered songs?",
            message = "This clears the saved speed, pitch, equalizer, and reverb settings for ${ui.rememberedSongSounds.size} songs.",
            confirmLabel = "Forget all",
            onConfirm = {
                confirmForgetAll = false
                vm.forgetAllSongSounds()
            },
            onDismiss = { confirmForgetAll = false },
        )
    }
}

@Composable
private fun SettingsAppearancePage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
    isCarBox: Boolean,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "Theme & motion", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            SongInfoPickerRow(
                title = "Accent color",
                currentLabel = com.ytmrs.android.ui.theme.ACCENT_LABELS[ui.accentOverride] ?: "Cover art",
                options = listOf("cover" to "Cover art") + com.ytmrs.android.ui.theme.ACCENT_CHOICES.map { it.first to (com.ytmrs.android.ui.theme.ACCENT_LABELS[it.first] ?: it.first) },
                selectedCode = ui.accentOverride,
                accent = accent,
                onSelect = { code -> vm.setAccentOverride(code ?: "cover") },
            )
            SongInfoPickerRow(
                title = "App font",
                currentLabel = LyricsFontChoices.firstOrNull { it.first == ui.appFont }?.second ?: "Inter",
                options = LyricsFontChoices.map { it.first to it.second },
                selectedCode = ui.appFont,
                accent = accent,
                onSelect = { code -> vm.setAppFont(code ?: "inter") },
            )
            SongInfoPickerRow(
                title = "Now playing cover",
                currentLabel = com.ytmrs.android.ui.theme.NowPlayingCoverChoices.firstOrNull { it.first == ui.nowPlayingCover }?.second ?: "Spinning record",
                options = com.ytmrs.android.ui.theme.NowPlayingCoverChoices,
                selectedCode = ui.nowPlayingCover,
                accent = accent,
                onSelect = { code -> vm.setNowPlayingCover(code ?: "record") },
            )
            if (ui.nowPlayingCover == "record") {
                SongInfoPickerRow(
                    title = "Spinning speed",
                    currentLabel = SpinningSpeedChoices.firstOrNull { it.first == ui.spinningSpeedSecs }?.second ?: "60s per turn",
                    options = SpinningSpeedChoices.map { it.first.toString() to it.second },
                    selectedCode = ui.spinningSpeedSecs.toString(),
                    accent = accent,
                    onSelect = { code -> vm.setSpinningSpeedSecs(code?.toIntOrNull() ?: 60) },
                )
            }
            SettingsToggleRow(
                title = "Ambient light",
                checked = ui.ambientLight,
                accent = accent,
                onCheckedChange = vm::setAmbientLight,
            )
            SettingsToggleRow(
                title = "Animated covers",
                subtitle = "Apple Music clips; sends song title and artist there",
                checked = ui.animatedCovers,
                accent = accent,
                onCheckedChange = vm::setAnimatedCovers,
            )
            SettingsToggleRow(
                title = "Reduce background motion",
                checked = ui.reduceMotion,
                accent = accent,
                onCheckedChange = vm::setReduceMotion,
            )
            if (isCarBox) {
                SettingsToggleRow(
                    title = "Car high-contrast glass",
                    checked = ui.highContrastCarMode,
                    accent = accent,
                    onCheckedChange = vm::setHighContrastCarMode,
                )
            }
        }
    }
}

@Composable
private fun SettingsLyricsPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
    onOpenPage: (SettingsPage) -> Unit,
) {
    val enabledSources = LYRICS_PROVIDERS.count { it.first !in ui.lyricsDisabledProviders }
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            SettingsNavRow(
                title = "Lyrics timing",
                subtitle = "Timing offset and trims for synced lyrics",
                accent = accent,
                value = offsetLabel(ui.lyricsOffsetMs),
                icon = Icons.Rounded.History,
                onClick = { onOpenPage(SettingsPage.LYRICS_TIMING) },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(YtmTokens.GlassBorder),
            )
            SettingsNavRow(
                title = "Lyrics sources",
                subtitle = "Tried in order; $enabledSources of ${LYRICS_PROVIDERS.size} enabled",
                accent = accent,
                icon = Icons.Rounded.Lyrics,
                onClick = { onOpenPage(SettingsPage.LYRICS_SOURCES) },
            )
        }

        SettingsCard {
            Text(text = "Display", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            SongInfoPickerRow(
                title = "Lyrics font",
                currentLabel = LyricsFontChoices.firstOrNull { it.first == ui.lyricsFont }?.second ?: "Inter",
                options = LyricsFontChoices.map { it.first to it.second },
                selectedCode = ui.lyricsFont,
                accent = accent,
                onSelect = { code -> vm.setLyricsFont(code ?: "inter") },
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Romanization",
                checked = ui.lyricsRomanization,
                accent = accent,
                onCheckedChange = vm::setLyricsRomanization,
            )
            SettingsToggleRow(
                title = "Romanized lines only",
                checked = ui.lyricsRomanizedOnly,
                accent = accent,
                onCheckedChange = vm::setLyricsRomanizedOnly,
            )
            SettingsToggleRow(
                title = "Translation",
                checked = ui.lyricsTranslation,
                accent = accent,
                onCheckedChange = vm::setLyricsTranslation,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SongInfoPickerRow(
                title = "Translate into",
                currentLabel = ui.contentLanguageOptions.firstOrNull { it.code == ui.lyricsTargetLanguage }?.label ?: ui.lyricsTargetLanguage,
                options = ui.contentLanguageOptions.map { it.code to it.label },
                selectedCode = ui.lyricsTargetLanguage,
                accent = accent,
                onSelect = { code -> if (code != null) vm.setLyricsTargetLanguage(code) },
            )
            if (ui.contentLanguageOptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                SongInfoPickerRow(
                    title = "Fallback translation language",
                    subtitle = "Used when the song's lyrics are already in the main translation language.",
                    currentLabel = ui.lyricsFallbackLanguage?.let { code ->
                        ui.contentLanguageOptions.firstOrNull { it.code == code }?.label ?: code
                    } ?: "None",
                    options = listOf(null to "None") + ui.contentLanguageOptions.map { it.code to it.label },
                    selectedCode = ui.lyricsFallbackLanguage,
                    accent = accent,
                    onSelect = { code -> vm.setLyricsFallbackLanguage(code) },
                )
            }
            if (ui.contentLanguageOptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Skip translation for", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
                Text(
                    "Languages you understand won't be translated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                )
                Spacer(modifier = Modifier.height(6.dp))
                val langOptions = remember(ui.contentLanguageOptions) {
                    ui.contentLanguageOptions.distinctBy {
                        com.ytmrs.android.auth.SessionStore.normalizeLangBase(it.code) ?: it.code
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.selectableGroup(),
                ) {
                    items(langOptions, key = { it.code }) { opt ->
                        val base = com.ytmrs.android.auth.SessionStore.normalizeLangBase(opt.code)
                        val selected = base != null && base in ui.lyricsSkipLanguages
                        val surface = accentSurface(accent)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) surface.container else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (selected) surface.container else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                                .selectable(selected = selected, role = Role.Checkbox) { vm.toggleLyricsSkipLanguage(opt.code) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) surface.content else YtmTokens.Text,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "NetEase lyrics",
                checked = ui.neteaseLyrics,
                accent = accent,
                onCheckedChange = vm::setNetEaseLyrics,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsStepperRow(
                title = "Text size",
                valueLabel = "${ui.lyricsTextSizePercent}%",
                onMinus = { vm.setLyricsTextSizePercent(ui.lyricsTextSizePercent - 10) },
                onPlus = { vm.setLyricsTextSizePercent(ui.lyricsTextSizePercent + 10) },
            )
            SongInfoPickerRow(
                title = "Line weight",
                currentLabel = when (ui.lyricsLineWeight) {
                    "light" -> "Light"; "regular" -> "Regular"; "medium" -> "Medium"
                    "semibold" -> "Semibold"; "bold" -> "Bold"; "extra-bold" -> "Extra bold"
                    else -> "App default"
                },
                options = listOf(
                    "theme" to "App default", "light" to "Light", "regular" to "Regular",
                    "medium" to "Medium", "semibold" to "Semibold", "bold" to "Bold", "extra-bold" to "Extra bold",
                ),
                selectedCode = ui.lyricsLineWeight,
                accent = accent,
                onSelect = { code -> vm.setLyricsLineWeight(code ?: "theme") },
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsStepperRow(
                title = "Translation size",
                valueLabel = "${ui.lyricsTranslationSizePercent}%",
                onMinus = { vm.setLyricsTranslationSizePercent(ui.lyricsTranslationSizePercent - 10) },
                onPlus = { vm.setLyricsTranslationSizePercent(ui.lyricsTranslationSizePercent + 10) },
            )
        }
    }
}

@Composable
private fun SettingsLyricsTimingPage(
    vm: MainViewModel,
    ui: UiState,
    bottomPadding: Dp,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(
                "Positive shows lyrics later.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SettingsStepperRow(
                title = "Timing offset",
                valueLabel = offsetLabel(ui.lyricsOffsetMs),
                onMinus = { vm.setLyricsOffsets(ui.lyricsOffsetMs - 100, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs) },
                onPlus = { vm.setLyricsOffsets(ui.lyricsOffsetMs + 100, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs) },
            )
            SettingsStepperRow(
                title = "Word-synced trim",
                valueLabel = offsetLabel(ui.lyricsWordTrimMs),
                onMinus = { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs - 100, ui.lyricsLineTrimMs) },
                onPlus = { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs + 100, ui.lyricsLineTrimMs) },
            )
            SettingsStepperRow(
                title = "Line-synced trim",
                valueLabel = offsetLabel(ui.lyricsLineTrimMs),
                onMinus = { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs - 100) },
                onPlus = { vm.setLyricsOffsets(ui.lyricsOffsetMs, ui.lyricsWordTrimMs, ui.lyricsLineTrimMs + 100) },
            )
        }
    }
}

@Composable
private fun SettingsLyricsSourcesPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(
                "Tried in this order; off skips a source.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
            if (ui.lyricsProxyUnavailable) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Better Lyrics, BiniLyrics, QQ Music (Portato) and KuGou (Legato) need a lyrics proxy key. The other sources work here too.",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            for ((key, label) in LYRICS_PROVIDERS) {
                SettingsToggleRow(
                    title = label,
                    checked = key !in ui.lyricsDisabledProviders,
                    accent = accent,
                    onCheckedChange = { on -> vm.setLyricsProviderEnabled(key, on) },
                )
            }
        }
    }
}

@Composable
private fun SettingsLanguagePage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = stringResource(R.string.song_info_title), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            val languageLabel = ui.contentLanguageOptions.firstOrNull { it.code == ui.contentLanguage }?.label
                ?: ui.contentLanguage
            val countryLabel = ui.contentCountryOptions.firstOrNull { it.code == ui.contentCountry }?.label
                ?: ui.contentCountry
            val autoText = stringResource(R.string.song_info_auto)
            val autoLanguageLabel = if (ui.contentLocaleAuto) "$autoText — $languageLabel" else autoText
            val autoCountryLabel = if (ui.contentLocaleAuto) "$autoText — $countryLabel" else autoText
            SongInfoPickerRow(
                title = stringResource(R.string.song_info_language_title),
                currentLabel = languageLabel,
                options = listOf(null to autoLanguageLabel) +
                    ui.contentLanguageOptions.map { it.code to it.label },
                selectedCode = if (ui.contentLocaleAuto) null else ui.contentLanguage,
                accent = accent,
                onSelect = { code ->
                    if (code == null) vm.useAutoContentLocale() else vm.setContentLanguage(code)
                },
            )
            Spacer(modifier = Modifier.height(14.dp))
            SongInfoPickerRow(
                title = stringResource(R.string.song_info_country_title),
                currentLabel = countryLabel,
                options = listOf(null to autoCountryLabel) +
                    ui.contentCountryOptions.map { it.code to it.label },
                selectedCode = if (ui.contentLocaleAuto) null else ui.contentCountry,
                accent = accent,
                onSelect = { code ->
                    if (code == null) vm.useAutoContentLocale() else vm.setContentCountry(code)
                },
            )
        }

        SettingsCard {
            Text(
                text = stringResource(R.string.voice_search_language_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        R.string.voice_search_language_subtitle_auto
                    } else {
                        R.string.voice_search_language_subtitle_legacy
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            val autoLabel = stringResource(R.string.voice_search_language_auto)
            val options = remember(autoLabel) {
                listOf(VoiceLanguageOption(null, autoLabel)) + VOICE_LANGUAGE_PRESETS
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.selectableGroup(),
            ) {
                items(options) { option ->
                    val selected = ui.voiceSearchLanguage == option.tag
                    val surface = accentSurface(accent)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) surface.container else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (selected) surface.container else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                            .selectable(selected = selected, role = Role.RadioButton) { vm.setVoiceSearchLanguage(option.tag) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (selected) surface.content else YtmTokens.Text,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                        )
                    }
                }
            }
        }

        SettingsCard {
            SettingsToggleRow(
                title = stringResource(R.string.voice_search_on_device_title),
                subtitle = stringResource(
                    if (ui.systemVoiceSearchAvailable) R.string.voice_search_on_device_subtitle
                    else R.string.voice_search_on_device_required,
                ),
                checked = ui.onDeviceVoiceSearch || !ui.systemVoiceSearchAvailable,
                accent = accent,
                enabled = ui.systemVoiceSearchAvailable,
                onCheckedChange = vm::setOnDeviceVoiceSearch,
            )
            if (ui.voiceModelsBytes > 0) {
                var confirmDelete by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.voice_search_models_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.voice_search_models_size,
                                Formatter.formatShortFileSize(LocalContext.current, ui.voiceModelsBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = YtmTokens.TextFaint,
                        )
                    }
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(stringResource(R.string.voice_search_models_delete), color = accent)
                    }
                }
                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = { Text(stringResource(R.string.voice_search_models_delete_title)) },
                        text = { Text(stringResource(R.string.voice_search_models_delete_message)) },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmDelete = false
                                vm.deleteVoiceModels()
                            }) {
                                Text(stringResource(R.string.voice_search_models_delete))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDelete = false }) {
                                Text(stringResource(R.string.voice_search_cancel))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsConnectionsPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "ListenBrainz", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            var lbToken by remember(ui.listenBrainzToken) { mutableStateOf(ui.listenBrainzToken) }
            Text(
                text = "Send what you play to your profile. Paste your user token from listenbrainz.org.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = lbToken,
                    onValueChange = { lbToken = it },
                    label = { Text("User token") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        vm.setListenBrainzToken(lbToken.trim())
                        vm.showToast(if (lbToken.isBlank()) "ListenBrainz disconnected" else "ListenBrainz connected")
                    },
                    colors = accentButtonColors(accent),
                ) {
                    Text(if (lbToken.isBlank()) "Disconnect" else "Connect")
                }
            }
        }

        SettingsCard {
            Text(text = "Proxy", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            SongInfoPickerRow(
                title = "Proxy",
                subtitle = "Applies on restart",
                currentLabel = when (ui.proxyMode) {
                    "system" -> "System"
                    "custom" -> "Custom"
                    else -> "Off"
                },
                options = listOf("off" to "Off", "system" to "System", "custom" to "Custom"),
                selectedCode = ui.proxyMode,
                accent = accent,
                onSelect = { code -> vm.setProxy(code ?: "off", ui.proxyUrl) },
            )
            if (ui.proxyMode == "custom") {
                Spacer(modifier = Modifier.height(8.dp))
                var proxyText by remember(ui.proxyUrl) { mutableStateOf(ui.proxyUrl) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = proxyText,
                        onValueChange = { proxyText = it },
                        label = { Text("Proxy address (http://host:port)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { vm.setProxy("custom", proxyText.trim()) },
                        colors = accentButtonColors(accent),
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        SettingsCard {
            SettingsNavRow(
                title = "Audio sources",
                subtitle = if (ui.audioSources.isEmpty()) {
                    "Optional add-on servers checked before YouTube Music"
                } else {
                    "${ui.audioSources.size} added; checked before YouTube Music"
                },
                accent = accent,
                icon = Icons.Rounded.GraphicEq,
                onClick = { onOpenPage(SettingsPage.AUDIO_SOURCES) },
            )
        }
    }
}

@Composable
private fun SettingsAudioSourcesPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(
                text = "Optional add-on servers checked before YouTube Music. The app comes with none.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (ui.audioSources.isEmpty()) {
                Text(
                    text = "No audio sources added yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                )
            }
            ui.audioSources.forEachIndexed { idx, src ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = src.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = YtmTokens.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = src.host,
                                style = MaterialTheme.typography.bodySmall,
                                color = YtmTokens.TextDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (idx > 0) {
                            IconButton(onClick = { vm.moveAudioSource(idx, -1) }) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = YtmTokens.TextDim)
                            }
                        }
                        if (idx < ui.audioSources.lastIndex) {
                            IconButton(onClick = { vm.moveAudioSource(idx, 1) }) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = YtmTokens.TextDim)
                            }
                        }
                        IconButton(onClick = { vm.removeAudioSource(idx) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove source", tint = YtmTokens.TextDim)
                        }
                        Switch(
                            checked = src.enabled,
                            onCheckedChange = { vm.toggleAudioSourceEnabled(idx) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = accentContentColor(accent),
                                checkedTrackColor = accentSurface(accent).container,
                            ),
                        )
                    }
                    if (src.allowDownloads && ui.downloadFromSources) {
                        Text(
                            text = "Allows offline downloads",
                            style = MaterialTheme.typography.labelSmall,
                            color = YtmTokens.TextFaint,
                        )
                    }
                }
            }
            var newSourceUrl by remember { mutableStateOf("") }
            var sourceError by remember { mutableStateOf<String?>(null) }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newSourceUrl,
                    onValueChange = {
                        newSourceUrl = it
                        sourceError = null
                    },
                    placeholder = { Text("https://source.example") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = !ui.addingAudioSource && newSourceUrl.isNotBlank(),
                    onClick = {
                        vm.addAudioSource(newSourceUrl) { res ->
                            res.fold(
                                onSuccess = {
                                    newSourceUrl = ""
                                    sourceError = null
                                },
                                onFailure = { err ->
                                    sourceError = err.localizedMessage ?: "Couldn't add source"
                                },
                            )
                        }
                    },
                    colors = accentButtonColors(accent),
                ) {
                    Text(if (ui.addingAudioSource) "Adding…" else "Add")
                }
            }
            sourceError?.let { err ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(err, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF6B6B))
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Download from sources",
                checked = ui.downloadFromSources,
                accent = accent,
                onCheckedChange = vm::setDownloadFromSources,
            )
            Text(
                text = "DASH streams are played only and skipped when saving offline.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
        }
    }
}

@Composable
private fun SettingsAdvancedPage(
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
    onOpenPage: (SettingsPage) -> Unit,
) {
    val playsLabel = if (ui.historySummary.countedPlays == 1) "1 play" else "${ui.historySummary.countedPlays} plays"
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            SettingsNavRow(
                title = "General",
                subtitle = "Open on, copy links, and hidden Home sections",
                accent = accent,
                icon = Icons.Rounded.Tune,
                onClick = { onOpenPage(SettingsPage.ADVANCED_GENERAL) },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(YtmTokens.GlassBorder),
            )
            SettingsNavRow(
                title = "Storage & downloads",
                subtitle = "Cache and downloading on mobile data",
                accent = accent,
                icon = Icons.Rounded.Storage,
                onClick = { onOpenPage(SettingsPage.ADVANCED_STORAGE) },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(YtmTokens.GlassBorder),
            )
            SettingsNavRow(
                title = "Listening history",
                subtitle = "Local plays, export, and clearing",
                accent = accent,
                value = playsLabel,
                icon = Icons.Rounded.History,
                onClick = { onOpenPage(SettingsPage.ADVANCED_HISTORY) },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(YtmTokens.GlassBorder),
            )
            SettingsNavRow(
                title = "Updates",
                subtitle = "App version, update checks, and install",
                accent = accent,
                value = ui.appVersion.takeIf { it.isNotBlank() },
                icon = Icons.Rounded.Refresh,
                onClick = { onOpenPage(SettingsPage.ADVANCED_UPDATES) },
            )
        }
    }
}

@Composable
private fun SettingsAdvancedGeneralPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            SongInfoPickerRow(
                title = "Open on",
                currentLabel = when (ui.startPage) {
                    "library" -> "Library"
                    "search" -> "Search"
                    "explore" -> "Explore"
                    else -> "Home"
                },
                options = listOf("home" to "Home", "library" to "Library", "search" to "Search", "explore" to "Explore"),
                selectedCode = ui.startPage,
                accent = accent,
                onSelect = { code -> vm.setStartPage(code ?: "home") },
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Copy as YouTube links",
                checked = ui.youtubeLinks,
                accent = accent,
                onCheckedChange = vm::setYoutubeLinks,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Hidden on Home", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
            if (ui.hiddenHomeSections.isEmpty()) {
                Text(
                    "Nothing is hidden. To hide a section on Home, use its hide button.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextFaint,
                )
            } else {
                for (title in ui.hiddenHomeSections.sorted()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TextButton(onClick = { vm.showHomeSection(title) }) {
                            Text("Show", color = accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAdvancedStoragePage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    val settingsContext = LocalContext.current
    var cacheSizeLabel by remember { mutableStateOf("Measuring…") }
    var clearing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        cacheSizeLabel = withContext(Dispatchers.IO) {
            val total = listOfNotNull(
                settingsContext.cacheDir,
                java.io.File(settingsContext.filesDir, "lyrics_cache"),
                java.io.File(settingsContext.filesDir, "translations"),
            ).sumOf { dir ->
                dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
            formatCacheSize(total)
        }
    }
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "Cache", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Lyrics, translations, and image caches. Downloaded songs are kept.",
                style = MaterialTheme.typography.bodyMedium,
                color = YtmTokens.TextDim,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = cacheSizeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = YtmTokens.TextFaint,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = !clearing,
                    onClick = {
                        clearing = true
                        val scope = settingsContext
                        // Fire and forget on IO; the label refreshes after.
                        Thread {
                            listOfNotNull(
                                java.io.File(scope.filesDir, "lyrics_cache"),
                                java.io.File(scope.filesDir, "translations"),
                            ).forEach { dir ->
                                dir.listFiles()?.forEach { it.delete() }
                            }
                            runCatching {
                                val loader = coil.Coil.imageLoader(scope)
                                loader.memoryCache?.clear()
                                loader.diskCache?.clear()
                            }
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                clearing = false
                                cacheSizeLabel = "Cleared"
                            }
                        }.start()
                    },
                    colors = accentButtonColors(accent),
                ) {
                    Text(if (clearing) "Clearing…" else "Clear cache")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Download on mobile data",
                checked = ui.downloadsOnMobileData,
                accent = accent,
                onCheckedChange = vm::setDownloadsOnMobileData,
            )
        }
    }
}

@Composable
private fun SettingsAdvancedHistoryPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    var confirmClearHistory by remember { mutableStateOf(false) }
    val historyContext = LocalContext.current
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(
                text = "Kept locally on this device only (SQLite), never uploaded.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextFaint,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsToggleRow(
                title = "Keep listening history",
                checked = ui.keepListeningHistory,
                accent = accent,
                onCheckedChange = vm::setKeepListeningHistory,
            )
            val summary = ui.historySummary
            val playsLabel = if (summary.countedPlays == 1) "1 play" else "${summary.countedPlays} plays"
            val songsLabel = if (summary.uniqueSongs == 1) "1 song" else "${summary.uniqueSongs} songs"
            Text(
                text = "$playsLabel · ${ListeningHistoryStore.formatListeningDuration(summary.totalHeardMs)} · $songsLabel",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = {
                vm.exportListeningHistory { res ->
                    res.fold(
                        onSuccess = { (count, jsonl) ->
                            if (count == 0) {
                                vm.showToast("No listening history to export")
                            } else {
                                shareTextExport(
                                    context = historyContext,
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
            }) {
                Text("Export JSONL", color = YtmTokens.Text)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(YtmTokens.GlassBorder),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Danger zone", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = { confirmClearHistory = true }) {
                Text("Clear history", color = Color(0xFFFF6B6B))
            }
        }
    }
    if (confirmClearHistory) {
        DestructiveConfirmDialog(
            title = "Clear listening history?",
            message = "This deletes all locally stored listening history on this device. This can't be undone.",
            confirmLabel = "Clear history",
            onConfirm = {
                confirmClearHistory = false
                vm.clearListeningHistory()
            },
            onDismiss = { confirmClearHistory = false },
        )
    }
}

@Composable
private fun SettingsAdvancedUpdatesPage(
    vm: MainViewModel,
    ui: UiState,
    accent: Color,
    bottomPadding: Dp,
) {
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            Text(text = "App updates", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = updateStatusText(ui.updateState, ui.appVersion),
                style = MaterialTheme.typography.bodyMedium,
                color = YtmTokens.TextDim,
            )
            val downloading = ui.updateState as? UpdateState.Downloading
            if (downloading != null) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { downloading.percent / 100f },
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                )
            }
            val notes = ui.updateNotes
            val notesVersion = updateNotesVersion(ui.updateState, ui.appVersion)
            if (!notes.isNullOrBlank() && notesVersion != ui.appVersion) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "What's new in $notesVersion", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            when (ui.updateState) {
                is UpdateState.Ready, is UpdateState.NeedsPermission -> Button(
                    onClick = vm::installUpdate,
                    colors = accentButtonColors(accent),
                ) {
                    Text("Install update")
                }
                is UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> {}
                else -> OutlinedButton(onClick = vm::checkForUpdate) {
                    Text("Check for updates", color = YtmTokens.Text)
                }
            }
            SettingsToggleRow(
                title = "Check for updates automatically",
                subtitle = "Checks GitHub shortly after launch and every six hours",
                checked = ui.autoUpdate,
                accent = accent,
                onCheckedChange = vm::setAutoUpdate,
            )
        }
    }
}

@Composable
private fun SettingsAboutPage(
    ui: UiState,
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val debuggable = remember {
        (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    var showDiagnostics by remember { mutableStateOf(false) }
    SettingsPageScroll(bottomPadding) {
        SettingsCard {
            val info = ui.coreInfo
            Text(text = "ytm-rs for Android", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "App version ${ui.appVersion.ifBlank { "unknown" }}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (info != null) {
                Text(
                    text = "Core v${info.coreVersion} (${info.targetArch})",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Unofficial client for YouTube Music. Not affiliated with YouTube or Google.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
            if (debuggable) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = { showDiagnostics = !showDiagnostics },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(if (showDiagnostics) "Hide diagnostics" else "Show diagnostics", color = YtmTokens.TextDim)
                }
                if (showDiagnostics && info != null) {
                    Text(
                        text = "Tokio: ${info.tokioReady} • Rustls: ${info.rustlsReady}",
                        style = MaterialTheme.typography.bodySmall,
                        color = YtmTokens.TextFaint,
                    )
                }
            }
        }
    }
}

private fun settingsSearchEntries(
    ui: UiState,
    playback: PlaybackState,
    isCarBox: Boolean,
): List<SettingsSearchEntry> = buildList {
    fun add(
        title: String,
        category: SettingsCategory,
        page: SettingsPage,
        subtitle: String? = null,
        keywords: String = "",
    ) {
        add(SettingsSearchEntry(title, category, page, subtitle, keywords))
    }

    add("Google account", SettingsCategory.ACCOUNT, SettingsPage.ACCOUNT, keywords = "sign in sign out profile")
    add("Sign in with Google", SettingsCategory.ACCOUNT, SettingsPage.ACCOUNT, keywords = "login account")
    if (ui.account.signedIn) add("Sign out", SettingsCategory.ACCOUNT, SettingsPage.ACCOUNT, keywords = "logout account")
    add("YouTube Music Premium", SettingsCategory.ACCOUNT, SettingsPage.ACCOUNT, keywords = "premium membership override")

    add("Autoplay", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "queue")
    add("Smart shuffle", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "shuffle queue")
    add("Resume playback when the app opens", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "startup resume")
    add("Pick up the queue from other devices", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "handoff sync")
    add("Fade when pausing", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "pause fade")
    add("Keep the screen on while music plays", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "screen awake")
    add("Hide explicit songs", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK)
    add("Show podcasts", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK)
    add("Show comments", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "player tabs")
    add("Restricted Mode", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK)
    add("Hidden songs", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "unhide all")
    add("Sound & effects", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "audio normalization equalizer eq speed pitch transpose reverb")
    add("Volume normalization", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "loud quiet normal off")
    add("Equalizer", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "eq")
    add("EQ preset", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "equalizer preset")
    add("Speed and effects", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "playback speed pitch transpose reverb")
    add("Keep the pitch", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS)
    add("Transpose", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "semitones pitch")
    add("Reverb", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS)
    add("Remembered songs", SettingsCategory.PLAYBACK, SettingsPage.SOUND_EFFECTS, keywords = "per-song effects forget all")
    add("Dislike button in the player", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "ratings")
    add("Rating icons in song lists", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "ratings")
    add("Dim disliked songs", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "ratings")
    add("Dislike skips to the next track", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "ratings")
    add("Hold to remove like", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "ratings")
    add("Play songs, not music videos", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "video")
    add("Show music videos", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "video")
    add("Hide videos in search", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "video search")
    add("Skip non-music parts", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "video")
    add("Video quality", SettingsCategory.PLAYBACK, SettingsPage.PLAYBACK, keywords = "resolution 4k 1080p 720p")

    add("Accent color", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "theme color cover art")
    add("App font", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "typography")
    add("Now playing cover", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "spinning record rounded")
    add("Spinning speed", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "record rotation")
    add("Ambient light", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "backdrop")
    add("Animated covers", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "canvas apple music clips")
    add("Reduce background motion", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "animation motion")
    if (isCarBox) add("Car high-contrast glass", SettingsCategory.APPEARANCE, SettingsPage.APPEARANCE, keywords = "contrast car")

    add("Lyrics font", SettingsCategory.LYRICS, SettingsPage.LYRICS, keywords = "typography")
    add("Romanization", SettingsCategory.LYRICS, SettingsPage.LYRICS)
    add("Romanized lines only", SettingsCategory.LYRICS, SettingsPage.LYRICS)
    add("Translation", SettingsCategory.LYRICS, SettingsPage.LYRICS)
    add("Translate into", SettingsCategory.LYRICS, SettingsPage.LYRICS, keywords = "language")
    add("Fallback translation language", SettingsCategory.LYRICS, SettingsPage.LYRICS, keywords = "language other")
    add("Skip translation for", SettingsCategory.LYRICS, SettingsPage.LYRICS, keywords = "languages")
    add("NetEase lyrics", SettingsCategory.LYRICS, SettingsPage.LYRICS)
    add("Text size", SettingsCategory.LYRICS, SettingsPage.LYRICS, keywords = "lyrics font size")
    add("Line weight", SettingsCategory.LYRICS, SettingsPage.LYRICS, keywords = "lyrics font weight")
    add("Translation size", SettingsCategory.LYRICS, SettingsPage.LYRICS)
    add("Lyrics timing", SettingsCategory.LYRICS, SettingsPage.LYRICS_TIMING, keywords = "offset delay sync")
    add("Timing offset", SettingsCategory.LYRICS, SettingsPage.LYRICS_TIMING, keywords = "offset delay sync")
    add("Word-synced trim", SettingsCategory.LYRICS, SettingsPage.LYRICS_TIMING, keywords = "offset")
    add("Line-synced trim", SettingsCategory.LYRICS, SettingsPage.LYRICS_TIMING, keywords = "offset")
    add("Lyrics sources", SettingsCategory.LYRICS, SettingsPage.LYRICS_SOURCES, keywords = "providers order")
    for ((_, label) in LYRICS_PROVIDERS) {
        add(label, SettingsCategory.LYRICS, SettingsPage.LYRICS_SOURCES, keywords = "lyrics source provider")
    }

    add("Song info language", SettingsCategory.LANGUAGE, SettingsPage.LANGUAGE, keywords = "content language region locale")
    add("Song info country", SettingsCategory.LANGUAGE, SettingsPage.LANGUAGE, keywords = "content country region locale")
    add("Voice search language", SettingsCategory.LANGUAGE, SettingsPage.LANGUAGE, keywords = "microphone voice recognition")

    add("ListenBrainz", SettingsCategory.CONNECTIONS, SettingsPage.CONNECTIONS, keywords = "scrobble token profile")
    add("Proxy", SettingsCategory.CONNECTIONS, SettingsPage.CONNECTIONS, keywords = "network system custom address")
    add("Audio sources", SettingsCategory.CONNECTIONS, SettingsPage.AUDIO_SOURCES, keywords = "add-on servers add remove")
    add("Download from sources", SettingsCategory.CONNECTIONS, SettingsPage.AUDIO_SOURCES, keywords = "offline audio sources")

    add("General", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_GENERAL, keywords = "open on copy links hidden home")
    add("Storage & downloads", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_STORAGE, keywords = "cache mobile data downloads")
    add("Open on", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_GENERAL, keywords = "start page home library search explore")
    add("Copy as YouTube links", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_GENERAL, keywords = "share links")
    add("Hidden on Home", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_GENERAL, keywords = "hidden sections show")
    add("Cache", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_STORAGE, keywords = "storage clear cache")
    add("Clear cache", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_STORAGE, keywords = "storage")
    add("Download on mobile data", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_STORAGE, keywords = "cellular data downloads")
    add("Listening history", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_HISTORY, keywords = "local sqlite privacy")
    add("Keep listening history", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_HISTORY)
    add("Export JSONL", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_HISTORY, keywords = "history export")
    add("Clear history", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_HISTORY, keywords = "delete listening history danger")
    add("Updates", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_UPDATES, keywords = "app update version")
    add("Check for updates", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_UPDATES, keywords = "update version")
    add("Install update", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_UPDATES, keywords = "update version")
    add("Check for updates automatically", SettingsCategory.ADVANCED, SettingsPage.ADVANCED_UPDATES, keywords = "auto update")

    add("About", SettingsCategory.ABOUT, SettingsPage.ABOUT, keywords = "version app core unofficial")
    add("App version", SettingsCategory.ABOUT, SettingsPage.ABOUT, keywords = "about version")
    add("Core version", SettingsCategory.ABOUT, SettingsPage.ABOUT, keywords = "about version rust")
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YtmTokens.PanelShape)
            .background(YtmTokens.GlassPanel)
            .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
            .padding(16.dp),
    ) {
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    accent: Color,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val surface = accentSurface(accent)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextFaint)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = surface.content,
                checkedTrackColor = surface.container,
                uncheckedThumbColor = YtmTokens.TextDim,
                uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                uncheckedBorderColor = YtmTokens.TextDim,
            ),
        )
    }
}

@Composable
private fun SettingsStepperRow(
    title: String,
    subtitle: String = "",
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextFaint)
            }
        }
        OutlinedButton(onClick = onMinus, modifier = Modifier.size(48.dp), contentPadding = PaddingValues(0.dp)) {
            Text("−", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 10.dp),
            maxLines = 1,
        )
        OutlinedButton(onClick = onPlus, modifier = Modifier.size(48.dp), contentPadding = PaddingValues(0.dp)) {
            Text("+", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private fun formatCacheSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    bytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024))
    else -> String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024))
}

private fun offsetLabel(ms: Int): String {
    val secs = ms / 1000.0
    return if (ms == 0) "0s" else String.format("%+.1fs", secs)
}

/** Lyrics sources in desktop's trial order (key, label); see core `Provider::ALL`. */
private val LYRICS_PROVIDERS: List<Pair<String, String>> = listOf(
    "bLyrics-richsynced" to "Better Lyrics (rich)",
    "unison-richsynced" to "Unison (rich)",
    "binimum-richsynced" to "BiniLyrics (rich)",
    "unison-wordsynced" to "Unison (word)",
    "portato-richsynced" to "QQ Music (Portato)",
    "netease-wordsynced" to "NetEase (word)",
    "lrclib-wordsynced" to "LRCLib (word)",
    "bLyrics-synced" to "Better Lyrics (synced)",
    "unison-synced" to "Unison (synced)",
    "binimum-synced" to "BiniLyrics (synced)",
    "lrclib-synced" to "LRCLib (synced)",
    "legato-synced" to "KuGou (Legato)",
    "netease-synced" to "NetEase (synced)",
    "original-retimed" to "Original (retimed)",
    "yt-synced" to "YouTube Music (synced)",
    "unison-plain" to "Unison (plain)",
    "lrclib-plain" to "LRCLib (plain)",
    "netease-plain" to "NetEase (plain)",
    "yt-lyrics" to "YouTube Music",
)

/** A Song info row: tapping it opens the full list (a null code is the automatic device choice). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongInfoPickerRow(
    title: String,
    subtitle: String = "",
    currentLabel: String,
    options: List<Pair<String?, String>>,
    selectedCode: String?,
    accent: Color,
    onSelect: (String?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale
    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .clickable { showPicker = true }
        .padding(vertical = 10.dp)
    if (fontScale >= 1.25f) {
        Column(modifier = rowModifier) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextFaint)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = currentLabel,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = YtmTokens.TextDim,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    } else {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle.isNotBlank()) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextFaint)
                }
            }
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = YtmTokens.TextDim,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1A1622),
            contentColor = YtmTokens.Text,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            val selectedIndex = options.indexOfFirst { it.first == selectedCode }.coerceAtLeast(0)
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .padding(bottom = 16.dp),
            ) {
                items(options, key = { it.first ?: "auto" }) { (code, label) ->
                    val selected = code == selectedCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onSelect(code)
                                showPicker = false
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) accent else YtmTokens.Text,
                        )
                        if (selected) {
                            Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = accent)
                        }
                    }
                }
            }
        }
    }
}
