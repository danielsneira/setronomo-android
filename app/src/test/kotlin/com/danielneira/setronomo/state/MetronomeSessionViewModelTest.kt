package com.danielneira.setronomo.state

import app.cash.turbine.test
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.Measure
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T12's start/stop/BPM half (P3.2): R11, R12 and R1's entry points, over a fake engine. */
class MetronomeSessionViewModelTest {
    private var clock = 10_000L
    private val scheduler = FakeBeatScheduler()
    private val session = MetronomeSessionViewModel(scheduler, nowFrame = { clock })

    @Test
    fun `a new session is stopped at 120 BPM, 4-4, beat 1`() {
        assertEquals(MetronomeState(120, Measure.FOUR_FOUR, running = false, beatIndex = 1), session.state.value)
    }

    @Test
    fun `R11 start from stopped begins at beat 1 anchored at the current frame`() {
        session.start()
        assertTrue(session.state.value.running)
        assertEquals(1, session.state.value.beatIndex)
        val first = scheduler.beats.single()
        assertEquals(10_000L, first.frame)
        assertEquals(0, first.tickInBar)
        assertEquals(Accent.ACCENT, first.accent)
    }

    @Test
    fun `R11 start after a stop begins at beat 1 again with a new origin`() {
        session.start()
        session.stop()
        clock = 99_000L
        session.start()
        assertEquals(1, session.state.value.beatIndex)
        assertEquals(99_000L, scheduler.beats.last().frame)
        assertEquals(2, scheduler.beats.size)
    }

    @Test
    fun `starting while running schedules nothing more`() {
        session.start()
        session.start()
        assertEquals(1, scheduler.beats.size)
    }

    @Test
    fun `R12 stop keeps BPM, measure and beat index and cancels the audio`() {
        session.setBpm(90)
        session.start()
        session.stop()
        assertEquals(MetronomeState(90, Measure.FOUR_FOUR, running = false, beatIndex = 1), session.state.value)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun `stop while stopped changes nothing and does not touch the engine`() {
        session.stop()
        assertFalse(session.state.value.running)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun `R1 BPM entries are clamped to 30 and 300 and rounded half up`() {
        session.setBpm(10)
        assertEquals(30, session.state.value.bpm)
        session.setBpm(999)
        assertEquals(300, session.state.value.bpm)
        session.setBpm(120.5)
        assertEquals(121, session.state.value.bpm)
    }

    @Test
    fun `R1 plus and minus step by one and stop at the bounds`() {
        session.setBpm(300)
        session.incrementBpm()
        assertEquals(300, session.state.value.bpm)
        session.setBpm(30)
        session.decrementBpm()
        assertEquals(30, session.state.value.bpm)
        session.incrementBpm()
        assertEquals(31, session.state.value.bpm)
    }

    @Test
    fun `the state flow emits start then stop snapshots in order`() = runBlocking {
        session.state.test {
            assertEquals(false, awaitItem().running)
            session.start()
            assertEquals(true, awaitItem().running)
            session.stop()
            assertEquals(false, awaitItem().running)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private val stored = Song("s1", "l1", "Stored", bpm = 90, measure = Measure.SIX_EIGHT, position = 2)

    @Test
    fun `R3 changing the measure while running stops, keeps the tempo and resets to beat 1`() {
        session.setBpm(150)
        session.start()
        session.setMeasure(Measure.THREE_FOUR)
        assertEquals(MetronomeState(150, Measure.THREE_FOUR, running = false, beatIndex = 1), session.state.value)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun `R3 changing the measure while stopped resets to beat 1 without touching the engine`() {
        session.setMeasure(Measure.TWO_FOUR)
        assertEquals(MetronomeState(120, Measure.TWO_FOUR, running = false, beatIndex = 1), session.state.value)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun `R3 the next start after a measure change begins at beat 1`() {
        session.start()
        session.setMeasure(Measure.SIX_EIGHT)
        session.start()
        assertEquals(1, session.state.value.beatIndex)
        assertTrue(session.state.value.running)
        assertEquals(Accent.ACCENT, scheduler.beats.last().accent)
    }

    @Test
    fun `R6 loadSong sets BPM and measure as stored, beat 1, stopped`() {
        session.loadSong(stored)
        assertEquals(MetronomeState(90, Measure.SIX_EIGHT, running = false, beatIndex = 1), session.state.value)
    }

    @Test
    fun `R6 loadSong while running halts playback through the engine's stop`() {
        session.start()
        session.loadSong(stored)
        assertFalse(session.state.value.running)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun `haltPlayback returns early when already stopped so loadSong never cancels the engine`() {
        session.loadSong(stored)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun `R10 a BPM change while running keeps running, the bar position and the engine`() {
        session.start()
        session.setBpm(200)
        assertEquals(MetronomeState(200, Measure.FOUR_FOUR, running = true, beatIndex = 1), session.state.value)
        assertEquals(0, scheduler.cancelCount)
        assertEquals(1, scheduler.beats.size)
    }

    @Test
    fun `the state flow emits one snapshot per measure change`() = runBlocking {
        session.state.test {
            awaitItem()
            session.setMeasure(Measure.THREE_FOUR)
            assertEquals(Measure.THREE_FOUR, awaitItem().measure)
            session.loadSong(stored)
            assertEquals(Measure.SIX_EIGHT, awaitItem().measure)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
