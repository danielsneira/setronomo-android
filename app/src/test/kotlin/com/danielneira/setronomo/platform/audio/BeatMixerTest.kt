package com.danielneira.setronomo.platform.audio

import com.danielneira.setronomo.domain.TempoSegment
import com.danielneira.setronomo.domain.beatFrameInSegments
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BeatMixerTest {
    private val click = ShortArray(10) { (it + 1).toShort() }

    private fun silence(size: Int) = ShortArray(size)

    @Test
    fun `a beat inside a block lands at its exact offset`() {
        val block = silence(100)
        val result = mixBlock(0, block, listOf(PendingClick(37, click)))

        for (i in 0 until 100) {
            val expected = if (i in 37..46) i - 37 + 1 else 0
            assertEquals(expected, block[i].toInt(), "sample $i")
        }
        assertEquals(emptyList(), result.pending)
        assertEquals(0, result.dropped)
    }

    @Test
    fun `a beat on the block's first frame lands at index 0`() {
        val block = silence(100)
        mixBlock(500, block, listOf(PendingClick(500, click)))

        assertEquals(1, block[0].toInt())
        assertEquals(10, block[9].toInt())
        assertEquals(0, block[10].toInt())
    }

    @Test
    fun `a beat exactly at the next block's start is not in this block`() {
        val block = silence(100)
        val result = mixBlock(0, block, listOf(PendingClick(100, click)))

        assertTrue(block.all { it.toInt() == 0 })
        assertEquals(listOf(PendingClick(100, click)), result.pending)
        assertEquals(0, result.dropped)
    }

    @Test
    fun `a beat spanning two blocks is mixed in both through its own cursor`() {
        val first = silence(100)
        val afterFirst = mixBlock(0, first, listOf(PendingClick(95, click)))

        // Samples 0..4 of the click sit at frames 95..99 of the first block.
        for (i in 0 until 100) {
            val expected = if (i in 95..99) i - 95 + 1 else 0
            assertEquals(expected, first[i].toInt(), "first block sample $i")
        }
        assertEquals(1, afterFirst.pending.size)
        assertEquals(5, afterFirst.pending[0].written)

        val second = silence(100)
        val afterSecond = mixBlock(100, second, afterFirst.pending)

        // Samples 5..9 of the click sit at frames 100..104, i.e. slots 0..4 of the second block.
        for (i in 0 until 100) {
            val expected = if (i in 0..4) i + 6 else 0
            assertEquals(expected, second[i].toInt(), "second block sample $i")
        }
        assertEquals(emptyList(), afterSecond.pending)
        assertEquals(0, afterSecond.dropped)
    }

    @Test
    fun `a click longer than the block is mixed across four blocks without a gap or repeat`() {
        val written = ShortArray(16)

        var pending = listOf(PendingClick(3, click))
        for (blockStart in 0L until 16L step 4L) {
            val block = silence(4)
            val result = mixBlock(blockStart, block, pending)
            pending = result.pending
            block.copyInto(written, blockStart.toInt())
        }

        // Frames 3..12 carry samples 1..10; every other frame stays silent.
        assertEquals(listOf(0, 0, 0) + (1..10).toList() + listOf(0, 0, 0), written.map { it.toInt() })
        assertEquals(emptyList(), pending)
    }

    @Test
    fun `a late beat is dropped and counted, and the block stays silent`() {
        val block = silence(100)
        val result = mixBlock(100, block, listOf(PendingClick(99, click)))

        assertTrue(block.all { it.toInt() == 0 })
        assertEquals(1, result.dropped)
        assertEquals(emptyList(), result.pending)
    }

    @Test
    fun `late beats are counted, and a beat in a later block waits untouched`() {
        val future = PendingClick(250, click)
        val late = listOf(PendingClick(10, click), PendingClick(20, click), future)
        val block = silence(100)
        val result = mixBlock(100, block, late)

        assertEquals(2, result.dropped)
        assertEquals(listOf(future), result.pending)
        assertTrue(block.all { it.toInt() == 0 })
    }

    @Test
    fun `two overlapping beats are summed`() {
        val block = silence(20)
        val a = PendingClick(2, ShortArray(10) { 1000.toShort() })
        val b = PendingClick(5, ShortArray(10) { 500.toShort() })
        mixBlock(0, block, listOf(a, b))

        // a covers frames 2..11, b covers frames 5..14; they overlap on 5..11.
        assertEquals(0, block[1].toInt())
        assertEquals(1000, block[2].toInt())
        assertEquals(1000, block[4].toInt())
        assertEquals(1500, block[5].toInt())
        assertEquals(1500, block[11].toInt())
        assertEquals(500, block[12].toInt())
        assertEquals(500, block[14].toInt())
        assertEquals(0, block[15].toInt())
    }

    @Test
    fun `a sum beyond the 16-bit range saturates instead of wrapping`() {
        val block = silence(4)
        val loud = PendingClick(0, ShortArray(4) { Short.MAX_VALUE })
        mixBlock(0, block, listOf(loud, loud))

        assertTrue(block.all { it == Short.MAX_VALUE })
    }

    @Test
    fun `a negative sum saturates at the minimum`() {
        val block = silence(2)
        val low = PendingClick(0, ShortArray(2) { Short.MIN_VALUE })
        mixBlock(0, block, listOf(low, low))

        assertTrue(block.all { it == Short.MIN_VALUE })
    }

    @Test
    fun `a tempo change re-segments at the first uncommitted beat and keeps committed frames`() {
        val rate = 48000
        val before = listOf(TempoSegment(0, 120))
        val after = listOf(TempoSegment(0, 120), TempoSegment(4, 137))

        val committed = pendingBeats(0L, rate, before, 0L, 4) { click }
        val pending = pendingBeats(0L, rate, after, 4L, 3) { click }

        // Beats 0..3 at 120 BPM are 24000 frames apart and must keep those frames after the change.
        assertEquals(listOf(0L, 24000L, 48000L, 72000L), committed.map { it.frame })
        val replayed = pendingBeats(0L, rate, after, 0L, 4) { click }
        assertEquals(committed.map { it.frame }, replayed.map { it.frame })

        // Beat 4 opens the 137 BPM segment at 96000; beat 5 is 96000 + round(21021.897...) = 117022,
        // beat 6 is 96000 + round(42043.795...) = 138044.
        assertEquals(listOf(96000L, 117022L, 138044L), pending.map { it.frame })
    }

    @Test
    fun `60 seconds at 137 BPM places each beat within half a frame of ideal`() {
        val rate = 48000
        val segments = listOf(TempoSegment(0, 137))
        val samplesPerBeat = rate * 60.0 / 137

        for (beat in 0L..137L) {
            val ideal = beat * samplesPerBeat
            val actual = beatFrameInSegments(0L, beat, rate, segments)
            assertTrue(abs(actual - ideal) <= 0.5, "beat $beat: actual $actual, ideal $ideal")
        }
    }
}
