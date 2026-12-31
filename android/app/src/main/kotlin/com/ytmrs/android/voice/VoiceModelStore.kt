package com.ytmrs.android.voice

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/** There isn't room on disk for the requested model files. */
class InsufficientSpaceException : IOException("Not enough free space")

/**
 * Stores downloaded TinyASR model files under [rootDir] and downloads them on
 * demand, verifying each gzip file's SHA-256 before unpacking it atomically.
 */
class VoiceModelStore(
    private val rootDir: File,
    private val baseUrl: String = VOICE_MODELS_BASE_URL,
    private val proxy: () -> Proxy = { Proxy.NO_PROXY },
    private val userAgent: String = "ytm-rs-android",
    private val usableSpace: () -> Long = { rootDir.usableSpace },
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 30_000,
) {
    fun fileFor(file: VoiceModelFile): File = File(rootDir, file.installedName)

    fun isInstalled(file: VoiceModelFile): Boolean {
        val target = fileFor(file)
        return target.isFile && target.length() > 0
    }

    fun isInstalled(id: String): Boolean =
        VOICE_MODEL_CATALOG.any { it.id == id && isInstalled(it) }

    fun installedFiles(): List<VoiceModelFile> = VOICE_MODEL_CATALOG.filter(::isInstalled)

    fun installedBytes(): Long = installedFiles().sumOf { fileFor(it).length() }

    fun deleteAll() {
        rootDir.deleteRecursively()
    }

    fun cleanPartials() {
        if (!rootDir.exists()) return
        rootDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(PART_SUFFIX) }
            .forEach { it.delete() }
    }

    suspend fun ensure(
        files: List<VoiceModelFile>,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (files.isEmpty()) return@withContext Result.success(Unit)
        rootDir.mkdirs()
        val total = files.sumOf { it.compressedBytes }
        if (usableSpace() < total * 2) {
            return@withContext Result.failure(InsufficientSpaceException())
        }
        try {
            var completed = 0L
            for (file in files) {
                download(file, completed, total, onProgress)
                completed += file.compressedBytes
                onProgress(completed, total)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(if (e is IOException) e else IOException(e.message ?: "Download failed", e))
        }
    }

    private suspend fun download(
        file: VoiceModelFile,
        completedBefore: Long,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val uri = URI(baseUrl + file.urlName)
        if (uri.scheme != "https" && uri.host != "127.0.0.1") {
            throw IOException("Model downloads must use HTTPS")
        }
        val target = fileFor(file)
        target.parentFile?.mkdirs()
        val part = File(target.parentFile, target.name + PART_SUFFIX)
        part.delete()
        val digest = MessageDigest.getInstance("SHA-256")
        val connection = uri.toURL().openConnection(proxy()) as HttpURLConnection
        try {
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/octet-stream")
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Model download failed with HTTP $code")
            connection.inputStream.use { raw ->
                val counting = CountingInputStream(raw)
                val digesting = DigestInputStream(counting, digest)
                var lastReported = 0L
                GZIPInputStream(digesting).use { gzip ->
                    part.outputStream().use { out ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = gzip.read(buffer)
                            if (read < 0) break
                            if (read == 0) continue
                            out.write(buffer, 0, read)
                            val downloaded = completedBefore + counting.count
                            if (downloaded - lastReported >= PROGRESS_STEP) {
                                lastReported = downloaded
                                onProgress(downloaded, total)
                            }
                        }
                    }
                }
                onProgress(completedBefore + counting.count, total)
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(file.sha256, ignoreCase = true)) {
                throw IOException("Model checksum mismatch")
            }
            try {
                Files.move(
                    part.toPath(),
                    target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: Throwable) {
            part.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    private class CountingInputStream(input: InputStream) : FilterInputStream(input) {
        var count: Long = 0
            private set

        override fun read(): Int {
            val value = super.read()
            if (value >= 0) count++
            return value
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val read = super.read(b, off, len)
            if (read > 0) count += read
            return read
        }
    }

    private companion object {
        const val PART_SUFFIX = ".part"
        const val PROGRESS_STEP = 64L * 1024L
    }
}
