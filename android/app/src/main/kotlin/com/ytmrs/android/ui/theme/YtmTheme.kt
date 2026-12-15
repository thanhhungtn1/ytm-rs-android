package com.ytmrs.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ytmrs.android.R

/**
 * Core visual design tokens matching `assets/themes/presets/ytm-rs.json` and `src/theme.rs`.
 */
object YtmTokens {
    val Bg = Color(0xFF0C0A0E)
    val Text = Color(0xFFF2F0F5)
    val TextDim = Color(0xFFB2ACBA)
    val TextFaint = Color(0xFF827C8C)
    val AccentDefault = Color(0xFFFF3048)

    val GlassBar = Color(0x8C18141E)
    val GlassSidebar = Color(0x6614101A)
    val GlassPanel = Color(0xC716121C)
    val GlassBorder = Color(0x14FFFFFF)

    val RadiusCover = 12.dp
    val RadiusCard = 8.dp
    val RadiusThumb = 5.dp
    val RadiusPanel = 14.dp
    val RadiusPlayerBar = 18.dp
    val RadiusSearchPill = 21.dp

    val CoverShape = RoundedCornerShape(RadiusCover)
    val CardShape = RoundedCornerShape(RadiusCard)
    val ThumbShape = RoundedCornerShape(RadiusThumb)
    val PanelShape = RoundedCornerShape(RadiusPanel)
    val PlayerBarShape = RoundedCornerShape(RadiusPlayerBar)
    val SearchPillShape = RoundedCornerShape(RadiusSearchPill)
}

/** Fixed accent choices (Settings › Accent color); "cover" follows the artwork. */
val ACCENT_CHOICES: List<Pair<String, Long>> = listOf(
    "red" to 0xFFFF3048,
    "orange" to 0xFFFF8A3D,
    "amber" to 0xFFFFB020,
    "green" to 0xFF2FBF71,
    "teal" to 0xFF14B8A6,
    "blue" to 0xFF3D8BFF,
    "purple" to 0xFF9B5CFF,
    "pink" to 0xFFFF5CA8,
)

val ACCENT_LABELS: Map<String, String> = mapOf(
    "cover" to "Cover art",
    "red" to "Red",
    "orange" to "Orange",
    "amber" to "Amber",
    "green" to "Green",
    "teal" to "Teal",
    "blue" to "Blue",
    "purple" to "Purple",
    "pink" to "Pink",
)

/** The lyrics font choices (Settings › Lyrics font, desktop #952): key, label, family. */
val LyricsFontChoices: List<Pair<String, String>> = listOf(
    "inter" to "Inter",
    "serif" to "Serif",
    "monospace" to "Monospace",
    "sans" to "System sans",
)

/** Now Playing cover shape choices (Settings › Now playing cover): key, label. */
val NowPlayingCoverChoices: List<Pair<String, String>> = listOf(
    "rounded" to "Rounded",
    "record" to "Spinning record",
)

/** Spinning-record speeds (Settings › Spinning speed): seconds per revolution, label. */
val SpinningSpeedChoices: List<Pair<Int, String>> = listOf(
    15 to "15s per turn",
    30 to "30s per turn",
    60 to "60s per turn",
    120 to "120s per turn",
)

/** A stored spinning speed outside the choices (e.g. from an older build) reads as the desktop default. */
fun normalizeSpinningSpeedSecs(secs: Int): Int =
    if (SpinningSpeedChoices.any { it.first == secs }) secs else 60

/** The font family a lyrics-font [key] names; unknown keys fall back to Inter. */
fun lyricsFontFamily(key: String?): FontFamily = when (key) {
    "serif" -> FontFamily.Serif
    "monospace" -> FontFamily.Monospace
    "sans" -> FontFamily.SansSerif
    else -> InterFontFamily
}

val InterFontFamily = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

private fun ytmTypography(fontFamily: FontFamily) = Typography(
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        color = YtmTokens.Text,
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = YtmTokens.Text,
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = YtmTokens.Text,
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = YtmTokens.Text,
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = YtmTokens.TextDim,
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = YtmTokens.TextFaint,
    ),
)

/**
 * 10-foot scale for the Android TV shell. The phone theme only defines the six
 * styles it uses, so TV text fell back to Material's 11-14sp defaults.
 */
val YtmTvTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        color = YtmTokens.Text,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        color = YtmTokens.Text,
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 39.sp,
        color = YtmTokens.Text,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 27.sp,
        lineHeight = 34.sp,
        color = YtmTokens.Text,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 29.sp,
        color = YtmTokens.Text,
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        color = YtmTokens.Text,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        color = YtmTokens.Text,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        color = YtmTokens.TextDim,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = YtmTokens.TextDim,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = YtmTokens.Text,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = YtmTokens.TextFaint,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = YtmTokens.TextFaint,
    ),
)

@Composable
fun YtmTheme(
    accent: Color = YtmTokens.AccentDefault,
    appFont: String = "inter",
    content: @Composable () -> Unit,
) {
    val colors = darkColorScheme(
        primary = accent,
        onPrimary = YtmTokens.Text,
        secondary = accent,
        background = YtmTokens.Bg,
        onBackground = YtmTokens.Text,
        surface = YtmTokens.GlassPanel,
        onSurface = YtmTokens.Text,
        surfaceVariant = YtmTokens.GlassBar,
        onSurfaceVariant = YtmTokens.TextDim,
        outline = YtmTokens.GlassBorder,
    )
    MaterialTheme(
        colorScheme = colors,
        typography = ytmTypography(lyricsFontFamily(appFont)),
        content = content,
    )
}
