package dev.keel.core.data.local

import dev.keel.core.common.attempt
import dev.keel.core.model.Session
import com.russhwolf.settings.Settings
import kotlinx.serialization.json.Json

/**
 * Stores the session (with its tokens) in the platform's [SecureStore].
 * Earlier versions stored it unencrypted in [legacy]: if it finds it there, it moves it and deletes it.
 */
internal class SessionLocalDataSource(
    private val secure: SecureStore,
    private val legacy: Settings,
) {

    private val json = Json { ignoreUnknownKeys = true }

    fun read(): Session? {
        val raw = secure.read(KEY) ?: migrateLegacy() ?: return null
        return attempt { json.decodeFromString(Session.serializer(), raw) }.getOrNull()
    }

    fun write(session: Session) = secure.write(KEY, json.encodeToString(Session.serializer(), session))

    fun clear() {
        secure.remove(KEY)
        legacy.remove(KEY)
    }

    private fun migrateLegacy(): String? = legacy.getStringOrNull(KEY)?.also {
        secure.write(KEY, it)
        legacy.remove(KEY)
    }

    private companion object {
        const val KEY = "session"
    }
}
