package com.ytmrs.android.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import com.ytmrs.android.core.YtmRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import uniffi.ytm_android_ffi.FfiLink
import uniffi.ytm_android_ffi.FfiTrack
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/** FfiTrack ↔ JSON, shared by the resume snapshot and the downloads index. */
internal fun trackToJson(t: FfiTrack): JSONObject = JSONObject().apply {
    put("id", t.id)
    put("title", t.title)
    put("artists", t.artists)
    put("artistsDetail", JSONArray().apply {
        t.artistsDetail.forEach { link ->
            put(JSONObject().put("name", link.name).put("id", link.id ?: JSONObject.NULL))
        }
    })
    put("artistId", t.artistId ?: JSONObject.NULL)
    put("album", t.album ?: JSONObject.NULL)
    put("albumId", t.albumId ?: JSONObject.NULL)
    put("durationSecs", t.durationSecs?.toLong() ?: JSONObject.NULL)
    put("thumbUrl", t.thumbUrl ?: JSONObject.NULL)
    put("explicit", t.explicit)
    put("liked", t.liked)
    put("hasVideo", t.hasVideo)
    put("musicVideo", t.musicVideo)
    put("standsFor", t.standsFor ?: JSONObject.NULL)
}

internal fun trackFromJson(o: JSONObject): FfiTrack? = runCatching {
    val detailJson = o.optJSONArray("artistsDetail")
    val detail = buildList {
        if (detailJson != null) {
            for (i in 0 until detailJson.length()) {
                val l = detailJson.getJSONObject(i)
                add(FfiLink(name = l.optString("name"), id = if (l.isNull("id")) null else l.optString("id").takeIf { it.isNotEmpty() }))
            }
        }
    }
    FfiTrack(
        id = o.getString("id"),
        title = o.optString("title"),
        artists = o.optString("artists"),
        artistsDetail = detail,
        artistId = if (o.isNull("artistId")) null else o.optString("artistId").takeIf { it.isNotEmpty() },
        album = if (o.isNull("album")) null else o.optString("album"),
        albumId = if (o.isNull("albumId")) null else o.optString("albumId").takeIf { it.isNotEmpty() },
        durationSecs = if (o.isNull("durationSecs")) null else o.getLong("durationSecs").toUInt(),
        thumbUrl = if (o.isNull("thumbUrl")) null else o.optString("thumbUrl").takeIf { it.isNotEmpty() },
        explicit = o.optBoolean("explicit"),
        liked = o.optBoolean("liked"),
        hasVideo = o.optBoolean("hasVideo"),
        musicVideo = o.optBoolean("musicVideo"),
        standsFor = if (o.isNull("standsFor")) null else o.optString("standsFor").takeIf { it.isNotEmpty() },
    )
}.getOrNull()

/**
 * The downloaded-songs index: what is here, finished or still coming. The bytes
 * themselves live in the shared stream cache under each song's video id.
 */
class DownloadsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ytmrs_downloads", Context.MODE_PRIVATE)

    private fun loadEntries(): MutableList<JSONObject> {
        val raw = prefs.getString(KEY_INDEX, null) ?: return mutableListOf()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return mutableListOf()
        return buildList { for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(it) } }.toMutableList()
    }

    private fun saveEntries(entries: List<JSONObject>) {
        prefs.edit().putString(KEY_INDEX, JSONArray(entries).toString()).apply()
    }

    /** Finished downloads, newest first. */
    fun completedTracks(): List<FfiTrack> =
        loadEntries()
            .filter { it.optBoolean("completed") }
            .sortedByDescending { it.optLong("downloadedAt") }
            .mapNotNull { trackFromJson(it) }

    fun isCompleted(videoId: String): Boolean =
        loadEntries().any { it.optString("id") == videoId && it.optBoolean("completed") }

    fun contains(videoId: String): Boolean =
        loadEntries().any { it.optString("id") == videoId }

    fun findTrack(videoId: String): FfiTrack? =
        loadEntries().firstOrNull { it.optString("id") == videoId }?.let { trackFromJson(it) }

    fun put(track: FfiTrack, completed: Boolean) {
        val entries = loadEntries().filterNot { it.optString("id") == track.id }.toMutableList()
        val entry = trackToJson(track)
        entry.put("completed", completed)
        entry.put("downloadedAt", System.currentTimeMillis())
        entries += entry
        saveEntries(entries)
    }

    fun setCompleted(videoId: String, completed: Boolean) {
        val entries = loadEntries()
        var changed = false
        for (entry in entries) {
            if (entry.optString("id") == videoId) {
                entry.put("completed", completed)
                changed = true
            }
        }
        if (changed) saveEntries(entries)
    }

    fun remove(videoId: String) {
        saveEntries(loadEntries().filterNot { it.optString("id") == videoId })
    }

    companion object {
        private const val KEY_INDEX = "index"

        @Volatile private var instance: DownloadsStore? = null

        fun get(context: Context): DownloadsStore =
            instance ?: synchronized(this) {
                instance ?: DownloadsStore(context.applicationContext).also { instance = it }
            }
    }
}

/**
 * The download engine: a Media3 DownloadManager over the shared stream cache, whose
 * HTTP layer resolves a fresh stream URL from the core at open time (stream URLs
 * expire; the request itself carries only the video id as its cache key).
 */
