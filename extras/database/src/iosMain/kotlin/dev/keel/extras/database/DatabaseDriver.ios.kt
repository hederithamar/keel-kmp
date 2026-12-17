package dev.keel.extras.database

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import dev.keel.extras.database.db.KeelDatabase

// In the app folder that iOS backs up; the driver creates or migrates according to the version saved in the file.
internal actual suspend fun openDriver(name: String): SqlDriver = NativeSqliteDriver(KeelDatabase.Schema.synchronous(), name)
