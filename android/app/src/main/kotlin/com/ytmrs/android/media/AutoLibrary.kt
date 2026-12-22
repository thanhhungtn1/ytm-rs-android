package com.ytmrs.android.media

import uniffi.ytm_android_ffi.FfiArtistPage
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiExploreFeed
import uniffi.ytm_android_ffi.FfiHomeFeed
import uniffi.ytm_android_ffi.FfiSearchResults
import uniffi.ytm_android_ffi.FfiShelf
import uniffi.ytm_android_ffi.FfiTargetKind
import uniffi.ytm_android_ffi.FfiTrack
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Media tree served to Android Auto / Android Automotive OS by `PlaybackService`.
 *
 * Android Auto renders its own browse and playback UI on the car screen; all this
 * file decides is what that UI contains: the sections on the root screen, the
 * songs and sub-folders under each of them, what voice search returns, and which
 * folders also play as a whole when tapped or asked for by voice.
 *
 * A song's media id stays its bare video id, so ids handed out before this tree
 * existed keep resolving. Folders use `ytmrs:`-prefixed ids that encode their
 * target, so `PlaybackService` needs no database to expand them later.
 */

/** How Android Auto should present an entry. Mapped to `MediaMetadata` media types by the service. */
enum class AutoEntryType {
    MUSIC,
    PLAYLIST,
    ALBUM,
    ARTIST,
    FOLDER_MIXED,
    FOLDER_PLAYLISTS,
    FOLDER_ALBUMS,
    FOLDER_ARTISTS,
}

/**
 * One row of the in-car browse tree. Deliberately free of Android types so the
 * tree shaping can be unit tested on the JVM; `PlaybackService` maps it to a
 * Media3 `MediaItem`.
 */
data class AutoEntry(
    val mediaId: String,
    val title: String,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val type: AutoEntryType,
    val browsable: Boolean,
    val playable: Boolean,
    /** The full song for [AutoEntryType.MUSIC] rows, so playback can start without a re-fetch. */
    val track: FfiTrack? = null,
) {
    val trackId: String? get() = track?.id
}

/** Section names shown in the car, supplied by the service from string resources. */
data class AutoTitles(
    val home: String,
    val explore: String,
    val library: String,
    val playlists: String,
    val albums: String,
    val artists: String,
    val history: String,
)

/** What a media id points at. [AutoTarget.Track] covers every bare video id. */
sealed interface AutoTarget {
    data object Root : AutoTarget
    data object Home : AutoTarget
    data object Explore : AutoTarget
    data object Library : AutoTarget
    data object Playlists : AutoTarget
    data object Albums : AutoTarget
    data object Artists : AutoTarget
    data object History : AutoTarget
    data class Collection(val isAlbum: Boolean, val id: String) : AutoTarget
    data class Artist(val id: String) : AutoTarget
    data class Mood(val params: String) : AutoTarget
    data class Track(val id: String) : AutoTarget
}

object AutoLibrary {
    const val ROOT_ID = "ytmrs:root"
    const val HOME_ID = "ytmrs:home"
    const val EXPLORE_ID = "ytmrs:explore"
    const val LIBRARY_ID = "ytmrs:library"
    const val PLAYLISTS_ID = "ytmrs:playlists"
    const val ALBUMS_ID = "ytmrs:albums"
    const val ARTISTS_ID = "ytmrs:artists"
    const val HISTORY_ID = "ytmrs:history"

    private const val COLLECTION_ALBUM_PREFIX = "ytmrs:collection:album:"
    private const val COLLECTION_PLAYLIST_PREFIX = "ytmrs:collection:playlist:"
    private const val ARTIST_PREFIX = "ytmrs:artist:"
    private const val MOOD_PREFIX = "ytmrs:mood:"

    /**
     * Most songs one folder expands to when played as a whole from the car. The
     * full list stays browsable; only the played queue is capped, so tapping a
     * very long playlist at its first song does not hand the player thousands
     * of items up front.
     */
    const val EXPANSION_CAP = 100

    /**
     * Scheme of the placeholder URIs given to songs past the first in an expanded
     * folder. Their real stream URL is resolved lazily when the player reaches
     * them (`MergingAwareMediaSourceFactory`), so starting a playlist answers
     * after one stream resolution instead of one per song.
     */
    const val STREAM_SCHEME = "ytmrs-stream"
    private const val STREAM_PLACEHOLDER_PREFIX = "$STREAM_SCHEME:///"

    fun collectionId(isAlbum: Boolean, id: String): String =
        (if (isAlbum) COLLECTION_ALBUM_PREFIX else COLLECTION_PLAYLIST_PREFIX) + id

