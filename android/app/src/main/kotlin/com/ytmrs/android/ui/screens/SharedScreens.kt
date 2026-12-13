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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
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
import com.ytmrs.android.ui.components.YtmLoadingCenter
import com.ytmrs.android.ui.components.YtmMediaCard
import com.ytmrs.android.ui.components.YtmMoodChipsRow
import com.ytmrs.android.ui.components.YtmSearchPill
import com.ytmrs.android.ui.components.YtmTrackRow
import com.ytmrs.android.ui.components.NewPlaylistDialog
import com.ytmrs.android.ui.components.WikiCreditText
import com.ytmrs.android.ui.theme.LyricsFontChoices
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.core.compactCount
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
        items(feed.shelves) { shelf ->
            ShelfSection(
                shelf = shelf,
                playback = playback,
                accent = accent,
                cardWidth = cardWidth,
                onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
                onMoreTrack = vm::openTrackMenu,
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
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (shelf.title.isNotBlank()) {
            Text(
                text = shelf.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        if (shelf.cards.isNotEmpty()) {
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

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (exp.newReleases.isNotEmpty()) {
            item {
                ShelfSection(
                    shelf = FfiShelf("New albums & singles", exp.newReleases, emptyList(), null),
                    playback = playback,
                    accent = accent,
                    cardWidth = cardWidth,
                    onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                    onPlayTrack = { _, _ -> },
                    onMoreTrack = vm::openTrackMenu,
                )
            }
        }
        if (exp.moods.isNotEmpty()) {
            item {
                Text(
                    text = "Moods & genres",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                YtmMoodChipsRow(
                    chips = exp.moods,
                    accent = accent,
                    onChipClick = { chip ->
                        chip.params?.let { params ->
                            vm.pushRoute(AppRoute.Mood(chip.title, params))
                        }
                    },
                )
            }
        }
        if (exp.chartsPlaylists.isNotEmpty()) {
            item {
                ShelfSection(
                    shelf = FfiShelf("Charts", exp.chartsPlaylists, emptyList(), null),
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
        if (!showSuggestionsPanel && res != null) {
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
            }
            if (res.albums.isNotEmpty()) {
                item {
                    ShelfSection(
                        FfiShelf("Albums", res.albums, emptyList(), null),
                        playback,
                        accent,
                        cardWidth,
                        { card -> vm.openCard(card, openNowPlaying = true) },
                        { _, _ -> },
                        vm::openTrackMenu,
                    )
                }
            }
            if (res.artists.isNotEmpty()) {
                item {
                    ShelfSection(
                        FfiShelf("Artists", res.artists, emptyList(), null),
                        playback,
                        accent,
                        cardWidth,
                        { card -> vm.openCard(card, openNowPlaying = true) },
                        { _, _ -> },
                        vm::openTrackMenu,
                    )
                }
            }
            if (res.playlists.isNotEmpty()) {
                item {
                    ShelfSection(
                        FfiShelf("Playlists", res.playlists, emptyList(), null),
                        playback,
                        accent,
                        cardWidth,
                        { card -> vm.openCard(card, openNowPlaying = true) },
                        { _, _ -> },
                        vm::openTrackMenu,
                    )
                }
            }
            if (res.videos.isNotEmpty()) {
                item {
                    Text(
                        text = "Videos",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                itemsIndexed(res.videos.take(10)) { idx, track ->
                    YtmTrackRow(
                        track = track,
                        isPlayingThis = playback.currentTrack?.id == track.id,
                        accent = accent,
                        onClick = { vm.playTracksAndOpenNowPlaying(res.videos, idx) },
                        onMoreClick = { vm.openTrackMenu(track) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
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
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
        }
        return
    }

    val lib = ui.library
    if (ui.libraryLoading && lib == null) {
        YtmLoadingCenter(accent, modifier)
        return
    }
    if (lib == null) return

    var tabIndex by remember { mutableIntStateOf(0) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    val tabs = listOf("Playlists", "Albums", "Artists", "History")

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
                itemsIndexed(tabs) { idx, title ->
                    val selected = idx == tabIndex
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) YtmTokens.Text else YtmTokens.GlassBar)
                            .border(1.dp, if (selected) accent else YtmTokens.GlassBorder, RoundedCornerShape(18.dp))
                            .clickable { tabIndex = idx }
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

        when (tabIndex) {
            0 -> item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { showCreatePlaylist = true },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New playlist", color = YtmTokens.Text)
                    }
                    CardGridSection(lib.playlists, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
                }
            }
            1 -> item {
                CardGridSection(lib.albums, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
            }
            2 -> item {
                CardGridSection(lib.artists, cardWidth, { card -> vm.openCard(card, openNowPlaying = true) })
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                onMoreClick = { vm.openTrackMenu(track) },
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

        items(artist.shelves) { shelf ->
            ShelfSection(
                shelf = shelf,
                playback = playback,
                accent = accent,
                cardWidth = cardWidth,
                onCardClick = { card -> vm.openCard(card, openNowPlaying = true) },
                onPlayTrack = { tracks, idx -> vm.playTracksAndOpenNowPlaying(tracks, idx) },
                onMoreTrack = vm::openTrackMenu,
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
                    subtitle = stringResource(R.string.song_info_language_desc),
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
                    subtitle = stringResource(R.string.song_info_country_desc),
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
                Text(text = "Appearance & Performance", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "Reduce background motion",
                    subtitle = "Use static crossfade instead of animated Kawarp warp",
                    checked = ui.reduceMotion,
                    accent = accent,
                    onCheckedChange = vm::setReduceMotion,
                )
                if (isCarBox) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        title = "Car high-contrast glass",
                        subtitle = "Raise panel opacity for daylight glare readability",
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
                    subtitle = "The typeface synced lyrics are sung in",
                    currentLabel = LyricsFontChoices.firstOrNull { it.first == ui.lyricsFont }?.second ?: "Inter",
                    options = LyricsFontChoices.map { it.first to it.second },
                    selectedCode = ui.lyricsFont,
                    accent = accent,
                    onSelect = { code -> vm.setLyricsFont(code ?: "inter") },
                )
            }
        }

        item {
            SettingsCard {
                Text(text = "Video Playback Quality", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Preferred maximum resolution when watching music videos",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(10.dp))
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
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = YtmTokens.Text, checkedTrackColor = accent),
        )
    }
}

/** A Song info row: tapping it opens the full list (a null code is the automatic device choice). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongInfoPickerRow(
    title: String,
    subtitle: String,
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
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = YtmTokens.TextDim,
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
