package dev.keel.foundation.data.sections

import dev.keel.foundation.common.attempt
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.strings
import dev.keel.foundation.domain.SessionRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Reads the sections turned off in Firestore (`sections/`) and, only if one is reserved for a list, which lists this
 * person is on (`viewers/{uid}`). Whoever operates the app writes both (backend/firebase/rules/60-sections.rules).
 */
@Inject
class AppLocksRemote(private val firestore: FirestoreRest, private val session: SessionRepository) {
    val available: Boolean get() = firestore.available

    /**
     * Null if it could not be read (offline, no session). If only the person's lists could not be read, the ones already
     * [known] apply: what is turned off is never lost because of that.
     */
    suspend fun load(known: List<String> = emptyList()): AppLocks? {
        val token = firestore.token() ?: return null
        return attempt {
            val sections = firestore.documents(ALL, token).mapNotNull { doc -> doc["fields"]?.jsonObject?.toLock() }
            AppLocks(sections, mine = if (sections.any { it.openTo.isNotEmpty() }) myLists(token, known) else emptyList())
        }.getOrNull()
    }

    private fun JsonObject.toLock(): SetLock? {
        val key = string("key") ?: return null
        return SetLock(key, string("title") ?: key, string("message").orEmpty(), bool("hidden") == true, instant("until")?.epochSeconds, strings("openTo").orEmpty())
    }

    /** Which lists this person is on; none if they have no document, [known] if it could not be read. */
    private suspend fun myLists(token: String, known: List<String>): List<String> {
        val uid = session.currentUser.value?.id ?: return emptyList()
        return try {
            firestore.json("viewers/$uid", token)["fields"]?.jsonObject?.strings("lists").orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (FirestoreRest.statusOf(e) == NOT_FOUND) emptyList() else known
        }
    }

    private companion object {
        const val NOT_FOUND = 404
        const val LIMIT = 200
        val ALL = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", "sections") }) }
                put("limit", LIMIT)
            }
        }
    }
}
