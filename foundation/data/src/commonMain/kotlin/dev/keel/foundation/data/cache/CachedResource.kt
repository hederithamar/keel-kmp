package dev.keel.foundation.data.cache

import dev.keel.foundation.common.attempt
import com.russhwolf.settings.Settings
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A piece of data read from the server (Firestore) with its freshness rule declared in one place. It is the common piece
 * of the cache: each repository says what its data is and the piece does the rest.
 *
 * - **[key]**: whose it is (`"uid"`, `"uid|branch"`, `"admin|organization-3"`). If it changes (another account, another branch),
 *   what belonged to the previous key stops showing immediately and what was stored for the new one is loaded. null: no data (no account).
 * - **[persist]**: stored on the phone (`Settings`, one entry per key): when the app opens, the latest value is shown
 *   while it is checked. Without [persist], in memory only.
 * - **[fresh]**: how long it is valid without asking again. [refresh] without `force` requests nothing within that window.
 * - **[showStale]**: whether expired data may be shown (with [offline] true when it could not be read). For what must never
 *   look old (who is signed in), false: expired and offline, [value] is null.
 *
 * What the person writes is applied with [update] (shown immediately and stored), without waiting for another read.
 * Two simultaneous [refresh] calls do a single read.
 */
class CachedResource<T>(
    private val name: String,
    private val serializer: KSerializer<T>,
    private val settings: Settings?,
    private val fresh: Duration,
    private val showStale: Boolean = true,
    private val fetch: suspend (key: String) -> T?,
) {
    @Serializable
    private class Saved(val at: Long, val body: String)

    private val _value = MutableStateFlow<T?>(null)
    private val _offline = MutableStateFlow(false)
    private val lock = Mutex()

    @Volatile private var key: String? = null
    @Volatile private var at: Long? = null

    /** The latest known value for the current key (what was stored while the new one arrives). */
    val value: StateFlow<T?> = _value.asStateFlow()

    /** The last read failed and [value] is the previous one (or nothing). */
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    /** When what is in [value] was read (ms), or null if never. */
    val fetchedAt: Long? get() = at

    /** Whether [value] is still fresh (within [fresh]). */
    fun isFresh(now: Long = now()): Boolean = at?.let { now - it < fresh.inWholeMilliseconds } == true

    /**
     * The current key. If it changed, what was stored for the new one (or nothing) is shown immediately; it does not read from the server:
     * after changing it, whoever uses it calls [refresh].
     */
    fun use(newKey: String?) {
        if (newKey == key) return
        key = newKey
        val saved = newKey?.let(::load)
        at = saved?.first
        _value.value = saved?.second?.takeIf { showStale || isFresh() }
        _offline.value = false
    }

    /**
     * Reads from the server if needed: always with [force]; without it, only if expired. Returns what ended up in [value].
     * Offline it keeps what it had (or null if old data cannot be shown) and sets [offline].
     */
    suspend fun refresh(force: Boolean = false): T? {
        val k = key ?: return null
        if (!force && isFresh()) return _value.value
        val startedAt = at
        return lock.withLock {
            // Another read finished while this one waited: use its result.
            if (key != k) return@withLock _value.value
            if (at != startedAt && isFresh()) return@withLock _value.value
            val fresh = try {
                fetch(k)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (key != k) return@withLock _value.value // the account changed during the read: what was read is not theirs
            if (fresh == null) {
                _offline.value = true
                if (!showStale && !isFresh()) _value.value = null
            } else {
                store(k, fresh)
            }
            _value.value
        }
    }

    /** What the person just changed: shown and stored immediately, as if it had just been read. */
    fun update(transform: (T?) -> T?) {
        val k = key ?: return
        val next = transform(_value.value) ?: return clear()
        store(k, next)
    }

    /** Forgets it (from memory and from the phone) for the current key: the next [refresh] reads from the server. */
    fun clear() {
        val k = key ?: return
        _value.value = null
        at = null
        settings?.remove(storageKey(k))
    }

    /** Forces the next [refresh] to read, without clearing what is shown. */
    fun invalidate() {
        at = null
    }

    private fun store(k: String, value: T) {
        val now = now()
        at = now
        _value.value = value
        _offline.value = false
        settings?.putString(storageKey(k), json.encodeToString(Saved.serializer(), Saved(now, json.encodeToString(serializer, value))))
    }

    private fun load(k: String): Pair<Long, T>? {
        val raw = settings?.getStringOrNull(storageKey(k)) ?: return null
        return attempt {
            val saved = json.decodeFromString(Saved.serializer(), raw)
            saved.at to json.decodeFromString(serializer, saved.body)
        }.getOrNull()
    }

    private fun storageKey(k: String) = "$PREFIX$name.$k"

    private fun now() = Clock.System.now().toEpochMilliseconds()

    companion object {
        private const val PREFIX = "cache."
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        /**
         * Deletes from the phone everything stored by any [CachedResource] (on sign-out). What is in memory goes
         * away with each one's key change: no key from the account that leaves is used again.
         */
        fun forgetAll(settings: Settings) {
            settings.keys.filter { it.startsWith(PREFIX) }.forEach(settings::remove)
        }
    }
}
