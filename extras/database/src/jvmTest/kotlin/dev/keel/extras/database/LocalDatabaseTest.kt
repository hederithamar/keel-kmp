package dev.keel.extras.database

import app.cash.sqldelight.async.coroutines.await
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitCreate
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.keel.foundation.testing.TestClock
import dev.keel.extras.database.db.KeelDatabase
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class LocalDatabaseTest {
    private val t0 = Instant.parse("2026-12-16T10:00:00Z")
    private val t1 = Instant.parse("2026-12-16T11:00:00Z")

    private suspend fun fresh(): SqlDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { KeelDatabase.Schema.awaitCreate(it) }

    private fun items(driver: suspend () -> SqlDriver): CachedItems {
        var opened = 0
        return CachedItems(LocalDatabase { check(++opened == 1) { "the database was opened twice" }; driver() }).apply { context = Dispatchers.Unconfined }
    }

    @Test
    fun whatIsSavedComesBackNewestFirstAndReplacingDropsWhatNoLongerComes() = runTest {
        val items = items(::fresh)
        assertEquals(emptyList(), items.observe("news").first())

        items.replace("news", listOf(CachedItem("a", "Old", updatedAt = t0), CachedItem("b", "New", "Text", t1)))
        assertEquals(listOf("b", "a"), items.observe("news").first().map { it.id })
        assertEquals(CachedItem("b", "New", "Text", t1), items.observe("news").first().first())

        // The server no longer sends "a" and changed "b".
        items.replace("news", listOf(CachedItem("b", "New, corrected", updatedAt = t1)))
        assertEquals(listOf("New, corrected"), items.observe("news").first().map { it.title })
    }

    @Test
    fun eachListIsItsOwnAndClearEmptiesAll() = runTest {
        val items = items(::fresh)
        items.replace("news", listOf(CachedItem("a", "News item", updatedAt = t0)))
        items.replace("products", listOf(CachedItem("a", "Product", updatedAt = t0)))
        items.replace("news", emptyList())
        assertEquals(emptyList(), items.observe("news").first())
        assertEquals(listOf("Product"), items.observe("products").first().map { it.title })

        items.clear()
        assertEquals(emptyList(), items.observe("products").first())
    }

    @Test
    fun theServerIsAskedOnlyWhenWhatIsSavedIsOld() = runTest {
        val clock = TestClock()
        val items = items(::fresh).apply { now = clock::now }
        var asked = 0
        suspend fun open() = items.refreshIfStale("news", 1.hours) { listOf(CachedItem("a", "Requested ${++asked}", updatedAt = t0)) }

        assertTrue(open(), "it had never been fetched")
        clock.advance(59.minutes)
        assertFalse(open(), "it is still fresh")
        assertEquals(1, asked)

        clock.advance(1.minutes)
        assertTrue(open())
        assertEquals(listOf("Requested 2"), items.observe("news").first().map { it.title })

        // Another list keeps its own count, and a clock set back does not leave what is saved fresh forever.
        assertTrue(items.isStale("products", 1.hours))
        clock.advance((-5).hours)
        assertTrue(items.isStale("news", 1.hours))
    }

    @Test
    fun withoutConnectionWhatIsSavedStaysAndItIsTriedAgainNextTime() = runTest {
        val clock = TestClock()
        val items = items(::fresh).apply { now = clock::now }
        items.replace("news", listOf(CachedItem("a", "Saved", updatedAt = t0)))
        clock.advance(2.hours)

        assertFalse(items.refreshIfStale("news", 1.hours) { null })
        assertEquals(listOf("Saved"), items.observe("news").first().map { it.title })
        assertTrue(items.isStale("news", 1.hours))

        items.clear()
        assertTrue(items.isStale("news", 100.hours))
    }

    @Test
    fun aPhoneWithVersion1KeepsWhatItHadAfterMigrating() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        // The table as version 1 left it (databases/1.db), with something saved.
        driver.execute(null, "CREATE TABLE cached_item (kind TEXT NOT NULL, id TEXT NOT NULL, title TEXT NOT NULL, updated_at INTEGER NOT NULL, PRIMARY KEY (kind, id))", 0).await()
        driver.execute(null, "INSERT INTO cached_item VALUES ('news', 'a', 'From before', ${t0.toEpochMilliseconds()})", 0).await()

        KeelDatabase.Schema.migrate(driver, 1, KeelDatabase.Schema.version).await()

        val items = items { driver }
        assertTrue(items.isStale("news", 1.hours), "what was there before has no date: it is requested again")
        assertEquals(listOf(CachedItem("a", "From before", "", t0)), items.observe("news").first())
        items.replace("news", listOf(CachedItem("b", "With text", "Hello", t1)))
        assertEquals("Hello", KeelDatabase(driver).cachedItemQueries.byKind("news").awaitAsList().single().body)
    }

    @Test
    fun everySchemaVersionHasItsSavedFile() {
        // If you change a `.sq`, add its migration and save the new schema (README: "Changing the schema").
        val saved = File("src/commonMain/sqldelight/databases").listFiles().orEmpty().map { it.name }.sorted()
        assertEquals((1..KeelDatabase.Schema.version).map { "$it.db" }, saved)
        assertTrue(saved.isNotEmpty())
    }
}
