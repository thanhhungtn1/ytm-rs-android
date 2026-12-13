package com.ytmrs.android

import com.ytmrs.android.media.AutoBrowseCache
import com.ytmrs.android.media.AutoEntryType
import com.ytmrs.android.media.AutoLibrary
import com.ytmrs.android.media.AutoTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiChip
import uniffi.ytm_android_ffi.FfiExploreFeed
import uniffi.ytm_android_ffi.FfiHomeFeed
import uniffi.ytm_android_ffi.FfiSearchResults
import uniffi.ytm_android_ffi.FfiShelf
import uniffi.ytm_android_ffi.FfiTargetKind
import uniffi.ytm_android_ffi.FfiTrack

class AutoLibraryTest {

    private fun track(id: String, title: String = "Song $id") = FfiTrack(
        id = id,
        title = title,
        artists = "Artist $id",
        artistsDetail = emptyList(),
        artistId = null,
        album = "Album $id",
        albumId = null,
        durationSecs = 180u,
        thumbUrl = "https://img.example/$id.jpg",
        explicit = false,
        liked = false,
        hasVideo = false,
        musicVideo = false,
        standsFor = null,
    )

    private fun card(
        title: String,
        kind: FfiTargetKind,
        targetId: String,
        songTrack: FfiTrack? = null,
    ) = FfiCard(
        title = title,
        subtitle = "Sub $title",
        thumbUrl = "https://img.example/$targetId.jpg",
        targetKind = kind,
        targetId = targetId,
        explicit = false,
        isRound = false,
        songTrack = songTrack,
    )

    @Test
    fun parse_roundTripsEveryFolderKind_andLeavesSongsBare() {
        assertEquals(AutoTarget.Root, AutoLibrary.parse(AutoLibrary.ROOT_ID))
        assertEquals(AutoTarget.Home, AutoLibrary.parse(AutoLibrary.HOME_ID))
        assertEquals(AutoTarget.Library, AutoLibrary.parse(AutoLibrary.LIBRARY_ID))
        assertEquals(AutoTarget.Playlists, AutoLibrary.parse(AutoLibrary.PLAYLISTS_ID))
        assertEquals(AutoTarget.History, AutoLibrary.parse(AutoLibrary.HISTORY_ID))

        assertEquals(
            AutoTarget.Collection(isAlbum = true, id = "MPREb123"),
            AutoLibrary.parse(AutoLibrary.collectionId(isAlbum = true, id = "MPREb123")),
        )
        assertEquals(
            AutoTarget.Collection(isAlbum = false, id = "VLPL123"),
            AutoLibrary.parse(AutoLibrary.collectionId(isAlbum = false, id = "VLPL123")),
        )
        assertEquals(
            AutoTarget.Artist(id = "UC123"),
            AutoLibrary.parse(AutoLibrary.artistId("UC123")),
        )

        // Mood params are opaque tokens; characters a URI would choke on must survive.
        val params = "EgWKAQIIAWoCGMABCAoEXAoXBRoaAB8oAA== +/ weird"
        assertEquals(
            AutoTarget.Mood(params = params),
            AutoLibrary.parse(AutoLibrary.moodId(params)),
        )

        // A song keeps its bare video id as its media id, as it did before this tree.
        assertEquals(AutoTarget.Track(id = "dQw4w9WgXcQ"), AutoLibrary.parse("dQw4w9WgXcQ"))
    }

    @Test
    fun playableFolders_expand_whilePlainSectionsOnlyOpen() {
        assertTrue(AutoLibrary.isPlayableFolder(AutoLibrary.collectionId(false, "PL1")))
        assertTrue(AutoLibrary.isPlayableFolder(AutoLibrary.collectionId(true, "MP1")))
        assertTrue(AutoLibrary.isPlayableFolder(AutoLibrary.artistId("UC1")))
        assertTrue(AutoLibrary.isPlayableFolder(AutoLibrary.moodId("params")))
        assertTrue(AutoLibrary.isPlayableFolder(AutoLibrary.HOME_ID))
        assertTrue(AutoLibrary.isPlayableFolder(AutoLibrary.HISTORY_ID))

        assertFalse(AutoLibrary.isPlayableFolder(AutoLibrary.ROOT_ID))
        assertFalse(AutoLibrary.isPlayableFolder(AutoLibrary.LIBRARY_ID))
        assertFalse(AutoLibrary.isPlayableFolder(AutoLibrary.PLAYLISTS_ID))
        assertFalse(AutoLibrary.isPlayableFolder(AutoLibrary.ALBUMS_ID))
        assertFalse(AutoLibrary.isPlayableFolder(AutoLibrary.ARTISTS_ID))
        assertFalse(AutoLibrary.isPlayableFolder("dQw4w9WgXcQ"))
    }

