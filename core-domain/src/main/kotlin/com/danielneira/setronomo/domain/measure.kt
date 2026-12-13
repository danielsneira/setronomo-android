// Ticks per bar and the accent map for R2 (plan §5), pure per R9; roadmap P1.2.
//
// R2: "The measure decides ticks per bar and accent position: 2/4 gives 2 ticks, 3/4 gives 3, 4/4
// gives 4, and 6/8 gives 6 ticks grouped as 3 plus 3, with an accent on tick 1 and a second accent
// on tick 4. Every other tick is plain. There are exactly two accent levels, accent and plain."
//
// This file is the single owner of which tick carries which accent, so the beat dots (T20) and the
// audio engine's per-tick level choice (T13) both read it instead of each deciding for themselves
// what 6/8 means. Ticks are zero-based here and one-based in R2's sentence, so R2's "tick 1" is
// index 0 and its "tick 4" is index 3.

package com.danielneira.setronomo.domain

/**
 * The four measures R2 decides, in the order SPEC §6 lists them in the `song.measure` check
 * constraint.
 *
 * A default measure such as 4/4 belongs to the app state, not to this file, so nothing here picks
 * a measure on the caller's behalf. `symbol` is the exact stored string, so a value crossing the
 * database boundary has one spelling rather than one per caller.
 */
enum class Measure(val symbol: String) {
    TWO_FOUR("2/4"),
    THREE_FOUR("3/4"),
    FOUR_FOUR("4/4"),
    SIX_EIGHT("6/8"),
}

/**
 * R2's two accent levels and no third. Upper case is Kotlin's convention for enum constants; the
 * levels R2 names are `accent` and `plain`.
 */
enum class Accent {
    ACCENT,
    PLAIN,
}

/**
 * R2's tick count for [measure].
 *
 * The `when` is exhaustive over the enum, so a fifth measure would fail to compile here instead of
 * falling back to a default count someone would have to notice.
 */
fun ticksPerBar(measure: Measure): Int = when (measure) {
    Measure.TWO_FOUR -> 2
    Measure.THREE_FOUR -> 3
    Measure.FOUR_FOUR -> 4
    Measure.SIX_EIGHT -> 6
}

/**
 * The accent level of [tick] in [measure], where `tick` is R2's tick number minus one.
 *
 * A tick outside the bar throws instead of answering `PLAIN`: an out-of-range index would otherwise
 * manufacture a reading of the bar that does not exist, and the caller's real bug would surface
 * later as a beat that silently lost its accent.
 */
fun accentAt(measure: Measure, tick: Int): Accent {
    val ticks = ticksPerBar(measure)
    require(tick in 0 until ticks) {
        "accentAt received tick $tick for ${measure.symbol}, whose ticks are 0 until $ticks"
    }

    return if (tick in accentedTicks(measure)) Accent.ACCENT else Accent.PLAIN
}

// Zero-based, and the whole of R2's grouping statement: 6/8 is 3 plus 3, so its second accent is
// the first tick of the second group, index 3. The other three measures accent tick 1 only.
private fun accentedTicks(measure: Measure): Set<Int> = when (measure) {
    Measure.TWO_FOUR -> setOf(0)
    Measure.THREE_FOUR -> setOf(0)
    Measure.FOUR_FOUR -> setOf(0)
    Measure.SIX_EIGHT -> setOf(0, 3)
}
