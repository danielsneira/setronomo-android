// ClockTest — the grid half of the tick clock (plan §5 R9, R11, §7.1, §10 T06); roadmap P1.5.
//
// R9: "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no
// clock read." Every test injects its origin frame and sample rate and reads no clock.
//
// R11: "Start from stopped always begins at beat 1." The clock answers from its origin, so the
// session anchors a new origin at start; this file asserts only the arithmetic that anchoring uses.
//
// Every expectation is a numeric literal worked out by hand from §7.1's formula, never by re-running
// the implementation. The tempo-segment tests (R10) are P1.6's and live with the segment half.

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
}
