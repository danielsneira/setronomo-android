// The grid half of the tick clock (plan §5 R9, R11 and §7.1); roadmap P1.5.
//
// R9: "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no
// clock read." Time arrives as a parameter: an origin frame, a frame count and a sample rate.
//
// §7.1: "beatFrame(n) = originFrame + round(n * samplesPerBeat)", with samplesPerBeat a Double.
// No beat depends on the beat before it, so drift is zero by construction.
//
// The tempo segments (R10) are P1.6's half of this file and are not here.

package com.danielneira.setronomo.domain

import kotlin.math.floor

/** Samples per beat at `sampleRate` for `bpm`. A Double, never an Int, so no beat is truncated. */
private fun samplesPerBeat(sampleRate: Int, bpm: Int): Double {
    require(sampleRate > 0) { "clock: sample rate must be positive" }
    require(bpm > 0) { "clock: bpm must be positive" }

    return sampleRate * 60.0 / bpm
}

/**
 * Round half up, as R1's clamp does. Kotlin's `round` is ties-to-even, which would send the same
 * tie the other way; one convention across the module is the reason this is not `round`.
 */
private fun roundHalfUp(value: Double): Long = floor(value + 0.5).toLong()

/** The absolute frame of beat `beatIndex`: `originFrame + round(beatIndex * samplesPerBeat)`. */
fun beatFrame(originFrame: Long, beatIndex: Long, sampleRate: Int, bpm: Int): Long {
    require(beatIndex >= 0) { "beatFrame: beat index must not be negative" }

    return originFrame + roundHalfUp(beatIndex * samplesPerBeat(sampleRate, bpm))
}

/**
 * The most recent beat at or before `nowFrame`, clamped to 0: no beat precedes the origin. The
 * estimate from division is corrected against [beatFrame] so this answer and the frame of the beat
 * always agree, even where the rounding of a non-integer `samplesPerBeat` moves a boundary.
 */
fun beatIndexAt(originFrame: Long, nowFrame: Long, sampleRate: Int, bpm: Int): Long {
    if (nowFrame < originFrame) {
        return 0L
    }

    val perBeat = samplesPerBeat(sampleRate, bpm)
    var beat = floor((nowFrame - originFrame) / perBeat).toLong()

    while (beat > 0 && beatFrame(originFrame, beat, sampleRate, bpm) > nowFrame) {
        beat -= 1
    }

    while (beatFrame(originFrame, beat + 1, sampleRate, bpm) <= nowFrame) {
        beat += 1
    }

    return beat
}
