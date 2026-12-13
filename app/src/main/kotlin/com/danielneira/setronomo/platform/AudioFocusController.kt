package com.danielneira.setronomo.platform

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import com.danielneira.setronomo.platform.audio.BeatScheduler
import com.danielneira.setronomo.state.MetronomeSessionViewModel

/*
 * Audio focus and interruption (plan N8, §7.8, R16, R17; roadmap P3.7). The focus request mirrors the
 * session's own `running`: requested when it starts, abandoned when it stops. Focus loss stops the
 * session through its ordinary `stop()`, so there is one release path. Nothing here resumes playback.
 */

/** The focus changes the controller reacts to, already mapped from the platform constants. */
enum class FocusChange { GAIN, LOSS_TRANSIENT_CAN_DUCK, LOSS }

/**
 * The seam over `AudioManager`, so the controller's rules run on the JVM with a fake. The listener
 * is registered before the first [request]; [AndroidAudioFocus] is the only implementation that
 * touches the platform.
 */
interface AudioFocusSeam {
    fun onFocusChange(listener: (FocusChange) -> Unit)

    fun request()

    fun abandon()
}

/**
 * Drives focus from the session's `running` flag (N8). The listener is registered in `init`, before
 * any request can be made; a beat never reaches this class.
 */
class AudioFocusController(
    private val session: MetronomeSessionViewModel,
    private val scheduler: BeatScheduler,
    private val focus: AudioFocusSeam,
) {
    init {
        focus.onFocusChange(::onFocusChange)
        session.onRunningChanged { running -> if (running) focus.request() else release() }
    }

    private fun onFocusChange(change: FocusChange) {
        when (change) {
            FocusChange.GAIN -> scheduler.setGain(NOMINAL_GAIN)
            FocusChange.LOSS_TRANSIENT_CAN_DUCK -> scheduler.setGain(DUCK_GAIN)
            // R17: a loss stops through the session's own stop(), which abandons focus on the same path.
            FocusChange.LOSS -> session.stop()
        }
    }

    /** Abandons focus and restores nominal gain, so a later start never inherits a duck. */
    private fun release() {
        focus.abandon()
        scheduler.setGain(NOMINAL_GAIN)
    }

    companion object {
        /** R16: the click is ducked to 30% of nominal, never silenced. */
        const val DUCK_GAIN: Float = 0.3f
        const val NOMINAL_GAIN: Float = 1f
    }
}

/**
 * The platform implementation of [AudioFocusSeam] (N8): `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` with
 * `setWillPauseWhenDucked(false)` on API 26+; the legacy call below it, since minSdk is 24.
 */
class AndroidAudioFocus(private val audioManager: AudioManager) : AudioFocusSeam {
    private var listener: ((FocusChange) -> Unit)? = null

    private val changeListener = AudioManager.OnAudioFocusChangeListener { change ->
        focusChangeOf(change)?.let { listener?.invoke(it) }
    }

    private val focusRequest: AudioFocusRequest? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(changeListener)
                .build()
        } else {
            null
        }

    override fun onFocusChange(listener: (FocusChange) -> Unit) {
        this.listener = listener
    }

    override fun request() {
        if (focusRequest != null) {
            audioManager.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                changeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            )
        }
    }

    override fun abandon() {
        if (focusRequest != null) {
            audioManager.abandonAudioFocusRequest(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(changeListener)
        }
    }

}

/**
 * Maps a platform `AUDIOFOCUS_*` code to the controller's three changes; any other code is ignored.
 * R17: a transient loss (an incoming call) stops the run as a permanent loss does.
 */
fun focusChangeOf(change: Int): FocusChange? = when (change) {
    AudioManager.AUDIOFOCUS_GAIN,
    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
    -> FocusChange.GAIN
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> FocusChange.LOSS_TRANSIENT_CAN_DUCK
    AudioManager.AUDIOFOCUS_LOSS,
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
    -> FocusChange.LOSS
    else -> null
}
