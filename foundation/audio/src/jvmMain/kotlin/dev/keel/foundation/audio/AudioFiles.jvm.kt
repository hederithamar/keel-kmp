package dev.keel.foundation.audio

/** Audio does not play on desktop: nothing is saved. */
actual object AudioFiles {
    actual fun local(id: String): String? = null

    actual suspend fun download(id: String, url: String, session: String?, progress: (Float) -> Unit): Boolean = false

    actual fun remove(id: String) = Unit

    actual fun names(): List<String> = emptyList()
}
