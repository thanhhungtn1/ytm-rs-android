package com.ytmrs.android.updater

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** Tag prefix for Android releases (the desktop workflow uses plain `v*`). */
const val ANDROID_TAG_PREFIX = "android-v"

/** Release asset name prefix for the universal APK. */
const val ANDROID_APK_PREFIX = "ytm-rs-android-"

/** A GitHub release asset. */
data class UpdateAsset(
    val name: String,
    val url: String,
    val size: Long,
    val digest: String?,
)

/** An Android release from GitHub. */
data class UpdateRelease(
    val tag: String,
    val version: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val body: String?,
    val assets: List<UpdateAsset>,
)

/** State of the in-app updater, mirroring the desktop updater's states. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Downloading(val version: String, val percent: Int) : UpdateState
    data class Ready(val version: String, val apkPath: String, val apkSize: Long) : UpdateState
    data class NeedsPermission(val version: String, val apkPath: String, val apkSize: Long) : UpdateState
    data class Installing(val version: String) : UpdateState
    data class Installed(val version: String) : UpdateState
    data class RateLimited(val retryAtMillis: Long) : UpdateState
    data class Failed(val message: String) : UpdateState
}

// ---- Versions & releases ----

internal fun parseVersion(version: String): List<Long>? {
    val v = version.trim().removePrefix("v")
    if (v.isEmpty()) return null
    val parts = v.split('.')
    if (parts.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
    return parts.map { it.toLongOrNull() ?: return null }
}

/** Dotted numeric version comparison; a leading "v" is ignored. */
fun compareVersions(a: String, b: String): Int {
    val pa = parseVersion(a) ?: return 0
    val pb = parseVersion(b) ?: return 0
    val length = maxOf(pa.size, pb.size)
    for (i in 0 until length) {
        val cmp = (pa.getOrNull(i) ?: 0L).compareTo(pb.getOrNull(i) ?: 0L)
        if (cmp != 0) return cmp
    }
    return 0
}

fun isNewerVersion(candidate: String, current: String): Boolean =
    compareVersions(candidate, current) > 0

/** The version in an Android release tag (`android-v0.2.0` -> `0.2.0`), or null. */
fun androidVersionFromTag(tag: String): String? {
    if (!tag.startsWith(ANDROID_TAG_PREFIX)) return null
    val version = tag.removePrefix(ANDROID_TAG_PREFIX).trim()
    return version.takeIf { parseVersion(it) != null }
}

fun apkAssetName(version: String): String = "$ANDROID_APK_PREFIX$version.apk"

fun checksumAssetName(version: String): String = "${apkAssetName(version)}.sha256"

/** The newest published stable Android release in the feed. */
fun latestAndroidRelease(releases: List<UpdateRelease>): UpdateRelease? =
    releases
        .filter { !it.draft && !it.prerelease }
        .filter { androidVersionFromTag(it.tag) == it.version && parseVersion(it.version) != null }
        .maxWithOrNull { a, b -> compareVersions(a.version, b.version) }

/** The release to install over [currentVersion], if one is newer. */
fun pickUpdateRelease(releases: List<UpdateRelease>, currentVersion: String): UpdateRelease? =
    latestAndroidRelease(releases)?.takeIf { isNewerVersion(it.version, currentVersion) }

fun findApkAsset(release: UpdateRelease): UpdateAsset? =
    release.assets.firstOrNull { it.name == apkAssetName(release.version) }

fun findChecksumAsset(release: UpdateRelease): UpdateAsset? =
    release.assets.firstOrNull { it.name == checksumAssetName(release.version) }

// ---- Checksums ----

fun isSha256Hex(value: String): Boolean =
    value.length == 64 && value.all { it in '0'..'9' || it in 'a'..'f' }

/** GitHub's asset digest (`sha256:<hex>`), in lowercase hex. */
fun parseDigest(digest: String?): String? {
    val text = digest?.trim()?.lowercase() ?: return null
    if (!text.startsWith("sha256:")) return null
    return text.removePrefix("sha256:").takeIf(::isSha256Hex)
}

/** The hex digest in a `sha256sum` file (`<hex>  ytm-rs-android-<v>.apk`). */
fun parseSha256Sum(text: String): String? {
    val line = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
    val token = line.split(Regex("\\s+")).firstOrNull()?.lowercase() ?: return null
    return token.takeIf(::isSha256Hex)
}

private const val HEX = "0123456789abcdef"

private fun ByteArray.toHex(): String {
    val out = StringBuilder(size * 2)
    for (byte in this) {
        val value = byte.toInt() and 0xff
        out.append(HEX[value ushr 4])
        out.append(HEX[value and 0x0f])
    }
    return out.toString()
}

fun sha256Hex(input: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        if (read > 0) digest.update(buffer, 0, read)
    }
    return digest.digest().toHex()
}

fun sha256Hex(file: File): String = file.inputStream().use(::sha256Hex)

// ---- GitHub rate limit ----

/**
 * How long (seconds) until a GitHub rate-limit refusal ends, or null when the
 * response isn't a rate limit. Mirrors the desktop updater's header handling:
 * `retry-after` first, then `x-ratelimit-reset` when remaining is 0, then one
 * minute for a bare 429; clamped between one minute and one hour.
 */
fun rateLimitWaitSeconds(
    status: Int,
    retryAfterSecs: Long?,
    remaining: Long?,
    resetEpochSecs: Long?,
    nowEpochSecs: Long,
): Long? {
    if (status != 403 && status != 429) return null
    val wait = when {
        retryAfterSecs != null -> retryAfterSecs
        remaining == 0L -> resetEpochSecs?.let { (it - nowEpochSecs).coerceAtLeast(0L) } ?: 3600L
        status == 429 -> 60L
        else -> return null
    }
    return wait.coerceIn(60L, 3600L)
}

// ---- UI text ----

fun updateStatusText(
    state: UpdateState,
    currentVersion: String,
    nowMillis: Long = System.currentTimeMillis(),
): String = when (state) {
    UpdateState.Idle -> "Version $currentVersion"
    UpdateState.Checking -> "Checking for updates…"
    UpdateState.UpToDate -> "You're up to date (version $currentVersion)"
    is UpdateState.Downloading -> "Downloading version ${state.version}… ${state.percent}%"
    is UpdateState.Ready -> "Version ${state.version} is ready to install"
    is UpdateState.NeedsPermission -> "Allow installs from this app to update to ${state.version}"
    is UpdateState.Installing -> "Installing version ${state.version}… confirm in the system dialog"
    is UpdateState.Installed -> "Updated to version ${state.version}"
    is UpdateState.RateLimited -> {
        val minutes = ((state.retryAtMillis - nowMillis).coerceAtLeast(0L) + 59_999L) / 60_000L
        val wait = minutes.coerceAtLeast(1L)
        "GitHub's rate limit was reached. Try again in $wait minute${if (wait == 1L) "" else "s"}."
    }
    is UpdateState.Failed -> "Update failed: ${state.message}"
}

fun updateNotesVersion(state: UpdateState, currentVersion: String): String = when (state) {
    is UpdateState.Ready -> state.version
    is UpdateState.NeedsPermission -> state.version
    is UpdateState.Installing -> state.version
    is UpdateState.Installed -> state.version
    else -> currentVersion
}
