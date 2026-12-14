package com.danielneira.setronomo.drift

import android.media.AudioTrack
import android.os.Build
import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.TempoSegment
import com.danielneira.setronomo.domain.beatFrameInSegments
import com.danielneira.setronomo.platform.audio.AudioTrackEngine
import com.danielneira.setronomo.platform.audio.ScheduledBeat
import kotlin.math.abs
import kotlin.math.ceil

/*
 * Instrument A of SPEC §8 on a device (plan T16, §7.10; roadmap P3.8). It drives the real
 * `AudioTrackEngine` for a run at a fixed tempo and reports what the plan's N1 gate needs:
 * drift, p95 jitter, dropped beats, underruns and the granted performance mode.
 *
 * What is measured: the wall-clock instant (System.nanoTime) at which the engine's frame cursor
 * first reaches each beat's absolute frame, compared with that beat's ideal instant on the grid.
 * That is the engine's own pacing against the host clock; it does not include output latency or
 * the speaker, which a loopback recording would. The onset-in-the-air number is device evidence
 * T28 records; this harness is the repeatable half.
 */
data class DriftReport(
    val beatCount: Int,
    val expectedBeats: Int,
    val driftMs: Double,
    val p95JitterMs: Double,
    val droppedBeats: Int,
    val underruns: Int,
    val performanceMode: Int,
    val requestedLowLatency: Boolean,
) {
    fun passes(maxDriftMs: Double = MAX_DRIFT_MS, maxP95Ms: Double = MAX_P95_MS): Boolean =
        beatCount == expectedBeats && abs(driftMs) <= maxDriftMs && p95JitterMs <= maxP95Ms && droppedBeats == 0

    companion object {
        /** §8 thresholds, plan N1. */
        const val MAX_DRIFT_MS = 5.0
        const val MAX_P95_MS = 10.0
    }
}

object DriftHarness {
    /** Pure: ideal-vs-observed offsets in ms -> (drift of the last beat, 95th percentile of |error|). */
    fun summarize(errorsMs: List<Double>): Pair<Double, Double> {
        if (errorsMs.isEmpty()) return 0.0 to 0.0
        val sorted = errorsMs.map { abs(it) }.sorted()
        val rank = ceil(0.95 * sorted.size).toInt().coerceIn(1, sorted.size)
        return errorsMs.last() to sorted[rank - 1]
    }

    /** Runs [seconds] at [bpm]; beats 0..seconds*bpm/60 inclusive (121 for 60 s at 120). */
    fun run(sampleRate: Int = 48_000, bpm: Int = 120, seconds: Int = 60): DriftReport {
        val engine = AudioTrackEngine(sampleRate)
        val segments = listOf(TempoSegment(0L, bpm))
        val beats = seconds * bpm / 60 + 1
        val frames = LongArray(beats) { beatFrameInSegments(LEAD_FRAMES, it.toLong(), sampleRate, segments) }
        try {
            for (i in 0 until beats) {
                engine.scheduleBeat(ScheduledBeat(frames[i], i.toLong(), i % 4, if (i % 4 == 0) Accent.ACCENT else Accent.PLAIN))
            }
            val observedNs = LongArray(beats) { -1L }
            var next = 0
            val deadline = System.nanoTime() + (seconds + 10L) * 1_000_000_000L
            while (next < beats && System.nanoTime() < deadline) {
                val cursor = engine.framesWritten
                val now = System.nanoTime()
                while (next < beats && cursor >= frames[next]) observedNs[next++] = now
                Thread.sleep(POLL_MS)
            }
            val seen = observedNs.count { it >= 0 }
            // The cursor counts frames handed to the track, which runs one buffer ahead of the
            // speaker; that constant offset is removed by measuring against beat 0's instant.
            val errors = (0 until seen).map { i ->
                val ideal = (frames[i] - frames[0]) * 1000.0 / sampleRate
                (observedNs[i] - observedNs[0]) / 1_000_000.0 - ideal
            }
            val (drift, p95) = summarize(errors)
            return DriftReport(
                beatCount = seen,
                expectedBeats = beats,
                driftMs = drift,
                p95JitterMs = p95,
                droppedBeats = engine.droppedBeats,
                underruns = engine.underrunCount,
                performanceMode = engine.performanceMode,
                requestedLowLatency = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
            )
        } finally {
            engine.release()
        }
    }

    fun isLowLatency(mode: Int): Boolean = mode == AudioTrack.PERFORMANCE_MODE_LOW_LATENCY

    private const val LEAD_FRAMES = 4_800L
    private const val POLL_MS = 1L
}
