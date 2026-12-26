package dev.keel.foundation.audio

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/**
 * An audio to play. [title] and [artist] appear in the notification and on the lock screen (the track and its album or
 * series). [url] is the file's full address; [file] is the name it is saved under to listen without internet (if it is
 * already saved, that copy plays). [session]: what to show the server that hands [url], if it only hands it to some people.
 */
data class AudioTrack(
    val id: String,
    val url: String,
    val title: String,
    val artist: String,
    val parts: List<AudioPart> = emptyList(),
    val file: String = id,
    val session: String? = null,
) {
    /** The part playing at [position] (null if there are no parts). */
    fun partAt(position: Double): AudioPart? = parts.lastOrNull { it.start <= position + PART_EDGE }

    /**
     * Where "next" ([forward]) or "previous" leads: to the start of the part; "previous" once well into a part goes to
     * that part's start. "Next" on the last part goes to the end of the audio ([duration]): if there are more tracks
     * in a queue, the next one follows.
     */
    fun skipTarget(position: Double, forward: Boolean, duration: Double = 0.0): Double? {
        val index = parts.indexOfLast { it.start <= position + PART_EDGE }
        return when {
            forward -> parts.getOrNull(index + 1)?.start ?: (duration - END_EDGE).takeIf { duration > 0 && it > position }
            index >= 0 && position - parts[index].start > PART_RESTART -> parts[index].start
            else -> parts.getOrNull(index - 1)?.start ?: 0.0
        }
    }
}

/** A named stretch of the audio (a chapter of the track): shown in the notification and skipped with ⏮ ⏭. */
data class AudioPart(val start: Double, val title: String)

private const val PART_EDGE = 0.25

/** A little before the end: that way the player reaches the end on its own and reports that it finished. */
private const val END_EDGE = 0.1

/** "Previous" after this many seconds goes back to the start of the part, not to the part before (as in music apps). */
private const val PART_RESTART = 3.0

/**
 * How playback is going. [position] and [duration] are in seconds ([duration] is 0 until it is known). [ended]: it
 * reached the end; [loading]: waiting on the network; [failed]: it could not be played (no network, or the file does
 * not exist).
 */
data class AudioState(
    val trackId: String? = null,
    val playing: Boolean = false,
    val position: Double = 0.0,
    val duration: Double = 0.0,
    val speed: Float = 1f,
    val loading: Boolean = false,
    val ended: Boolean = false,
    val failed: Boolean = false,
)

/**
 * The app's player: only one, so two things never play at once. It keeps playing with the screen off or outside the
 * app, with its controls in the notification (Android, Media3) or on the lock screen (iPhone, AVPlayer). It does not
 * play on desktop.
 */
interface AudioPlayer {
    val state: StateFlow<AudioState>

    /** Starts [track] at second [from]; if it is already the one playing, it just jumps there and continues. */
    fun play(track: AudioTrack, from: Double = 0.0)

    /** Pauses or resumes; if it had finished, starts again. */
    fun toggle()

    fun seekTo(seconds: Double)

    fun setSpeed(speed: Float)

    /** Stops it and removes the controls. */
    fun stop()

    /** Lowers the volume while you type an answer ([on]) and restores it when you finish. */
    fun duck(on: Boolean)
}

/** The speeds on offer, in order (the "1×" button moves to the next one). */
val AudioSpeeds = listOf(1f, 1.25f, 1.5f, 0.75f)

/** "1×", "1.25×"... */
fun speedLabel(speed: Float): String = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "×"

/** "3:12", "1:02:05". */
fun clock(seconds: Double): String {
    val total = seconds.coerceAtLeast(0.0).toInt()
    val h = total / 3600
    val m = total % 3600 / 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

internal expect fun platformAudioPlayer(): AudioPlayer

@BindingContainer
@ContributesTo(AppScope::class)
object AudioBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideAudioPlayer(): AudioPlayer = platformAudioPlayer()
}

/** The volume while you type: the voice keeps going but does not drown out your thoughts. */
internal const val DUCKED = 0.3f
