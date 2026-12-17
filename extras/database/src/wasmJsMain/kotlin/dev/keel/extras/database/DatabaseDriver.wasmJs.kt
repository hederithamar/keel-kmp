package dev.keel.extras.database

import app.cash.sqldelight.async.coroutines.awaitCreate
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.worker.WebWorkerDriver
import dev.keel.extras.database.db.KeelDatabase
import org.w3c.dom.Worker

private fun sqliteWorker(): Worker =
    js("""new Worker(new URL("@cashapp/sqldelight-sqljs-worker/sqljs.worker.js", import.meta.url))""")

/**
 * In the browser the database lives **in memory**: it is created when the page opens and lost when it is closed or
 * reloaded. It lets the same code run on web and avoids requesting the same thing twice in one visit, not storing
 * between visits (that would need another worker, with OPFS).
 */
internal actual suspend fun openDriver(name: String): SqlDriver =
    WebWorkerDriver(sqliteWorker()).also { KeelDatabase.Schema.awaitCreate(it) }
