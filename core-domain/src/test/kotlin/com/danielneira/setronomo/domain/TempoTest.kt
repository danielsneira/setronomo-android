// TempoTest — R1's bounds, rounding and stepping (plan §5 R1, §10 T02); roadmap P1.1.
//
// R1: "BPM is an integer from 30 to 300 inclusive. Out-of-range input clamps to the nearest bound
// and the screen shows the clamped value. This applies to increment, decrement, direct numeric
// entry and tap tempo. A direct-entry value that is empty or not numeric is rejected and the
// previous BPM is kept unchanged."
//
// Every test below is named after the sentence it covers. The direct-entry half of R1 lives in
// `bpmEntry.kt`, not here.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TempoTest {
    @Test
    fun `out-of-range input clamps to the lower bound and the clamp is reflected in the returned value`() {
        assertEquals(30, BPM_MIN)
        assertEquals(30, clampBpm(29))
        assertEquals(30, clampBpm(0))
        assertEquals(30, clampBpm(Int.MIN_VALUE))
        // Tap tempo's non-finite path: -Infinity has no nearer integer than R1's floor.
        assertEquals(30, clampBpm(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun `out-of-range input clamps to the upper bound and the clamp is reflected in the returned value`() {
        assertEquals(300, BPM_MAX)
        assertEquals(300, clampBpm(301))
        assertEquals(300, clampBpm(999))
        assertEquals(300, clampBpm(Int.MAX_VALUE))
        assertEquals(300, clampBpm(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `BPM is inclusive of exactly 30, which is unchanged`() {
        assertEquals(30, clampBpm(30))
        assertEquals(30, clampBpm(30.0))
    }

    @Test
    fun `BPM is inclusive of exactly 300, which is unchanged`() {
        assertEquals(300, clampBpm(300))
        assertEquals(300, clampBpm(300.0))
    }

    @Test
    fun `BPM is an integer, so non-integer input rounds half up before clamping`() {
        assertEquals(121, clampBpm(120.5), "a half rounds up, as the source's Math.round does")
        assertEquals(120, clampBpm(120.4))
        assertEquals(300, clampBpm(299.7), "rounding runs first, so 299.7 rounds to 300, then stays")
        // Tap tempo's float: 142.857… in, an integer out (R4's mean, R1's range).
        assertEquals(143, clampBpm(60000 / 420.0))
    }

    @Test
    fun `an out-of-range increment clamps to the nearest bound, so the screen shows the clamp`() {
        assertEquals(121, increment(120))
        assertEquals(300, increment(299))
        assertEquals(300, increment(300))
        assertEquals(300, increment(Int.MAX_VALUE))
    }

    @Test
    fun `an out-of-range decrement clamps to the nearest bound, so the screen shows the clamp`() {
        assertEquals(119, decrement(120))
        assertEquals(30, decrement(31))
        assertEquals(30, decrement(30))
        assertEquals(30, decrement(Int.MIN_VALUE))
    }

    @Test
    fun `NaN is rejected instead of returned, because it has no nearest bound`() {
        val failure = assertFailsWith<IllegalArgumentException> { clampBpm(Double.NaN) }

        assertTrue(
            failure.message.orEmpty().contains("NaN"),
            "the rejection must name NaN, was: ${failure.message}",
        )
    }
}
