package dev.keel.extras.database

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.keel.foundation.common.DesktopData
import dev.keel.extras.database.db.KeelDatabase
import java.io.File
import java.util.Properties

// Next to everything else the app stores on the computer; the driver creates or migrates according to the file's version.
internal actual suspend fun openDriver(name: String): SqlDriver {
    val dir = File(System.getProperty("user.home"), DesktopData.dirName).apply { mkdirs() }
    return JdbcSqliteDriver("jdbc:sqlite:${File(dir, name).absolutePath}", Properties(), KeelDatabase.Schema.synchronous())
}
