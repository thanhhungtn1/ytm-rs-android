package com.ytmrs.android.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

/** Mono 16-bit little-endian PCM captured for voice search, and the rate it ran at. */
data class CapturedVoiceClip(
    val pcm: ByteArray,
    val sampleRate: Int,
    /** False when the clip never had enough speech to recognize. */
    val heard: Boolean,
)

/** The microphone couldn't be opened at any supported sample rate. */
class VoiceCaptureUnavailableException(cause: Throwable? = null) : Exception(cause)

/**
 * Decides when a voice clip is finished: after [speechMs] of speech it counts
 * silence, and stops after [silenceMs] of it. Pure timing logic so the stop
 * rule is testable without a microphone.
 */
class VoiceActivityGate(
    private val speechThreshold: Float = 0.015f,
    private val speechMs: Int = 300,
    private val silenceMs: Int = 1_200,
) {
    var heard: Boolean = false
        private set

    private var speechTotalMs = 0
    private var silenceTotalMs = 0

    fun onFrame(level: Float, durationMs: Int): Boolean {
        if (durationMs <= 0) return false
        if (level >= speechThreshold) {
            speechTotalMs += durationMs
            silenceTotalMs = 0
            if (speechTotalMs >= speechMs) heard = true
            return false
        }
        if (!heard) return false
        silenceTotalMs += durationMs
        return silenceTotalMs >= silenceMs
    }
}

/** Records a short mono clip for on-device voice search. */
object VoiceQueryCapture {
    private val SAMPLE_RATES = intArrayOf(16_000, 44_100, 48_000)
    private const val MAX_DURATION_MS = 8_000
    private const val CHUNK_SAMPLES = 1_024
    private const val FRAME_MS = 20

    @SuppressLint("MissingPermission")
    suspend fun record(
        shouldStop: () -> Boolean,
        onLevel: (level: Float, hearing: Boolean) -> Unit,
    ): CapturedVoiceClip = withContext(Dispatchers.IO) {
        var last: VoiceCaptureUnavailableException? = null
        for (rate in SAMPLE_RATES) {
            try {
                return@withContext recordAt(rate, shouldStop, onLevel)
            } catch (e: VoiceCaptureUnavailableException) {
                last = e
            }
        }
        throw last ?: VoiceCaptureUnavailableException()
    }

    @SuppressLint("MissingPermission")
    private suspend fun recordAt(
        rate: Int,
        shouldStop: () -> Boolean,
        onLevel: (level: Float, hearing: Boolean) -> Unit,
    ): CapturedVoiceClip {
        val minBuffer = AudioRecord.getMinBufferSize(
            rate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) throw VoiceCaptureUnavailableException()

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, 8_192),
            )
        } catch (e: Exception) {
            throw VoiceCaptureUnavailableException(e)
        }

        try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) throw VoiceCaptureUnavailableException()
            try {
                recorder.startRecording()
            } catch (e: Exception) {
                throw VoiceCaptureUnavailableException(e)
            }
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw VoiceCaptureUnavailableException()
            }

            val maxSamples = rate * MAX_DURATION_MS / 1000
            val frameSamples = rate / 50
            val gate = VoiceActivityGate()
            val samples = ShortArray(maxSamples)
            val chunk = ShortArray(CHUNK_SAMPLES)
            val frame = FloatArray(frameSamples)
            var frameFill = 0
            var total = 0
            var stopped = false

            while (total < maxSamples && !stopped) {
                coroutineContext.ensureActive()
                if (shouldStop()) break
                val want = minOf(chunk.size, maxSamples - total)
                val read = try {
                    recorder.read(chunk, 0, want)
                } catch (e: Exception) {
                    throw VoiceCaptureUnavailableException(e)
                }
                if (read < 0) throw VoiceCaptureUnavailableException()
                if (read == 0) continue
                System.arraycopy(chunk, 0, samples, total, read)
                total += read

                var index = 0
                while (index < read) {
                    val copy = minOf(frameSamples - frameFill, read - index)
                    for (j in 0 until copy) frame[frameFill + j] = chunk[index + j].toFloat()
                    frameFill += copy
                    index += copy
                    if (frameFill == frameSamples) {
                        var sum = 0.0
                        for (i in 0 until frameSamples) {
                            val v = frame[i] / 32768f
                            sum += (v * v).toDouble()
                        }
                        val level = sqrt(sum / frameSamples).toFloat()
                        val shouldEnd = gate.onFrame(level, FRAME_MS)
                        frameFill = 0
                        onLevel(level, gate.heard)
                        if (shouldEnd || shouldStop()) {
                            stopped = true
                            break
                        }
                    }
                }
            }

            val bytes = ByteArray(total * 2)
            for (i in 0 until total) {
                val sample = samples[i].toInt()
                bytes[i * 2] = (sample and 0xff).toByte()
                bytes[i * 2 + 1] = ((sample shr 8) and 0xff).toByte()
            }
            return CapturedVoiceClip(pcm = bytes, sampleRate = rate, heard = gate.heard)
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }
}
