package com.ytmrs.android.ui.screens

import android.os.Build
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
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
        items(feed.shelves.filter { it.title !in ui.hiddenHomeSections }) { shelf ->
            ShelfSection(
                shelf = shelf,
                playback = playback,
                accent = accent,
                cardWidth = cardWidth,
                onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
                onMoreTrack = vm::openTrackMenu,
                onHideSection = vm::hideHomeSection,
            )
        }
    }
}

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
) {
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
                    IconButton(onClick = { onHideSection(shelf.title) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide section", tint = YtmTokens.TextFaint, modifier = Modifier.size(18.dp))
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
            Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                shelf.tracks.forEachIndexed { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { onPlayTrack(shelf.tracks, idx) },
                        onMoreClick = { onMoreTrack(track) },
                    )
                }
            }
        }
        footer?.invoke()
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
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                ) {
                    for ((scope, label) in listOf("everywhere" to "Everywhere", "library" to "Your library", "uploads" to "Your uploads")) {
                        val selected = ui.searchScope == scope
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) YtmTokens.Text else YtmTokens.GlassBar)
                                .clickable { vm.setSearchScope(scope) }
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                text = "Sign in to see your library",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Playlists, liked songs, albums, and listening history sync with your YouTube Music account.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRequestSignIn,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
            ) {
                Text("Sign in with Google")
            }
            if (ui.downloadedTracks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Start),
                )
                Spacer(modifier = Modifier.height(8.dp))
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
            ) {
                itemsIndexed(tabs) { _, title ->
                    val selected = title == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) YtmTokens.Text else YtmTokens.GlassBar)
                            .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(18.dp))
                            .clickable { tab = title }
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
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((value, label) in listOf(null to "Keep current", "PRIVATE" to "Private", "UNLISTED" to "Unlisted", "PUBLIC" to "Public")) {
                    val selected = privacy == value
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                            .clickable { privacy = value }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.Black else YtmTokens.Text)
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
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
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
                            text = counts.joinToString(" â€¢ "),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (artist.topSongs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { vm.playTracksAndOpenNowPlaying(artist.topSongs, 0) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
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
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            SettingsCard {
                Text(text = "Account", style = MaterialTheme.typography.titleMedium)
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
                        OutlinedButton(onClick = vm::signOut) {
                            Text("Sign out", color = YtmTokens.Text)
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
                        text = "Sign in to access your feed, playlists, and library.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
                    ) {
                        Text("Sign in with Google")
                    }
                }
            }
        }

        item {
            SettingsCard {
                Text(text = stringResource(R.string.song_info_title), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                val languageLabel = ui.contentLanguageOptions.firstOrNull { it.code == ui.contentLanguage }?.label
                    ?: ui.contentLanguage
                val countryLabel = ui.contentCountryOptions.firstOrNull { it.code == ui.contentCountry }?.label
                    ?: ui.contentCountry
                val autoText = stringResource(R.string.song_info_auto)
                val autoLanguageLabel = if (ui.contentLocaleAuto) "$autoText â€” $languageLabel" else autoText
                val autoCountryLabel = if (ui.contentLocaleAuto) "$autoText â€” $countryLabel" else autoText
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
        }

        item {
            SettingsCard {
                Text(text = "Appearance", style = MaterialTheme.typography.titleMedium)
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

        item {
            SettingsCard {
                Text(text = "Lyrics", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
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
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(langOptions, key = { it.code }) { opt ->
                            val base = com.ytmrs.android.auth.SessionStore.normalizeLangBase(opt.code)
                            val selected = base != null && base in ui.lyricsSkipLanguages
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                                    .clickable { vm.toggleLyricsSkipLanguage(opt.code) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.Black else YtmTokens.Text,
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
                Spacer(modifier = Modifier.height(10.dp))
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
                Spacer(modifier = Modifier.height(10.dp))
                Text("Lyrics timing", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
                Text(
                    "Positive shows lyrics later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                )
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
                Spacer(modifier = Modifier.height(10.dp))
                Text("Lyrics sources", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
                Text(
                    "Tried in this order; off skips a source.",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                )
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

        item {
            SettingsCard {
                Text(text = "Playback", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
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
        }

        item {
            SettingsCard {
                Text(text = "Song ratings", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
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
        }

        item {
            SettingsCard {
                Text(text = "Sound", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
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
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text("Speed and effects", style = MaterialTheme.typography.titleSmall, color = YtmTokens.TextDim)
                Text(
                    "Lyrics stay in time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(50, 75, 90, 100, 110, 125, 150, 175, 200)) { pct ->
                        val selected = ui.speedPercent == pct
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                                .clickable { vm.setSpeedPercent(pct) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text("${pct / 100.0}×", style = MaterialTheme.typography.labelLarge.copy(color = if (selected) Color.Black else YtmTokens.Text, fontWeight = FontWeight.SemiBold))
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
                if (ui.rememberedSongSounds.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Remembered songs (${ui.rememberedSongSounds.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = YtmTokens.TextDim,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = vm::forgetAllSongSounds) {
                            Text("Forget all", color = accent)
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

        item {
            SettingsCard {
                Text(text = "Audio sources", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Optional add-on servers checked before YouTube Music. The app comes with none.",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextFaint,
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                                colors = SwitchDefaults.colors(checkedThumbColor = accent, checkedTrackColor = accent.copy(alpha = 0.4f)),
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
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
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

        item {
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(
                        0 to "Auto (1080p)",
                        2160 to "2160p (4K)",
                        1440 to "1440p",
                        1080 to "1080p",
                        720 to "720p",
                        480 to "480p",
                        360 to "360p",
                    )
                    items(presets) { (h, label) ->
                        val selected = playback.preferredVideoQuality == h
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                                .clickable { vm.setVideoQuality(h) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) Color.Black else YtmTokens.Text,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                            )
                        }
                    }
                }
            }
        }

        item {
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { option ->
                        val selected = ui.voiceSearchLanguage == option.tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                                .clickable { vm.setVoiceSearchLanguage(option.tag) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) Color.Black else YtmTokens.Text,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsCard {
                Text(text = "Connections", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                var lbToken by remember(ui.listenBrainzToken) { mutableStateOf(ui.listenBrainzToken) }
                Text(
                    text = "ListenBrainz: send what you play to your profile. Paste your user token from listenbrainz.org.",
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
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
                    ) {
                        Text(if (lbToken.isBlank()) "Disconnect" else "Connect")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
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
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        item {
            SettingsCard {
                Text(text = "General", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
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
                            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { vm.showHomeSection(title) }) {
                                Text("Show", color = accent)
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsCard {
                Text(text = "Advanced", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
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
                Text("Cache", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Lyrics, translations and image caches. Downloaded songs are kept.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(cacheSizeLabel, style = MaterialTheme.typography.labelLarge, color = YtmTokens.TextFaint, modifier = Modifier.weight(1f))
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
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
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

        item {
            SettingsCard {
                val historyContext = LocalContext.current
                Text(text = "Listening history", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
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
                Text(
                    text = "${summary.countedPlays} plays · ${ListeningHistoryStore.formatListeningDuration(summary.totalHeardMs)} · ${summary.uniqueSongs} songs",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextDim,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Text("Export JSONL")
                    }
                    OutlinedButton(onClick = vm::clearListeningHistory) {
                        Text("Clear history", color = Color(0xFFFF6B6B))
                    }
                }
            }
        }

        item {
            SettingsCard {
                Text(text = "Updates", style = MaterialTheme.typography.titleMedium)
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
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
                    ) {
                        Text("Install update")
                    }
                    is UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> {}
                    else -> OutlinedButton(onClick = vm::checkForUpdate) {
                        Text("Check for updates")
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

        item {
            SettingsCard {
                Text(text = "About", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                val info = ui.coreInfo
                Text(
                    text = if (info != null) {
                        "ytm-rs Android â€¢ core v${info.coreVersion} (${info.targetArch})\nTokio: ${info.tokioReady} â€¢ Rustls: ${info.rustlsReady}"
                    } else {
                        "ytm-rs Android"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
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
    onCheckedChange: (Boolean) -> Unit,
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = YtmTokens.Text, checkedTrackColor = accent),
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
        OutlinedButton(onClick = onMinus, modifier = Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) {
            Text("−", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        OutlinedButton(onClick = onPlus, modifier = Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) {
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .padding(vertical = 10.dp),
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
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = YtmTokens.TextDim,
            modifier = Modifier.padding(start = 6.dp),
        )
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
                            .clickable {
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
