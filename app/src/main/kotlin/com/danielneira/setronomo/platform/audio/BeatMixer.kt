package com.danielneira.setronomo.platform.audio

import com.danielneira.setronomo.domain.TempoSegment
import com.danielneira.setronomo.domain.beatFrameInSegments

/*
 * Frame-cursor mixing (plan §7.2, §7.4 traps 4 and 5, §7.6, §7.7; roadmap P3.5). Pure Kotlin, no
 * device, no clock read: the caller supplies the block's start frame and the pending clicks, and
 * gets back the block's samples, the clicks still pending and the number of beats dropped.
 *
 * Trap 4: a beat's frame comes from the origin through `beatFrameInSegments`, never from the
 * previous beat. [pendingBeats] is the only place a beat frame is produced for the engine.
 * Late beats (§7.6): a beat whose start frame is before the block's cursor, and which has not
 * begun, is dropped and counted; it is never written late.
 */

/**
 * One click waiting for audio. [samples] are shared, not copied. [written] is this click's own
 * sample cursor: how many of its samples are already in a block. A click spanning two blocks is
 * therefore mixed in both, each time from where the previous block stopped.
 */
data class PendingClick(
    val frame: Long,
    val samples: ShortArray,
    val written: Int = 0,
)

/** The outcome of mixing one block: clicks still owed audio, and how many beats were dropped as late. */
data class MixResult(
    val pending: List<PendingClick>,
    val dropped: Int,
)

/**
 * Silences [block] and mixes every pending click that overlaps the frame range
 * `[blockStart, blockStart + block.size)` into it at its exact offset. Overlapping clicks are
 * summed and saturated to the 16-bit range.
 */
fun mixBlock(blockStart: Long, block: ShortArray, pending: List<PendingClick>): MixResult {
    block.fill(0)

    val blockEnd = blockStart + block.size
    val stillPending = ArrayList<PendingClick>(pending.size)
    var dropped = 0

    for (click in pending) {
        if (click.written == 0 && click.frame < blockStart) {
            dropped += 1
            continue
        }

        var i = click.written

        while (i < click.samples.size) {
            val at = click.frame + i

            if (at >= blockEnd) {
                break
            }

            val slot = (at - blockStart).toInt()
            val sum = block[slot].toInt() + click.samples[i].toInt()
            block[slot] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            i += 1
        }

        if (i < click.samples.size) {
            stillPending.add(click.copy(written = i))
        }
    }

    return MixResult(stillPending, dropped)
}

/**
 * Clicks for beats `fromBeat until fromBeat + count` on the segmented tempo map (R10, §7.7). A
 * tempo change is applied by passing the new segments with `fromBeat` set to the first beat not
 * yet committed to audio: committed beats keep the frames they were given under the old map.
 * [click] supplies each beat's samples, so the caller decides the accent.
 */
fun pendingBeats(
    originFrame: Long,
    sampleRate: Int,
    segments: List<TempoSegment>,
    fromBeat: Long,
    count: Int,
    click: (beatIndex: Long) -> ShortArray,
): List<PendingClick> =
    (0 until count).map { offset ->
        val beat = fromBeat + offset
        PendingClick(beatFrameInSegments(originFrame, beat, sampleRate, segments), click(beat))
    }
