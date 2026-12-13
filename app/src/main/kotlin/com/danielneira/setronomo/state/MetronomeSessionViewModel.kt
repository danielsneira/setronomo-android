package com.danielneira.setronomo.state

import androidx.lifecycle.ViewModel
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
 * `StateFlow`. This slice holds the start, stop and BPM entry points (T12, P3.2); measure change,
 * `loadSong`, R10's mid-bar change and `haltPlayback` arrive in P3.3.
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

    /**
     * R11: start from stopped always begins at beat 1. Anchors a new origin at the audio clock's
     * current frame and hands the first beat to the scheduler. Starting while running is a no-op.
     */
    fun start() {
        val current = mutableState.value
        if (current.running) return
        val origin = nowFrame()
        mutableState.value = current.copy(running = true, beatIndex = 1)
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
        mutableState.value = current.copy(running = false)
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
