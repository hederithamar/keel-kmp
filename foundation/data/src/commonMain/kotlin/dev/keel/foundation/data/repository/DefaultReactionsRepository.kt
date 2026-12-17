package dev.keel.foundation.data.repository

import dev.keel.foundation.data.firestore.FirestoreValue.increment
import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.int
import dev.keel.foundation.data.firestore.FirestoreValue.time
import dev.keel.foundation.data.firestore.FirestoreValue.bool
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.attempt
import dev.keel.foundation.data.cache.CachedResource
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.ReactionsRepository
import dev.keel.foundation.domain.SessionRepository
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * "Like": each account's data and each piece of content's count.
 *
 * **Each account's data** lives first on the phone (per account) and in Firestore at `users/{uid}/reactions/{key}` as
 * `{ on, updatedAt }`. Removing does not delete: it leaves `on: false`, which the diff query (server `updatedAt` greater
 * than the stored mark) does see on the other phones; once a week everything is fetched. Same as Saved.
 *
 * **The count** lives at `reactions/{key}` as `{ count }`. Marking or removing sends **a single** `:commit` operation with
 * two writes: the person's document and `count` ±1 (`increment`, creates the document if it does not exist). The rules
 * only allow moving the count one at a time and together with the change of `on` by whoever requests it. If the commit does not go out (no
 * network), the key stays **pending** and is retried on the next sync; the phone already showed the change.
 *
 * Pending = the key differs here from the server (as far as is known). Tapping twice offline leaves it
 * as it was and there is nothing left to upload. If the server rejects the commit (it was already like that, e.g. because of another phone),
 * only the person's document is uploaded, without the count; if that is rejected too, it stops retrying.
 *
 * The count is read with [CachedResource] (10 minutes, in memory and on the phone). What the person changed is reflected
 * immediately (+1/−1), and when it is read from the server what has not yet been uploaded is added to it. On sign-out,
 * [CachedResource.forgetAll] deletes the stored counts; each account's data is keyed by uid. Without a session there are no reactions.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<ReactionsRepository>())
