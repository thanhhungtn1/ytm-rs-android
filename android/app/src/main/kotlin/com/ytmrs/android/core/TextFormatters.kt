package com.ytmrs.android.core

/**
 * Pure text helpers ported from desktop `src/i18n.rs` / `src/ui/widgets.rs`, kept free of
 * Compose so they unit-test on the JVM.
 */

/**
 * How [localeTag] shortens a large count: each unit's size and what's written after the
 * number, smallest first (CLDR's short forms). Below the first unit a count is written in
 * full, grouped. English's K, M and B mean other sizes elsewhere: "M" is a billion in
 * Indonesian, "B" a thousand in Turkish (desktop #845).
 */
private fun countUnits(localeTag: String): List<Pair<Double, String>> {
    val tag = localeTag.replace('_', '-')
    when {
        tag.equals("zh-TW", ignoreCase = true) -> return listOf(1e4 to "萬", 1e8 to "億", 1e12 to "兆")
        tag.equals("pt-PT", ignoreCase = true) -> return listOf(1e3 to " mil", 1e6 to " M", 1e9 to " mM")
    }
    return when (tag.substringBefore('-').lowercase()) {
        "ar" -> listOf(1e3 to " ألف", 1e6 to " مليون", 1e9 to " مليار")
        "de" -> listOf(1e3 to " Tsd.", 1e6 to " Mio.", 1e9 to " Mrd.")
        "es" -> listOf(1e3 to " mil", 1e6 to " M", 1e9 to " mil M")
        "fr" -> listOf(1e3 to " k", 1e6 to " M", 1e9 to " Md")
        "hi" -> listOf(1e3 to " हज़ार", 1e5 to " लाख", 1e7 to " क॰", 1e9 to " अ॰")
        "id" -> listOf(1e3 to " rb", 1e6 to " jt", 1e9 to " M")
        "it" -> listOf(1e6 to " Mln", 1e9 to " Mrd")
        "ja" -> listOf(1e4 to "万", 1e8 to "億", 1e12 to "兆")
        "ko" -> listOf(1e3 to "천", 1e4 to "만", 1e8 to "억", 1e12 to "조")
        "nl" -> listOf(1e3 to "K", 1e6 to " mln.", 1e9 to " mld.")
        "pl" -> listOf(1e3 to " tys.", 1e6 to " mln", 1e9 to " mld")
        "pt" -> listOf(1e3 to " mil", 1e6 to " mi", 1e9 to " bi")
        "ru" -> listOf(1e3 to " тыс.", 1e6 to " млн", 1e9 to " млрд")
        "tr" -> listOf(1e3 to " B", 1e6 to " Mn", 1e9 to " Mr")
        "uk" -> listOf(1e3 to " тис.", 1e6 to " млн", 1e9 to " млрд")
        "vi" -> listOf(1e3 to " N", 1e6 to " Tr", 1e9 to " T")
        "zh" -> listOf(1e4 to "万", 1e8 to "亿")
        else -> listOf(1e3 to "K", 1e6 to "M", 1e9 to "B")
    }
}

private fun decimalComma(language: String): Boolean =
    language.substringBefore('-').lowercase() in setOf("de", "es", "fr", "id", "it", "nl", "pl", "pt", "ru", "tr", "uk", "vi")

/** `n` shortened as [localeTag]'s language writes it: "1.3K", "1,5 Mio.", "55 jt", "37億". */
fun compactCount(n: ULong, localeTag: String): String {
    val language = localeTag.replace('_', '-').substringBefore('-').lowercase()
    val units = countUnits(localeTag)
    val value = n.toDouble()
    var at = units.indexOfLast { value >= it.first }
    if (at < 0) {
        // Written in full, grouped by the language's separator ("12.345", "9,999").
        val mark = if (decimalComma(language)) '.' else ','
        val digits = n.toString()
        val sb = StringBuilder()
        digits.forEachIndexed { i, c ->
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append(mark)
            sb.append(c)
        }
        return sb.toString()
    }
    fun rounded(index: Int): String {
        val v = value / units[index].first
        // "6M", not "6.0M"; three significant figures and up need no decimal.
        val s = if (v >= 99.95) String.format(java.util.Locale.US, "%.0f", v) else String.format(java.util.Locale.US, "%.1f", v)
        return s.removeSuffix(".0")
    }
    var s = rounded(at)
    // The unit the number rounds into: 999,950 is "1M", not "1000K".
    if (at + 1 < units.size && s.toDouble() * units[at].first >= units[at + 1].first) {
        at += 1
        s = rounded(at)
    }
    val decimal = if (decimalComma(language)) s.replace('.', ',') else s
    return decimal + units[at].second
}

/** "Oct 24, 2009", as desktop Song info shows an upload date (days since 1970-01-01). */
fun formatUploadDate(epochDay: Long): String =
    java.time.LocalDate.ofEpochDay(epochDay)
        .format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US))

/** One clickable piece of a description's closing credit: words and the address after them. */
data class CreditPart(val words: String, val url: String?)

/**
 * A description's closing credit, as YouTube Music writes one under text that's Wikipedia's:
 * "From Wikipedia (https://…) under Creative Commons … (http://…)". Returns the text above
 * that line and the line in pieces. No pieces when there's no such line (desktop #811).
 */
fun splitCredit(text: String): Pair<String, List<CreditPart>> {
    val trimmed = text.trimEnd()
    val start = trimmed.lastIndexOf('\n').let { if (it < 0) 0 else it + 1 }
    val line = trimmed.substring(start)
    if (!line.contains("wikipedia.org/")) return trimmed to emptyList()
    val parts = mutableListOf<CreditPart>()
    var rest = line
    while (true) {
        val open = listOf("(https://", "(http://").mapNotNull { rest.indexOf(it).takeIf { i -> i >= 0 } }.minOrNull() ?: break
        // An article's address can have brackets of its own ("Prince_(musician)").
        var depth = 0
        var close = -1
        for (i in open until rest.length) {
            when (rest[i]) {
                '(' -> depth++
                ')' -> depth--
            }
            if (depth == 0) {
                close = open + (i - open)
                break
            }
        }
        if (close < 0) break
        parts += CreditPart(rest.substring(0, open).trim(), rest.substring(open + 1, close))
        rest = rest.substring(close + 1)
    }
    if (parts.isEmpty()) return trimmed to parts
    if (rest.isNotBlank()) parts += CreditPart(rest.trim(), null)
    return trimmed.substring(0, start).trimEnd() to parts
}
