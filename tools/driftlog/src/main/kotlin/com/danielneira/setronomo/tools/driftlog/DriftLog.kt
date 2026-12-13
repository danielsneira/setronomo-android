package com.danielneira.setronomo.tools.driftlog

import com.danielneira.setronomo.domain.beatFrame

/** One logged beat: its index, its absolute frame, and the interval since the previous beat. */
data class BeatLine(val index: Long, val frame: Long, val timestampMs: Long, val intervalMs: Long?)

/** The whole run: every beat line plus the cumulative drift against the ideal grid, in ms. */
data class DriftReport(val lines: List<BeatLine>, val driftMs: Long)

/**
 * Drives the pure clock over a virtual [seconds] at [bpm]. No real clock is read: beats are
 * computed from the frame grid alone. 60 s at 120 BPM holds 120 beats, so beats 0..120 are 121
 * lines (the last one at the 60 s mark).
 */
fun driftReport(sampleRate: Int = 48_000, bpm: Int = 120, seconds: Int = 60): DriftReport {
    val beats = seconds.toLong() * bpm / 60
    val lines = (0..beats).map { n ->
        val frame = beatFrame(0L, n, sampleRate, bpm)
        BeatLine(n, frame, frame * 1000 / sampleRate, null)
    }.let { raw ->
        raw.mapIndexed { i, l -> if (i == 0) l else l.copy(intervalMs = l.timestampMs - raw[i - 1].timestampMs) }
    }
    val idealMs = beats * 60_000 / bpm
    return DriftReport(lines, lines.last().timestampMs - idealMs)
}

fun formatReport(report: DriftReport): String = buildString {
    for (l in report.lines) {
        appendLine("beat ${l.index} t=${l.timestampMs}ms interval=${l.intervalMs ?: "-"}ms")
    }
    append("drift: ${report.driftMs} ms over ${report.lines.size - 1} beats")
}

fun main() {
    println(formatReport(driftReport()))
}
