package dev.keel.extras.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** An item saved from a server list. */
data class CachedItem(val id: String, val title: String, val body: String = "", val updatedAt: Instant)

/**
 * The example of the "what is saved is the source; the server brings it up to date" pattern:
 *
 * - The screen observes [observe]: it instantly draws what is saved, with or without a connection.
 * - The repository calls [refreshIfStale] on open: it only goes to the server if what is saved is already old, and saves
 *   what it answers. The screen finds out by itself, because it observes the table, not the response. "Pull to
 *   refresh" calls [replace] directly.
 * - On sign-out, [clear]: what is saved belongs to the person who left.
 *
 * It is a generic table (`kind` separates the lists). For data with its own shape, copy this file and its `.sq` with your
 * columns: the pattern is the same.
 */
@Inject
@SingleIn(AppScope::class)
class CachedItems(private val database: LocalDatabase) {
    internal var context: CoroutineContext = Dispatchers.Default
    internal var now: () -> Instant = Clock.System::now

    /** What is saved of list [kind], most recent first. Emits again every time it changes. */
    fun observe(kind: String): Flow<List<CachedItem>> = flow {
        val rows = database.get().cachedItemQueries.byKind(kind).asFlow().mapToList(context)
        emitAll(rows.map { list -> list.map { CachedItem(it.id, it.title, it.body, Instant.fromEpochMilliseconds(it.updated_at)) } })
    }

    /** Leaves list [kind] exactly as [items]: what no longer comes is deleted. All or nothing. */
    suspend fun replace(kind: String, items: List<CachedItem>) {
        val db = database.get()
        db.transaction {
            db.cachedItemQueries.deleteKind(kind)
            items.forEach { db.cachedItemQueries.upsert(kind, it.id, it.title, it.body, it.updatedAt.toEpochMilliseconds()) }
            db.cachedRefreshQueries.mark(kind, now().toEpochMilliseconds())
        }
    }

    /** Was what is saved for [kind] fetched more than [maxAge] ago, or never? (Also if the phone clock went back.) */
    suspend fun isStale(kind: String, maxAge: Duration): Boolean {
        val at = database.get().cachedRefreshQueries.refreshedAt(kind).awaitAsOneOrNull() ?: return true
        val age = now() - Instant.fromEpochMilliseconds(at)
        return age >= maxAge || age.isNegative()
    }

    /**
     * Fetches list [kind] with [fetch] only if what is saved is already old, and saves it. [fetch] returns null if it
     * could not (offline): then what is saved stays as is and it will be tried again next time.
     *
     * @return true if it was fetched and saved.
     */
    suspend fun refreshIfStale(kind: String, maxAge: Duration, fetch: suspend () -> List<CachedItem>?): Boolean {
        if (!isStale(kind, maxAge)) return false
        val fresh = fetch() ?: return false
        replace(kind, fresh)
        return true
    }

    /** Deletes everything saved (on sign-out or account deletion). */
    suspend fun clear() {
        val db = database.get()
        db.transaction {
            db.cachedItemQueries.deleteAll()
            db.cachedRefreshQueries.forgetAll()
        }
    }
}
