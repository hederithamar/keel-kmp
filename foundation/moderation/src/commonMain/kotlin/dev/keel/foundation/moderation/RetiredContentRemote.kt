package dev.keel.foundation.moderation

import dev.keel.foundation.common.attempt
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.RetiredContent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * What was withdrawn from the dashboard (`retired/`), for the whole app. It is read once and kept in memory for a few
 * minutes: that way hiding something takes effect soon without querying on every screen. Without a network, without a
 * session or on failure, nothing is withdrawn (everything is shown, as before the dashboard), but that result is not
 * cached: the next call, once signed in, reads again.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RetiredContentRemote(
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val clock: Clock = Clock.System,
) : RetiredContent {
    private val lock = Mutex()
    private var cached: Set<String>? = null
    @kotlin.concurrent.Volatile private var at: Long = 0

    override fun forget() {
        at = 0
    }

    override suspend fun retired(): Set<String> = lock.withLock {
        val now = clock.now().toEpochMilliseconds()
        cached?.takeIf { now - at < TTL_MS }?.let { return it }
        val fresh = load() ?: return cached.orEmpty()
        cached = fresh
        at = now
        fresh
    }

    /** null if it cannot be known yet (the session has not returned, no network): then nothing is cached. */
    private suspend fun load(): Set<String>? {
        if (!firestore.available) return emptySet()
        val token = tokens.accessToken() ?: return null
        val query = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", COLLECTION) }) }
                putJsonObject("select") {
                    putJsonArray("fields") { listOf("kind", "id").forEach { f -> add(buildJsonObject { put("fieldPath", f) }) } }
                }
                put("limit", LIMIT)
            }
        }
        return attempt {
            firestore.documents(query, token).mapNotNull { doc ->
                val f = doc["fields"]?.jsonObject ?: return@mapNotNull null
                val kind = f.string("kind") ?: return@mapNotNull null
                val id = f.string("id") ?: return@mapNotNull null
                RetiredContent.key(kind, id)
            }.toSet()
        }.getOrNull()
    }

    private companion object {
        const val COLLECTION = "retired"
        const val TTL_MS = 10 * 60 * 1000L
        const val LIMIT = 1000
    }
}
