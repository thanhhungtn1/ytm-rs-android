package com.ytmrs.android

import com.ytmrs.android.voice.VoiceActivityGate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceActivityGateTest {
    @Test fun silenceNeverStopsAndIsNotHeard() {
        val gate = VoiceActivityGate()
        repeat(400) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertFalse(gate.heard)
    }

    @Test fun stopsAfterSpeechThenSilence() {
        val gate = VoiceActivityGate()
        repeat(15) { assertFalse(gate.onFrame(0.1f, 20)) }
        assertTrue(gate.heard)
        repeat(59) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertTrue(gate.onFrame(0.001f, 20))
    }

    @Test fun shortBlipIsNotSpeechAndDoesNotStop() {
        val gate = VoiceActivityGate()
        repeat(5) { assertFalse(gate.onFrame(0.1f, 20)) }
        repeat(100) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertFalse(gate.heard)
        repeat(10) { assertFalse(gate.onFrame(0.1f, 20)) }
        assertTrue(gate.heard)
        repeat(59) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertTrue(gate.onFrame(0.001f, 20))
    }

    @Test fun timingUsesDurationNotFrameCount() {
        val gate = VoiceActivityGate()
        repeat(10) { assertFalse(gate.onFrame(0.1f, 30)) }
        assertTrue(gate.heard)
        repeat(39) { assertFalse(gate.onFrame(0.001f, 30)) }
        assertTrue(gate.onFrame(0.001f, 30))
    }

    @Test fun speechResetsTheSilenceCountdown() {
        val gate = VoiceActivityGate()
        repeat(15) { gate.onFrame(0.1f, 20) }
        repeat(40) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertFalse(gate.onFrame(0.1f, 20))
        repeat(59) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertTrue(gate.onFrame(0.001f, 20))
    }
}
