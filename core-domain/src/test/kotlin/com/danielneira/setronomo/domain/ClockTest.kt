// ClockTest — the grid half of the tick clock (plan §5 R9, R11, §7.1, §10 T06); roadmap P1.5.
//
// R9: "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no
// clock read." Every test injects its origin frame and sample rate and reads no clock.
//
// R11: "Start from stopped always begins at beat 1." The clock answers from its origin, so the
// session anchors a new origin at start; this file asserts only the arithmetic that anchoring uses.
//
// Every expectation is a numeric literal worked out by hand from §7.1's formula, never by re-running
// the implementation. The tempo-segment tests (R10, P1.6) sit at the end of the class.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val RATE_48K = 48_000

class ClockTest {
    @Test
    fun `the absolute frame of beat N is the origin plus N beats of samples`() {
        // 48000 * 60 / 120 = 24000 frames per beat, exact.
        assertEquals(1_000L, beatFrame(1_000L, 0L, RATE_48K, 120))
        assertEquals(25_000L, beatFrame(1_000L, 1L, RATE_48K, 120))
        assertEquals(49_000L, beatFrame(1_000L, 2L, RATE_48K, 120))
        assertEquals(73_000L, beatFrame(1_000L, 3L, RATE_48K, 120))
    }

    @Test
    fun `the table walk of 60 seconds at 120 BPM accumulates zero error across 120 beats`() {
        // 60 s * 48000 frames = 2_880_000 frames; each beat is exactly 24_000 frames after the last.
        var previous = beatFrame(0L, 0L, RATE_48K, 120)
        assertEquals(0L, previous)

        for (beat in 1L..120L) {
            val frame = beatFrame(0L, beat, RATE_48K, 120)
            assertEquals(beat * 24_000L, frame, "beat $beat")
            assertEquals(24_000L, frame - previous, "interval into beat $beat")
            previous = frame
        }

        assertEquals(2_880_000L, beatFrame(0L, 120L, RATE_48K, 120))
    }

    @Test
    fun `a non-integer samples-per-beat rounds each beat half-up from the origin, not by truncation`() {
        // 48000 * 60 / 137 = 21021.8978…; beat 2's ideal is 42043.795…, which rounds up to 42044.
        // Truncation would answer 42043, so this case is the one that tells rounding from truncation.
        assertEquals(21_022L, beatFrame(0L, 1L, RATE_48K, 137))
        assertEquals(42_044L, beatFrame(0L, 2L, RATE_48K, 137))
        assertEquals(84_088L, beatFrame(0L, 4L, RATE_48K, 137))
        assertEquals(105_109L, beatFrame(0L, 5L, RATE_48K, 137))
    }

    @Test
    fun `the beat index at an elapsed time is the most recent beat at or before it`() {
        // Origin 1000, 120 BPM at 48 kHz: beat N lands at 1000 + 24000 N.
        assertEquals(0L, beatIndexAt(1_000L, 1_000L, RATE_48K, 120))
        assertEquals(0L, beatIndexAt(1_000L, 24_999L, RATE_48K, 120))
        assertEquals(1L, beatIndexAt(1_000L, 25_000L, RATE_48K, 120))
        assertEquals(2L, beatIndexAt(1_000L, 49_000L + 500L, RATE_48K, 120))
    }

    @Test
    fun `the beat index is 0 before the origin, because no beat precedes it`() {
        assertEquals(0L, beatIndexAt(1_000L, 999L, RATE_48K, 120))
        assertEquals(0L, beatIndexAt(1_000L, -5_000_000L, RATE_48K, 120))
    }

    @Test
    fun `60 seconds at 120 BPM holds exactly 120 beats and the 120th beat starts at the 60 second mark`() {
        assertEquals(120L, beatIndexAt(0L, 2_880_000L, RATE_48K, 120))
        assertEquals(119L, beatIndexAt(0L, 2_879_999L, RATE_48K, 120))
    }

