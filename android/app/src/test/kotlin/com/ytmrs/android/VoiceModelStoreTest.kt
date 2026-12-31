package com.ytmrs.android

import com.ytmrs.android.voice.InsufficientSpaceException
import com.ytmrs.android.voice.VoiceModelFile
import com.ytmrs.android.voice.VoiceModelStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream
import kotlin.concurrent.thread

class VoiceModelStoreTest {
    private lateinit var tempDir: File

    @Before fun setUp() {
        tempDir = Files.createTempDirectory("voice-model-store").toFile()
    }

    @After fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test fun ensure_downloadsVerifiesAndDecompresses() = runBlocking {
        val gz = gzip("hello voice")
        val file = testFile("ok", gz)
        TestServer(gz).use { server ->
            val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
            val progress = mutableListOf<Pair<Long, Long>>()
            store.ensure(listOf(file)) { done, total -> progress += done to total }.getOrThrow()
            assertEquals("hello voice", File(tempDir, "ok.tzf").readText())
            assertTrue(store.isInstalled(file))
            assertFalse(File(tempDir, "ok.tzf.part").exists())
            assertEquals(gz.size.toLong() to gz.size.toLong(), progress.last())
        }
    }

    @Test fun ensure_hashMismatch_leavesNoFile() = runBlocking {
        val gz = gzip("hello voice")
        val file = testFile("bad", gz).copy(sha256 = "0".repeat(64))
        TestServer(gz).use { server ->
            val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
            assertTrue(store.ensure(listOf(file)) { _, _ -> }.isFailure)
            assertFalse(store.isInstalled(file))
            assertFalse(File(tempDir, "bad.tzf").exists())
            assertFalse(File(tempDir, "bad.tzf.part").exists())
        }
    }

    @Test fun ensure_httpErrorFails() = runBlocking {
        val gz = gzip("hello voice")
        TestServer(gz, status = 404).use { server ->
            val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
            assertTrue(store.ensure(listOf(testFile("missing", gz))) { _, _ -> }.isFailure)
            assertFalse(File(tempDir, "missing.tzf").exists())
            assertFalse(File(tempDir, "missing.tzf.part").exists())
        }
    }

    @Test fun ensure_truncatedGzipFailsAndLeavesNoFiles() = runBlocking {
        val truncated = gzip("hello voice").copyOf(15)
        val file = testFile("truncated", truncated)
        TestServer(truncated).use { server ->
            val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
            assertTrue(store.ensure(listOf(file)) { _, _ -> }.isFailure)
            assertFalse(store.isInstalled(file))
            assertFalse(File(tempDir, "truncated.tzf").exists())
            assertFalse(File(tempDir, "truncated.tzf.part").exists())
        }
    }

    @Test fun ensure_corruptNonGzipFailsAndLeavesNoFiles() = runBlocking {
        val body = "not a gzip stream".toByteArray()
        val file = VoiceModelFile("corrupt", "corrupt.tzf.gz", "corrupt.tzf", body.size.toLong(), sha256(body), emptyList())
        TestServer(body).use { server ->
            val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
            assertTrue(store.ensure(listOf(file)) { _, _ -> }.isFailure)
            assertFalse(store.isInstalled(file))
            assertFalse(File(tempDir, "corrupt.tzf").exists())
            assertFalse(File(tempDir, "corrupt.tzf.part").exists())
        }
    }

    @Test fun ensure_lowSpaceFailsBeforeAnyRequest() = runBlocking {
        val gz = gzip("hello voice")
        TestServer(gz).use { server ->
            val requests = server.requestCount
            val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl, usableSpace = { 1L })
            val result = store.ensure(listOf(testFile("small", gz))) { _, _ -> }
            assertTrue(result.exceptionOrNull() is InsufficientSpaceException)
            assertEquals(requests, server.requestCount)
            assertFalse(File(tempDir, "small.tzf").exists())
            assertFalse(File(tempDir, "small.tzf.part").exists())
        }
    }

    @Test fun ensure_createsMissingRootDirectoryBeforeSpaceCheck() = runBlocking {
        val gz = gzip("hello voice")
        val file = testFile("fresh", gz)
        TestServer(gz).use { server ->
            val nested = File(tempDir, "nested/voice-models")
            assertFalse(nested.exists())
            val store = VoiceModelStore(nested, baseUrl = server.baseUrl)
            store.ensure(listOf(file)) { _, _ -> }.getOrThrow()
            assertEquals("hello voice", File(nested, "fresh.tzf").readText())
        }
    }

    @Test fun cleanPartialsAndDeleteAll_removeFiles() {
        val store = VoiceModelStore(tempDir)
        File(tempDir, "x.tzf.part").writeText("partial")
        store.cleanPartials()
        assertFalse(File(tempDir, "x.tzf.part").exists())
        store.deleteAll()
        assertFalse(tempDir.exists())
    }

    private fun testFile(id: String, gz: ByteArray) = VoiceModelFile(
        id = id,
        urlName = "$id.tzf.gz",
        installedName = "$id.tzf",
        compressedBytes = gz.size.toLong(),
        sha256 = sha256(gz),
        languages = emptyList(),
    )

    private fun gzip(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray()) }
        return out.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private class TestServer(
        private val body: ByteArray,
        private val status: Int = 200,
    ) : AutoCloseable {
        private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val baseUrl = "http://127.0.0.1:${socket.localPort}/"

        @Volatile
        var requestCount = 0
            private set

        private val worker = thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                client.use { c ->
                    requestCount++
                    val reader = c.getInputStream().bufferedReader()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val reason = if (status == 200) "OK" else "Error"
                    val header = "HTTP/1.1 $status $reason\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                    val out = c.getOutputStream()
                    out.write(header.toByteArray())
                    out.write(body)
                    out.flush()
                }
            }
        }

        override fun close() {
            socket.close()
            worker.join(1000)
        }
    }
}
