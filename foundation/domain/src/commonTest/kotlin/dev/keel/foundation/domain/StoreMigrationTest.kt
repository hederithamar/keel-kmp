package dev.keel.foundation.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What is stored on the phone is brought up to date just once, in order, and without skipping anything. */
class StoreMigrationTest {
    private val store = object : DeviceStore {
        val values = mutableMapOf<String, Any>()
        override fun getStringOrNull(key: String) = values[key] as? String
        override fun putString(key: String, value: String) { values[key] = value }
        override fun getBoolean(key: String, default: Boolean) = values[key] as? Boolean ?: default
        override fun putBoolean(key: String, value: Boolean) { values[key] = value }
        override fun getInt(key: String, default: Int) = values[key] as? Int ?: default
        override fun putInt(key: String, value: Int) { values[key] = value }
        override fun getFloat(key: String, default: Float) = values[key] as? Float ?: default
        override fun putFloat(key: String, value: Float) { values[key] = value }
        override fun getDoubleOrNull(key: String) = values[key] as? Double
        override fun putDouble(key: String, value: Double) { values[key] = value }
        override fun remove(key: String) { values.remove(key) }
    }

    /** Renames a key: the everyday example. */
    private val rename = StoreMigration(1, "theme: from «theme» to «appearance.theme»") { s ->
        s.getStringOrNull("theme")?.let { s.putString("appearance.theme", it) }
        s.remove("theme")
    }
    private val upper = StoreMigration(2, "uppercase theme") { s ->
        s.getStringOrNull("appearance.theme")?.let { s.putString("appearance.theme", it.uppercase()) }
    }

    @Test
    fun whoUpdatesKeepsWhatTheyHadInTheNewShape() {
        store.putString("theme", "dark")

        // Even if they arrive out of order, they run by version.
        val done = StoreMigrator(store, listOf(upper, rename)).migrate()

        assertEquals(listOf(1, 2), done.map { it.version })
        assertEquals("DARK", store.getStringOrNull("appearance.theme"))
        assertNull(store.getStringOrNull("theme"))
        assertEquals(2, store.getInt(StoreMigrator.KEY, 0))
    }

    @Test
    fun eachOneRunsOnlyOnce() {
        store.putString("theme", "dark")
        StoreMigrator(store, listOf(rename)).migrate()
        store.putString("theme", "this belongs to nobody now")

        // Second launch, with one more migration: only the new one runs.
        val done = StoreMigrator(store, listOf(rename, upper)).migrate()

        assertEquals(listOf(2), done.map { it.version })
        assertEquals("DARK", store.getStringOrNull("appearance.theme"))
    }

    @Test
    fun aFreshInstallRunsThemOverNothingAndIsLeftUpToDate() {
        assertEquals(2, StoreMigrator(store, listOf(rename, upper)).migrate().size)
        assertNull(store.getStringOrNull("appearance.theme"), "with nothing stored, nothing is invented")
        assertTrue(StoreMigrator(store, listOf(rename, upper)).migrate().isEmpty())
    }

    @Test
    fun oneThatFailsStopsThereAndIsTriedAgainNextTime() {
        var broken = true
        val fragile = StoreMigration(2, "fails the first time") { s -> if (broken) error("no space") else s.putBoolean("ok", true) }
        val after = StoreMigration(3, "goes after") { s -> s.putBoolean("after", true) }

        assertEquals(listOf(1), StoreMigrator(store, listOf(rename, fragile, after)).migrate().map { it.version })
        assertEquals(1, store.getInt(StoreMigrator.KEY, 0), "it stays at the previous one: the one that failed is not skipped")
        assertEquals(false, store.getBoolean("after", false))

        broken = false
        assertEquals(listOf(2, 3), StoreMigrator(store, listOf(rename, fragile, after)).migrate().map { it.version })
        assertTrue(store.getBoolean("ok", false) && store.getBoolean("after", false))
    }

    @Test
    fun anOlderAppOverNewerDataLeavesItAlone() {
        store.putInt(StoreMigrator.KEY, 5)
        assertTrue(StoreMigrator(store, listOf(rename, upper)).migrate().isEmpty())
        assertEquals(5, store.getInt(StoreMigrator.KEY, 0))
    }

    @Test
    fun twoWithTheSameTurnAreRefused() {
        val clash = StoreMigration(1, "another with version 1") {}
        val error = assertFailsWith<IllegalArgumentException> { StoreMigrator(store, listOf(rename, clash)) }
        assertTrue("same version" in error.message.orEmpty())
        assertFailsWith<IllegalArgumentException> { StoreMigrator(store, listOf(StoreMigration(0, "no version") {})) }
    }
}
