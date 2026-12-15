// R1's direct numeric entry as a pure reducer (plan §5 R1, §10 T19); roadmap P4.7.
//
// R1: "BPM is an integer from 30 to 300 inclusive. Out-of-range input clamps to the nearest bound
// and the screen shows the clamped value." Text that is not a number is not a tempo: the BPM in
// force is kept and the field is reset to it. Rounding and clamping stay in `tempo.kt`.

package com.danielneira.setronomo.domain

/** The outcome of a typed BPM. */
sealed interface BpmEntryResult {
    /** A number was typed; [bpm] is R1's integer in range (clamped when it was outside). */
    data class Accepted(val bpm: Int) : BpmEntryResult

    /** Empty or non-numeric text; the BPM in force is untouched and the field resets to it. */
    data object Rejected : BpmEntryResult
}

private val NUMBER = Regex("[+-]?([0-9]+(\\.[0-9]*)?|\\.[0-9]+)")

/** Parses [raw] (trimmed) as a decimal number and clamps it through [clampBpm]. */
fun parseBpmEntry(raw: String): BpmEntryResult {
    val text = raw.trim()
    if (!NUMBER.matches(text)) return BpmEntryResult.Rejected
    return BpmEntryResult.Accepted(clampBpm(text.toDouble()))
}
