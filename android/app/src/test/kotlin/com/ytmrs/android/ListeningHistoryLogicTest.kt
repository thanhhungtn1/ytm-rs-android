package com.ytmrs.android

import com.ytmrs.android.history.ListeningHistoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningHistoryLogicTest {

    @Test
    fun countsAsPlay_matchesUpstreamRules() {
        // Too short (< 30s) never counts even if heard in full.
        assertFalse(ListeningHistoryStore.countsAsPlay(heardMs = 25_000L, lengthMs = 25_000L))

        // Standard 3-minute song counts at 90s (half), not 89s.
        assertFalse(ListeningHistoryStore.countsAsPlay(heardMs = 89_999L, lengthMs = 180_000L))
        assertTrue(ListeningHistoryStore.countsAsPlay(heardMs = 90_000L, lengthMs = 180_000L))

        // Long 12-minute track counts at 4 minutes (240s cap).
        assertFalse(ListeningHistoryStore.countsAsPlay(heardMs = 239_999L, lengthMs = 720_000L))
        assertTrue(ListeningHistoryStore.countsAsPlay(heardMs = 240_000L, lengthMs = 720_000L))

        // Unknown track length counts after 4 minutes.
        assertFalse(ListeningHistoryStore.countsAsPlay(heardMs = 239_999L, lengthMs = null))
        assertTrue(ListeningHistoryStore.countsAsPlay(heardMs = 240_000L, lengthMs = null))
    }

    @Test
    fun isSkippedPlay_onlyFlagsShortChangedPlays() {
        assertTrue(ListeningHistoryStore.isSkippedPlay(heardMs = 12_000L, ended = "changed"))
        assertFalse(ListeningHistoryStore.isSkippedPlay(heardMs = 30_000L, ended = "changed"))
        assertFalse(ListeningHistoryStore.isSkippedPlay(heardMs = 5_000L, ended = "done"))
        assertFalse(ListeningHistoryStore.isSkippedPlay(heardMs = 5_000L, ended = "stopped"))
    }

    @Test
    fun formatListeningDuration_scalesCleanly() {
        assertEquals("< 1 min", ListeningHistoryStore.formatListeningDuration(0L))
        assertEquals("< 1 min", ListeningHistoryStore.formatListeningDuration(59_000L))
        assertEquals("45 min", ListeningHistoryStore.formatListeningDuration(45 * 60_000L))
        assertEquals("2h 05m", ListeningHistoryStore.formatListeningDuration(125 * 60_000L))
    }

    @Test
    fun formatHistoryJsonLine_emitsExpectedJsonFields() {
        val json = ListeningHistoryStore.formatHistoryJsonLine(
            startedMs = 1_700_000_000_000L,
            utcOffsetMin = 420,
            videoId = "abc123",
            title = "Song \"One\"",
            artists = listOf("Artist A", "Artist B"),
            album = null,
            heardMs = 120_000L,
            lengthMs = 200_000L,
            ended = "done",
        )
        assertTrue(json.contains("\"started_ms\":1700000000000"))
        assertTrue(json.contains("\"utc_offset_min\":420"))
        assertTrue(json.contains("\"video_id\":\"abc123\""))
        assertTrue(json.contains("\"title\":\"Song \\\"One\\\"\""))
        assertTrue(json.contains("\"artists\":[\"Artist A\",\"Artist B\"]"))
        assertTrue(json.contains("\"album\":null"))
        assertTrue(json.contains("\"heard_ms\":120000"))
        assertTrue(json.contains("\"length_ms\":200000"))
        assertTrue(json.contains("\"ended\":\"done\""))
        assertTrue(json.contains("\"counted\":true"))
        assertTrue(json.contains("\"skipped\":false"))
    }
}
