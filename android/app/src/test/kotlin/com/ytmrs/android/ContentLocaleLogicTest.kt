package com.ytmrs.android

import com.ytmrs.android.core.deviceContentLocaleOf
import com.ytmrs.android.core.initialContentLocaleIsAuto
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentLocaleLogicTest {

    @Test
    fun deviceContentLocaleOf_takesLanguageTagAndCountry() {
        assertEquals("vi-VN", deviceContentLocaleOf(Locale("vi", "VN")).languageTag)
        assertEquals("VN", deviceContentLocaleOf(Locale("vi", "VN")).country)
        assertEquals("en-GB", deviceContentLocaleOf(Locale("en", "GB")).languageTag)
        assertEquals("GB", deviceContentLocaleOf(Locale("en", "GB")).country)
    }

    @Test
    fun initialContentLocaleIsAuto_nothingSavedYet_isAuto() {
        assertTrue(initialContentLocaleIsAuto(null, null))
        assertTrue(initialContentLocaleIsAuto("", ""))
    }

    @Test
    fun initialContentLocaleIsAuto_onlyHalfSaved_isAuto() {
        assertTrue(initialContentLocaleIsAuto("vi", null))
        assertTrue(initialContentLocaleIsAuto(null, "VN"))
        assertTrue(initialContentLocaleIsAuto("  ", "VN"))
    }

    @Test
    fun initialContentLocaleIsAuto_handPickedPair_isManual() {
        assertFalse(initialContentLocaleIsAuto("vi", "VN"))
        assertFalse(initialContentLocaleIsAuto("en", "US"))
    }
}
