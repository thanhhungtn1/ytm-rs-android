package com.ytmrs.android

import com.ytmrs.android.ui.theme.SpinningSpeedChoices
import com.ytmrs.android.ui.theme.normalizeSpinningSpeedSecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpinningSpeedTest {

    @Test
    fun knownSpeeds_passThrough() {
        for (secs in listOf(15, 30, 60, 120)) {
            assertEquals(secs, normalizeSpinningSpeedSecs(secs))
        }
    }

    @Test
    fun unknownSpeeds_fallBackToTheDesktopDefault() {
        assertEquals(60, normalizeSpinningSpeedSecs(0))
        assertEquals(60, normalizeSpinningSpeedSecs(45))
        assertEquals(60, normalizeSpinningSpeedSecs(999))
        assertEquals(60, normalizeSpinningSpeedSecs(-30))
    }

    @Test
    fun choices_includeTheDefault() {
        assertTrue(SpinningSpeedChoices.any { it.first == 60 })
        assertTrue(SpinningSpeedChoices.all { it.second.endsWith("per turn") })
    }
}