    fun artistId(id: String): String = ARTIST_PREFIX + id

    /** Mood params are opaque tokens that may contain URI-hostile characters, so they travel encoded. */
    fun moodId(params: String): String = MOOD_PREFIX + urlEncode(params)

    fun streamPlaceholderUri(trackId: String): String = STREAM_PLACEHOLDER_PREFIX + trackId

    fun isStreamPlaceholder(uri: String): Boolean = uri.startsWith(STREAM_PLACEHOLDER_PREFIX)

    fun streamPlaceholderId(uri: String): String? =
        uri.takeIf { isStreamPlaceholder(it) }
            ?.removePrefix(STREAM_PLACEHOLDER_PREFIX)
            ?.substringBefore('/')
            ?.takeIf { it.isNotBlank() }

    fun parse(mediaId: String): AutoTarget = when {
        mediaId == ROOT_ID -> AutoTarget.Root
        mediaId == HOME_ID -> AutoTarget.Home
        mediaId == EXPLORE_ID -> AutoTarget.Explore
        mediaId == LIBRARY_ID -> AutoTarget.Library
        mediaId == PLAYLISTS_ID -> AutoTarget.Playlists
        mediaId == ALBUMS_ID -> AutoTarget.Albums
        mediaId == ARTISTS_ID -> AutoTarget.Artists
        mediaId == HISTORY_ID -> AutoTarget.History
        mediaId.startsWith(COLLECTION_ALBUM_PREFIX) ->
            AutoTarget.Collection(isAlbum = true, id = mediaId.removePrefix(COLLECTION_ALBUM_PREFIX))
        mediaId.startsWith(COLLECTION_PLAYLIST_PREFIX) ->
            AutoTarget.Collection(isAlbum = false, id = mediaId.removePrefix(COLLECTION_PLAYLIST_PREFIX))
        mediaId.startsWith(ARTIST_PREFIX) ->
            AutoTarget.Artist(id = mediaId.removePrefix(ARTIST_PREFIX))
        mediaId.startsWith(MOOD_PREFIX) ->
            AutoTarget.Mood(params = urlDecode(mediaId.removePrefix(MOOD_PREFIX)))
        else -> AutoTarget.Track(id = mediaId)
    }

    /** True for folders Android Auto may play whole (tap a playlist, or "play my playlist") instead of only opening. */
    fun isPlayableFolder(mediaId: String): Boolean = when (parse(mediaId)) {
        is AutoTarget.Collection, is AutoTarget.Artist, is AutoTarget.Mood,
        AutoTarget.Home, AutoTarget.Explore, AutoTarget.History -> true
        else -> false
    }

    fun folderEntry(
        mediaId: String,
        title: String,
        type: AutoEntryType = AutoEntryType.FOLDER_MIXED,
        playable: Boolean = false,
    ): AutoEntry = AutoEntry(
        mediaId = mediaId,
        title = title,
        type = type,
        browsable = true,
        playable = playable,
    )

    fun trackEntry(track: FfiTrack): AutoEntry = AutoEntry(
        mediaId = track.id,
        title = track.title,
        subtitle = track.artists.takeIf { it.isNotBlank() },
        artworkUrl = track.thumbUrl,
        type = AutoEntryType.MUSIC,
        browsable = false,
        playable = true,
        track = track,
    )

    fun cardEntry(card: FfiCard): AutoEntry = when (card.targetKind) {
        FfiTargetKind.SONG -> trackEntry(
            card.songTrack ?: syntheticTrack(
                id = card.targetId,
                title = card.title,
                artists = card.subtitle,
                thumbUrl = card.thumbUrl,
                explicit = card.explicit,
            ),
        )
        FfiTargetKind.ALBUM -> AutoEntry(
            mediaId = collectionId(isAlbum = true, id = card.targetId),
            title = card.title,
            subtitle = card.subtitle.takeIf { it.isNotBlank() },
            artworkUrl = card.thumbUrl,
            type = AutoEntryType.ALBUM,
            browsable = true,
            playable = true,
        )
        FfiTargetKind.PLAYLIST -> AutoEntry(
            mediaId = collectionId(isAlbum = false, id = card.targetId),
            title = card.title,
            subtitle = card.subtitle.takeIf { it.isNotBlank() },
            artworkUrl = card.thumbUrl,
            type = AutoEntryType.PLAYLIST,
            browsable = true,
            playable = true,
        )
        FfiTargetKind.ARTIST -> AutoEntry(
            mediaId = artistId(card.targetId),
            title = card.title,
            subtitle = card.subtitle.takeIf { it.isNotBlank() },
            artworkUrl = card.thumbUrl,
            type = AutoEntryType.ARTIST,
            browsable = true,
            playable = true,
        )
        FfiTargetKind.MOOD -> AutoEntry(
            mediaId = moodId(card.targetId),
            title = card.title,
            subtitle = card.subtitle.takeIf { it.isNotBlank() },
            artworkUrl = card.thumbUrl,
            type = AutoEntryType.PLAYLIST,
            browsable = true,
            playable = true,
        )
        FfiTargetKind.SEARCH -> AutoEntry(
            mediaId = moodId(card.targetId),
            title = card.title,
            subtitle = card.subtitle.takeIf { it.isNotBlank() },
            artworkUrl = card.thumbUrl,
            type = AutoEntryType.PLAYLIST,
            browsable = false,
            playable = false,
        )
    }

