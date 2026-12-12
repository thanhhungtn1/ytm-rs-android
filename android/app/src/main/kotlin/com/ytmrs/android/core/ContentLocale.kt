package com.ytmrs.android.core

import android.content.Context
import java.util.Locale

/**
 * The device's own locale, as Settings › Song info's automatic choice: its
 * language tag and region from system settings (including Android 13+'s
 * per-app language, which the configuration already reflects), never a
 * location permission. ytm-core maps these to the language/country YouTube
 * lists, falling back to en/US per side.
 */
data class DeviceContentLocale(val languageTag: String, val country: String)

fun deviceContentLocaleOf(locale: Locale): DeviceContentLocale =
    DeviceContentLocale(languageTag = locale.toLanguageTag(), country = locale.country)

fun deviceContentLocale(context: Context): DeviceContentLocale =
    deviceContentLocaleOf(context.resources.configuration.locales.get(0) ?: Locale.getDefault())

/**
 * Whether Song info starts automatic: nothing hand-picked saved yet (or only
 * half of a pair, which the app never writes). Manual picks are saved as a
 * pair and win over the device, like desktop's saved codes.
 */
fun initialContentLocaleIsAuto(savedLanguage: String?, savedCountry: String?): Boolean =
    savedLanguage.isNullOrBlank() || savedCountry.isNullOrBlank()
