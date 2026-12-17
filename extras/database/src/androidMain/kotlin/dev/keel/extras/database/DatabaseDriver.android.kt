package dev.keel.extras.database

import android.content.Context
import androidx.startup.Initializer
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.keel.extras.database.db.KeelDatabase

private var appContext: Context? = null

/**
 * Picks up the app context at startup (androidx.startup, declared in this module's manifest): this way the
 * project does not have to pass it by hand. It does not open the database: that happens when someone asks for it.
 */
class DatabaseInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        appContext = context.applicationContext
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}

internal actual suspend fun openDriver(name: String): SqlDriver {
    val context = checkNotNull(appContext) { "The database was requested before the app started (DatabaseInitializer)." }
    return AndroidSqliteDriver(KeelDatabase.Schema.synchronous(), context, name)
}