class DefaultReactionsRepository(
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val settings: Settings,
    private val clock: Clock = Clock.System,
) : ReactionsRepository {
    private val base = firestore.base
    private val json = Json { ignoreUnknownKeys = true }
    private val keys = SetSerializer(String.serializer())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()

    /** Whose data is shown, what is marked and what remains to upload. Changed only through [mutate]. */
    private data class State(val uid: String?, val on: Set<String>, val pending: Set<String>)

    private val state = MutableStateFlow(load(session.currentUser.value?.id))
    private val _mine = MutableStateFlow(state.value.on)
    private val counters = MutableStateFlow<Map<String, CachedResource<Int>>>(emptyMap())

    override val mine: StateFlow<Set<String>> = _mine.asStateFlow()

    init {
        scope.launch {
            session.currentUser.map { it?.id }.distinctUntilChanged().collect { uid -> lock.withLock { switchTo(uid) } }
        }
    }

    override fun toggle(key: String): Boolean {
        if (!KEY_SHAPE.matches(key)) return false
        var now = false
        val next = mutate { s ->
            if (s.uid == null) return@mutate s
            now = key !in s.on
            // Going back to how it is on the server leaves nothing to upload.
            s.copy(on = if (now) s.on + key else s.on - key, pending = if (key in s.pending) s.pending - key else s.pending + key)
        }
        val uid = next.uid ?: return false
        counter(key).update { c -> c?.let { (it + if (now) 1 else -1).coerceAtLeast(0) } }
        scope.launch { lock.withLock { if (state.value.uid == uid) pushPending(uid) } }
        return now
    }

    override fun count(key: String): StateFlow<Int?> = counter(key).value

    override suspend fun refreshCount(key: String) {
        // The screen opens content: a good moment to retry what was not uploaded.
        state.value.uid?.takeIf { state.value.pending.isNotEmpty() }?.let { uid ->
            scope.launch { lock.withLock { if (state.value.uid == uid) pushPending(uid) } }
        }
        counter(key).refresh()
    }

    // ---------- Count ----------

    private fun counter(key: String): CachedResource<Int> {
        counters.value[key]?.let { return it }
        val made = CachedResource(COUNT, Int.serializer(), settings, COUNT_FRESH) { k -> fetchCount(k) }.also { it.use(key) }
        counters.update { if (key in it) it else it + (key to made) }
        return counters.value.getValue(key)
    }

    /** `reactions/{key}`: its `count` (404 = nobody yet) plus the person's own that is not uploaded yet. null offline. */
    private suspend fun fetchCount(key: String): Int? {
        base ?: return null
        val token = tokens.accessToken() ?: return null
        val response = firestore.get("reactions/$key", token)
        val server = when {
            response.status == HttpStatusCode.NotFound -> 0
            !response.status.isSuccess() -> return null
            else -> ((json.parseToJsonElement(response.bodyAsText()) as? JsonObject)?.get("fields") as? JsonObject)?.int("count") ?: 0
        }
        val s = state.value
        val mineNotUp = if (key in s.pending) (if (key in s.on) 1 else -1) else 0
        return (server + mineNotUp).coerceAtLeast(0)
    }

    // ---------- Sync ----------

    private suspend fun switchTo(uid: String?) {
        if (state.value.uid != uid) mutate { load(uid) }
        if (uid == null) return
        pushPending(uid)
        pull(uid)
    }

    /**
     * Fetches the account's data: with a stored mark and a recent full read, only what changed; otherwise everything (and what the account
     * has not marked is removed from here). What is pending upload wins: it is uploaded afterwards.
     */
    private suspend fun pull(uid: String) {
        base ?: return
        val now = clock.now()
        val since = settings.getStringOrNull("$SINCE$uid")?.let { attempt { Instant.parse(it) }.getOrNull() }
        val lastFull = settings.getLongOrNull("$FULL$uid")?.let(Instant::fromEpochMilliseconds)
        val full = since == null || lastFull == null || lastFull > now || now - lastFull >= FULL_EVERY
        val rows = quietly {
            val token = tokens.accessToken() ?: return@quietly null
            val response = firestore.runQuery(query(if (full) null else since), token, parent = "users/$uid")
            if (!response.status.isSuccess()) return@quietly null
            json.parseToJsonElement(response.bodyAsText()) as? JsonArray
        } ?: return
        val remote = linkedMapOf<String, Boolean>()
        var readTime: Instant? = null
        rows.forEach { row ->
            val r = row as? JsonObject ?: return@forEach
            val t = (r["readTime"] as? JsonPrimitive)?.contentOrNull?.let { attempt { Instant.parse(it) }.getOrNull() }
            if (t != null && (readTime == null || t > readTime!!)) readTime = t
            val doc = r["document"] as? JsonObject ?: return@forEach
            val key = doc["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/') ?: return@forEach
            remote[key] = (doc["fields"] as? JsonObject)?.bool("on") == true
        }
        mutate { s ->
            if (s.uid != uid) return@mutate s
            val base = if (full) s.on.filterTo(mutableSetOf()) { it in s.pending } else s.on.toMutableSet()
            remote.forEach { (key, on) ->
                if (key in s.pending) return@forEach
                if (on) base += key else base -= key
            }
            s.copy(on = base)
        }
        readTime?.let { settings.putString("$SINCE$uid", (it - OVERLAP).toString()) }
        if (full) settings.putLong("$FULL$uid", now.toEpochMilliseconds())
    }

    /** The query for `users/{uid}/reactions`: all of it, or only what was written on the server after [since]. */
    private fun query(since: Instant?) = buildJsonObject {
        putJsonObject("structuredQuery") {
            putJsonArray("from") { add(buildJsonObject { put("collectionId", "reactions") }) }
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
        if (state.value.pending.isEmpty()) return
        val token = tokens.accessToken() ?: return
        state.value.pending.forEach { key ->
            val on = key in state.value.on
            val done = when (quietly { commit(url, token, uid, key, on, withCount = true) }) {
                Pushed.OK -> true
                // The server already had it like that (another phone): only the person's document, without the count.
                // If that is not accepted either, it is not retried forever; the weekly full read brings it up to date.
                Pushed.REJECTED -> {
                    counters.value[key]?.invalidate() // the ±1 from here was not added: the next read corrects it
                    quietly { commit(url, token, uid, key, on, withCount = false) }.let { it == Pushed.OK || it == Pushed.REJECTED }
                }
                else -> false // offline: it is retried
            }
            if (done) mutate { s -> if (s.uid == uid && (key in s.on) == on) s.copy(pending = s.pending - key) else s }
        }
    }

    private enum class Pushed { OK, REJECTED, FAILED }

    /**
     * A `:commit` with `users/{uid}/reactions/{key}` = `{ on, updatedAt: REQUEST_TIME }` and, with [withCount],
     * `reactions/{key}.count` ±1 in the same operation.
     */
    private suspend fun commit(url: String, token: String, uid: String, key: String, on: Boolean, withCount: Boolean): Pushed {
        val root = url.substringAfter("/v1/")
        val body = buildJsonObject {
            putJsonArray("writes") {
                add(
                    buildJsonObject {
                        putJsonObject("update") {
                            put("name", "$root/users/$uid/reactions/$key")
                            putJsonObject("fields") { put("on", bool(on)) }
                        }
                        putJsonArray("updateTransforms") {
                            add(buildJsonObject { put("fieldPath", "updatedAt"); put("setToServerValue", "REQUEST_TIME") })
                        }
                    },
                )
                if (withCount) {
                    add(
                        buildJsonObject {
                            // Empty mask: it only touches `count` and creates the document if it does not exist.
                            putJsonObject("update") {
                                put("name", "$root/reactions/$key")
                                putJsonObject("fields") {}
                            }
                            putJsonObject("updateMask") { putJsonArray("fieldPaths") {} }
                            putJsonArray("updateTransforms") {
                                add(
                                    increment("count", if (on) 1 else -1),
                                )
                            }
                        },
                    )
                }
            }
        }
        val response = firestore.commitBody(body, token, signalDenied = false)
        return when {
            response.status.isSuccess() -> Pushed.OK
            response.status == HttpStatusCode.Forbidden -> Pushed.REJECTED
            else -> Pushed.FAILED
        }
    }

    // ---------- On the phone ----------

    private fun load(uid: String?): State =
        if (uid == null) State(null, emptySet(), emptySet()) else State(uid, readSet("$KEY$uid"), readSet("$PENDING$uid"))

    /** Changes the state (without losing a simultaneous change) and stores it: what is marked and what is pending, per account. */
    private fun mutate(change: (State) -> State): State {
        val next = state.updateAndGet(change)
        _mine.value = state.value.on
        state.value.let { s -> s.uid?.let { uid -> writeSet("$KEY$uid", s.on); writeSet("$PENDING$uid", s.pending) } }
        return next
    }

    private fun MutableStateFlow<State>.updateAndGet(change: (State) -> State): State {
        while (true) {
            val prev = value
            val next = change(prev)
            if (compareAndSet(prev, next)) return next
        }
    }

    private fun readSet(key: String): Set<String> =
        settings.getStringOrNull(key)?.let { attempt { json.decodeFromString(keys, it) }.getOrNull() }.orEmpty()

    private fun writeSet(key: String, values: Set<String>) =
        if (values.isEmpty()) settings.remove(key) else settings.putString(key, json.encodeToString(keys, values))

    private suspend fun <T> quietly(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        /** The shape of a key (`ReactionKeys`); the same one the rules require. */
        val KEY_SHAPE = Regex("^[a-z]+~[A-Za-z0-9~._-]{1,120}$")

        const val KEY = "reactions."
        const val PENDING = "reactions.pending."

        /** Per account: the server time (RFC 3339) from which changes are requested. */
        const val SINCE = "reactions.sync.since."

        /** Per account: when (phone clock, ms) the last full read was. */
        const val FULL = "reactions.sync.full."
        val FULL_EVERY = 7.days
        val OVERLAP = 1.minutes

        /** The count (shared, not per account): `cache.reactions.{key}`. */
        const val COUNT = "reactions"
        val COUNT_FRESH = 10.minutes
    }
}
