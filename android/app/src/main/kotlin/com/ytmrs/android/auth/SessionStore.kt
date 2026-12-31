package com.ytmrs.android.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.ytmrs.android.ui.theme.normalizeSpinningSpeedSecs
import org.json.JSONArray

/**
 * Persists the Google session cookie in Keystore-backed EncryptedSharedPreferences,
 * falling back to app-private SharedPreferences if Keystore fails on budget TV/Car boxes.
 */
class SessionStore(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context.applicationContext)

    fun getGoogleCookie(): String? = prefs.getString(KEY_GOOGLE_COOKIE, null)?.takeIf { it.isNotBlank() }

    fun setGoogleCookie(cookie: String?) {
        prefs.edit().apply {
            if (cookie.isNullOrBlank()) remove(KEY_GOOGLE_COOKIE)
            else putString(KEY_GOOGLE_COOKIE, cookie)
        }.apply()
    }

    fun getHighContrastCar(): Boolean = prefs.getBoolean(KEY_CAR_HIGH_CONTRAST, false)

    fun setHighContrastCar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAR_HIGH_CONTRAST, enabled).apply()
    }

    fun getReduceMotion(): Boolean = prefs.getBoolean(KEY_REDUCE_MOTION, false)

    fun setReduceMotion(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCE_MOTION, enabled).apply()
    }

    fun getLyricsFont(): String? =
        prefs.getString(KEY_LYRICS_FONT, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setLyricsFont(key: String?) {
        val normalized = key?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (normalized == null) remove(KEY_LYRICS_FONT)
            else putString(KEY_LYRICS_FONT, normalized)
        }.apply()
    }

    // ---- Playback & ratings (desktop Settings defaults where they differ) ----

    fun getAutoplay(): Boolean = prefs.getBoolean(KEY_AUTOPLAY, true)
    fun setAutoplay(v: Boolean) = prefs.edit().putBoolean(KEY_AUTOPLAY, v).apply()
    fun getSmartShuffle(): Boolean = prefs.getBoolean(KEY_SMART_SHUFFLE, false)
    fun setSmartShuffle(v: Boolean) = prefs.edit().putBoolean(KEY_SMART_SHUFFLE, v).apply()
    fun getResumeOnOpen(): Boolean = prefs.getBoolean(KEY_RESUME_ON_OPEN, false)
    fun setResumeOnOpen(v: Boolean) = prefs.edit().putBoolean(KEY_RESUME_ON_OPEN, v).apply()
    fun getPickUpQueue(): Boolean = prefs.getBoolean(KEY_PICK_UP_QUEUE, true)
    fun setPickUpQueue(v: Boolean) = prefs.edit().putBoolean(KEY_PICK_UP_QUEUE, v).apply()
    fun getKeepScreenOn(): Boolean = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
    fun setKeepScreenOn(v: Boolean) = prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, v).apply()
    fun getHideExplicit(): Boolean = prefs.getBoolean(KEY_HIDE_EXPLICIT, false)
    fun setHideExplicit(v: Boolean) = prefs.edit().putBoolean(KEY_HIDE_EXPLICIT, v).apply()
    fun getShowPodcasts(): Boolean = prefs.getBoolean(KEY_SHOW_PODCASTS, false)
    fun setShowPodcasts(v: Boolean) = prefs.edit().putBoolean(KEY_SHOW_PODCASTS, v).apply()
    fun getShowComments(): Boolean = prefs.getBoolean(KEY_SHOW_COMMENTS, false)
    fun setShowComments(v: Boolean) = prefs.edit().putBoolean(KEY_SHOW_COMMENTS, v).apply()
    fun getRestrictedMode(): Boolean = prefs.getBoolean(KEY_RESTRICTED_MODE, false)
    fun setRestrictedMode(v: Boolean) = prefs.edit().putBoolean(KEY_RESTRICTED_MODE, v).apply()
    fun getSkipNonMusic(): Boolean = prefs.getBoolean(KEY_SKIP_NON_MUSIC, true)
    fun setSkipNonMusic(v: Boolean) = prefs.edit().putBoolean(KEY_SKIP_NON_MUSIC, v).apply()
    fun getSongsNotVideos(): Boolean = prefs.getBoolean(KEY_SONGS_NOT_VIDEOS, true)
    fun setSongsNotVideos(v: Boolean) = prefs.edit().putBoolean(KEY_SONGS_NOT_VIDEOS, v).apply()
    fun getShowMusicVideos(): Boolean = prefs.getBoolean(KEY_SHOW_MUSIC_VIDEOS, true)
    fun setShowMusicVideos(v: Boolean) = prefs.edit().putBoolean(KEY_SHOW_MUSIC_VIDEOS, v).apply()
    fun getAmbientLight(): Boolean = prefs.getBoolean(KEY_AMBIENT_LIGHT, true)
    fun setAmbientLight(v: Boolean) = prefs.edit().putBoolean(KEY_AMBIENT_LIGHT, v).apply()
    fun getAnimatedCovers(): Boolean = prefs.getBoolean(KEY_ANIMATED_COVERS, false)
    fun setAnimatedCovers(v: Boolean) = prefs.edit().putBoolean(KEY_ANIMATED_COVERS, v).apply()
    fun getNowPlayingCover(): String =
        if (prefs.getString(KEY_NOW_PLAYING_COVER, "record") == "rounded") "rounded" else "record"
    fun setNowPlayingCover(v: String) =
        prefs.edit().putString(KEY_NOW_PLAYING_COVER, if (v == "record") "record" else "rounded").apply()
    fun getSpinningSpeedSecs(): Int =
        normalizeSpinningSpeedSecs(prefs.getInt(KEY_SPINNING_SPEED_SECS, 60))
    fun setSpinningSpeedSecs(v: Int) =
        prefs.edit().putInt(KEY_SPINNING_SPEED_SECS, normalizeSpinningSpeedSecs(v)).apply()
    fun getHideVideosInSearch(): Boolean = prefs.getBoolean(KEY_HIDE_VIDEOS_SEARCH, false)
    fun setHideVideosInSearch(v: Boolean) = prefs.edit().putBoolean(KEY_HIDE_VIDEOS_SEARCH, v).apply()

    fun getShowDislikeButton(): Boolean = prefs.getBoolean(KEY_SHOW_DISLIKE_BUTTON, true)
    fun setShowDislikeButton(v: Boolean) = prefs.edit().putBoolean(KEY_SHOW_DISLIKE_BUTTON, v).apply()
    fun getRatingIconsInLists(): Boolean = prefs.getBoolean(KEY_RATING_ICONS, false)
    fun setRatingIconsInLists(v: Boolean) = prefs.edit().putBoolean(KEY_RATING_ICONS, v).apply()
    fun getDimDisliked(): Boolean = prefs.getBoolean(KEY_DIM_DISLIKED, false)
    fun setDimDisliked(v: Boolean) = prefs.edit().putBoolean(KEY_DIM_DISLIKED, v).apply()
    fun getSkipDisliked(): Boolean = prefs.getBoolean(KEY_SKIP_DISLIKED, false)
    fun setSkipDisliked(v: Boolean) = prefs.edit().putBoolean(KEY_SKIP_DISLIKED, v).apply()
    fun getHoldToRemoveLike(): Boolean = prefs.getBoolean(KEY_HOLD_TO_REMOVE_LIKE, false)
    fun setHoldToRemoveLike(v: Boolean) = prefs.edit().putBoolean(KEY_HOLD_TO_REMOVE_LIKE, v).apply()

    fun getNormalization(): String = prefs.getString(KEY_NORMALIZATION, "normal") ?: "normal"
    fun setNormalization(v: String) = prefs.edit().putString(KEY_NORMALIZATION, v).apply()
    fun getFadeWhenPausing(): Boolean = prefs.getBoolean(KEY_FADE_PAUSING, false)
    fun setFadeWhenPausing(v: Boolean) = prefs.edit().putBoolean(KEY_FADE_PAUSING, v).apply()
    fun getEqEnabled(): Boolean = prefs.getBoolean(KEY_EQ_ENABLED, false)
    fun setEqEnabled(v: Boolean) = prefs.edit().putBoolean(KEY_EQ_ENABLED, v).apply()
    fun getEqPreset(): String = prefs.getString(KEY_EQ_PRESET, "flat") ?: "flat"
    fun setEqPreset(v: String) = prefs.edit().putString(KEY_EQ_PRESET, v).apply()
    fun getPlaybackSpeedPercent(): Int = prefs.getInt(KEY_SPEED_PERCENT, 100)
    fun setPlaybackSpeedPercent(v: Int) = prefs.edit().putInt(KEY_SPEED_PERCENT, v).apply()
    fun getKeepPitch(): Boolean = prefs.getBoolean(KEY_KEEP_PITCH, true)
    fun setKeepPitch(v: Boolean) = prefs.edit().putBoolean(KEY_KEEP_PITCH, v).apply()
    fun getTransposeSemitones(): Int = prefs.getInt(KEY_TRANSPOSE, 0)
    fun setTransposeSemitones(v: Int) = prefs.edit().putInt(KEY_TRANSPOSE, v).apply()
    fun getReverbPreset(): String = prefs.getString(KEY_REVERB, "off") ?: "off"
    fun setReverbPreset(v: String) = prefs.edit().putString(KEY_REVERB, v).apply()

    // ---- Lyrics ----

    fun getLyricsRomanization(): Boolean = prefs.getBoolean(KEY_LYRICS_ROMANIZATION, true)
    fun setLyricsRomanization(v: Boolean) = prefs.edit().putBoolean(KEY_LYRICS_ROMANIZATION, v).apply()
    fun getLyricsTranslation(): Boolean = prefs.getBoolean(KEY_LYRICS_TRANSLATION, true)
    fun setLyricsTranslation(v: Boolean) = prefs.edit().putBoolean(KEY_LYRICS_TRANSLATION, v).apply()
    fun getLyricsTargetLanguage(): String = prefs.getString(KEY_LYRICS_TARGET, "en") ?: "en"
    fun setLyricsTargetLanguage(v: String) = prefs.edit().putString(KEY_LYRICS_TARGET, v).apply()
    fun getLyricsFallbackLanguage(): String? =
        prefs.getString(KEY_LYRICS_FALLBACK, null)?.trim()?.takeIf { it.isNotEmpty() }
    fun setLyricsFallbackLanguage(v: String?) {
        val clean = v?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (clean == null) remove(KEY_LYRICS_FALLBACK) else putString(KEY_LYRICS_FALLBACK, clean)
        }.apply()
    }
    fun getLyricsOffsetMs(): Int = prefs.getInt(KEY_LYRICS_OFFSET_MS, 0)
    fun getLyricsWordTrimMs(): Int = prefs.getInt(KEY_LYRICS_WORD_TRIM_MS, 0)
    fun getLyricsLineTrimMs(): Int = prefs.getInt(KEY_LYRICS_LINE_TRIM_MS, 0)
    fun setLyricsOffsets(globalMs: Int, wordMs: Int, lineMs: Int) =
        prefs.edit().putInt(KEY_LYRICS_OFFSET_MS, globalMs).putInt(KEY_LYRICS_WORD_TRIM_MS, wordMs).putInt(KEY_LYRICS_LINE_TRIM_MS, lineMs).apply()
    fun getLyricsTextSizePercent(): Int = prefs.getInt(KEY_LYRICS_TEXT_SIZE, 100)
    fun setLyricsTextSizePercent(v: Int) = prefs.edit().putInt(KEY_LYRICS_TEXT_SIZE, v.coerceIn(50, 200)).apply()
    fun getLyricsLineWeight(): String = prefs.getString(KEY_LYRICS_LINE_WEIGHT, "theme") ?: "theme"
    fun setLyricsLineWeight(v: String) = prefs.edit().putString(KEY_LYRICS_LINE_WEIGHT, v).apply()
    fun getLyricsTranslationSizePercent(): Int = prefs.getInt(KEY_LYRICS_TRANS_SIZE, 100)
    fun setLyricsTranslationSizePercent(v: Int) = prefs.edit().putInt(KEY_LYRICS_TRANS_SIZE, v.coerceIn(50, 200)).apply()
    fun getNetEaseLyrics(): Boolean = prefs.getBoolean(KEY_NETEASE_LYRICS, false)
    fun setNetEaseLyrics(v: Boolean) = prefs.edit().putBoolean(KEY_NETEASE_LYRICS, v).apply()
    /** Providers switched off in Settings › Lyrics sources, comma-separated keys. */
    fun getLyricsDisabledProviders(): Set<String> =
        (prefs.getString(KEY_LYRICS_DISABLED_PROVIDERS, "") ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun setLyricsDisabledProviders(v: Set<String>) = prefs.edit().putString(KEY_LYRICS_DISABLED_PROVIDERS, v.joinToString(",")).apply()
    /** Per-song lyrics source pins, as `videoId|providerKey` lines. */
    fun getLyricsPins(): Map<String, String> =
        (prefs.getString(KEY_LYRICS_PINS, "") ?: "").lineSequence().mapNotNull { l ->
            val parts = l.split('|', limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toMap()
    fun setLyricsPin(videoId: String, providerKey: String) {
        val pins = getLyricsPins().toMutableMap()
        pins[videoId] = providerKey
        prefs.edit().putString(KEY_LYRICS_PINS, pins.entries.joinToString("\n") { "${it.key}|${it.value}" }).apply()
    }

    // ---- Appearance & general ----

    fun getAccentOverride(): String = prefs.getString(KEY_ACCENT_OVERRIDE, "cover") ?: "cover"
    fun setAccentOverride(v: String) = prefs.edit().putString(KEY_ACCENT_OVERRIDE, v).apply()
    fun getAppFont(): String = prefs.getString(KEY_APP_FONT, "inter") ?: "inter"
    fun setAppFont(v: String) = prefs.edit().putString(KEY_APP_FONT, v).apply()
    fun getStartPage(): String = prefs.getString(KEY_START_PAGE, "home") ?: "home"
    fun setStartPage(v: String) = prefs.edit().putString(KEY_START_PAGE, v).apply()
    /** Home shelf titles the listener hid (Settings › Hidden on Home). */
    fun getHiddenHomeSections(): Set<String> =
        (prefs.getString(KEY_HIDDEN_HOME, "") ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun setHiddenHomeSections(v: Set<String>) = prefs.edit().putString(KEY_HIDDEN_HOME, v.joinToString("\n")).apply()
    fun getYoutubeLinks(): Boolean = prefs.getBoolean(KEY_YOUTUBE_LINKS, false)
    fun setYoutubeLinks(v: Boolean) = prefs.edit().putBoolean(KEY_YOUTUBE_LINKS, v).apply()
    /** Proxy mode (off/system/custom) and custom URL; applied at startup. */
    fun getProxyMode(): String = prefs.getString(KEY_PROXY_MODE, "off") ?: "off"
    fun setProxyMode(v: String) = prefs.edit().putString(KEY_PROXY_MODE, v).apply()
    fun getProxyUrl(): String = prefs.getString(KEY_PROXY_URL, "") ?: ""
    fun setProxyUrl(v: String) = prefs.edit().putString(KEY_PROXY_URL, v).apply()
    fun getListenBrainzToken(): String = prefs.getString(KEY_LISTENBRAINZ_TOKEN, "") ?: ""
    fun setListenBrainzToken(v: String) = prefs.edit().putString(KEY_LISTENBRAINZ_TOKEN, v).apply()
    fun getDownloadsOnMobileData(): Boolean = prefs.getBoolean(KEY_DOWNLOADS_MOBILE, false)
    fun setDownloadsOnMobileData(v: Boolean) = prefs.edit().putBoolean(KEY_DOWNLOADS_MOBILE, v).apply()
    fun getAutoUpdate(): Boolean = prefs.getBoolean(KEY_AUTO_UPDATE, true)
    fun setAutoUpdate(v: Boolean) = prefs.edit().putBoolean(KEY_AUTO_UPDATE, v).apply()
    fun getPremiumOverride(): Boolean = prefs.getBoolean(KEY_PREMIUM_OVERRIDE, false)
    fun setPremiumOverride(v: Boolean) = prefs.edit().putBoolean(KEY_PREMIUM_OVERRIDE, v).apply()

    fun getLyricsRomanizedOnly(): Boolean = prefs.getBoolean(KEY_LYRICS_ROMANIZED_ONLY, false)
    fun setLyricsRomanizedOnly(v: Boolean) = prefs.edit().putBoolean(KEY_LYRICS_ROMANIZED_ONLY, v).apply()

    fun getLyricsSkipLanguages(): Set<String> =
        prefs.getStringSet(KEY_LYRICS_SKIP_LANGUAGES, emptySet())
            ?.mapNotNull { normalizeLangBase(it) }
            ?.toSet()
            ?: emptySet()

    fun setLyricsSkipLanguages(langs: Set<String>) {
        val clean = langs.mapNotNull { normalizeLangBase(it) }.toSet()
        prefs.edit().putStringSet(KEY_LYRICS_SKIP_LANGUAGES, clean).apply()
    }

    fun getHiddenSongs(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN_SONGS, emptySet())?.toSet() ?: emptySet()

    fun setSongHidden(videoId: String, hidden: Boolean) {
        val updated = getHiddenSongs().toMutableSet()
        if (hidden) updated.add(videoId) else updated.remove(videoId)
        prefs.edit().putStringSet(KEY_HIDDEN_SONGS, updated).apply()
    }

    fun clearHiddenSongs() {
        prefs.edit().remove(KEY_HIDDEN_SONGS).apply()
    }

    fun getSongSoundOverrides(): Map<String, com.ytmrs.android.media.SongSoundOverride> {
        val raw = prefs.getString(KEY_SONG_SOUNDS, null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            val map = linkedMapOf<String, com.ytmrs.android.media.SongSoundOverride>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = obj.optJSONObject(id) ?: continue
                map[id] = com.ytmrs.android.media.SongSoundOverride(
                    title = item.optString("title", id),
                    artists = item.optString("artists", ""),
                    eqEnabled = item.optBoolean("eqEnabled", false),
                    eqPreset = item.optString("eqPreset", "flat"),
                    speedPercent = item.optInt("speedPercent", 100).coerceIn(25, 400),
                    keepPitch = item.optBoolean("keepPitch", true),
                    transposeSemitones = item.optInt("transposeSemitones", 0).coerceIn(-12, 12),
                    reverbPreset = item.optString("reverbPreset", "off"),
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun setSongSoundOverride(videoId: String, entry: com.ytmrs.android.media.SongSoundOverride?) {
        val updated = getSongSoundOverrides().toMutableMap()
        if (entry == null) updated.remove(videoId) else updated[videoId] = entry
        if (updated.isEmpty()) {
            prefs.edit().remove(KEY_SONG_SOUNDS).apply()
            return
        }
        val obj = org.json.JSONObject()
        for ((id, item) in updated) {
            obj.put(
                id,
                org.json.JSONObject()
                    .put("title", item.title)
                    .put("artists", item.artists)
                    .put("eqEnabled", item.eqEnabled)
                    .put("eqPreset", item.eqPreset)
                    .put("speedPercent", item.speedPercent)
                    .put("keepPitch", item.keepPitch)
                    .put("transposeSemitones", item.transposeSemitones)
                    .put("reverbPreset", item.reverbPreset),
            )
        }
        prefs.edit().putString(KEY_SONG_SOUNDS, obj.toString()).apply()
    }

    fun clearSongSoundOverrides() {
        prefs.edit().remove(KEY_SONG_SOUNDS).apply()
    }

    fun getKeepHistory(): Boolean = prefs.getBoolean(KEY_KEEP_HISTORY, true)
    fun setKeepHistory(v: Boolean) = prefs.edit().putBoolean(KEY_KEEP_HISTORY, v).apply()

    fun getDownloadFromSources(): Boolean = prefs.getBoolean(KEY_DOWNLOAD_FROM_SOURCES, false)
    fun setDownloadFromSources(v: Boolean) = prefs.edit().putBoolean(KEY_DOWNLOAD_FROM_SOURCES, v).apply()

    fun getAudioSources(): List<uniffi.ytm_android_ffi.FfiAudioSource> {
        val raw = prefs.getString(KEY_AUDIO_SOURCES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val url = obj.optString("url").takeIf { it.isNotBlank() } ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name", id)
                    val host = obj.optString("host").ifBlank {
                        runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("")
                    }
                    add(
                        uniffi.ytm_android_ffi.FfiAudioSource(
                            url = url,
                            name = name,
                            id = id,
                            enabled = obj.optBoolean("enabled", true),
                            allowDownloads = obj.optBoolean("allowDownloads", false),
                            host = host,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun setAudioSources(list: List<uniffi.ytm_android_ffi.FfiAudioSource>) {
        if (list.isEmpty()) {
            prefs.edit().putString(KEY_AUDIO_SOURCES, "[]").apply()
            return
        }
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                org.json.JSONObject()
                    .put("url", item.url)
                    .put("name", item.name)
                    .put("id", item.id)
                    .put("enabled", item.enabled)
                    .put("allowDownloads", item.allowDownloads)
                    .put("host", item.host),
            )
        }
        prefs.edit().putString(KEY_AUDIO_SOURCES, arr.toString()).apply()
    }

    fun getChannelPageId(): String? =
        prefs.getString(KEY_CHANNEL_PAGE_ID, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setChannelPageId(v: String?) {
        prefs.edit().apply {
            if (v.isNullOrBlank()) remove(KEY_CHANNEL_PAGE_ID)
            else putString(KEY_CHANNEL_PAGE_ID, v)
        }.apply()
    }

    /** The resume-on-open snapshot (queue + position as JSON), written by the player. */
    fun getResumeSnapshot(): String? = prefs.getString(KEY_RESUME_SNAPSHOT, null)
    fun setResumeSnapshot(v: String?) {
        prefs.edit().apply {
            if (v == null) remove(KEY_RESUME_SNAPSHOT) else putString(KEY_RESUME_SNAPSHOT, v)
        }.apply()
    }

    fun getVideoQuality(): Int = prefs.getInt(KEY_VIDEO_QUALITY, 0)

    fun setVideoQuality(height: Int) {
        prefs.edit().putInt(KEY_VIDEO_QUALITY, height.coerceAtLeast(0)).apply()
    }

    fun getPreferVideoMode(): Boolean = prefs.getBoolean(KEY_PREFER_VIDEO_MODE, false)

    fun setPreferVideoMode(preferVideo: Boolean) {
        prefs.edit().putBoolean(KEY_PREFER_VIDEO_MODE, preferVideo).apply()
    }

    // Settings › Song info, as desktop saves them. Absent means automatic: the
    // device's language/region, re-read at every launch (see ContentLocale).
    fun getContentLanguage(): String? =
        prefs.getString(KEY_CONTENT_LANGUAGE, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setContentLanguage(languageCode: String?) {
        val normalized = languageCode?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (normalized == null) remove(KEY_CONTENT_LANGUAGE)
            else putString(KEY_CONTENT_LANGUAGE, normalized)
        }.apply()
    }

    fun getContentCountry(): String? =
        prefs.getString(KEY_CONTENT_COUNTRY, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setContentCountry(countryCode: String?) {
        val normalized = countryCode?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (normalized == null) remove(KEY_CONTENT_COUNTRY)
            else putString(KEY_CONTENT_COUNTRY, normalized)
        }.apply()
    }

    fun getVoiceSearchLanguage(): String? =
        prefs.getString(KEY_VOICE_SEARCH_LANGUAGE, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setVoiceSearchLanguage(languageTag: String?) {
        val normalized = languageTag?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (normalized == null) remove(KEY_VOICE_SEARCH_LANGUAGE)
            else putString(KEY_VOICE_SEARCH_LANGUAGE, normalized)
        }.apply()
    }

    fun getOnDeviceVoiceSearch(): Boolean = prefs.getBoolean(KEY_ON_DEVICE_VOICE_SEARCH, false)

    fun setOnDeviceVoiceSearch(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ON_DEVICE_VOICE_SEARCH, enabled).apply()
    }

    fun getRecentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun addRecentSearch(query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return getRecentSearches()
        val updated = (listOf(trimmed) + getRecentSearches().filterNot { it.equals(trimmed, ignoreCase = true) })
            .take(MAX_RECENT_SEARCHES)
        saveRecentSearches(updated)
        return updated
    }

    fun removeRecentSearch(query: String): List<String> {
        val trimmed = query.trim()
        val updated = getRecentSearches().filterNot { it.equals(trimmed, ignoreCase = true) }
        saveRecentSearches(updated)
        return updated
    }

    fun clearRecentSearches() {
        prefs.edit().remove(KEY_RECENT_SEARCHES).apply()
    }

    private fun saveRecentSearches(items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT_SEARCHES, arr.toString()).apply()
    }

    companion object {
        const val FILE_NAME = "ytmrs_secure_store"
        const val FALLBACK_NAME = "ytmrs_store"
        const val KEY_GOOGLE_COOKIE = "google_cookie"
        const val KEY_CAR_HIGH_CONTRAST = "car_high_contrast"
        const val KEY_REDUCE_MOTION = "reduce_motion"
        const val KEY_VIDEO_QUALITY = "video_quality"
        const val KEY_PREFER_VIDEO_MODE = "prefer_video_mode"
        const val KEY_CONTENT_LANGUAGE = "content_language"
        const val KEY_CONTENT_COUNTRY = "content_country"
        const val KEY_VOICE_SEARCH_LANGUAGE = "voice_search_language"
        const val KEY_ON_DEVICE_VOICE_SEARCH = "on_device_voice_search"
        const val KEY_LYRICS_FONT = "lyrics_font"
        const val KEY_AUTOPLAY = "autoplay"
        const val KEY_SMART_SHUFFLE = "smart_shuffle"
        const val KEY_RESUME_ON_OPEN = "resume_on_open"
        const val KEY_PICK_UP_QUEUE = "pick_up_queue"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_HIDE_EXPLICIT = "hide_explicit"
        const val KEY_SHOW_PODCASTS = "show_podcasts"
        const val KEY_SHOW_COMMENTS = "show_comments"
        const val KEY_RESTRICTED_MODE = "restricted_mode"
        const val KEY_SKIP_NON_MUSIC = "skip_non_music"
        const val KEY_SONGS_NOT_VIDEOS = "songs_not_videos"
        const val KEY_SHOW_MUSIC_VIDEOS = "show_music_videos"
        const val KEY_AMBIENT_LIGHT = "ambient_light"
        const val KEY_ANIMATED_COVERS = "animated_covers"
        const val KEY_NOW_PLAYING_COVER = "now_playing_cover"
        const val KEY_SPINNING_SPEED_SECS = "spinning_speed_secs"
        const val KEY_HIDE_VIDEOS_SEARCH = "hide_videos_in_search"
        const val KEY_SHOW_DISLIKE_BUTTON = "ratings_player_button"
        const val KEY_RATING_ICONS = "ratings_list_icons"
        const val KEY_DIM_DISLIKED = "ratings_dim_disliked"
        const val KEY_SKIP_DISLIKED = "ratings_skip_disliked"
        const val KEY_HOLD_TO_REMOVE_LIKE = "ratings_unlike_hold"
        const val KEY_NORMALIZATION = "normalization"
        const val KEY_FADE_PAUSING = "fade_when_pausing"
        const val KEY_EQ_ENABLED = "eq_enabled"
        const val KEY_EQ_PRESET = "eq_preset"
        const val KEY_SPEED_PERCENT = "speed_percent"
        const val KEY_KEEP_PITCH = "keep_pitch"
        const val KEY_TRANSPOSE = "transpose_semitones"
        const val KEY_REVERB = "reverb_preset"
        const val KEY_LYRICS_ROMANIZATION = "lyric_romanization"
        const val KEY_LYRICS_TRANSLATION = "lyric_translation"
        const val KEY_LYRICS_TARGET = "lyric_lang"
        const val KEY_LYRICS_FALLBACK = "lyric_fallback_lang"
        const val KEY_LYRICS_OFFSET_MS = "lyric_offset_ms"
        const val KEY_LYRICS_WORD_TRIM_MS = "lyric_word_trim_ms"
        const val KEY_LYRICS_LINE_TRIM_MS = "lyric_line_trim_ms"
        const val KEY_LYRICS_TEXT_SIZE = "lyric_text_size"
        const val KEY_LYRICS_LINE_WEIGHT = "lyric_line_weight"
        const val KEY_LYRICS_TRANS_SIZE = "lyric_trans_size"
        const val KEY_NETEASE_LYRICS = "netease_lyrics"
        const val KEY_LYRICS_DISABLED_PROVIDERS = "lyric_disabled_providers"
        const val KEY_LYRICS_PINS = "lyric_pins"
        const val KEY_ACCENT_OVERRIDE = "accent_override"
        const val KEY_APP_FONT = "app_font"
        const val KEY_START_PAGE = "start_page"
        const val KEY_HIDDEN_HOME = "hidden_home_sections"
        const val KEY_YOUTUBE_LINKS = "youtube_links"
        const val KEY_PROXY_MODE = "proxy_mode"
        const val KEY_PROXY_URL = "proxy_url"
        const val KEY_LISTENBRAINZ_TOKEN = "listenbrainz_token"
        const val KEY_DOWNLOADS_MOBILE = "downloads_on_mobile_data"
        const val KEY_AUTO_UPDATE = "auto_update"
        const val KEY_PREMIUM_OVERRIDE = "premium_override"
        const val KEY_LYRICS_ROMANIZED_ONLY = "lyric_romanized_only"
        const val KEY_LYRICS_SKIP_LANGUAGES = "lyric_skip_languages"
        const val KEY_HIDDEN_SONGS = "hidden_songs"
        const val KEY_SONG_SOUNDS = "song_sound_overrides"

        fun normalizeLangBase(code: String?): String? {
            val raw = code?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            val base = raw.split('-', '_').firstOrNull()?.takeIf { it.isNotEmpty() } ?: return null
            return when (base) {
                "iw" -> "he"
                "in" -> "id"
                "ji" -> "yi"
                "tl" -> "fil"
                else -> base
            }
        }

        fun shouldTranslateLyrics(
            lyricsLang: String?,
            skipLanguages: Set<String>,
        ): Boolean {
            val base = normalizeLangBase(lyricsLang) ?: return true
            return skipLanguages.none { normalizeLangBase(it) == base }
        }

        /** Main translation language, or the fallback when lyrics are already in the main one. */
        fun lyricsTargetLanguage(language: String?, target: String, fallback: String?): String {
            val source = normalizeLangBase(language) ?: return target
            val main = normalizeLangBase(target) ?: return target
            val fb = normalizeLangBase(fallback)
            return if (fb != null && source == main && fb != main) fallback!! else target
        }

        /**
         * The other of the two languages, used when the source omitted or misreported its
         * language and detected lyrics turn out to already be in the effective target.
         */
        fun lyricsFallbackFor(language: String?, target: String, fallback: String?): String? {
            val effective = lyricsTargetLanguage(language, target, fallback)
            val fb = fallback?.takeIf { normalizeLangBase(it) != null } ?: return null
            return listOf(fb, target).firstOrNull { normalizeLangBase(it) != normalizeLangBase(effective) }
        }

        /** Translation stays hidden for a language in the skip list, even if detected late. */
        fun lyricsTranslationVisible(
            allowBySource: Boolean,
            detectedLang: String?,
            skipLanguages: Set<String>,
        ): Boolean = allowBySource && shouldTranslateLyrics(detectedLang, skipLanguages)
        const val KEY_RESUME_SNAPSHOT = "resume_snapshot"
        const val KEY_CHANNEL_PAGE_ID = "channel_page_id"
        const val KEY_RECENT_SEARCHES = "recent_searches"
        const val KEY_KEEP_HISTORY = "keep_listening_history"
        const val KEY_AUDIO_SOURCES = "audio_sources_json"
        const val KEY_DOWNLOAD_FROM_SOURCES = "download_from_sources"
        const val MAX_RECENT_SEARCHES = 20

        fun createPrefs(context: Context): SharedPreferences =
            try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            } catch (_: Throwable) {
                context.getSharedPreferences(FALLBACK_NAME, Context.MODE_PRIVATE)
            }
    }
}
