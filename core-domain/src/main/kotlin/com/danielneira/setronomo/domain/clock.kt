// The grid half of the tick clock (plan §5 R9, R11 and §7.1); roadmap P1.5.
//
// R9: "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no
// clock read." Time arrives as a parameter: an origin frame, a frame count and a sample rate.
//
// §7.1: "beatFrame(n) = originFrame + round(n * samplesPerBeat)", with samplesPerBeat a Double.
// No beat depends on the beat before it, so drift is zero by construction.
//
// The tempo segments (R10, §7.7) are the second half of this file (roadmap P1.6).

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

/**
 * A tempo from `fromBeat` onward (§7.7). A BPM change opens a new segment at the first beat not
 * yet committed to audio, so every earlier beat keeps its frame and R10's "never skips a beat" is
 * structural: the beat index is one unbroken count and only the spacing after `fromBeat` changes.
 */
data class TempoSegment(val fromBeat: Long, val bpm: Int)

private fun requireSegments(segments: List<TempoSegment>) {
    require(segments.isNotEmpty()) { "clock: segments must not be empty, there is no tempo to play" }
    require(segments[0].fromBeat == 0L) { "clock: segments[0].fromBeat must be 0" }

    for (i in 1 until segments.size) {
        require(segments[i].fromBeat > segments[i - 1].fromBeat) {
            "clock: segments[i].fromBeat must be strictly increasing"
        }
    }
}

/** The frame at which segment `index` begins; each earlier segment contributes its rounded span. */
private fun segmentStartFrame(
    originFrame: Long,
    sampleRate: Int,
    segments: List<TempoSegment>,
    index: Int,
): Long {
    var start = originFrame

    for (i in 0 until index) {
        val beats = segments[i + 1].fromBeat - segments[i].fromBeat
        start += roundHalfUp(beats * samplesPerBeat(sampleRate, segments[i].bpm))
    }

    return start
}

/** The absolute frame of beat `beatIndex` under a segmented tempo map (R10). */
fun beatFrameInSegments(
    originFrame: Long,
    beatIndex: Long,
    sampleRate: Int,
    segments: List<TempoSegment>,
): Long {
    requireSegments(segments)
    require(beatIndex >= 0) { "beatFrameInSegments: beat index must not be negative" }

    var active = 0

    while (active + 1 < segments.size && beatIndex >= segments[active + 1].fromBeat) {
        active += 1
    }

    val segment = segments[active]
    val start = segmentStartFrame(originFrame, sampleRate, segments, active)

    return start + roundHalfUp((beatIndex - segment.fromBeat) * samplesPerBeat(sampleRate, segment.bpm))
}

/** The most recent beat at or before `nowFrame` under a segmented map, clamped to 0 before the origin. */
fun beatIndexAtInSegments(
    originFrame: Long,
    nowFrame: Long,
    sampleRate: Int,
    segments: List<TempoSegment>,
): Long {
    requireSegments(segments)

    if (nowFrame < originFrame) {
        return 0L
    }

    var active = 0

    while (active + 1 < segments.size &&
        nowFrame >= segmentStartFrame(originFrame, sampleRate, segments, active + 1)
    ) {
        active += 1
    }

    val segment = segments[active]
    val start = segmentStartFrame(originFrame, sampleRate, segments, active)

    return segment.fromBeat + beatIndexAt(start, nowFrame, sampleRate, segment.bpm)
}
