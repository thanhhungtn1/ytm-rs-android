package com.ytmrs.android

import com.ytmrs.android.auth.SessionStore
import com.ytmrs.android.core.CreditPart
import com.ytmrs.android.core.compactCount
import com.ytmrs.android.core.formatUploadDate
import com.ytmrs.android.core.splitCredit
import com.ytmrs.android.ui.components.formatDurationMs
import com.ytmrs.android.ui.components.formatDurationSeconds
import com.ytmrs.android.ui.mergeMadePlaylists
import com.ytmrs.android.ui.parsePlaylistImport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiTargetKind

class TextFormattersTest {

    @Test
    fun counts_roundIntoTheNextUnit() {
        fun en(n: ULong) = compactCount(n, "en-US")
        assertEquals("999", en(999u))
        assertEquals("1K", en(1_000u))
        assertEquals("1.3K", en(1_260u))
        assertEquals("100K", en(99_960u))
        assertEquals("123K", en(123_456u))
        assertEquals("999K", en(999_499u))
        assertEquals("1M", en(999_500u))
        assertEquals("1M", en(999_950u))
        assertEquals("6M", en(6_000_000u))
        assertEquals("1B", en(999_960_000u))
        assertEquals("3.6B", en(3_600_000_000u))
        assertEquals("1234B", en(1_234_000_000_000u))
    }

    @Test
    fun counts_takeTheLanguagesUnits() {
        // The two that English's letters got wrong (desktop #845).
        assertEquals("55 jt", compactCount(55_000_000u, "id-ID"))
        assertEquals("3,7 Mr", compactCount(3_700_000_000u, "tr-TR"))
        assertEquals("3,7 B", compactCount(3_700u, "tr-TR"))
        assertEquals("1,5 Mio.", compactCount(1_500_000u, "de-DE"))
        assertEquals("1,5 тыс.", compactCount(1_500u, "ru-RU"))
        assertEquals("2,4 M", compactCount(2_400_000u, "fr-FR"))
        assertEquals("2 mi", compactCount(2_000_000u, "pt-BR"))
        assertEquals("2 M", compactCount(2_000_000u, "pt-PT"))
        assertEquals("37亿", compactCount(3_700_000_000u, "zh-CN"))
        assertEquals("37億", compactCount(3_700_000_000u, "zh-TW"))
    }

    @Test
    fun counts_groupByTenThousandsWhereTheLanguageDoes() {
        assertEquals("9,999", compactCount(9_999u, "ja-JP"))
        assertEquals("1.5万", compactCount(15_000u, "ja-JP"))
        assertEquals("9996万", compactCount(99_960_000u, "ja-JP"))
        assertEquals("1億", compactCount(99_996_000u, "ja-JP"))
        assertEquals("37億", compactCount(3_700_000_000u, "ja-JP"))
        assertEquals("1.5천", compactCount(1_500u, "ko-KR"))
        assertEquals("1만", compactCount(9_960u, "ko-KR"))
        assertEquals("1 लाख", compactCount(99_960u, "hi-IN"))
        assertEquals("2.5 क॰", compactCount(25_000_000u, "hi-IN"))
        // Italian has no short word for thousands: they're written in full.
        assertEquals("12.345", compactCount(12_345u, "it-IT"))
        assertEquals("1,5 Mln", compactCount(1_500_000u, "it-IT"))
    }

    @Test
    fun wikipediaCredit_comesOffTheEndInPieces() {
        val d = "A singer.\nBorn in 1977.\n\nFrom Wikipedia (https://en.wikipedia.org/wiki/Shakira) under Creative Commons Attribution CC-BY-SA 3.0 (http://creativecommons.org/licenses/by-sa/3.0/legalcode)\n"
        val (body, parts) = splitCredit(d)
        assertEquals("A singer.\nBorn in 1977.", body)
        assertEquals(
            listOf(
                CreditPart("From Wikipedia", "https://en.wikipedia.org/wiki/Shakira"),
                CreditPart("under Creative Commons Attribution CC-BY-SA 3.0", "http://creativecommons.org/licenses/by-sa/3.0/legalcode"),
            ),
            parts,
        )
    }