    fun syntheticTrack(
        id: String,
        title: String,
        artists: String = "",
        album: String? = null,
        thumbUrl: String? = null,
        explicit: Boolean = false,
    ): FfiTrack = FfiTrack(
        id = id,
        title = title,
        artists = artists,
        artistsDetail = emptyList(),
        artistId = null,
        album = album,
        albumId = null,
        durationSecs = null,
        thumbUrl = thumbUrl,
        explicit = explicit,
        liked = false,
        hasVideo = false,
        musicVideo = false,
        standsFor = null,
    )

    /** Root screen: the three doors into everything else. */
    fun rootEntries(titles: AutoTitles): List<AutoEntry> = listOf(
        folderEntry(HOME_ID, titles.home, playable = true),
        folderEntry(EXPLORE_ID, titles.explore, playable = true),
        folderEntry(LIBRARY_ID, titles.library),
    )

    /** Library screen: the signed-in account's own collections, plus recent history. */
    fun libraryEntries(titles: AutoTitles): List<AutoEntry> = listOf(
        folderEntry(PLAYLISTS_ID, titles.playlists, type = AutoEntryType.FOLDER_PLAYLISTS),
        folderEntry(ALBUMS_ID, titles.albums, type = AutoEntryType.FOLDER_ALBUMS),
        folderEntry(ARTISTS_ID, titles.artists, type = AutoEntryType.FOLDER_ARTISTS),
        folderEntry(HISTORY_ID, titles.history, playable = true),
    )

    fun homeEntries(feed: FfiHomeFeed): List<AutoEntry> = shelfEntries(feed.shelves)

    fun exploreEntries(feed: FfiExploreFeed): List<AutoEntry> {
        val byId = LinkedHashMap<String, AutoEntry>()
        feed.chartsSongs.forEach { byId.putIfAbsent(it.id, trackEntry(it)) }
        feed.newReleases.forEach { card ->
            val entry = cardEntry(card)
            byId.putIfAbsent(entry.mediaId, entry)
        }
        feed.chartsPlaylists.forEach { card ->
            val entry = cardEntry(card)
            byId.putIfAbsent(entry.mediaId, entry)
        }
        feed.moods.forEach { group ->
            group.moods.forEach { mood ->
                val params = mood.params.takeIf { it.isNotBlank() } ?: return@forEach
                val entry = folderEntry(moodId(params), mood.title, type = AutoEntryType.PLAYLIST, playable = true)
                byId.putIfAbsent(entry.mediaId, entry)
            }
        }
        return byId.values.toList()
    }

    fun cardEntries(cards: List<FfiCard>): List<AutoEntry> =
        cards.map { cardEntry(it) }.distinctBy { it.mediaId }

    fun trackEntries(tracks: List<FfiTrack>): List<AutoEntry> =
        tracks.map { trackEntry(it) }.distinctBy { it.mediaId }

    /** Artist screen: top songs first, then the same shelves the app itself shows, songs and cards alike. */
    fun artistEntries(page: FfiArtistPage): List<AutoEntry> {
        val byId = LinkedHashMap<String, AutoEntry>()
        page.topSongs.forEach { byId.putIfAbsent(it.id, trackEntry(it)) }
        shelfEntries(page.shelves).forEach { byId.putIfAbsent(it.mediaId, it) }
        return byId.values.toList()
    }

    fun moodEntries(shelves: List<FfiShelf>): List<AutoEntry> = shelfEntries(shelves)

