package dev.keel.foundation.audio

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeSpokenAudio
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.setVolume
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.AVURLAssetHTTPCookiesKey
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.seekToTime
import platform.AVFoundation.setRate
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieDomain
import platform.Foundation.NSHTTPCookieName
import platform.Foundation.NSHTTPCookiePath
import platform.Foundation.NSHTTPCookieSecure
import platform.Foundation.NSHTTPCookieValue
import platform.Foundation.NSURL
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

internal actual fun platformAudioPlayer(): AudioPlayer = AvPlayer

/**
 * AVPlayer with the audio session in playback mode (it keeps going with the screen off: `UIBackgroundModes` › `audio`
 * in the Info.plist) and the lock screen controls: pause, 15 s back and forward.
 */
@OptIn(ExperimentalForeignApi::class)
internal object AvPlayer : AudioPlayer {
    private val _state = MutableStateFlow(AudioState())
    override val state: StateFlow<AudioState> = _state
    private val scope = MainScope()
    private var ticker: Job? = null
    private var player: AVPlayer? = null
    private var track: AudioTrack? = null
    private var commands = false

    override fun play(track: AudioTrack, from: Double) {
        val current = player
        if (current != null && this.track?.id == track.id && !_state.value.failed) {
            seekTo(from)
            resume(current)
            return
        }
        current?.pause()
        val url = AudioFiles.local(track.file)?.let { NSURL.fileURLWithPath(it) } ?: NSURL.URLWithString(track.url) ?: return _state.update { AudioState(trackId = track.id, failed = true) }
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, mode = AVAudioSessionModeSpokenAudio, options = 0u, error = null)
        session.setActive(true, error = null)
        val next = AVPlayer(playerItem = AVPlayerItem(asset = AVURLAsset(uRL = url, options = track.session?.let { sessionCookie(url, it) })))
        player = next
        this.track = track
        _state.value = AudioState(trackId = track.id, position = from, speed = _state.value.speed, loading = true)
        if (from > 0) next.seekToTime(CMTimeMakeWithSeconds(from, TIMESCALE))
        remoteCommands()
        resume(next)
    }

    /** AVPlayer has no public way to send a header, but it does send cookies: the server also reads the session there. */
    private fun sessionCookie(url: NSURL, session: String): Map<Any?, *>? {
        val cookie = NSHTTPCookie.cookieWithProperties(
            mapOf(NSHTTPCookieName to "session", NSHTTPCookieValue to session, NSHTTPCookieDomain to url.host, NSHTTPCookiePath to "/", NSHTTPCookieSecure to "TRUE"),
        ) ?: return null
        return mapOf(AVURLAssetHTTPCookiesKey to listOf(cookie))
    }

    override fun toggle() {
        val player = player ?: return
        when {
            player.rate > 0f -> player.pause()
            _state.value.ended -> {
                seekTo(0.0)
                resume(player)
            }
            else -> resume(player)
        }
        refresh()
    }

    override fun seekTo(seconds: Double) {
        player?.seekToTime(CMTimeMakeWithSeconds(seconds.coerceAtLeast(0.0), TIMESCALE))
        _state.update { it.copy(position = seconds, ended = false) }
        nowPlaying()
    }

    override fun setSpeed(speed: Float) {
        _state.update { it.copy(speed = speed) }
        player?.let { if (it.rate > 0f) it.setRate(speed) }
        nowPlaying()
    }

    override fun duck(on: Boolean) {
        player?.setVolume(if (on) DUCKED else 1f)
    }

    override fun stop() {
        player?.pause()
        player = null
        track = null
        _state.value = AudioState(speed = _state.value.speed)
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }

    private fun resume(player: AVPlayer) {
        player.play()
        player.setRate(_state.value.speed)
        tick()
    }

    private fun tick() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                refresh()
                if (!_state.value.playing && !_state.value.loading) break
                delay(TICK_MS)
            }
        }
    }

    private fun refresh() {
        val player = player ?: return
        val item = player.currentItem
        val position = CMTimeGetSeconds(player.currentTime()).takeIf { !it.isNaN() } ?: 0.0
        val duration = item?.let { CMTimeGetSeconds(it.duration) }?.takeIf { !it.isNaN() && it > 0 } ?: 0.0
        val ended = duration > 0 && position >= duration - END_SLACK
        _state.update {
            it.copy(
                playing = player.rate > 0f && !ended,
                position = position,
                duration = duration,
                loading = player.rate > 0f && duration == 0.0,
                ended = ended,
                failed = item?.status == AVPlayerItemStatusFailed,
            )
        }
        nowPlaying()
    }

    private fun nowPlaying() {
        val track = track ?: return
        val state = _state.value
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = mapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to (track.partAt(state.position)?.title ?: track.title),
            MPMediaItemPropertyArtist to if (track.parts.isEmpty()) track.artist else "${track.title} · ${track.artist}",
            MPMediaItemPropertyPlaybackDuration to state.duration,
            MPNowPlayingInfoPropertyElapsedPlaybackTime to state.position,
            MPNowPlayingInfoPropertyPlaybackRate to if (state.playing) state.speed.toDouble() else 0.0,
        )
    }

    /** The lock screen and headphone buttons. They are registered only once. */
    private fun remoteCommands() {
        if (commands) return
        commands = true
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        center.playCommand.addTargetWithHandler { _ ->
            player?.let(::resume)
            MPRemoteCommandHandlerStatusSuccess
        }
        center.pauseCommand.addTargetWithHandler { _ ->
            player?.pause()
            refresh()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.togglePlayPauseCommand.addTargetWithHandler { _ ->
            toggle()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.skipBackwardCommand.preferredIntervals = listOf(SKIP)
        center.skipBackwardCommand.addTargetWithHandler { _ ->
            seekTo(_state.value.position - SKIP)
            MPRemoteCommandHandlerStatusSuccess
        }
        // ⏮ ⏭ jump between parts within the same audio (⏭ on the last part goes to the end: the next track follows if there is a queue).
        center.nextTrackCommand.addTargetWithHandler { _ ->
            track?.skipTarget(_state.value.position, forward = true, duration = _state.value.duration)?.let(::seekTo)
            MPRemoteCommandHandlerStatusSuccess
        }
        center.previousTrackCommand.addTargetWithHandler { _ ->
            track?.skipTarget(_state.value.position, forward = false)?.let(::seekTo)
            MPRemoteCommandHandlerStatusSuccess
        }
        center.skipForwardCommand.preferredIntervals = listOf(SKIP)
        center.skipForwardCommand.addTargetWithHandler { _ ->
            seekTo(_state.value.position + SKIP)
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private const val TICK_MS = 250L
    private const val TIMESCALE = 600
    private const val SKIP = 15.0
    private const val END_SLACK = 0.3
}