    @Test
    fun pageSlice_handlesPartialLastPageBeyondEndAndUnpagedHosts() {
        val list = (0..9).toList()
        assertEquals(listOf(0, 1, 2), AutoLibrary.pageSlice(list, page = 0, pageSize = 3))
        assertEquals(listOf(3, 4, 5), AutoLibrary.pageSlice(list, page = 1, pageSize = 3))
        assertEquals(listOf(9), AutoLibrary.pageSlice(list, page = 3, pageSize = 3))
        assertEquals(emptyList<Int>(), AutoLibrary.pageSlice(list, page = 4, pageSize = 3))
        assertEquals(emptyList<Int>(), AutoLibrary.pageSlice(emptyList<Int>(), page = 0, pageSize = 3))
        // Hosts that do not paginate ask for everything at once.
        assertEquals(list, AutoLibrary.pageSlice(list, page = 0, pageSize = Int.MAX_VALUE))
        assertEquals(list, AutoLibrary.pageSlice(list, page = 0, pageSize = 0))
        assertEquals(emptyList<Int>(), AutoLibrary.pageSlice(list, page = -1, pageSize = 3))
    }

    @Test
    fun cardEntry_mapsEveryTargetKind() {
        val song = AutoLibrary.cardEntry(
            card("Tune", FfiTargetKind.SONG, "vid1", songTrack = track("vid1")),
        )
        assertEquals("vid1", song.mediaId)
        assertEquals(AutoEntryType.MUSIC, song.type)
        assertTrue(song.playable)
        assertFalse(song.browsable)

        // A song card with no ready-made track still becomes a playable song.
        val bareSong = AutoLibrary.cardEntry(card("Bare", FfiTargetKind.SONG, "vid2"))
        assertEquals("vid2", bareSong.mediaId)
        assertEquals("vid2", bareSong.track?.id)
        assertEquals("Sub Bare", bareSong.track?.artists)

        val album = AutoLibrary.cardEntry(card("Record", FfiTargetKind.ALBUM, "MP1"))
        assertEquals(AutoLibrary.collectionId(true, "MP1"), album.mediaId)
        assertEquals(AutoEntryType.ALBUM, album.type)
        assertTrue(album.browsable && album.playable)

        val playlist = AutoLibrary.cardEntry(card("Mix", FfiTargetKind.PLAYLIST, "PL1"))
        assertEquals(AutoLibrary.collectionId(false, "PL1"), playlist.mediaId)
        assertEquals(AutoEntryType.PLAYLIST, playlist.type)

        val artist = AutoLibrary.cardEntry(card("Band", FfiTargetKind.ARTIST, "UC1"))
        assertEquals(AutoLibrary.artistId("UC1"), artist.mediaId)
        assertEquals(AutoEntryType.ARTIST, artist.type)

        val mood = AutoLibrary.cardEntry(card("Focus", FfiTargetKind.MOOD, "moody-params"))
        assertEquals(AutoLibrary.moodId("moody-params"), mood.mediaId)
        assertTrue(mood.browsable && mood.playable)
    }

    @Test
    fun homeEntries_flattenShelvesInOrder_andDeduplicateSongs() {
        val feed = FfiHomeFeed(
            chips = emptyList(),
            shelves = listOf(
                FfiShelf(
                    title = "Shelf one",
                    cards = listOf(
                        card("Dup", FfiTargetKind.SONG, "a", songTrack = track("a")),
                        card("Record", FfiTargetKind.ALBUM, "MP1"),
                    ),
                    tracks = listOf(track("a"), track("b")),
                    releaseSource = null,
                    strapline = null,
                    strapThumbUrl = null,
                    own = false,
                    speedDial = false,
                ),
                FfiShelf(
                    title = "Shelf two",
                    cards = emptyList(),
                    tracks = listOf(track("b"), track("c")),
                    releaseSource = null,
                    strapline = null,
                    strapThumbUrl = null,
                    own = false,
                    speedDial = false,
                ),
            ),
            continuation = null,
        )

        assertEquals(
            listOf("a", "b", AutoLibrary.collectionId(true, "MP1"), "c"),
            AutoLibrary.homeEntries(feed).map { it.mediaId },
        )
    }

