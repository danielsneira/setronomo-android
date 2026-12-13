package com.danielneira.setronomo.state

import com.danielneira.setronomo.platform.audio.BeatScheduler
import com.danielneira.setronomo.platform.audio.ScheduledBeat

/** Recording double the session's state tests drive in place of the audio engine. */
class FakeBeatScheduler : BeatScheduler {
    val beats: MutableList<ScheduledBeat> = mutableListOf()
    var cancelCount: Int = 0
        private set
    val gains: MutableList<Float> = mutableListOf()

    override fun scheduleBeat(beat: ScheduledBeat) {
        beats += beat
    }

    override fun cancel() {
        cancelCount += 1
    }

    override fun setGain(gain: Float) {
        gains += gain
    }
}
