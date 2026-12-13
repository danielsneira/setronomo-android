package com.danielneira.setronomo.platform.audio

/*
 * The pure half of `AudioTrackEngine` (plan §7.2, §7.5, §7.6; roadmap P3.6). No Android class and no
 * clock read: the engine supplies the block to fill and the click samples, and this class owns what
 * is still owed to the track, the frame cursor and the count of late beats.
 */
class BeatQueue {
    private val pending = ArrayList<PendingClick>()

    /** Absolute frame of the next block's first sample: frames handed to the track so far (§7.2). */
    var framesWritten: Long = 0L
        private set

    /** Beats dropped because their frame had already passed when a block was filled (§7.6). */
    var droppedBeats: Int = 0
        private set

    /** Clicks still owed audio, whether or not their first frame has been reached. */
    val pendingCount: Int
        get() = pending.size

    /** Queues [samples] to sound at absolute frame [frame]. The samples are shared, never copied. */
    fun schedule(frame: Long, samples: ShortArray) {
        pending.add(PendingClick(frame, samples))
    }

    /** Drops everything queued (R12). The cursor and the dropped count are kept: the track keeps running. */
    fun cancel() {
        pending.clear()
    }

    /**
     * Silences [block], mixes every owed click that overlaps it, keeps what is still owed, and
     * advances the cursor by the block's size. The block is handed to the track next, so the
     * cursor counts frames handed off, not frames already played.
     */
    fun fillNextBlock(block: ShortArray) {
        val result = mixBlock(framesWritten, block, pending)
        pending.clear()
        pending.addAll(result.pending)
        droppedBeats += result.dropped
        framesWritten += block.size
    }
}
