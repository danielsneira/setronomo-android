package com.danielneira.setronomo.state

import android.media.AudioManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danielneira.setronomo.data.SetlistRepository
import com.danielneira.setronomo.platform.AndroidAudioFocus
import com.danielneira.setronomo.platform.AudioFocusController
import com.danielneira.setronomo.platform.AudioFocusSeam
import com.danielneira.setronomo.platform.RepositoryProvider
import com.danielneira.setronomo.platform.audio.AudioTrackEngine
import com.danielneira.setronomo.platform.audio.BeatScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The one session owner above both destinations (plan §6 "State", §9.2 `app/_layout.tsx`; roadmap
 * P4.3). It wires one repository, one MetronomeSessionViewModel and one focus controller over the
 * scheduler it is given, and releases them together. Nothing here builds a second instance.
 */
class AppSession(
    val repository: SetlistRepository,
    scheduler: BeatScheduler,
    nowFrame: () -> Long,
    focus: AudioFocusSeam,
    sampleRate: Int = DEFAULT_SAMPLE_RATE,
    private val onRelease: () -> Unit = {},
) {
    /** The one metronome session the Metronome and Setlist destinations both read and drive. */
    val metronome = MetronomeSessionViewModel(scheduler, nowFrame, sampleRate)

    // Held for its registrations only: it mirrors the session's `running` onto focus (N8).
    private val audioFocus = AudioFocusController(metronome, scheduler, focus)

    /** Stops playback through the session's own stop (abandoning focus), then releases the engine. */
    fun release() {
        metronome.stop()
        onRelease()
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE: Int = 48_000

        /**
         * The production wiring. The engine's frame cursor is the audio clock: a beat anchors at the
         * frames already handed to the track, so no second clock is involved.
         */
        fun create(repository: SetlistRepository, audioManager: AudioManager): AppSession {
            val engine = AudioTrackEngine(DEFAULT_SAMPLE_RATE)
            return AppSession(
                repository = repository,
                scheduler = engine,
                nowFrame = { engine.framesWritten },
                focus = AndroidAudioFocus(audioManager),
                sampleRate = DEFAULT_SAMPLE_RATE,
                onRelease = engine::release,
            )
        }
    }
}

/**
 * Holds the [AppSession] across configuration changes, so a recreated activity still shares the one
 * engine and the one repository. Opening runs off the main thread; `session` stays null until then.
 */
class AppSessionViewModel(
    private val provider: RepositoryProvider,
    private val audioManager: AudioManager,
) : ViewModel() {
    private val mutableSession = MutableStateFlow<AppSession?>(null)

    /** `null` until the repository is open and migrated. */
    val session: StateFlow<AppSession?> = mutableSession.asStateFlow()

    init {
        viewModelScope.launch {
            val repository = withContext(Dispatchers.IO) { provider.open() }
            mutableSession.value = AppSession.create(repository, audioManager)
        }
    }

    override fun onCleared() {
        mutableSession.value?.release()
    }
}
