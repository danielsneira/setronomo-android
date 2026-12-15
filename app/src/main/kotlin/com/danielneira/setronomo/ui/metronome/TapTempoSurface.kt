package com.danielneira.setronomo.ui.metronome

import com.danielneira.setronomo.domain.TapState
import com.danielneira.setronomo.domain.registerTap

// Tap-tempo surface for R4 (plan §5); roadmap P4.8. The screen's Tap control (MetronomeScreen.onTap)
// feeds each press here with a timestamp it reads from its own clock; this class never reads one.

/**
 * Holds the current tap series and applies [registerTap] to each injected timestamp.
 * [tap] returns the BPM R4 sets (already R1-clamped), or `null` when R4 leaves the tempo unchanged.
 */
class TapTempoSurface {
    private var state = TapState()

    fun tap(timestampMs: Long): Int? {
        val result = registerTap(state, timestampMs)
        state = result.state
        return result.bpm
    }
}