object Downloads {
    @Volatile var manager: DownloadManager? = null
        private set

    /** (videoId, completed) whenever a download finishes, fails or is removed. */
    @Volatile var onChanged: ((String, Boolean) -> Unit)? = null

    /** An HTTP factory that resolves a fresh stream URL per open (URLs expire fast). */
    private fun resolvingHttpFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
        return ResolvingDataSource.Factory(DefaultDataSource.Factory(appContext, httpFactory)) { dataSpec: DataSpec ->
            val videoId = dataSpec.key ?: throw IOException("download without a cache key")
            val repo = YtmRepository.get(appContext)
            val stream = runBlocking {
                val track = if (repo.sessionStore.getDownloadFromSources()) {
                    DownloadsStore.get(appContext).findTrack(videoId)
                } else {
                    null
                }
                if (track != null) {
                    repo.resolveStreamForTrack(track, forDownload = true).getOrThrow()
                } else {
                    repo.resolveStream(videoId).getOrThrow()
                }
            }
            dataSpec.buildUpon()
                .setUri(stream.url)
                .setHttpRequestHeaders(mapOf("User-Agent" to stream.userAgent))
                .build()
        }
    }

    fun getManager(context: Context): DownloadManager {
        manager?.let { return it }
        synchronized(this) {
            manager?.let { return it }
            val appContext = context.applicationContext
            val cache: Cache = PlaybackService.mediaCache(appContext)
            val httpFactory = resolvingHttpFactory(appContext)
            val created = DownloadManager(
                appContext,
                StandaloneDatabaseProvider(appContext),
                cache,
                httpFactory,
                Executors.newFixedThreadPool(3),
            )
            created.addListener(object : DownloadManager.Listener {
                override fun onDownloadChanged(
                    downloadManager: DownloadManager,
                    download: Download,
                    exception: Exception?,
                ) {
                    val store = DownloadsStore.get(appContext)
                    val id = download.request.id
                    val completed = download.state == Download.STATE_COMPLETED
                    when (download.state) {
                        Download.STATE_COMPLETED -> store.setCompleted(id, true)
                        Download.STATE_FAILED -> store.setCompleted(id, false)
                        else -> Unit
                    }
                    onChanged?.invoke(id, completed)
                }
            })
            manager = created
            return created
        }
    }

    fun enqueue(context: Context, track: FfiTrack) {
        val appContext = context.applicationContext
        DownloadsStore.get(appContext).put(track, completed = false)
        val request = DownloadRequest.Builder(track.id, android.net.Uri.parse("https://ytm.invalid/${track.id}"))
            .setCustomCacheKey(track.id)
            .build()
        getManager(appContext).addDownload(request)
    }

    fun remove(context: Context, videoId: String) {
        val appContext = context.applicationContext
        getManager(appContext).removeDownload(videoId)
        runCatching { PlaybackService.mediaCache(appContext).removeResource(videoId) }
        DownloadsStore.get(appContext).remove(videoId)
        onChanged?.invoke(videoId, false)
    }

    fun isCompleted(context: Context, videoId: String): Boolean =
        DownloadsStore.get(context).isCompleted(videoId)

    /** True on Wi-Fi/ethernet (the mobile-data download gate's "free" side). */
    fun isUnmetered(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return true
        val caps = cm.getNetworkCapabilities(network) ?: return true
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}

/** The foreground download service; the manager itself lives in [Downloads]. */
class YtmDownloadService : androidx.media3.exoplayer.offline.DownloadService(FOREGROUND_NOTIFICATION_ID) {
    override fun onCreate() {
        super.onCreate()
        val channel = android.app.NotificationChannel(
            CHANNEL_ID,
            "Download progress and status",
            android.app.NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows music downloads in progress"
        }
        getSystemService(android.app.NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun getDownloadManager(): DownloadManager = Downloads.getManager(this)

    override fun getScheduler(): androidx.media3.exoplayer.scheduler.Scheduler =
        androidx.media3.exoplayer.scheduler.PlatformScheduler(this, JOB_ID)

    override fun getForegroundNotification(
        downloads: List<Download>,
        notificationId: Int,
    ): android.app.Notification =
        helper.buildProgressNotification(
            this,
            com.ytmrs.android.R.drawable.ic_download_notification,
            null,
            null,
            downloads,
            0,
        )

    private val helper by lazy {
        androidx.media3.exoplayer.offline.DownloadNotificationHelper(this, CHANNEL_ID)
    }

    companion object {
        private const val FOREGROUND_NOTIFICATION_ID = 9642
        private const val JOB_ID = 9643
        private const val CHANNEL_ID = "ytmrs_downloads"
    }
}

/** A downloaded song's placeholder stream for cache-hit playback (never opened upstream). */
internal fun downloadedPlaceholderStream(track: FfiTrack): uniffi.ytm_android_ffi.FfiResolvedStream =
    uniffi.ytm_android_ffi.FfiResolvedStream(
        url = "https://ytm.invalid/${track.id}",
        userAgent = "",
        isHls = false,
        isDash = false,
        durationMs = (track.durationSecs ?: 0u).toULong() * 1000uL,
        loudnessDb = null,
        formatLabel = "Downloaded",
        sourceName = null,
    )
