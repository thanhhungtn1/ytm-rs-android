package com.ytmrs.android.media

/**
 * Equalizer presets and band layout, mirroring desktop `src/audio/eq.rs`: ten octave
 * bands and the same named curves. Android's system [android.media.audiofx.Equalizer]
 * has its own band count/frequencies, so gains are mapped by nearest centre frequency.
 */
object SoundPresets {
    /** Desktop band centres in Hz, an octave apart. */
    val BANDS_HZ: List<Double> = listOf(31.25, 62.5, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)

    /** Key, label, gains in band order (dB). */
    val PRESETS: List<Triple<String, String, List<Float>>> = listOf(
        Triple("flat", "Flat", List(10) { 0f }),
        Triple("bass-boost", "Bass boost", listOf(6f, 5f, 4f, 2f, 0.5f, 0f, 0f, 0f, 0f, 0f)),
        Triple("treble-boost", "Treble boost", listOf(0f, 0f, 0f, 0f, 0f, 0.5f, 2f, 4f, 5f, 6f)),
        Triple("vocal", "Vocal", listOf(-2f, -2f, -1f, 0f, 2f, 3f, 3f, 2f, 0f, -1f)),
        Triple("rock", "Rock", listOf(4f, 3f, 2f, 0f, -1f, -1f, 1f, 2f, 3f, 4f)),
        Triple("pop", "Pop", listOf(-1f, 1f, 2f, 3f, 2f, 0f, -1f, -1f, 1f, 1f)),
        Triple("electronic", "Electronic", listOf(5f, 4f, 1f, 0f, -2f, 0f, 1f, 2f, 4f, 5f)),
        Triple("acoustic", "Acoustic", listOf(3f, 3f, 2f, 1f, 1f, 1f, 2f, 2f, 2f, 2f)),
        Triple("classical", "Classical", listOf(3f, 2f, 1f, 0f, 0f, 0f, -1f, 1f, 2f, 3f)),
        Triple("late-night", "Late night", listOf(5f, 4f, 2f, 0f, 0f, 0f, 0f, 1f, 3f, 4f)),
    )

    fun gainsFor(key: String?): List<Float> =
        PRESETS.firstOrNull { it.first == key }?.third ?: PRESETS[0].third

    fun labelFor(key: String?): String =
        PRESETS.firstOrNull { it.first == key }?.second ?: "Flat"

    /** The desktop gain (dB) for a device band centred at [freqHz] (nearest, log scale). */
    fun gainForFreq(presetKey: String?, freqHz: Int): Float {
        val gains = gainsFor(presetKey)
        var best = 0
        var bestDist = Double.MAX_VALUE
        BANDS_HZ.forEachIndexed { idx, hz ->
            val dist = kotlin.math.abs(kotlin.math.ln(freqHz.coerceAtLeast(1).toDouble()) - kotlin.math.ln(hz))
            if (dist < bestDist) {
                bestDist = dist
                best = idx
            }
        }
        return gains[best]
    }

    /** Reverb choices: key, label. Mapped to system presets in the service. */
    val REVERB_PRESETS: List<Pair<String, String>> = listOf(
        "off" to "Off",
        "room" to "Room",
        "hall" to "Hall",
        "big-hall" to "Big hall",
    )
}

/** Per-song speed and audio effect overrides ("Remember for this song"). */
data class SongSoundOverride(
    val title: String,
    val artists: String,
    val eqEnabled: Boolean,
    val eqPreset: String,
    val speedPercent: Int,
    val keepPitch: Boolean,
    val transposeSemitones: Int,
    val reverbPreset: String,
)