    @Test
    fun `the beat index agrees with the beat frame when rounding moves a boundary off the floor estimate`() {
        // At 137 BPM beat 5 is frame 105109, but 105109 / 21021.897… floors to 4. The index must
        // still answer 5, because the frame of beat 5 has been reached.
        assertEquals(5L, beatIndexAt(0L, 105_109L, RATE_48K, 137))
        assertEquals(4L, beatIndexAt(0L, 105_108L, RATE_48K, 137))
    }

    @Test
    fun `a negative beat index is rejected, because beat 0 is the first beat of the run`() {
        assertFailsWith<IllegalArgumentException> { beatFrame(0L, -1L, RATE_48K, 120) }
    }

    // R10: "Changing BPM while running takes effect from the next beat without resetting the bar
    // position, and never skips a beat." 120 BPM = 24000 frames per beat at 48 kHz, 60 BPM = 48000.
    private val midBar = listOf(TempoSegment(0L, 120), TempoSegment(2L, 60))

    @Test
    fun `a mid-bar tempo change keeps the committed beats at their frames`() {
        assertEquals(0L, beatFrameInSegments(0L, 0L, RATE_48K, midBar))
        assertEquals(24_000L, beatFrameInSegments(0L, 1L, RATE_48K, midBar))
        assertEquals(48_000L, beatFrameInSegments(0L, 2L, RATE_48K, midBar))
    }

    @Test
    fun `a mid-bar tempo change spaces later beats at the new tempo with no lost or repeated beat`() {
        val frames = (0L..4L).map { beatFrameInSegments(0L, it, RATE_48K, midBar) }

        assertEquals(listOf(0L, 24_000L, 48_000L, 96_000L, 144_000L), frames)
    }

    @Test
    fun `a mid-bar tempo change does not reset the bar position`() {
        val ticks = (0L..5L).map { (it % ticksPerBar(Measure.FOUR_FOUR)).toInt() }

        assertEquals(listOf(0, 1, 2, 3, 0, 1), ticks)
        assertEquals(2L, beatIndexAtInSegments(0L, 48_000L, RATE_48K, midBar))
        assertEquals(3L, beatIndexAtInSegments(0L, 96_000L, RATE_48K, midBar))
    }

    @Test
    fun `the beat index across a segment boundary counts on without a gap`() {
        assertEquals(1L, beatIndexAtInSegments(0L, 47_999L, RATE_48K, midBar))
        assertEquals(2L, beatIndexAtInSegments(0L, 95_999L, RATE_48K, midBar))
        assertEquals(0L, beatIndexAtInSegments(1_000L, 999L, RATE_48K, midBar))
    }

    @Test
    fun `a segment that opens at a non-integer tempo rounds its beats from the segment start`() {
        // 120 BPM to beat 3 ends at frame 72000; 137 BPM then gives 21021.897… per beat,
        // so beat 5 is 72000 + round(2 * 21021.897…) = 72000 + 42044.
        val segments = listOf(TempoSegment(0L, 120), TempoSegment(3L, 137))

        assertEquals(72_000L, beatFrameInSegments(0L, 3L, RATE_48K, segments))
        assertEquals(114_044L, beatFrameInSegments(0L, 5L, RATE_48K, segments))
        assertEquals(5L, beatIndexAtInSegments(0L, 114_044L, RATE_48K, segments))
        assertEquals(4L, beatIndexAtInSegments(0L, 114_043L, RATE_48K, segments))
    }

    @Test
    fun `a malformed segment list is rejected`() {
        assertFailsWith<IllegalArgumentException> { beatFrameInSegments(0L, 0L, RATE_48K, emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            beatFrameInSegments(0L, 0L, RATE_48K, listOf(TempoSegment(1L, 120)))
        }
        assertFailsWith<IllegalArgumentException> {
            beatFrameInSegments(0L, 0L, RATE_48K, listOf(TempoSegment(0L, 120), TempoSegment(0L, 90)))
        }
    }
}
