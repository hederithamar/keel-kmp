package dev.keel.foundation.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Desktop does not play audio (it is outside testing): it reports that it could not. */
internal actual fun platformAudioPlayer(): AudioPlayer = SilentPlayer

private object SilentPlayer : AudioPlayer {
    private val _state = MutableStateFlow(AudioState())
    override val state: StateFlow<AudioState> = _state

    override fun play(track: AudioTrack, from: Double) {
        _state.value = AudioState(trackId = track.id, position = from, failed = true)
    }

    override fun toggle() = Unit

    override fun seekTo(seconds: Double) = Unit

    override fun setSpeed(speed: Float) = Unit

    override fun duck(on: Boolean) = Unit

    override fun stop() {
        _state.value = AudioState()
    }
}
