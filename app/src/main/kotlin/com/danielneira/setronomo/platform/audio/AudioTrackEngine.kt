package com.danielneira.setronomo.platform.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import com.danielneira.setronomo.domain.Accent

/*
 * The real `BeatScheduler` (plan N1, §7.2, §7.5, §7.6; roadmap P3.6). One dedicated thread fills a
 * reused block with silence and the mixed clicks, then hands it to a MODE_STREAM `AudioTrack` with a
 * blocking `write()`, which paces the loop. Beat frames arrive already computed from the domain clock
 * (trap 4); this class never derives one from the previous beat.
 *
 * The request for PERFORMANCE_MODE_LOW_LATENCY is only a request (trap 1): the granted mode and
 * [underrunCount] are device facts recorded by the drift harness (P3.8), not assumed here.
 *
 * Threading: every queue access happens under [lock]; the thread only holds it while mixing.
 * [running] is the one flag read outside the lock.
 */
class AudioTrackEngine(private val sampleRate: Int) : BeatScheduler {
    private val clicks: Map<Accent, ShortArray> = mapOf(
        Accent.ACCENT to synthesizeClick(sampleRate, Accent.ACCENT),
        Accent.PLAIN to synthesizeClick(sampleRate, Accent.PLAIN),
    )
    private val lock = Any()
    private val queue = BeatQueue()
    private var track: AudioTrack? = null
    private var worker: Thread? = null
    private var released = false
    private var lastUnderrunCount = 0

    @Volatile
    private var running = false

    @Volatile
    private var clickGain = NOMINAL_GAIN

    /** Beats dropped as late (§7.6), read by the drift harness so a clean drift number cannot hide them. */
    val droppedBeats: Int
        get() = synchronized(lock) { queue.droppedBeats }

    /** Frames handed to the track so far: the cursor that a beat's frame is compared against. */
    val framesWritten: Long
        get() = synchronized(lock) { queue.framesWritten }

    /** Track underruns (§7.4 trap 5): zero before the first start, the last value after [release]. */
    val underrunCount: Int
        get() = synchronized(lock) { track?.underrunCount ?: lastUnderrunCount }

    /** The performance mode the platform actually granted (§7.10), or -1 before the first start / on API < 26. */
    val performanceMode: Int
        get() = synchronized(lock) {
            val audio = track
            if (audio != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) audio.performanceMode else -1
        }

    override fun scheduleBeat(beat: ScheduledBeat) {
        synchronized(lock) {
            ensureStarted()
            queue.schedule(beat.frame, clicks.getValue(beat.accent))
        }
    }

    override fun cancel() {
        synchronized(lock) { queue.cancel() }
    }

    override fun setGain(gain: Float) {
        clickGain = gain
    }

    /**
     * Stops the thread and the track. The engine is not reusable afterwards: its frame cursor is spent.
     * The track is freed only after the thread has exited, so no native write can meet a released track.
     */
    fun release() {
        val audio: AudioTrack?
        val thread: Thread?
        synchronized(lock) {
            released = true
            running = false
            audio = track
            thread = worker
        }
        if (audio == null || thread == null) return
        audio.stop()
        thread.join(RELEASE_JOIN_MS)
        if (thread.isAlive) return
        synchronized(lock) {
            lastUnderrunCount = audio.underrunCount
            queue.cancel()
            track = null
            worker = null
        }
        audio.release()
    }

    private fun ensureStarted() {
        check(!released) { "AudioTrackEngine was released; its frame cursor cannot restart" }
        if (worker != null) return

        val audio = buildTrack()
        track = audio
        running = true
        worker = Thread({ runLoop(audio) }, "setronomo-audio").apply { start() }
    }

    private fun buildTrack(): AudioTrack {
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        require(minBytes > 0) { "no AudioTrack minimum buffer at $sampleRate Hz (status $minBytes)" }
        val bufferBytes = 2 * minBytes
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        // PERFORMANCE_MODE is only settable through the builder, which needs API 26; minSdk is 24.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .setBufferSizeInBytes(bufferBytes)
                .build()
        } else {
            AudioTrack(
                attributes,
                format,
                bufferBytes,
                AudioTrack.MODE_STREAM,
                AudioManager.AUDIO_SESSION_ID_GENERATE,
            )
        }
    }

    private fun runLoop(audio: AudioTrack) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val block = ShortArray(audio.bufferSizeInFrames)
        audio.play()
        while (running) {
            synchronized(lock) { queue.fillNextBlock(block) }
            scaleBlock(block, clickGain)
            if (audio.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING) < 0) break
        }
    }

    private fun scaleBlock(block: ShortArray, gain: Float) {
        if (gain == NOMINAL_GAIN) return
        for (i in block.indices) block[i] = (block[i] * gain).toInt().toShort()
    }

    private companion object {
        const val RELEASE_JOIN_MS = 500L
        const val NOMINAL_GAIN = 1f
    }
}
