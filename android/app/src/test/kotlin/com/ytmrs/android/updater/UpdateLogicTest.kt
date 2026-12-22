package com.ytmrs.android.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File

class UpdateLogicTest {

    private fun asset(name: String, url: String = "https://example.invalid/$name", size: Long = 10L, digest: String? = null) =
        UpdateAsset(name = name, url = url, size = size, digest = digest)

    private fun release(
        version: String,
        tag: String = "android-v$version",
        draft: Boolean = false,
        prerelease: Boolean = false,
        body: String? = null,
        assets: List<UpdateAsset> = emptyList(),
    ) = UpdateRelease(tag = tag, version = version, draft = draft, prerelease = prerelease, body = body, assets = assets)

    @Test
    fun versions_compareNumerically() {
        assertTrue(compareVersions("0.2.0", "0.1.0") > 0)
        assertTrue(compareVersions("0.1.0", "0.2.0") < 0)
        assertEquals(0, compareVersions("0.1.0", "0.1.0"))
        assertEquals(0, compareVersions("v0.1", "0.1.0"))
        // 0.10 is newer than 0.9: parts compare as numbers, not text.
        assertTrue(compareVersions("0.10.0", "0.9.0") > 0)
        assertTrue(compareVersions("1.0", "0.99.99") > 0)
    }

