package com.danielneira.setronomo.state

import com.danielneira.setronomo.domain.Measure

/** The app's default session tempo (SPEC §6 lets the app choose it). */
const val DEFAULT_BPM: Int = 120

/** The app's default measure (SPEC §6 lets the app choose it). */
val DEFAULT_MEASURE: Measure = Measure.FOUR_FOUR

/**
 * The session snapshot the UI renders (plan N5, §6 "State"). One immutable value, replaced only
 * when something changes; `StateFlow` drops equal values, so the snapshot rule needs no cache.
 *
 * `beatIndex` is one-based, as the spec speaks (R11: "begins at beat 1"); the domain clock's
 * indices are zero-based.
 */
data class MetronomeState(
    /** The tempo in force, already inside R1's 30..300 integer range. */
    val bpm: Int = DEFAULT_BPM,
    /** The measure in force (R2 decides its ticks and accents). */
    val measure: Measure = DEFAULT_MEASURE,
    /** True while beats are being scheduled. */
    val running: Boolean = false,
    /** One-based index of the most recently scheduled beat; 1 when stopped. */
    val beatIndex: Int = 1,
)
