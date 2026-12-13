package com.danielneira.setronomo.state

import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.platform.audio.ScheduledBeat
import kotlin.test.Test
import kotlin.test.assertEquals

class MetronomeStateTest {
    @Test
    fun `a fresh session is stopped at 120 BPM in 4-4 on beat 1`() {
        assertEquals(MetronomeState(bpm = 120, measure = Measure.FOUR_FOUR, running = false, beatIndex = 1), MetronomeState())
    }

    @Test
    fun `equal snapshots are equal so a StateFlow drops them`() {
        assertEquals(MetronomeState(bpm = 90), MetronomeState().copy(bpm = 90))
    }

    @Test
    fun `the fake scheduler records beats in order and counts cancels`() {
        val fake = FakeBeatScheduler()
        val first = ScheduledBeat(frame = 0L, beatIndex = 0L, tickInBar = 0, accent = Accent.ACCENT)
        val second = ScheduledBeat(frame = 24_000L, beatIndex = 1L, tickInBar = 1, accent = Accent.PLAIN)
        fake.scheduleBeat(first)
        fake.scheduleBeat(second)
        fake.cancel()
        assertEquals(listOf(first, second), fake.beats)
        assertEquals(1, fake.cancelCount)
    }
}
