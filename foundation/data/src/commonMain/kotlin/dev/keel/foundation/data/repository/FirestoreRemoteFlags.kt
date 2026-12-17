package dev.keel.foundation.data.repository

import com.russhwolf.settings.Settings
import dev.keel.foundation.data.firestore.Firestore
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.domain.RemoteFlags
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import dev.keel.foundation.common.attempt

/**
 * The feature flags the server decides: the Firestore document `config/flags`, one field per flag
 * (`"theme.curtain": false`). Anyone can read it, even without a session; it is written by whoever operates the app (rules:
 * `50-settings.rules`), from the Firebase console.
 *
 * It is asked once at startup, in the background: the app opens with the last thing it knew (stored on the device) and what
 * arrives applies from the next read. Offline it keeps what was stored; if the document does not exist, nobody decides anything.
 * Anything that is not true or false is ignored.
 */
internal class FirestoreRemoteFlags(
    private val firestore: FirestoreRest,
    private val settings: Settings,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : RemoteFlags {
    private val _values = MutableStateFlow(saved())
    override val values: StateFlow<Map<String, Boolean>> = _values.asStateFlow()

    init {
        scope.launch { refresh() }
    }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun refresh() {
        val document = try {
            firestore.json(PATH, token = null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Without a document, the server decides nothing; any other failure (network, server) leaves what was there.
            if (FirestoreRest.statusOf(e) == NOT_FOUND) JsonObject(emptyMap()) else return
        }
        val read = booleans(Firestore.plain(document))
        settings.putString(KEY, JsonObject(read.mapValues { JsonPrimitive(it.value) }).toString())
        _values.value = read
    }

    private fun saved(): Map<String, Boolean> =
        settings.getStringOrNull(KEY)?.let { attempt { booleans(Json.parseToJsonElement(it).jsonObject) }.getOrNull() }.orEmpty()

    private fun booleans(json: JsonObject): Map<String, Boolean> =
        json.mapNotNull { (id, value) -> (value as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull?.let { id to it } }.toMap()

    private companion object {
        const val PATH = "config/flags"
        const val KEY = "flags.remote"
        const val NOT_FOUND = 404
    }
}
