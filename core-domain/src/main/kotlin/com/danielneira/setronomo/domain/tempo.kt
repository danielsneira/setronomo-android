// BPM arithmetic for R1 (plan §5), pure per R9; roadmap P1.1.
//
// R1: "BPM is an integer from 30 to 300 inclusive. Out-of-range input clamps to the nearest bound
// and the screen shows the clamped value. This applies to increment, decrement, direct numeric
// entry and tap tempo."
//
// This file is the single owner of R1's rounding and clamping, so stepping, direct entry
// (`bpmEntry.kt`) and tap tempo (`tapTempo.kt`) cannot each grow their own.

package com.danielneira.setronomo.domain

import kotlin.math.floor

/** R1's lower bound. */
const val BPM_MIN: Int = 30

/** R1's upper bound. */
const val BPM_MAX: Int = 300

/**
 * Rounds half up, then clamps, so every path returns R1's integer in range.
 *
 * `floor(value + 0.5)` is the source's `Math.round` rule: halves go up, so 120.5 is 121. Kotlin's
 * `round` is ties-to-even and would answer 120 — it is not R1's rounding. The tap-tempo path
 * produces `60000 / mean`, a non-integer, and R1 demands an integer.
 *
 * `NaN` throws: it has no nearest bound, and letting it through would break the integer-in-range
 * invariant for every caller downstream.
 */
fun clampBpm(value: Double): Int {
    require(!value.isNaN()) { "clampBpm received NaN, which has no nearest BPM bound" }

    val rounded = floor(value + 0.5)
    return rounded.coerceIn(BPM_MIN.toDouble(), BPM_MAX.toDouble()).toInt()
}

/** An integer input has nothing to round, so "round half up, then clamp" is R1's clamp alone. */
fun clampBpm(value: Int): Int = value.coerceIn(BPM_MIN, BPM_MAX)

/**
 * Adds first, clamps after (R1), so a step off a bound lands back on it. The sum takes the
 * `Double` path so an `Int.MAX_VALUE` step cannot wrap negative and clamp up to 30.
 */
fun increment(current: Int): Int = clampBpm(current.toDouble() + 1.0)

/** The same step down; R1's lower bound catches it, and 30 steps to 30. */
fun decrement(current: Int): Int = clampBpm(current.toDouble() - 1.0)
