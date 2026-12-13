// TapTempoTest — R4's interval reduction (plan §5 R4, §10 T04); roadmap P1.3.
//
// R4: "Tap tempo sets BPM to the rounded value of 60000 divided by the mean of the last up to four
// valid intervals. The first tap only records a timestamp and produces no interval. An interval
// longer than 2000 ms starts a new series, and the tap that breaks the series becomes the first tap
// of the new one. An interval shorter than 200 ms is discarded and does not break the series. Fewer
// than two taps leave BPM unchanged. The result clamps per R1."
//
// Every test injects its timestamps and replays them through `registerTap`; no test reads a clock.
// Every expected BPM is written out as a number worked from R4's arithmetic, never re-derived by
// calling the implementation's own mean.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TapTempoTest {
    // Folds the taps in order and returns the last result, which is the tempo the last tap set.
    private fun replay(timestampsMs: List<Long>): TapResult =
        timestampsMs.fold(TapResult(TapState(), bpm = null)) { result, timestampMs ->
            registerTap(result.state, timestampMs)
        }

    @Test
    fun `the first tap only records a timestamp and produces no interval`() {
        val result = registerTap(TapState(), 1_000L)

        assertNull(result.bpm, "the first tap sets no BPM")
        assertEquals(listOf(1_000L), result.state.timestampsMs, "the first tap is recorded alone")
    }

    @Test
    fun `fewer than two taps leave BPM unchanged, so a lone tap after a series break sets nothing`() {
        // 0 and 500 make a series at 120 BPM. 2501 is 2001 ms later: it breaks the series and
        // becomes its only tap, so there is still no interval and the BPM is left unchanged.
        val afterBreak = replay(listOf(0L, 500L, 2_501L))

        assertNull(afterBreak.bpm, "one tap in the new series leaves BPM unchanged")
        assertEquals(listOf(2_501L), afterBreak.state.timestampsMs)
    }

    @Test
    fun `the tempo is the rounded value of 60000 over the mean of the intervals`() {
        // Intervals 500, 500, 400, 400 have mean 450, and 60000 / 450 is 133.33, which rounds to 133.
        val result = replay(listOf(0L, 500L, 1_000L, 1_400L, 1_800L))

        assertEquals(133, result.bpm, "60000 / mean(500, 500, 400, 400) = 60000 / 450 rounds to 133")
    }

    @Test
    fun `the mean covers only the last four intervals, so the oldest interval is dropped`() {
        // Intervals 1000, 500, 500, 500, 500. The mean of all five would be 600 and give 100 BPM;
        // the last four are 500 each and give 120 BPM, which is what R4's window asks for.
        val result = replay(listOf(0L, 1_000L, 1_500L, 2_000L, 2_500L, 3_000L))

        assertEquals(120, result.bpm, "the last four intervals are 500 each: 60000 / 500 = 120")
        assertEquals(
            listOf(1_000L, 1_500L, 2_000L, 2_500L, 3_000L),
            result.state.timestampsMs,
            "the window holds the last four intervals, five timestamps",
        )
    }

    @Test
    fun `an interval of exactly 2000 ms stays in the same series`() {
        // 2000 ms is not longer than 2000 ms, so the tap joins the series and sets 60000 / 2000 = 30.
        val result = replay(listOf(0L, 2_000L))

        assertEquals(30, result.bpm, "exactly 2000 ms is the same series, and 60000 / 2000 is 30 BPM")
        assertEquals(listOf(0L, 2_000L), result.state.timestampsMs)
    }

    @Test
    fun `an interval longer than 2000 ms starts a new series with the breaking tap as its first`() {
        // 0 and 500 make a series at 120 BPM. 2501 is 2001 ms after 500, so it breaks the series.
        val broken = replay(listOf(0L, 500L, 2_501L))
        assertNull(broken.bpm, "the breaking tap sets no BPM")
        assertEquals(listOf(2_501L), broken.state.timestampsMs, "the breaking tap is the first of the new series")

        // The next tap is measured from the breaking tap: 3001 - 2501 = 500 ms, so 120 BPM again.
        val next = registerTap(broken.state, 3_001L)
        assertEquals(120, next.bpm, "the new series measures from the breaking tap, 500 ms gives 120 BPM")
    }

    @Test
    fun `an interval shorter than 200 ms is discarded and neither breaks the series nor sets the tempo`() {
        // 0 and 500 make a series. 580 is 80 ms after 500, so it is discarded: the state is kept as
        // it was, and the series is not broken. 1080 is 580 ms after 500, measured from the last real tap.
        val discarded = replay(listOf(0L, 500L, 580L))
        assertNull(discarded.bpm, "a discarded tap sets no BPM")
        assertEquals(listOf(0L, 500L), discarded.state.timestampsMs, "the discarded tap is not recorded")

        // Intervals 500 and 580 have mean 540, and 60000 / 540 = 111.11, which rounds to 111.
        val afterBounce = registerTap(discarded.state, 1_080L)
        assertEquals(111, afterBounce.bpm, "the discarded tap is not an interval: 60000 / mean(500, 580) rounds to 111")
    }

    @Test
    fun `an interval of exactly 200 ms is valid and sets the top of the R1 range`() {
        // 200 ms is not shorter than 200 ms, so it counts: 60000 / 200 = 300, the BPM upper bound.
        val result = replay(listOf(0L, 200L))

        assertEquals(300, result.bpm, "exactly 200 ms is valid, and 60000 / 200 is 300 BPM")
        assertEquals(listOf(0L, 200L), result.state.timestampsMs)
    }

    @Test
    fun `the mean rounds half up, so 60000 over 960 ms gives 63 and not 62`() {
        // One interval of 960 ms: 60000 / 960 = 62.5 exactly. R1 rounds half up, so 63; the
        // round-half-to-even rule would answer 62.
        val result = replay(listOf(0L, 960L))

        assertEquals(63, result.bpm, "60000 / 960 is 62.5, which R1's round-half-up rule makes 63")
    }
}