    @Test
    fun anAddressWithBrackets_staysWhole() {
        val (body, parts) = splitCredit("Bio\n\nFrom Wikipedia (https://en.wikipedia.org/wiki/Prince_(musician)) under CC (http://c.org/x).")
        assertEquals("Bio", body)
        assertEquals(CreditPart("From Wikipedia", "https://en.wikipedia.org/wiki/Prince_(musician)"), parts[0])
        assertEquals(CreditPart(".", null), parts[2])
    }

    @Test
    fun textWithoutACredit_isLeftAlone() {
        val (body, parts) = splitCredit("Just a bio.\nNo credit here.")
        assertEquals("Just a bio.\nNo credit here.", body)
        assertTrue(parts.isEmpty())
    }

    @Test
    fun playlistImport_readsOurCsvExport() {
        // The shape playlist_export::render_csv writes (BOM, quoted fields, CRLF).
        val csv = "\uFEFFposition,title,artists,album,durationSeconds,videoId,url\r\n" +
            "1,\"Tokyo, \"\"live\"\"\",\"Bjork, Sigur Ros\",\"\",125,\"abc12345678\",\"https://music.youtube.com/watch?v=abc12345678\"\r\n" +
            "2,Plain title,Someone,,90,,\r\n"
        val rows = parsePlaylistImport(csv)
        assertEquals(2, rows.size)
        assertEquals("Tokyo, \"live\"", rows[0].title)
        assertEquals("Bjork, Sigur Ros", rows[0].artists)
        assertEquals(125, rows[0].durationSecs)
        assertEquals("abc12345678", rows[0].videoId)
        assertEquals("Plain title", rows[1].title)
        assertEquals(90, rows[1].durationSecs)
        assertEquals(null, rows[1].videoId)
    }

    @Test
    fun playlistImport_readsPlainTitleArtistCsv() {
        val rows = parsePlaylistImport("title,artists,duration\n\"Song, One\",The Band,200\n")
        assertEquals(1, rows.size)
        assertEquals("Song, One", rows[0].title)
        assertEquals("The Band", rows[0].artists)
        assertEquals(200, rows[0].durationSecs)
    }

    private fun playlistCard(id: String) = FfiCard(
        title = id,
        subtitle = "",
        thumbUrl = null,
        targetKind = FfiTargetKind.PLAYLIST,
        targetId = id,
        explicit = false,
        isRound = false,
        songTrack = null,
    )

    @Test
    fun aPlaylistMadeHere_staysListedUntilTheLibraryHasIt() {
        val now = 1_000_000L
        // A library loaded before YouTube Music lists them: both are put in, the newer
        // first, after Liked Music.
        val made = mutableListOf(playlistCard("PLa") to now, playlistCard("PLb") to now)
        val listed = listOf(playlistCard("LM"), playlistCard("PLold"))
        assertEquals(listOf("LM", "PLb", "PLa", "PLold"), mergeMadePlaylists(listed, made, now).map { it.title })
        assertEquals(2, made.size)
        // Putting them in again doesn't double them.
        val again = mergeMadePlaylists(listOf(playlistCard("LM"), playlistCard("PLb"), playlistCard("PLa"), playlistCard("PLold")), made, now)
        assertEquals(listOf("LM", "PLb", "PLa", "PLold"), again.map { it.title })
        // Once the library lists one itself, its own card is the one shown.
        val madeOne = mutableListOf(playlistCard("PLa") to now)
        val listedOwn = listOf(playlistCard("LM"), playlistCard("PLa"), playlistCard("PLold"))
        assertEquals(listOf("LM", "PLa", "PLold"), mergeMadePlaylists(listedOwn, madeOne, now).map { it.title })
        assertTrue(madeOne.isEmpty())
        // One it never lists (deleted elsewhere, say) is let go after a while.
        val madeOld = mutableListOf(playlistCard("PLa") to now)
        val after = mergeMadePlaylists(listOf(playlistCard("LM")), madeOld, now + 121_000L)
        assertEquals(listOf("LM"), after.map { it.title })
        assertTrue(madeOld.isEmpty())
    }

