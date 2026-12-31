package com.ytmrs.android

import com.ytmrs.android.ui.VoiceFlowOwner
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceFlowOwnerTest {
    @Test
    fun cancel_completesPendingConfirmFalseAndReleasesOldPause() {
        val owner = VoiceFlowOwner()
        val generation = owner.begin()
        val decision = CompletableDeferred<Boolean>()
        assertTrue(owner.installConfirm(generation, decision))
        owner.notePaused(generation, "track-1")

        val old = owner.cancel()

        assertEquals(generation, old)
        assertTrue(decision.isCompleted)
        assertFalse(decision.getCompleted())
        assertFalse(owner.isCurrent(generation))
        assertEquals("track-1", owner.takePause(old))
        assertNull(owner.takePause(old))
    }

    @Test
    fun staleCleanup_doesNotTouchNewerConfirmOrPause() {
        val owner = VoiceFlowOwner()
        val gen1 = owner.begin()
        val first = CompletableDeferred<Boolean>()
        assertTrue(owner.installConfirm(gen1, first))
        owner.notePaused(gen1, "track-1")
        owner.cancel()

        val gen2 = owner.begin()
        val second = CompletableDeferred<Boolean>()
        assertTrue(owner.installConfirm(gen2, second))
        owner.notePaused(gen2, "track-2")

        owner.clearConfirm(gen1)
        assertNull(owner.takePause(gen1))

        owner.confirm()
        assertTrue(second.isCompleted)
        assertTrue(second.getCompleted())
        assertEquals("track-2", owner.takePause(gen2))
    }

    @Test
    fun staleInstall_isRejected() {
        val owner = VoiceFlowOwner()
        val gen1 = owner.begin()
        owner.cancel()
        val decision = CompletableDeferred<Boolean>()

        assertFalse(owner.installConfirm(gen1, decision))
        owner.confirm()
        assertFalse(decision.isCompleted)
    }
}
