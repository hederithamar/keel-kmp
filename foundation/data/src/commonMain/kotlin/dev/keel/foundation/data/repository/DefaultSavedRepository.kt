package dev.keel.foundation.data.repository

import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.long
import dev.keel.foundation.data.firestore.FirestoreValue.time
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreValue.int
import dev.keel.foundation.data.firestore.FirestoreValue.bool
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.SavedItem
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Saved on the phone immediately and, with a session, in Firestore (`users/{uid}/saved/{id}`). What could not be uploaded
 * (offline) stays pending and is uploaded the next time it syncs; what was saved without a session is added to the account when
 * signing in. When signing in with an account, the account's data is fetched (another phone, a reinstall).
 *
 * When fetching, only **what changed** since last time is requested (server `updatedAt` greater than the mark stored per
 * account). That is why removing a saved item does not delete the document: it leaves it as `{ deleted: true, updatedAt }` (a "tombstone"),
 * which the changes query does see and removes on the other phones. The first time, and once a week, everything is fetched:
 * the safety net for what an earlier version of the app wrote (without `updatedAt`, or truly deleting).
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<SavedRepository>())
class DefaultSavedRepository(
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val settings: Settings,
    private val clock: Clock = Clock.System,
) : SavedRepository {
    private val base = firestore.base
    private val json = Json { ignoreUnknownKeys = true }
    private val list = ListSerializer(SavedItem.serializer())
    private val ids = SetSerializer(String.serializer())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()
    private val _items = MutableStateFlow(read(owner(session.currentUser.value?.id)))

    override val items: StateFlow<List<SavedItem>> = _items.asStateFlow()

    init {
        scope.launch {
            session.currentUser.map { it?.id }.distinctUntilChanged().collect { uid -> lock.withLock { switchTo(uid) } }
        }
    }

    override suspend fun toggle(item: SavedItem): Boolean {
        val uid = session.currentUser.value?.id
        val owner = owner(uid)
        val saved = lock.withLock {
            val now = _items.value
            val exists = now.any { it.id == item.id }
            val next = if (exists) now.filterNot { it.id == item.id } else listOf(item.copy(savedAt = clock.now().toEpochMilliseconds())) + now
            publish(owner, next)
            if (uid != null) markPending(uid, item.id, add = !exists)
            !exists
        }
        if (uid != null) scope.launch { lock.withLock { pushPending(uid) } }
        return saved
    }

    override suspend fun remove(id: String) {
        _items.value.firstOrNull { it.id == id }?.let { toggle(it) }
    }

    // ---------- Sync ----------

    private suspend fun switchTo(uid: String?) {
        if (uid == null) {
            _items.value = read(GUEST)
            return
        }
        // What was saved without a session is added to the account.
        val guest = read(GUEST)
        val mine = read(uid)
        if (guest.isNotEmpty()) {
            val merged = (mine + guest.filter { g -> mine.none { it.id == g.id } }).sortedByDescending { it.savedAt }
            publish(uid, merged)
            guest.forEach { markPending(uid, it.id, add = true) }
            settings.remove(KEY + GUEST)
        } else {
            _items.value = mine
        }
        pushPending(uid)
        pull(uid)
    }

    /**
     * Fetches the account's data; what is pending upload or deletion is respected. With a stored mark and a recent full read, only
     * what changed (new or edited saved items, and tombstones of what was removed on another phone); otherwise everything, and what
     * the account does not have is removed from here (as before).
     */
    private suspend fun pull(uid: String) {
        base ?: return
        val now = clock.now()
        val since = settings.getStringOrNull("$SINCE$uid")?.let { attempt { Instant.parse(it) }.getOrNull() }
        val lastFull = settings.getLongOrNull("$FULL$uid")?.let(Instant::fromEpochMilliseconds)
        // A clock that goes backwards (the last full read "in the future") also requests the full one.
        val full = since == null || lastFull == null || lastFull > now || now - lastFull >= FULL_EVERY
        val rows = quietly {
            val token = tokens.accessToken() ?: return@quietly null
            val response = firestore.runQuery(savedQuery(if (full) null else since), token, parent = "users/$uid")
            if (!response.status.isSuccess()) return@quietly null
            json.parseToJsonElement(response.bodyAsText()) as? JsonArray
        } ?: return
        // id → the saved item, or null if it is a tombstone (removed on another phone).
        val remote = linkedMapOf<String, SavedItem?>()
        var readTime: Instant? = null
        rows.forEach { row ->
            val r = row as? JsonObject ?: return@forEach
            val t = (r["readTime"] as? JsonPrimitive)?.contentOrNull?.let { attempt { Instant.parse(it) }.getOrNull() }
            if (t != null && (readTime == null || t > readTime!!)) readTime = t
            val doc = r["document"] as? JsonObject ?: return@forEach
            val id = doc["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/') ?: return@forEach
            if (doc.isTombstone()) remote[id] = null else doc.toItem()?.let { remote[id] = it }
        }
        val adds = pending(uid, ADD)
        val deletes = pending(uid, DELETE)
        val merged = if (full) {
            val alive = remote.values.filterNotNull()
            val local = _items.value.filter { it.id in adds }
            alive.filterNot { it.id in deletes } + local.filter { l -> alive.none { it.id == l.id } }
        } else {
            val byId = read(uid).associateByTo(linkedMapOf()) { it.id }
            remote.forEach { (id, item) ->
                // What was changed here and is not yet uploaded wins: it is uploaded afterwards.
                if (id in adds || id in deletes) return@forEach
                if (item == null) byId.remove(id) else byId[id] = item
            }
            byId.values.toList()
        }
        publish(uid, merged.sortedByDescending { it.savedAt })
        readTime?.let { settings.putString("$SINCE$uid", (it - OVERLAP).toString()) }
        if (full) settings.putLong("$FULL$uid", now.toEpochMilliseconds())
    }

    /** The query for `users/{uid}/saved`: all of it, or only what was written on the server after [since]. */
    private fun savedQuery(since: Instant?) = buildJsonObject {
        putJsonObject("structuredQuery") {
            putJsonArray("from") { add(buildJsonObject { put("collectionId", "saved") }) }
            if (since != null) {
                putJsonObject("where") {
                    putJsonObject("fieldFilter") {
                        putJsonObject("field") { put("fieldPath", "updatedAt") }
                        put("op", "GREATER_THAN")
                        put("value", time(since))
                    }
                }
            }
        }
    }

    private suspend fun pushPending(uid: String) {
        val url = base ?: return
        val token = tokens.accessToken() ?: return
        pending(uid, ADD).forEach { id ->
            val item = _items.value.firstOrNull { it.id == id }
            val ok = if (item == null) true else quietly { commit(url, token, uid, id, item.fields()) } == true
            if (ok) clearPending(uid, id, ADD)
        }
        pending(uid, DELETE).forEach { id ->
            // A tombstone, not a deletion: that way the other phones find out through the changes query.
            val tombstone = buildJsonObject { put("deleted", bool(true)) }
            val ok = quietly { commit(url, token, uid, id, tombstone) } == true
            if (ok) clearPending(uid, id, DELETE)
        }
    }

    /** Replaces `users/{uid}/saved/{id}` with [fields] and the server's `updatedAt`. true if it landed. */
    private suspend fun commit(url: String, token: String, uid: String, id: String, fields: JsonObject): Boolean {
        val body = buildJsonObject {
            putJsonArray("writes") {
                add(
                    buildJsonObject {
                        putJsonObject("update") {
                            put("name", url.substringAfter("/v1/") + "/users/$uid/saved/$id")
                            put("fields", fields)
                        }
                        putJsonArray("updateTransforms") {
                            add(buildJsonObject { put("fieldPath", "updatedAt"); put("setToServerValue", "REQUEST_TIME") })
                        }
                    },
                )
            }
        }
        val response = firestore.commitBody(body, token, signalDenied = false)
        return response.status.isSuccess()
    }

    private fun SavedItem.fields() = buildJsonObject {
        put("kind", str(kind))
        put("title", str(title.take(200)))
        subtitle?.takeIf { it.isNotBlank() }?.let { s -> put("subtitle", str(s.take(200))) }
        put("action", str(action.take(600)))
        put("savedAt", int(savedAt))
    }

    private fun JsonObject.isTombstone(): Boolean =
        (this["fields"] as? JsonObject)?.bool("deleted") == true

    private fun JsonObject.toItem(): SavedItem? {
        val id = this["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/') ?: return null
        val f = this["fields"]?.jsonObject ?: return null
        fun str(key: String) = f.string(key)
        return SavedItem(
            id = id,
            kind = str("kind") ?: return null,
            title = str("title") ?: return null,
            subtitle = str("subtitle"),
            action = str("action") ?: return null,
            savedAt = f.long("savedAt") ?: 0,
        )
    }

    // ---------- On the phone ----------

    private fun owner(uid: String?) = uid ?: GUEST

    private fun read(owner: String): List<SavedItem> =
        settings.getStringOrNull(KEY + owner)?.let { attempt { json.decodeFromString(list, it) }.getOrNull() }.orEmpty()

    private fun publish(owner: String, items: List<SavedItem>) {
        settings.putString(KEY + owner, json.encodeToString(list, items))
        if (owner == owner(session.currentUser.value?.id)) _items.value = items
    }

    private fun pending(uid: String, kind: String): Set<String> =
        settings.getStringOrNull("$PENDING$kind.$uid")?.let { attempt { json.decodeFromString(ids, it) }.getOrNull() }.orEmpty()

    private fun setPending(uid: String, kind: String, values: Set<String>) =
        if (values.isEmpty()) settings.remove("$PENDING$kind.$uid") else settings.putString("$PENDING$kind.$uid", json.encodeToString(ids, values))

    /** The latest request wins: saving cancels a pending deletion and vice versa. */
    private fun markPending(uid: String, id: String, add: Boolean) {
        setPending(uid, if (add) ADD else DELETE, pending(uid, if (add) ADD else DELETE) + id)
        setPending(uid, if (add) DELETE else ADD, pending(uid, if (add) DELETE else ADD) - id)
    }

    private fun clearPending(uid: String, id: String, kind: String) = setPending(uid, kind, pending(uid, kind) - id)

    private suspend fun <T> quietly(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val KEY = "saved."

        /** Per account: the server time (RFC 3339) from which changes are requested. */
        const val SINCE = "saved.sync.since."

        /** Per account: when (phone clock, ms) the last full read was. */
        const val FULL = "saved.sync.full."

        /** The safety-net full read: what an earlier version of the app writes or deletes. */
        val FULL_EVERY = 7.days

        /** It is requested a minute extra: a few reads in exchange for not losing anything at the edge. */
        val OVERLAP = 1.minutes
        const val PENDING = "saved.pending."
        const val GUEST = "guest"
        const val ADD = "add"
        const val DELETE = "delete"
    }
}
