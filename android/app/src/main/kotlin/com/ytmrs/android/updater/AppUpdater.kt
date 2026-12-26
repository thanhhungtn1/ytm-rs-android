package com.ytmrs.android.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.ytmrs.android.auth.SessionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Android auto-updater: checks GitHub releases for this fork, downloads the APK
 * for the newest `android-v*` release, verifies its SHA-256, and hands it to the
 * system PackageInstaller. Android still requires the user to confirm each
 * install; the app can't replace itself silently.
 *
 * Mirrors the desktop updater's release pick, staged download, checksum check,
 * rate-limit handling and update notes, adapted to Android's installer flow.
 */
class AppUpdater private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val updatesDir = File(appContext.filesDir, "updates")
    private val sessionStore by lazy { SessionStore(appContext) }

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _notes = MutableStateFlow<String?>(null)
    val notes: StateFlow<String?> = _notes.asStateFlow()

    /** The versionName installed, used for update comparisons and messages. */
    val currentVersion: String = runCatching {
        @Suppress("DEPRECATION")
        val info = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        info.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "0.0.0"
    }.getOrDefault("0.0.0")

    private val checkLock = Any()
    private var checkJob: Job? = null
    private var installJob: Job? = null

    @Volatile private var lastReady: UpdateState.Ready? = null

    init {
        runCatching {
            updatesDir.mkdirs()
            updatesDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(PART_SUFFIX) }
                ?.forEach { it.delete() }
        }
    }

    /**
     * Check for a newer release and download it in the background. Does nothing
     * while a check, download, ready update or install is already in progress.
     */
    fun check() {
        synchronized(checkLock) {
            when (_state.value) {
                UpdateState.Checking,
                is UpdateState.Downloading,
                is UpdateState.Ready,
                is UpdateState.NeedsPermission,
                is UpdateState.Installing,
                is UpdateState.Installed,
                -> return
                else -> Unit
            }
            _state.value = UpdateState.Checking
            checkJob = scope.launch { runCheck() }
        }
    }

    private suspend fun runCheck() {
        try {
            val releases = parseReleases(fetchText(RELEASES_URL, api = true))
            val latest = latestAndroidRelease(releases)
            if (latest == null) {
                fail("No Android releases found")
                return
            }
            val update = latest.takeIf { isNewerVersion(it.version, currentVersion) }
            if (update == null) {
                _notes.value = if (latest.version == currentVersion) latest.body?.takeIf { it.isNotBlank() } else null
                cleanupUpdatesDir(keep = null)
                _state.value = UpdateState.UpToDate
                return
            }
            _notes.value = update.body?.takeIf { it.isNotBlank() }
            val asset = findApkAsset(update)
            if (asset == null) {
                // A release published before its APK is attached: not an error, the
                // next check picks it up (desktop behavior).
                Log.i(TAG, "Release ${update.tag} has no ${apkAssetName(update.version)} yet")
                cleanupUpdatesDir(keep = null)
                _state.value = UpdateState.UpToDate
                return
            }
            if (asset.url.isBlank()) throw IOException("The release asset has no download URL")

            // Nothing is installed that can't be checked, so without a hash it isn't downloaded.
            val expected = expectedSha256(update, asset)

            updatesDir.mkdirs()
            val apkFile = File(updatesDir, asset.name)
            val haveRightSize = asset.size > 0 && apkFile.isFile && apkFile.length() == asset.size
            if (!haveRightSize) {
                downloadApk(update.version, asset, apkFile)
            }

            val actual = sha256Hex(apkFile)
            if (actual != expected) {
                apkFile.delete()
                throw IOException("${asset.name}'s SHA-256 is $actual, not $expected")
            }

            cleanupUpdatesDir(keep = apkFile)
            val ready = UpdateState.Ready(update.version, apkFile.absolutePath, apkFile.length())
            lastReady = ready
            _state.value = ready
        } catch (e: CancellationException) {
            throw e
        } catch (e: RateLimitedException) {
            _state.value = UpdateState.RateLimited(e.untilMillis)
        } catch (e: Exception) {
            fail(e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName)
        } finally {
            checkJob = null
        }
    }

    private fun fail(message: String) {
        _state.value = UpdateState.Failed(message)
    }

    private fun downloadApk(version: String, asset: UpdateAsset, target: File) {
        updatesDir.mkdirs()
        val part = File(updatesDir, "${asset.name}$PART_SUFFIX")
        if (part.exists()) part.delete()
        _state.value = UpdateState.Downloading(version, 0)
        val conn = openConnection(asset.url, api = false)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("Download failed (HTTP $code)")
            val total = asset.size.takeIf { it > 0 }
                ?: conn.contentLengthLong.takeIf { it > 0 }
                ?: 0L
            conn.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var got = 0L
                    var shown = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        output.write(buffer, 0, read)
                        got += read
                        val percent = if (total > 0) ((got * 100) / total).coerceIn(0, 100).toInt() else 0
                        if (percent != shown) {
                            shown = percent
                            _state.value = UpdateState.Downloading(version, percent)
                        }
                    }
                    output.flush()
                    runCatching { output.fd.sync() }
                    if (total > 0 && got != total) {
                        throw IOException("Download incomplete ($got of $total bytes)")
                    }
                }
            }
        } catch (e: Exception) {
            part.delete()
            throw e
        } finally {
            conn.disconnect()
        }
        try {
            try {
                Files.move(
                    part.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            if (part.exists()) part.delete()
        }
    }

    private fun expectedSha256(release: UpdateRelease, asset: UpdateAsset): String {
        parseDigest(asset.digest)?.let { return it }
        val sumAsset = findChecksumAsset(release)
            ?: throw IOException("Release ${release.tag} gives no SHA-256 for ${asset.name}")
        if (sumAsset.url.isBlank()) throw IOException("Release ${release.tag} gives no SHA-256 for ${asset.name}")
        val text = fetchText(sumAsset.url, api = false, maxBytes = 1024L)
        return parseSha256Sum(text) ?: throw IOException("Couldn't read the checksum for ${asset.name}")
    }

    private fun cleanupUpdatesDir(keep: File?) {
        val keepPath = keep?.absolutePath
        updatesDir.listFiles()?.forEach { file ->
            if (file.absolutePath == keepPath) return@forEach
            runCatching {
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            }
        }
    }

    // ---- Install flow ----

    /**
     * Install the ready update. If Android hasn't granted this app permission to
     * install packages yet, opens the matching settings screen and keeps the
     * ready APK so the user can tap Install again after allowing it.
     */
    fun install() {
        val ready = when (val current = _state.value) {
            is UpdateState.Ready -> current
            is UpdateState.NeedsPermission -> UpdateState.Ready(current.version, current.apkPath, current.apkSize)
            else -> return
        }
        lastReady = ready
        val apk = File(ready.apkPath)
        if (!apk.isFile || apk.length() == 0L) {
            fail("The downloaded update is missing. Check for updates again.")
            return
        }
        if (!appContext.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsPermission(ready.version, ready.apkPath, ready.apkSize)
            openInstallPermissionSettings()
            return
        }
        if (_state.value is UpdateState.Installing) return
        _state.value = UpdateState.Installing(ready.version)
        installJob = scope.launch { runInstall(ready) }
    }

    private fun runInstall(ready: UpdateState.Ready) {
        val installer = appContext.packageManager.packageInstaller
        var sessionId = -1
        try {
            val apk = File(ready.apkPath)
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setSize(apk.length())
            }
            sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            try {
                session.openWrite("base.apk", 0L, apk.length()).use { out ->
                    FileInputStream(apk).use { input ->
                        input.copyTo(out, 64 * 1024)
                    }
                    session.fsync(out)
                }
                val statusIntent = Intent(appContext, UpdateInstallReceiver::class.java)
                    .setAction(ACTION_INSTALL_RESULT)
                var flags = PendingIntent.FLAG_UPDATE_CURRENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // PackageInstaller adds extras to the result intent.
                    flags = flags or PendingIntent.FLAG_MUTABLE
                }
                val pending = PendingIntent.getBroadcast(appContext, REQUEST_INSTALL, statusIntent, flags)
                session.commit(pending.intentSender)
            } finally {
                session.close()
            }
        } catch (e: Exception) {
            if (sessionId != -1) runCatching { installer.abandonSession(sessionId) }
            fail(e.message?.takeIf { it.isNotBlank() } ?: "Couldn't start the installer")
        } finally {
            installJob = null
        }
    }

    fun openInstallPermissionSettings() {
        val packageUri = Uri.parse("package:${appContext.packageName}")
        val primary = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { appContext.startActivity(primary) }.isFailure) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(fallback) }
        }
    }

    /** Called by [UpdateInstallReceiver] with PackageInstaller's status intent. */
    fun onInstallResult(intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val pending = pendingInstallIntent(intent)
                if (pending == null) {
                    fail("The installer didn't return a confirmation dialog")
                    return
                }
                // The system needs the confirmation dialog launched; the app is
                // still in front, so this is a foreground activity start.
                runCatching {
                    appContext.startActivity(pending.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure {
                    fail(it.message?.takeIf { msg -> msg.isNotBlank() } ?: "Couldn't open the install dialog")
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                val version = lastReady?.version
                    ?: (_state.value as? UpdateState.Installing)?.version
                    ?: ""
                _state.value = UpdateState.Installed(version)
                // The old process is usually killed when the package is replaced;
                // start the updated app again if this callback does run.
                val launch = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    runCatching { appContext.startActivity(launch) }
                }
            }
            else -> {
                if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                    _state.value = lastReady ?: UpdateState.Idle
                } else {
                    val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    fail(failureMessage(status, detail))
                }
            }
        }
    }

    private fun pendingInstallIntent(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }

    private fun failureMessage(status: Int, detail: String?): String {
        val base = when (status) {
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "Install was blocked"
            PackageInstaller.STATUS_FAILURE_ABORTED -> "Install was canceled"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "The update conflicts with the installed app"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "The update isn't compatible with the installed app"
            PackageInstaller.STATUS_FAILURE_INVALID -> "The downloaded update isn't a valid APK"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "Not enough storage to install the update"
            PackageInstaller.STATUS_FAILURE_TIMEOUT -> "The installer timed out"
            else -> "Couldn't install the update"
        }
        val lower = detail.orEmpty().lowercase()
        if (lower.contains("update_incompatible") || lower.contains("signature") || lower.contains("signing")) {
            return "The update is signed with a different key than the installed app. Uninstall the old version first."
        }
        return if (detail.isNullOrBlank()) base else "$base ($detail)"
    }

    // ---- HTTP ----

    private fun openConnection(url: String, api: Boolean): HttpURLConnection {
        val connection = URI(url).toURL().openConnection(proxyForRequest()) as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "ytm-rs-android/$currentVersion")
        if (api) {
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            githubToken()?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
        } else {
            connection.setRequestProperty("Accept", "application/octet-stream, text/plain, */*")
        }
        return connection
    }

    private fun githubToken(): String? =
        runCatching { System.getenv(TOKEN_VAR) }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    private fun proxyForRequest(): Proxy {
        val mode = runCatching { sessionStore.getProxyMode() }.getOrDefault("off")
        val spec = when (mode) {
            "custom" -> runCatching { sessionStore.getProxyUrl() }.getOrDefault("")
            "system" -> systemProxySpec()
            else -> null
        }
        return parseProxy(spec) ?: Proxy.NO_PROXY
    }

    private fun systemProxySpec(): String? = runCatching {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        @Suppress("DEPRECATION")
        val proxy = cm.defaultProxy ?: return null
        val host = proxy.host ?: return null
        if (proxy.port > 0) "http://$host:${proxy.port}" else null
    }.getOrNull()

    private fun parseProxy(spec: String?): Proxy? {
        val text = spec?.trim().orEmpty()
        if (text.isEmpty()) return null
        val withScheme = if (text.contains("://")) text else "http://$text"
        return runCatching {
            val uri = URI(withScheme)
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 80
            Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
        }.getOrNull()
    }

    private fun fetchText(url: String, api: Boolean, maxBytes: Long = 8L * 1024 * 1024): String {
        val conn = openConnection(url, api)
        try {
            val code = conn.responseCode
            if (code == 403 || code == 429) {
                val body = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(4096) }
                }.getOrNull().orEmpty()
                val wait = rateLimitWaitSeconds(
                    status = code,
                    retryAfterSecs = headerLong(conn, "retry-after"),
                    remaining = headerLong(conn, "x-ratelimit-remaining"),
                    resetEpochSecs = headerLong(conn, "x-ratelimit-reset"),
                    nowEpochSecs = System.currentTimeMillis() / 1000,
                )
                if (wait != null) {
                    throw RateLimitedException(System.currentTimeMillis() + wait * 1000L)
                }
                if (code == 403 && body.contains("rate limit", ignoreCase = true)) {
                    throw RateLimitedException(System.currentTimeMillis() + 60_000L)
                }
                throw IOException("GitHub returned HTTP $code${errorDetail(body)}")
            }
            if (code !in 200..299) {
                val body = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(512) }
                }.getOrNull().orEmpty()
                if (code == 401 && githubToken() != null) {
                    throw IOException("GitHub didn't accept the token in $TOKEN_VAR")
                }
                throw IOException("GitHub returned HTTP $code${errorDetail(body)}")
            }
            conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    total += read
                    if (total > maxBytes) throw IOException("Response from GitHub is too large")
                    out.write(buffer, 0, read)
                }
                return out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun headerLong(conn: HttpURLConnection, name: String): Long? =
        conn.getHeaderField(name)?.trim()?.toLongOrNull()

    private fun errorDetail(body: String): String {
        val text = body.trim().replace(Regex("\\s+"), " ")
        return if (text.isEmpty()) "" else ": ${text.take(240)}"
    }

    private fun parseReleases(json: String): List<UpdateRelease> {
        val array = JSONArray(json)
        val releases = ArrayList<UpdateRelease>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val tag = obj.optString("tag_name")
            val version = androidVersionFromTag(tag) ?: continue
            val assetsArray = obj.optJSONArray("assets")
            val assets = ArrayList<UpdateAsset>(assetsArray?.length() ?: 0)
            if (assetsArray != null) {
                for (j in 0 until assetsArray.length()) {
                    val assetObj = assetsArray.optJSONObject(j) ?: continue
                    assets += UpdateAsset(
                        name = assetObj.optString("name"),
                        url = assetObj.optString("browser_download_url"),
                        size = assetObj.optLong("size", 0L),
                        digest = if (assetObj.isNull("digest")) null else assetObj.optString("digest").takeIf { it.isNotEmpty() },
                    )
                }
            }
            releases += UpdateRelease(
                tag = tag,
                version = version,
                draft = obj.optBoolean("draft", false),
                prerelease = obj.optBoolean("prerelease", false),
                body = if (obj.isNull("body")) null else obj.optString("body"),
                assets = assets,
            )
        }
        return releases
    }

    private class RateLimitedException(val untilMillis: Long) : IOException("GitHub's rate limit")

    companion object {
        private const val TAG = "YtmUpdater"
        private const val TOKEN_VAR = "YTM_GITHUB_TOKEN"
        private const val PART_SUFFIX = ".part"
        private const val REQUEST_INSTALL = 4801

        private const val GITHUB_REPO = "thanhhungtn1/ytm-rs-android"
        private const val RELEASES_URL = "https://api.github.com/repos/$GITHUB_REPO/releases?per_page=30"

        const val ACTION_INSTALL_RESULT = "com.ytmrs.android.action.INSTALL_RESULT"

        @Volatile private var instance: AppUpdater? = null

        fun get(context: Context): AppUpdater =
            instance ?: synchronized(this) {
                instance ?: AppUpdater(context.applicationContext).also { instance = it }
            }
    }
}