    @Test
    fun exploreEntries_putChartSongsFirst_andSkipMoodsWithoutParams() {
        val feed = FfiExploreFeed(
            newReleases = listOf(card("New", FfiTargetKind.ALBUM, "MP9")),
            chartsSongs = listOf(track("s1"), track("s2")),
            chartsPlaylists = listOf(card("Chart mix", FfiTargetKind.PLAYLIST, "PL9")),
            moods = listOf(
                uniffi.ytm_android_ffi.FfiMoodGroup(
                    title = "Moods & moments",
                    moods = listOf(
                        uniffi.ytm_android_ffi.FfiMood(title = "Energy", params = "energy-params", colorArgb = 0u),
                        uniffi.ytm_android_ffi.FfiMood(title = "No params", params = "", colorArgb = 0u),
                    ),
                ),
            ),
        )

        val entries = AutoLibrary.exploreEntries(feed)
        assertEquals(
            listOf(
                "s1",
                "s2",
                AutoLibrary.collectionId(true, "MP9"),
                AutoLibrary.collectionId(false, "PL9"),
                AutoLibrary.moodId("energy-params"),
            ),
            entries.map { it.mediaId },
        )
        assertTrue(entries.last().playable)
    }

    @Test
    fun searchEntries_putTheTopResultFirst_thenSongs_thenFolders() {
        // Voice playback starts the first result, so YouTube Music's own top
        // answer leads even ahead of the plain song list.
        val results = FfiSearchResults(
            top = card("Top tune", FfiTargetKind.SONG, "top1", songTrack = track("top1")),
            showingFor = null,
            didYouMean = null,
            songs = listOf(track("top1"), track("s1")),
            videos = listOf(track("s1"), track("v1")),
            albums = listOf(card("Record", FfiTargetKind.ALBUM, "MP1")),
            artists = listOf(card("Band", FfiTargetKind.ARTIST, "UC1")),
            playlists = listOf(card("Mix", FfiTargetKind.PLAYLIST, "PL1")),
        )

        assertEquals(
            listOf(
                "top1",
                "s1",
                "v1",
                AutoLibrary.collectionId(true, "MP1"),
                AutoLibrary.artistId("UC1"),
                AutoLibrary.collectionId(false, "PL1"),
            ),
            AutoLibrary.searchEntries(results).map { it.mediaId },
        )

        // An album on top is itself playable whole, so it still leads.
        val albumTop = results.copy(
            top = card("Top record", FfiTargetKind.ALBUM, "MPT"),
            songs = listOf(track("s1")),
            videos = emptyList(),
        )
        assertEquals(
            AutoLibrary.collectionId(true, "MPT"),
            AutoLibrary.searchEntries(albumTop).first().mediaId,
        )
    }

    @Test
    fun expansionTrackIds_deduplicatesCapsAndSkipsFolders() {
        val entries = listOf(
            AutoLibrary.trackEntry(track("a")),
            AutoLibrary.folderEntry(AutoLibrary.HOME_ID, "Home"),
            AutoLibrary.trackEntry(track("a")),
            AutoLibrary.trackEntry(track("b")),
            AutoLibrary.trackEntry(track("c")),
        )
        assertEquals(listOf("a", "b", "c"), AutoLibrary.expansionTrackIds(entries))
        assertEquals(listOf("a", "b"), AutoLibrary.expansionTrackIds(entries, cap = 2))
        assertEquals(emptyList<String>(), AutoLibrary.expansionTrackIds(entries, cap = 0))
    }

    @Test
    fun streamPlaceholder_roundTripsOnlyForItsOwnScheme() {
        val uri = AutoLibrary.streamPlaceholderUri("dQw4w9WgXcQ")
        assertTrue(AutoLibrary.isStreamPlaceholder(uri))
        assertEquals("dQw4w9WgXcQ", AutoLibrary.streamPlaceholderId(uri))
        assertNull(AutoLibrary.streamPlaceholderId("https://example.com/dQw4w9WgXcQ"))
        assertNull(AutoLibrary.streamPlaceholderId("ytmrs-stream:///"))
    }

    @Test
    fun browseCache_servesFreshEntries_expiresThem_andIndexesTracks() {
        var now = 1_000L
        val cache = AutoBrowseCache(ttlMs = 100L, nowMs = { now })
        val entries = listOf(AutoLibrary.trackEntry(track("a")))

        assertNull(cache.cachedChildren(AutoLibrary.HOME_ID))
        cache.putChildren(AutoLibrary.HOME_ID, entries)
        assertEquals(entries, cache.cachedChildren(AutoLibrary.HOME_ID))
        assertEquals(entries.first(), cache.entry("a"))
        assertEquals("a", cache.track("a")?.id)

        now += 101L
        assertNull(cache.cachedChildren(AutoLibrary.HOME_ID))

        cache.putSearch("query", entries)
        assertEquals(entries, cache.cachedSearch("query"))
        now += 101L
        assertNull(cache.cachedSearch("query"))
    }
}
