package com.danielneira.setronomo.platform.audio

import com.danielneira.setronomo.domain.Accent

/** One beat as the audio layer receives it (plan §6 "Platform", §7.1). */
data class ScheduledBeat(
    /** Absolute audio frame the beat must sound at, from the domain clock — never accumulated. */
    val frame: Long,
    /** Zero-based absolute beat index on the segmented clock. */
    val beatIndex: Long,
    /** Zero-based position inside the bar. */
    val tickInBar: Int,
    /** The accent level for this tick (R2). */
    val accent: Accent,
)

/**
 * The audio seam, interface only (plan §10 T12): one method per thing the session must tell the
 * audio layer. The real engine (`AudioTrackEngine`) implements it later; state tests drive a fake.
 */
interface BeatScheduler {
    /** Play one beat at `beat.frame` on the audio clock. */
    fun scheduleBeat(beat: ScheduledBeat)

    /** Drop everything already queued; used when playback stops (R12). */
    fun cancel()

    /** Scale the click's gain: 1.0 is nominal, lower ducks it (R16). Takes effect from the next block. */
    fun setGain(gain: Float)
}
