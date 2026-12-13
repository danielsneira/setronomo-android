package com.danielneira.setronomo.platform.audio

import com.danielneira.setronomo.domain.Accent
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Click synthesis (plan §7.3, T13). Pure Kotlin, no device needed.
 *
 * Trap 2 (§7.4): `sampleRate` must be the device's own output rate. Nothing here resamples, and
 * no asset exists to decode — a 44.1 kHz click on a 48 kHz device would be pitched and
 * time-scaled.
 * Trap 3 (§7.4): the first and last samples are exactly zero, otherwise the buffer is a step
 * and a step is a click on top of the click.
 */

/** Click length in milliseconds (§7.3). */
const val CLICK_LENGTH_MS = 30.0

/** Accent: 1500 Hz, peak 0.7. */
const val ACCENT_FREQUENCY_HZ = 1500.0
const val ACCENT_PEAK = 0.7

/** Plain: 1000 Hz, peak 0.5. */
const val PLAIN_FREQUENCY_HZ = 1000.0
const val PLAIN_PEAK = 0.5

private const val ATTACK_MS = 1.0
private const val DECAY_TIME_CONSTANT_MS = 6.0
private const val RELEASE_MS = 2.0

/** One mono 16-bit PCM buffer for [level] at [sampleRate] Hz; values rounded once, here. */
fun synthesizeClick(sampleRate: Int, level: Accent): ShortArray {
    require(sampleRate > 0) { "sampleRate must be positive, was $sampleRate" }
    val frequency = if (level == Accent.ACCENT) ACCENT_FREQUENCY_HZ else PLAIN_FREQUENCY_HZ
    val peak = if (level == Accent.ACCENT) ACCENT_PEAK else PLAIN_PEAK
    val length = (sampleRate * CLICK_LENGTH_MS / 1000.0).roundToInt()
    val attack = sampleRate * ATTACK_MS / 1000.0
    val decayConstant = sampleRate * DECAY_TIME_CONSTANT_MS / 1000.0
    val releaseStart = length - 1 - (sampleRate * RELEASE_MS / 1000.0).roundToInt()
    val out = ShortArray(length)
    for (i in 0 until length) {
        // 1 ms linear attack from exactly 0, then a 6 ms-constant exponential decay.
        val envelope = if (i < attack) i / attack else exp(-(i - attack) / decayConstant)
        // 2 ms cubed release, reaching exactly 0 on the last sample.
        val release = if (i <= releaseStart) {
            1.0
        } else {
            val remaining = (length - 1 - i).toDouble() / (length - 1 - releaseStart)
            remaining * remaining * remaining
        }
        val wave = sin(2.0 * PI * frequency * i / sampleRate)
        out[i] = (wave * envelope * release * peak * Short.MAX_VALUE).roundToInt().toShort()
    }
    return out
}