    @Test
    fun durationFormatting_usesHoursWhenHourOrMore() {
        assertEquals("", formatDurationSeconds(null))
        assertEquals("0:00", formatDurationSeconds(0u))
        assertEquals("1:05", formatDurationSeconds(65u))
        assertEquals("59:59", formatDurationSeconds(3599u))
        assertEquals("1:00:00", formatDurationSeconds(3600u))
        assertEquals("1:01:01", formatDurationSeconds(3661u))
        assertEquals("2:02:05", formatDurationSeconds(7325u))

        assertEquals("0:00", formatDurationMs(0L))
        assertEquals("1:05", formatDurationMs(65_000L))
        assertEquals("59:59", formatDurationMs(3_599_000L))
        assertEquals("1:00:00", formatDurationMs(3_600_000L))
        assertEquals("2:02:05", formatDurationMs(7_325_000L))
    }

    @Test
    fun lyricsSkipLanguages_matchesBaseTagsAndLegacyCodes() {
        assertEquals("he", SessionStore.normalizeLangBase("iw-IL"))
        assertEquals("id", SessionStore.normalizeLangBase("IN_ID"))
        assertEquals("zh", SessionStore.normalizeLangBase("zh-Hant-TW"))
        assertEquals("fil", SessionStore.normalizeLangBase("tl-PH"))

        val skip = setOf("en", "he", "zh")
        assertTrue(SessionStore.shouldTranslateLyrics(null, skip))
        assertFalse(SessionStore.shouldTranslateLyrics("en-US", skip))
        assertFalse(SessionStore.shouldTranslateLyrics("iw-IL", skip))
        assertFalse(SessionStore.shouldTranslateLyrics("zh-Hans", skip))
        assertTrue(SessionStore.shouldTranslateLyrics("ja", skip))
    }

    @Test
    fun lyricsTargetAndFallback_swapWhenLyricsAreAlreadyInTheMainLanguage() {
        assertEquals("en", SessionStore.lyricsTargetLanguage("ja", "en", null))
        assertEquals("en", SessionStore.lyricsTargetLanguage("en-US", "en", null))
        assertEquals("en", SessionStore.lyricsTargetLanguage(null, "en", null))
        assertEquals(null, SessionStore.lyricsFallbackFor("ja", "en", null))
        // Picked Turkish as fallback: English lyrics get Turkish, Turkish lyrics get English.
        assertEquals("tr", SessionStore.lyricsTargetLanguage("en", "en", "tr"))
        assertEquals("en", SessionStore.lyricsFallbackFor("en-US", "en", "tr"))
        assertEquals("tr", SessionStore.lyricsFallbackFor("ja", "en", "tr"))
        assertEquals("en", SessionStore.lyricsTargetLanguage("tr-TR", "en", "tr"))
        assertEquals("tr", SessionStore.lyricsFallbackFor("tr-TR", "en", "tr"))
        // Same base language between main and fallback keeps the main target.
        assertEquals("en", SessionStore.lyricsTargetLanguage("tr", "en", "en-US"))
        assertEquals(null, SessionStore.lyricsFallbackFor("tr", "en", "en-US"))
        // Legacy / Google aliases still compare by base language.
        assertEquals("en", SessionStore.lyricsTargetLanguage("tl", "fil", "en"))
        assertEquals("fil", SessionStore.lyricsTargetLanguage("en", "fil", "tl"))
    }

    @Test
    fun detectedLyricsLanguage_isHiddenWhenSkipped() {
        val skip = setOf("de")
        assertTrue(SessionStore.lyricsTranslationVisible(true, "fr", skip))
        assertTrue(SessionStore.lyricsTranslationVisible(true, null, skip))
        assertFalse(SessionStore.lyricsTranslationVisible(true, "de-DE", skip))
        assertFalse(SessionStore.lyricsTranslationVisible(false, "fr", skip))
        assertTrue(SessionStore.lyricsTranslationVisible(true, "de", emptySet()))
    }

    @Test
    fun uploadDate_isFormattedLikeDesktop() {
        assertEquals("Jan 1, 1970", formatUploadDate(0L))
        assertEquals("Oct 24, 2009", formatUploadDate(java.time.LocalDate.of(2009, 10, 24).toEpochDay()))
    }
}