    /**
     * Voice and search results. Order matters twice: it is the list Assistant
     * shows, and a bare "play X" starts the first entry, so the top result
     * (YouTube Music's own answer) goes first, then songs, then the folders.
     */
    fun searchEntries(results: FfiSearchResults): List<AutoEntry> {
        val byId = LinkedHashMap<String, AutoEntry>()
        fun put(entry: AutoEntry) {
            byId.putIfAbsent(entry.mediaId, entry)
        }
        results.top?.let { put(cardEntry(it)) }
        results.songs.forEach { put(trackEntry(it)) }
        results.videos.forEach { put(trackEntry(it)) }
        results.albums.forEach { put(cardEntry(it)) }
        results.artists.forEach { put(cardEntry(it)) }
        results.playlists.forEach { put(cardEntry(it)) }
        return byId.values.toList()
    }

    private fun shelfEntries(shelves: List<FfiShelf>): List<AutoEntry> {
        val byId = LinkedHashMap<String, AutoEntry>()
        for (shelf in shelves) {
            for (track in shelf.tracks) byId.putIfAbsent(track.id, trackEntry(track))
            for (card in shelf.cards) {
                val entry = cardEntry(card)
                byId.putIfAbsent(entry.mediaId, entry)
            }
        }
        return byId.values.toList()
    }

    /** Song ids a folder plays when tapped whole, in browse order, duplicates and overflow dropped. */
    fun expansionTrackIds(entries: List<AutoEntry>, cap: Int = EXPANSION_CAP): List<String> =
        entries.asSequence()
            .filter { it.type == AutoEntryType.MUSIC }
            .mapNotNull { it.trackId }
            .distinct()
            .take(cap.coerceAtLeast(0))
            .toList()

    /**
     * One page of a browsable list. Android Auto pages through large lists
     * (and asks for everything at once when it does not paginate), so the
     * [pageSize] bookkeeping has to survive both without overflowing.
     */
    fun <T> pageSlice(list: List<T>, page: Int, pageSize: Int): List<T> {
        if (list.isEmpty() || page < 0) return emptyList()
        val effectivePageSize = if (pageSize <= 0) list.size else pageSize
        val from = page.toLong() * effectivePageSize.toLong()
        if (from >= list.size) return emptyList()
        val to = minOf(list.size.toLong(), from + effectivePageSize.toLong()).toInt()
        return list.subList(from.toInt(), to)
    }

    private fun urlEncode(value: String): String =
        runCatching { URLEncoder.encode(value, "UTF-8") }.getOrElse { value }

    private fun urlDecode(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrElse { value }
}

/**
 * Short-lived memory of what the car has been shown, so paging, `onGetItem`
 * lookups and playing a folder whole do not re-fetch the same feed for every
 * page. Entries expire together after [ttlMs]; the maps are cleared wholesale
 * rather than trimmed when they grow past a few hundred rows, since a refetch
 * is cheap and staleness in the car is worse than a reload.
 */
class AutoBrowseCache(
    private val ttlMs: Long = DEFAULT_TTL_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    private val children = ConcurrentHashMap<String, Pair<Long, List<AutoEntry>>>()
    private val searches = ConcurrentHashMap<String, Pair<Long, List<AutoEntry>>>()
    private val entriesById = ConcurrentHashMap<String, AutoEntry>()
    private val tracksById = ConcurrentHashMap<String, FfiTrack>()

    fun cachedChildren(parentId: String): List<AutoEntry>? = fresh(children[parentId])

    fun putChildren(parentId: String, entries: List<AutoEntry>) {
        if (children.size > MAX_CHILDREN) children.clear()
        children[parentId] = nowMs() to entries
        entries.forEach(::registerEntry)
    }

    fun cachedSearch(query: String): List<AutoEntry>? = fresh(searches[query])

    fun putSearch(query: String, entries: List<AutoEntry>) {
        if (searches.size > MAX_SEARCHES) searches.clear()
        searches[query] = nowMs() to entries
        entries.forEach(::registerEntry)
    }

    fun entry(mediaId: String): AutoEntry? = entriesById[mediaId]

    fun track(videoId: String): FfiTrack? = tracksById[videoId]

    fun registerEntry(entry: AutoEntry) {
        if (entriesById.size > MAX_ENTRIES) entriesById.clear()
        entriesById[entry.mediaId] = entry
        entry.track?.let { registerTrack(it) }
    }

    fun registerTrack(track: FfiTrack) {
        if (tracksById.size > MAX_TRACKS) tracksById.clear()
        tracksById[track.id] = track
    }

    private fun fresh(cached: Pair<Long, List<AutoEntry>>?): List<AutoEntry>? =
        cached?.takeIf { nowMs() - it.first <= ttlMs }?.second

    companion object {
        const val DEFAULT_TTL_MS = 5 * 60_000L
        private const val MAX_CHILDREN = 128
        private const val MAX_SEARCHES = 32
        private const val MAX_ENTRIES = 512
        private const val MAX_TRACKS = 512
    }
}
