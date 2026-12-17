package dev.keel.foundation.content

import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * Where the text of published content is stored (screens, directory, search index): one file per path, outside
 * `Settings`. In `Settings` it weighed ~2 MB that the phone loads in full when reading any preference and rewrites on
 * every small change (saving an answer, the font size).
 */
interface ContentFiles {
    fun read(path: String): String?
    fun write(path: String, text: String)
    fun remove(path: String)
}

/** In `Settings` (tests, and when the platform has no folder). */
class SettingsContentFiles(private val settings: Settings) : ContentFiles {
    override fun read(path: String) = settings.getStringOrNull(KEY + path)
    override fun write(path: String, text: String) = settings.putString(KEY + path, text)
    override fun remove(path: String) = settings.remove(KEY + path)

    companion object {
        /** The old key: anything stored this way moves to files the first time it is read. */
        const val KEY = "content.body."
    }
}

/** This platform's folder (the app cache on Android, Caches on iOS, `~/.keel/content` on desktop). */
internal expect fun platformContentDir(): String?

internal expect fun readFile(path: String): String?

internal expect fun writeFile(path: String, text: String)

internal expect fun deleteFile(path: String)

/** One file per path in [dir] ("data/branches.json" → "data_branches.json"); writes to a temp file and renames it. */
class FileContentFiles(private val dir: String) : ContentFiles {
    private fun file(path: String) = "$dir/" + path.replace('/', '_')
    override fun read(path: String) = readFile(file(path))
    override fun write(path: String, text: String) = writeFile(file(path), text)
    override fun remove(path: String) = deleteFile(file(path))
}

@BindingContainer
@ContributesTo(AppScope::class)
object ContentFilesBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideContentFiles(settings: Settings): ContentFiles =
        platformContentDir()?.let(::FileContentFiles) ?: SettingsContentFiles(settings)
}
