package dev.keel.foundation.audio

/**
 * The audio files saved on the phone to listen without internet: one per id, in the app's folder (not in the cache,
 * so the system does not delete them). The player uses the saved file if it exists.
 */
expect object AudioFiles {
    /** The file's path if it is already fully saved. */
    fun local(id: String): String?

    /** Downloads it in full, showing [session] to the server if there is one; [progress] goes from 0 to 1 once the size is known. false if it could not be done. */
    suspend fun download(id: String, url: String, session: String?, progress: (Float) -> Unit): Boolean

    /** [id], or one of [names]. */
    fun remove(id: String)

    /** The saved ones, with the name they have on disk ("album_track"). */
    fun names(): List<String>
}

/** "album~track" → "album_track.m4a": a name that works on any file system. */
internal fun audioFileName(id: String): String = id.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".m4a"
