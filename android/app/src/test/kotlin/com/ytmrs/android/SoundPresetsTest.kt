package com.ytmrs.android

import com.ytmrs.android.media.SoundPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundPresetsTest {

    @Test
    fun presets_matchDesktopCurves() {
        // Desktop src/audio/eq.rs PRESETS, in band order.
        assertEquals(List(10) { 0f }, SoundPresets.gainsFor("flat"))
        assertEquals(listOf(6f, 5f, 4f, 2f, 0.5f, 0f, 0f, 0f, 0f, 0f), SoundPresets.gainsFor("bass-boost"))
        assertEquals(listOf(5f, 4f, 2f, 0f, 0f, 0f, 0f, 1f, 3f, 4f), SoundPresets.gainsFor("late-night"))
        assertEquals(List(10) { 0f }, SoundPresets.gainsFor("no-such-preset"))
        assertEquals("Bass boost", SoundPresets.labelFor("bass-boost"))
    }

    @Test
    fun gainForFreq_picksNearestBand() {
        // Exact band centres take that band's gain.
        assertEquals(6f, SoundPresets.gainForFreq("bass-boost", 31), 0.001f)
        assertEquals(0f, SoundPresets.gainForFreq("bass-boost", 16000), 0.001f)
        // Between centres, the nearer (log scale) wins: 90 Hz is past the 62.5/125
        // geometric mean (~88 Hz), so it takes the 125 Hz band's gain.
        assertEquals(4f, SoundPresets.gainForFreq("bass-boost", 90), 0.001f)
        assertEquals(5f, SoundPresets.gainForFreq("bass-boost", 80), 0.001f)
        assertEquals(4f, SoundPresets.gainForFreq("bass-boost", 110), 0.001f)
        assertTrue(SoundPresets.PRESETS.size == 10)
        assertTrue(SoundPresets.BANDS_HZ.size == 10)
    }
}
