// R21's duration arithmetic (plan §5), pure per R9; roadmap P1.8.
//
// R21: whole seconds in storage, `m:ss` on screen. Both directions live here, so no screen holds
// a format string of its own. A typed value outside 1..3599 is refused, never clamped, so the
// stored length is always one the player typed. User-facing messages belong to `Strings`.

package com.danielneira.setronomo.domain

/** R21's lower bound, in whole seconds. */
const val DURATION_MIN_SECONDS: Int = 1

/** R21's upper bound, in whole seconds. */
const val DURATION_MAX_SECONDS: Int = 3599

/** `m:ss`: one or two minute digits and a seconds field below sixty. */
private val M_SS = Regex("^([0-9]{1,2}):([0-5][0-9])$")

/** R21's `3:45`, and `0:45` under a minute: the seconds field is always two digits. */
fun formatDuration(seconds: Int): String {
    require(seconds in DURATION_MIN_SECONDS..DURATION_MAX_SECONDS) {
        "duration must be $DURATION_MIN_SECONDS..$DURATION_MAX_SECONDS seconds, was $seconds"
    }
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

/** Why typed duration text was refused. */
enum class DurationInputError { NOT_A_DURATION, OUT_OF_RANGE }

/** A typed answer: a length in seconds, `null` for "no duration", or a refusal. */
sealed interface DurationInput

/** An accepted answer; [seconds] is `null` when the field was cleared. */
data class ValidDuration(val seconds: Int?) : DurationInput

/** A refused answer and the R21 rule it broke. */
data class RejectedDuration(val reason: DurationInputError) : DurationInput

/**
 * Parses typed `m:ss` per R21. Empty (after trimming) answers `null`: clearing is an answer, not
 * an error. Anything else must be `m:ss` within 1..3599 seconds.
 */
fun parseDuration(raw: String): DurationInput {
    val trimmed = raw.trim()

    if (trimmed.isEmpty()) {
        return ValidDuration(null)
    }

    val match = M_SS.matchEntire(trimmed)
        ?: return RejectedDuration(DurationInputError.NOT_A_DURATION)

    val seconds = match.groupValues[1].toInt() * 60 + match.groupValues[2].toInt()

    if (seconds < DURATION_MIN_SECONDS || seconds > DURATION_MAX_SECONDS) {
        return RejectedDuration(DurationInputError.OUT_OF_RANGE)
    }

    return ValidDuration(seconds)
}