    @Test
    fun isNewerVersion_onlyWhenStrictlyNewer() {
        assertTrue(isNewerVersion("0.2.0", "0.1.0"))
        assertFalse(isNewerVersion("0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("0.0.9", "0.1.0"))
        assertFalse(isNewerVersion("not a version", "0.1.0"))
    }

    @Test
    fun androidVersion_comesFromTheAndroidTagOnly() {
        assertEquals("0.2.0", androidVersionFromTag("android-v0.2.0"))
        assertNull(androidVersionFromTag("v0.2.0"))
        assertNull(androidVersionFromTag("android-v"))
        assertNull(androidVersionFromTag("android-vnightly"))
    }

    @Test
    fun latestRelease_skipsDraftsPrereleasesAndDesktopTags() {
        val releases = listOf(
            release("0.3.0", tag = "v0.3.0"),
            release("0.4.0", draft = true),
            release("0.5.0", prerelease = true),
            release("0.2.0"),
            release("0.1.0"),
        )
        assertEquals("0.2.0", latestAndroidRelease(releases)?.version)
    }

    @Test
    fun latestRelease_picksTheNewestByNumber() {
        val releases = listOf(release("0.9.0"), release("0.10.0"), release("0.2.0"))
        assertEquals("0.10.0", latestAndroidRelease(releases)?.version)
    }

    @Test
    fun pickUpdateRelease_returnsOnlyNewerReleases() {
        val releases = listOf(release("0.2.0"))
        assertEquals("0.2.0", pickUpdateRelease(releases, "0.1.0")?.version)
        assertNull(pickUpdateRelease(releases, "0.2.0"))
        assertNull(pickUpdateRelease(releases, "0.3.0"))
    }

    @Test
    fun assets_matchTheWorkflowNames() {
        assertEquals("ytm-rs-android-0.2.0.apk", apkAssetName("0.2.0"))
        assertEquals("ytm-rs-android-0.2.0.apk.sha256", checksumAssetName("0.2.0"))

        val apk = asset(apkAssetName("0.2.0"))
        val sum = asset(checksumAssetName("0.2.0"))
        val other = asset("ytm-rs-android-0.1.0.apk")
        val r = release("0.2.0", assets = listOf(other, sum, apk))
        assertEquals(apk, findApkAsset(r))
        assertEquals(sum, findChecksumAsset(r))
    }

    @Test
    fun digest_parsesGitHubsSha256Prefix() {
        val hex = "a".repeat(64)
        assertEquals(hex, parseDigest("sha256:$hex"))
        assertEquals(hex, parseDigest("SHA256:${hex.uppercase()}"))
        assertNull(parseDigest(null))
        assertNull(parseDigest(""))
        assertNull(parseDigest("md5:$hex"))
        assertNull(parseDigest("sha256:nothex"))
    }

    @Test
    fun sha256Sum_parsesTheFirstToken() {
        val hex = "b".repeat(64)
        assertEquals(hex, parseSha256Sum("$hex  ytm-rs-android-0.2.0.apk\n"))
        assertEquals(hex, parseSha256Sum("\n  $hex *ytm-rs-android-0.2.0.apk  \n"))
        assertNull(parseSha256Sum(""))
        assertNull(parseSha256Sum("not-a-checksum  file.apk"))
    }

    @Test
    fun sha256Hex_hashesAStreamAndAFile() {
        // "abc" from FIPS 180-2.
        val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(expected, sha256Hex(ByteArrayInputStream("abc".toByteArray())))
        val file = File.createTempFile("ytm-rs-update-test", ".apk")
        try {
            file.writeText("abc")
            assertEquals(expected, sha256Hex(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun rateLimit_waitComesFromTheHeaders() {
        assertEquals(120L, rateLimitWaitSeconds(403, 120L, null, null, 0L))
        // x-ratelimit-reset is epoch seconds.
        assertEquals(600L, rateLimitWaitSeconds(403, null, 0L, 1_000L + 600L, 1_000L))
        assertEquals(60L, rateLimitWaitSeconds(429, null, null, null, 0L))
        // A 403 without rate-limit headers is a plain error.
        assertNull(rateLimitWaitSeconds(403, null, 5L, null, 0L))
        assertNull(rateLimitWaitSeconds(404, 120L, null, null, 0L))
        // Clamped to between a minute and an hour.
        assertEquals(3_600L, rateLimitWaitSeconds(429, 99_999L, null, null, 0L))
        assertEquals(60L, rateLimitWaitSeconds(429, 1L, null, null, 0L))
    }

    @Test
    fun statusText_describesEachState() {
        assertEquals("Version 0.1.0", updateStatusText(UpdateState.Idle, "0.1.0"))
        assertEquals("Checking for updates…", updateStatusText(UpdateState.Checking, "0.1.0"))
        assertEquals(
            "You're up to date (version 0.1.0)",
            updateStatusText(UpdateState.UpToDate, "0.1.0"),
        )
        assertEquals(
            "Downloading version 0.2.0… 42%",
            updateStatusText(UpdateState.Downloading("0.2.0", 42), "0.1.0"),
        )
        assertEquals(
            "Version 0.2.0 is ready to install",
            updateStatusText(UpdateState.Ready("0.2.0", "/tmp/a.apk", 1L), "0.1.0"),
        )
        assertEquals(
            "Update failed: no network",
            updateStatusText(UpdateState.Failed("no network"), "0.1.0"),
        )
        assertEquals(
            "GitHub's rate limit was reached. Try again in 2 minutes.",
            updateStatusText(UpdateState.RateLimited(1_000L + 90_000L), "0.1.0", nowMillis = 1_000L),
        )
    }

    @Test
    fun notesVersion_followsTheVersionTheStateIsAbout() {
        assertEquals("0.1.0", updateNotesVersion(UpdateState.Idle, "0.1.0"))
        assertEquals("0.2.0", updateNotesVersion(UpdateState.Ready("0.2.0", "/tmp/a.apk", 1L), "0.1.0"))
        assertEquals("0.2.0", updateNotesVersion(UpdateState.NeedsPermission("0.2.0", "/tmp/a.apk", 1L), "0.1.0"))
        assertEquals("0.2.0", updateNotesVersion(UpdateState.Installing("0.2.0"), "0.1.0"))
        assertEquals("0.2.0", updateNotesVersion(UpdateState.Installed("0.2.0"), "0.1.0"))
    }
}
