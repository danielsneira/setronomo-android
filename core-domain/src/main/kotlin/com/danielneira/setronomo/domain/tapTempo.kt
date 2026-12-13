// Tap-tempo interval reduction for R4 (plan §5), pure per R9; roadmap P1.3.
//
// R4: "Tap tempo sets BPM to the rounded value of 60000 divided by the mean of the last up to four
// valid intervals. The first tap only records a timestamp and produces no interval. An interval
// longer than 2000 ms starts a new series, and the tap that breaks the series becomes the first tap
// of the new one. An interval shorter than 200 ms is discarded and does not break the series. Fewer
// than two taps leave BPM unchanged. The result clamps per R1."
//
// The caller supplies every timestamp as an injected millisecond value and a series is a fold over
// `registerTap`; nothing here reads a clock. Rounding and clamping come from `clampBpm`, so tap
// tempo cannot drift from R1.

package com.danielneira.setronomo.domain

/** R4's series-break gap: exactly this long is the same series, strictly longer starts a new one. */
const val TAP_GAP_RESET_MS: Long = 2000L

/** R4's shortest valid interval: exactly this long is valid, shorter is discarded. */
const val TAP_MIN_INTERVAL_MS: Long = 200L

/** R4's window: the mean covers the last up to four valid intervals. */
const val TAP_MAX_INTERVALS: Int = 4

/**
 * The valid taps of the current series, in registration order. Every interval is between
 * neighbours, so the window keeps `TAP_MAX_INTERVALS + 1` timestamps for `TAP_MAX_INTERVALS` intervals.
 */
data class TapState(val timestampsMs: List<Long> = emptyList())

/**
 * [bpm] is `null` when R4 leaves the tempo unchanged. A caller writes only a number, so the
 * session tempo is never silently overwritten with zero or with the previous value.
 */
data class TapResult(val state: TapState, val bpm: Int?)

/**
 * Registers one tap at [timestampMs] and returns the new series state and the tempo it sets, if any.
 */
fun registerTap(state: TapState, timestampMs: Long): TapResult {
    val last = state.timestampsMs.lastOrNull()
        ?: return TapResult(TapState(listOf(timestampMs)), bpm = null)

    val interval = timestampMs - last

    // Below 200 ms the tap is discarded, never clamped: an 80 ms double-tap clamped to 300 BPM
    // would read as a very fast song. The state is kept as it was, so the next interval is
    // measured from the last real tap, and a non-monotonic timestamp lands here too.
    if (interval < TAP_MIN_INTERVAL_MS) {
        return TapResult(state, bpm = null)
    }

    // Strictly longer than 2000 ms breaks the series; the breaking tap is the first of the new one.
    if (interval > TAP_GAP_RESET_MS) {
        return TapResult(TapState(listOf(timestampMs)), bpm = null)
    }

    val timestamps = (state.timestampsMs + timestampMs).takeLast(TAP_MAX_INTERVALS + 1)
    return TapResult(TapState(timestamps), clampBpm(60000.0 / meanIntervalMs(timestamps)))
}

/**
 * The mean of the valid intervals in [timestamps]. Only valid taps reach the state, so these are
 * exactly R4's intervals; a series always holds at least two timestamps here, so there is at least
 * one interval to average.
 */
private fun meanIntervalMs(timestamps: List<Long>): Double {
    val intervals = timestamps.zipWithNext { earlier, later -> later - earlier }
    return intervals.sum().toDouble() / intervals.size
}
