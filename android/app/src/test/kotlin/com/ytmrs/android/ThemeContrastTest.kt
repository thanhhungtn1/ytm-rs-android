package com.ytmrs.android

import androidx.compose.ui.graphics.Color
import com.ytmrs.android.ui.theme.ACCENT_CHOICES
import com.ytmrs.android.ui.theme.accentSurface
import com.ytmrs.android.ui.theme.contrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    @Test
    fun presetAccentsClearAaForOnAccentContent() {
        for ((name, argb) in ACCENT_CHOICES) {
            val surface = accentSurface(Color(argb))
            val ratio = contrastRatio(surface.container, surface.content)
            assertTrue("$name contrast ratio $ratio is below 4.5", ratio >= 4.5f)
        }
    }

    @Test
    fun darkAndMidToneAccentsAreAdjustedToClearAa() {
        val samples = listOf(
            "pure blue" to Color(0xFF0000FF),
            "deep green" to Color(0xFF158A15),
            "deep purple" to Color(0xFF800080),
            "near black" to Color(0xFF0A0A0A),
            "near white" to Color(0xFFFFFFFF),
        )
        for ((name, accent) in samples) {
            val surface = accentSurface(accent)
            val ratio = contrastRatio(surface.container, surface.content)
            assertTrue("$name contrast ratio $ratio is below 4.5", ratio >= 4.5f)
        }
    }
}
