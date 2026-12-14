package com.danielneira.setronomo.state

import com.danielneira.setronomo.data.InMemorySetlistRepository
import com.danielneira.setronomo.platform.AudioFocusSeam
import com.danielneira.setronomo.platform.FocusChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Pure-JVM proof that AppSession wires one session, one repository and one focus controller. */
class AppSessionTest {
    private class RecordingFocus : AudioFocusSeam {
        var listener: ((FocusChange) -> Unit)? = null
        var requests = 0
        var abandons = 0

        override fun onFocusChange(listener: (FocusChange) -> Unit) {
            this.listener = listener
        }

        override fun request() {
            requests += 1
        }

        override fun abandon() {
            abandons += 1
        }
    }

    private val scheduler = FakeBeatScheduler()
    private val focus = RecordingFocus()
    private val repository = InMemorySetlistRepository()
    private var released = 0
    private val session = AppSession(
        repository = repository,
        scheduler = scheduler,
        nowFrame = { 1_000L },
        focus = focus,
        onRelease = { released += 1 },
    )

    @Test
    fun `the session holds the one repository it was given`() {
        assertSame(repository, session.repository)
    }

    @Test
    fun `starting the shared session requests focus and anchors at the audio clock`() {
        session.metronome.start()

        assertTrue(session.metronome.state.value.running)
        assertEquals(1, focus.requests)
        assertEquals(1_000L, scheduler.beats.single().frame)
    }

    @Test
    fun `a focus loss stops the one shared session`() {
        session.metronome.start()

        focus.listener?.invoke(FocusChange.LOSS)

        assertFalse(session.metronome.state.value.running)
    }

    @Test
    fun `release stops through the session, abandons focus and releases the engine once`() {
        session.metronome.start()

        session.release()

        assertFalse(session.metronome.state.value.running)
        assertEquals(1, focus.abandons)
        assertEquals(1, released)
    }
}
