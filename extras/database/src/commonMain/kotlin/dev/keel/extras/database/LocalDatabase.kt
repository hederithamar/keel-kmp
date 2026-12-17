package dev.keel.extras.database

import app.cash.sqldelight.db.SqlDriver
import dev.keel.extras.database.db.KeelDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Opens the database file [name] on this platform, already created or migrated to today's version. */
internal expect suspend fun openDriver(name: String): SqlDriver

/**
 * The app's local database. It opens the first time someone asks for it (creating the object does nothing), and
 * then it creates or migrates itself to today's version.
 *
 * Whoever stores something asks the graph for this class and uses the queries generated from their `.sq`:
 * `database.get().cachedItemQueries`. See [CachedItems] for the full pattern.
 */
@SingleIn(AppScope::class)
class LocalDatabase internal constructor(private val open: suspend () -> SqlDriver) {
    @Inject
    constructor() : this({ openDriver(FILE) })

    private val mutex = Mutex()
    private var database: KeelDatabase? = null

    suspend fun get(): KeelDatabase = mutex.withLock {
        database ?: KeelDatabase(open()).also { database = it }
    }

    companion object {
        const val FILE = "keel.db"
    }
}
