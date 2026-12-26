package dev.keel.foundation.audio

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** What audio needs from the Android app: the app calls it in `Application.onCreate`. */
object AndroidAudio {
    internal var context: Context? = null

    fun init(context: Context) {
        this.context = context.applicationContext
    }
}

internal actual fun platformAudioPlayer(): AudioPlayer = Media3Player

/**
 * ExoPlayer in the app and, while it plays, [KeelAudioService] with its session: that way Android lets it play with the
 * screen off and puts the controls in the notification and on the lock screen. All on the main thread.
 */
internal object Media3Player : AudioPlayer {
    private val _state = MutableStateFlow(AudioState())
    override val state: StateFlow<AudioState> = _state
    private val scope = MainScope()
    private var ticker: Job? = null
    private var built: ExoPlayer? = null
    private var track: AudioTrack? = null
    private var part: AudioPart? = null

    /** What is downloaded over the network; it carries the session of the track that is playing. */
    private val http = DefaultHttpDataSource.Factory()

    /** The player, created the first time it is used (null if the app did not call [AndroidAudio.init]). */
    internal val player: ExoPlayer?
        get() = built ?: AndroidAudio.context?.let { context ->
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                    true,
                )
                .setHandleAudioBecomingNoisy(true)
                .build()
                .also {
                    it.addListener(listener)
                    built = it
                }
        }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refresh()
            if (isPlaying) tick()
        }

        override fun onPlaybackStateChanged(playbackState: Int) = refresh()

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(playing = false, loading = false, failed = true) }
        }
    }

    override fun play(track: AudioTrack, from: Double) {
        val player = player ?: return _state.update { AudioState(trackId = track.id, failed = true) }
        val ms = (from * 1000).toLong()
        this.track = track
        part = null
        if (player.currentMediaItem?.mediaId == track.id && !_state.value.failed) {
            player.seekTo(ms)
        } else {
            http.setDefaultRequestProperties(track.session?.let { mapOf("Authorization" to "Bearer $it") }.orEmpty())
            val metadata = MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).build()
            player.setMediaItem(MediaItem.Builder().setMediaId(track.id).setUri(AudioFiles.local(track.file)?.let { "file://$it" } ?: track.url).setMediaMetadata(metadata).build(), ms)
            player.prepare()
            _state.value = AudioState(trackId = track.id, position = from, speed = _state.value.speed, loading = true)
        }
        startService()
        player.play()
    }

    override fun toggle() {
        val player = player ?: return
        when {
            player.isPlaying -> player.pause()
            player.playbackState == Player.STATE_ENDED -> {
                player.seekTo(0)
                player.play()
            }
            else -> {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                startService()
                player.play()
            }
        }
    }

    override fun seekTo(seconds: Double) {
        player?.seekTo((seconds.coerceAtLeast(0.0) * 1000).toLong())
        refresh()
    }

    override fun setSpeed(speed: Float) {
        player?.setPlaybackSpeed(speed)
        _state.update { it.copy(speed = speed) }
    }

    override fun duck(on: Boolean) {
        player?.volume = if (on) DUCKED else 1f
    }

    override fun stop() {
        player?.stop()
        player?.clearMediaItems()
        _state.value = AudioState(speed = _state.value.speed)
    }

    /** ⏮ ⏭ in the notification: to the previous or the next part. */
    internal fun skip(forward: Boolean) {
        val target = track?.skipTarget(_state.value.position, forward, _state.value.duration) ?: return
        seekTo(target)
    }

    internal val hasParts: Boolean get() = (track?.parts?.size ?: 0) > 1

    /** The notification shows the part that is playing ("Part 2 · Getting started") and the track below it. */
    private fun showPart(player: ExoPlayer, position: Double) {
        val track = track ?: return
        val now = track.partAt(position) ?: return
        if (now == part) return
        part = now
        val item = player.currentMediaItem ?: return
        val metadata = MediaMetadata.Builder().setTitle(now.title).setArtist(track.title).setAlbumTitle(track.artist).build()
        player.replaceMediaItem(player.currentMediaItemIndex, item.buildUpon().setMediaMetadata(metadata).build())
    }

    private fun startService() {
        val context = AndroidAudio.context ?: return
        context.startService(Intent(context, KeelAudioService::class.java))
    }

    private fun tick() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive && player?.isPlaying == true) {
                refresh()
                delay(TICK_MS)
            }
            refresh()
        }
    }

    private fun refresh() {
        val player = built ?: return
        showPart(player, player.currentPosition / 1000.0)
        _state.update {
            it.copy(
                playing = player.isPlaying,
                position = player.currentPosition / 1000.0,
                duration = player.duration.takeIf { d -> d != C.TIME_UNSET }?.div(1000.0) ?: it.duration,
                loading = player.playbackState == Player.STATE_BUFFERING,
                ended = player.playbackState == Player.STATE_ENDED,
                failed = it.failed && player.playbackState == Player.STATE_IDLE,
            )
        }
    }

    private const val TICK_MS = 250L
}

/**
 * The service that lets the track keep playing outside the app. Media3 shows and removes the notification with the
 * controls depending on whether it is playing. Tapping the notification opens the app. It is declared in the app's
 * manifest (`mediaPlayback`).
 */
class KeelAudioService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = Media3Player.player ?: return
        val open = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        session = MediaSession.Builder(this, ChapterPlayer(player))
            .setCallback(SystemControllersOnly(packageName))
            .apply { open?.let(::setSessionActivity) }
            .build()
            .also(::addSession)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** If the app is closed from recents and nothing is playing, the service stops too. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (session?.player?.playWhenReady != true) stopSelf()
    }

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }
}

/**
 * Who can control the audio. The service is exported (headphones, the watch and the car need it), so without a filter
 * any installed app could connect, see what is playing and control it. These are allowed:
 * - the app itself and the Media3 notification (same package);
 * - the system (SystemUI and the lock screen, with the system uid);
 * - those Android trusts (`isTrusted`: they hold MEDIA_CONTENT_CONTROL, like Bluetooth, or are a notification
 *   listener the person enabled, like the watch);
 * - Android Auto and cars running Android.
 */
private class SystemControllersOnly(private val ownPackage: String) : MediaSession.Callback {
    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
        val allowed = controller.packageName == ownPackage ||
            controller.uid == Process.SYSTEM_UID ||
            controller.uid == Process.myUid() ||
            controller.isTrusted ||
            session.isMediaNotificationController(controller) ||
            session.isAutoCompanionController(controller) ||
            session.isAutomotiveController(controller)
        return if (allowed) super.onConnect(session, controller) else MediaSession.ConnectionResult.reject()
    }
}

/** The player the notification sees: ⏮ ⏭ jump between parts within the same audio. */
private class ChapterPlayer(player: ExoPlayer) : ForwardingPlayer(player) {
    override fun getAvailableCommands(): Player.Commands {
        val base = super.getAvailableCommands()
        return if (Media3Player.hasParts) base.buildUpon().addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_PREVIOUS).build() else base
    }

    override fun isCommandAvailable(command: Int): Boolean =
        (Media3Player.hasParts && (command == Player.COMMAND_SEEK_TO_NEXT || command == Player.COMMAND_SEEK_TO_PREVIOUS)) || super.isCommandAvailable(command)

    override fun seekToNext() = Media3Player.skip(forward = true)

    override fun seekToPrevious() = Media3Player.skip(forward = false)
}
