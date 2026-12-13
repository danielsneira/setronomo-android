package com.danielneira.setronomo.platform

import android.media.AudioManager
import com.danielneira.setronomo.state.FakeBeatScheduler
import com.danielneira.setronomo.state.MetronomeSessionViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Recording fake of the focus seam: no `AudioManager` instance, so the rules run on the JVM (P3.7, T15). */
private class FakeAudioFocus : AudioFocusSeam {
    private var listener: ((FocusChange) -> Unit)? = null
    var listenerRegisteredBeforeFirstRequest: Boolean? = null
    var requests = 0
    var abandons = 0

    override fun onFocusChange(listener: (FocusChange) -> Unit) {
        this.listener = listener
    }

    override fun request() {
        if (listenerRegisteredBeforeFirstRequest == null) listenerRegisteredBeforeFirstRequest = listener != null
        requests += 1
    }

    override fun abandon() {
        abandons += 1
    }

    fun deliver(change: FocusChange) {
        val registered = checkNotNull(listener) { "the listener must be registered before any focus change" }
        registered(change)
    }
}

class AudioFocusControllerTest {
    private var clock = 10_000L
    private val scheduler = FakeBeatScheduler()
    private val session = MetronomeSessionViewModel(scheduler, nowFrame = { clock })
    private val focus = FakeAudioFocus()
    private val controller = AudioFocusController(session, scheduler, focus)

    @Test
    fun `the focus request is made on start, after the listener is registered`() {
        session.start()
        assertEquals(1, focus.requests)
        assertEquals(0, focus.abandons)
        assertEquals(true, focus.listenerRegisteredBeforeFirstRequest)
    }

    @Test
    fun `the focus is abandoned on stop`() {
        session.start()
        session.stop()
        assertEquals(1, focus.abandons)
    }

    @Test
    fun `a second start after a stop requests focus again`() {
        session.start()
        session.stop()
        session.start()
        assertEquals(2, focus.requests)
        assertEquals(1, focus.abandons)
    }

    @Test
    fun `a beat never touches the focus request`() {
        session.start()
        clock += 24_000L
        session.setBpm(200)
        assertEquals(1, focus.requests)
        assertEquals(0, focus.abandons)
        assertEquals(1, scheduler.beats.size)
    }

    @Test
    fun `a duck scales the click gain to 0_3 and does not stop the session`() {
        session.start()
        focus.deliver(FocusChange.LOSS_TRANSIENT_CAN_DUCK)
        assertEquals(listOf(0.3f), scheduler.gains)
        assertTrue(session.state.value.running)
        assertEquals(0, scheduler.cancelCount)
        assertEquals(0, focus.abandons)
    }

    @Test
    fun `a gain change restores nominal gain`() {
        session.start()
        focus.deliver(FocusChange.LOSS_TRANSIENT_CAN_DUCK)
        focus.deliver(FocusChange.GAIN)
        assertEquals(listOf(0.3f, 1f), scheduler.gains)
        assertTrue(session.state.value.running)
    }

    @Test
    fun `AUDIOFOCUS_LOSS stops the session and leaves it stopped`() {
        session.start()
        focus.deliver(FocusChange.LOSS)
        assertFalse(session.state.value.running)
        assertEquals(1, scheduler.cancelCount)
        assertEquals(1, focus.abandons)
    }

    @Test
    fun `five further fake seconds after a loss start nothing`() {
        session.start()
        focus.deliver(FocusChange.LOSS)
        clock += 5_000L
        focus.deliver(FocusChange.GAIN)
        assertFalse(session.state.value.running)
        assertEquals(1, scheduler.beats.size)
        assertEquals(1, focus.requests)
    }

    @Test
    fun `a loss while stopped changes nothing`() {
        focus.deliver(FocusChange.LOSS)
        assertFalse(session.state.value.running)
        assertEquals(1, session.state.value.beatIndex)
        assertEquals(0, scheduler.cancelCount)
        assertEquals(0, focus.abandons)
        assertEquals(0, focus.requests)
    }

    @Test
    fun `a loss and a user stop share one release path, so focus is abandoned once`() {
        session.start()
        focus.deliver(FocusChange.LOSS)
        assertEquals(1, focus.abandons)
        session.stop()
        assertEquals(1, focus.abandons)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun `the platform codes map a transient call loss to the same stop as a permanent loss`() {
        assertEquals(FocusChange.GAIN, focusChangeOf(AudioManager.AUDIOFOCUS_GAIN))
        assertEquals(FocusChange.GAIN, focusChangeOf(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK))
        assertEquals(
            FocusChange.LOSS_TRANSIENT_CAN_DUCK,
            focusChangeOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK),
        )
        assertEquals(FocusChange.LOSS, focusChangeOf(AudioManager.AUDIOFOCUS_LOSS))
        assertEquals(FocusChange.LOSS, focusChangeOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT))
        assertNull(focusChangeOf(Int.MIN_VALUE))
    }
}
