package com.danielneira.setronomo.state

import androidx.lifecycle.ViewModel
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.domain.accentAt
import com.danielneira.setronomo.domain.beatFrame
import com.danielneira.setronomo.domain.clampBpm
import com.danielneira.setronomo.domain.decrement
import com.danielneira.setronomo.domain.increment
import com.danielneira.setronomo.platform.audio.BeatScheduler
import com.danielneira.setronomo.platform.audio.ScheduledBeat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one session owner (plan N5): BPM, measure, running and beat index behind a read-only
 * `StateFlow`. Start, stop and BPM entry points (P3.2); measure change (R3), `loadSong` (R6) and the
 * shared `haltPlayback` path (P3.3). R10: a BPM change while running touches nothing but the
 * tempo, so the bar position and the schedule continue; the engine opens a tempo segment at the
 * next uncommitted beat.
 *
 * The audio clock is injected as [nowFrame] so state tests need no device and no wall clock (R9).
 */
class MetronomeSessionViewModel(
    private val scheduler: BeatScheduler,
    private val nowFrame: () -> Long,
    private val sampleRate: Int = DEFAULT_SAMPLE_RATE,
) : ViewModel() {
    private val mutableState = MutableStateFlow(MetronomeState())

    /** The session snapshot the UI collects. */
    val state: StateFlow<MetronomeState> = mutableState.asStateFlow()

    private val runningListeners = mutableListOf<(Boolean) -> Unit>()

    /**
     * R11: start from stopped always begins at beat 1. Anchors a new origin at the audio clock's
     * current frame and hands the first beat to the scheduler. Starting while running is a no-op.
     */
    fun start() {
        val current = mutableState.value
        if (current.running) return
        val origin = nowFrame()
        publish(current.copy(running = true, beatIndex = 1))
        scheduler.scheduleBeat(
            ScheduledBeat(
                frame = beatFrame(origin, 0, sampleRate, current.bpm),
                beatIndex = 0,
                tickInBar = 0,
                accent = accentAt(current.measure, 0),
            ),
        )
    }

    /**
     * R12: stop keeps BPM, measure and beat index; it only stops audio. Stopping while stopped is
     * a no-op.
     */
    fun stop() {
        val current = mutableState.value
        if (!current.running) return
        scheduler.cancel()
        publish(current.copy(running = false))
    }

    /**
     * R3: changing the measure stops playback (when running), keeps the tempo and resets the beat
     * index to 1, stopped or running alike; the next start begins at beat 1.
     */
    fun setMeasure(measure: Measure) {
        haltPlayback()
        mutableState.value = mutableState.value.copy(measure = measure, beatIndex = 1)
    }

    /**
     * R6: loading a song sets BPM and measure exactly as stored, resets the beat index to 1 and
     * leaves the metronome stopped. The stored BPM is not re-clamped: it is the persisted value.
     */
    fun loadSong(song: Song) {
        haltPlayback()
        mutableState.value = mutableState.value.copy(bpm = song.bpm, measure = song.measure, beatIndex = 1)
    }

    /**
     * The shared halt path of R3 and R6: cancels the engine and marks the session stopped, but
     * returns early, touching nothing, when it is already stopped.
     */
    private fun haltPlayback() {
        val current = mutableState.value
        if (!current.running) return
        scheduler.cancel()
        publish(current.copy(running = false))
    }

    /**
     * Publishes a snapshot and notifies the running listeners when `running` changed. Start, stop
     * and the shared halt path all go through here, so each transition is seen once.
     */
    private fun publish(next: MetronomeState) {
        val wasRunning = mutableState.value.running
        mutableState.value = next
        if (next.running != wasRunning) runningListeners.forEach { it(next.running) }
    }

    /** Registers a callback for every change of `running` (N8: the focus request mirrors it). */
    fun onRunningChanged(listener: (Boolean) -> Unit) {
        runningListeners += listener
    }

    /** R1: any entry is rounded half up and clamped to 30..300 before it is stored. */
    fun setBpm(value: Double) {
        mutableState.value = mutableState.value.copy(bpm = clampBpm(value))
    }

    /** R1 for an integer entry. */
    fun setBpm(value: Int) {
        mutableState.value = mutableState.value.copy(bpm = clampBpm(value))
    }

    /** R1's ±1 buttons. */
    fun incrementBpm() = setBpm(increment(mutableState.value.bpm))

    fun decrementBpm() = setBpm(decrement(mutableState.value.bpm))

    private companion object {
        const val DEFAULT_SAMPLE_RATE: Int = 48_000
    }
}
