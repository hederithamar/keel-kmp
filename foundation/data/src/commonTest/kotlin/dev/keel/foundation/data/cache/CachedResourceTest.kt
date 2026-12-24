package dev.keel.foundation.data.cache

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class CachedResourceTest {
    private var server = mutableMapOf("ana" to listOf("notice 1"), "beto" to listOf("notice from beto"))
    private var offline = false
    private var reads = 0

    private fun resource(settings: MapSettings = MapSettings(), showStale: Boolean = true) =
        CachedResource("notices", ListSerializer(String.serializer()), settings, 5.minutes, showStale) { key ->
            reads++
            if (offline) null else server[key]
        }

    @Test
    fun withinItsWindowItDoesNotReadAgain() = runTest {
        val r = resource().apply { use("ana") }
        r.refresh()
        r.refresh()
        r.refresh()
        assertEquals(1, reads)
        r.refresh(force = true)
        assertEquals(2, reads)
    }

    @Test
    fun theNextLaunchShowsTheSavedCopyFirst() = runTest {
        val settings = MapSettings()
        resource(settings).apply { use("ana") }.refresh()
        val next = resource(settings).apply { use("ana") }
        assertEquals(listOf("notice 1"), next.value.value)
        // Still fresh: it does not read.
        next.refresh()
        assertEquals(1, reads)
    }

    @Test
    fun anotherAccountNeverSeesTheFirstOnesData() = runTest {
        val settings = MapSettings()
        val r = resource(settings).apply { use("ana") }
        r.refresh()
        r.use("beto")
        assertNull(r.value.value)
        r.refresh()
        assertEquals(listOf("notice from beto"), r.value.value)
        r.use("ana")
        assertEquals(listOf("notice 1"), r.value.value)
    }

    @Test
    fun withoutNetworkItKeepsWhatItHadOrHidesItIfItMustNotBeOld() = runTest {
        val kept = resource().apply { use("ana") }
        kept.refresh()
        offline = true
        kept.refresh(force = true)
        assertEquals(listOf("notice 1"), kept.value.value)
        assertTrue(kept.offline.value)

        offline = false
        val live = resource(showStale = false).apply { use("ana") }
        live.refresh()
        live.invalidate()
        offline = true
        live.refresh()
        assertNull(live.value.value)
    }

    @Test
    fun closingTheSessionForgetsEverythingSaved() = runTest {
        val settings = MapSettings().apply { putString("other.thing", "stays") }
        resource(settings).apply { use("ana") }.refresh()
        CachedResource.forgetAll(settings)
        assertNull(resource(settings).apply { use("ana") }.value.value)
        assertEquals("stays", settings.getStringOrNull("other.thing"))
    }

    @Test
    fun whatThePersonWritesIsSeenAtOnce() = runTest {
        val r = resource().apply { use("ana") }
        r.refresh()
        r.update { it.orEmpty() + "mine" }
        assertEquals(listOf("notice 1", "mine"), r.value.value)
        assertFalse(r.offline.value)
        r.refresh()
        assertEquals(1, reads)
    }

    /** What should not stay on the phone (other people's names) is only in memory. */
    @Test
    fun inMemoryNothingIsLeftOnThePhone() = runTest {
        val phone = MapSettings()
        val caches = CachedResources(phone)
        val names = caches.inMemory("names", String.serializer(), 5.minutes) { "Luis" }
        names.use("ana")
        assertEquals("Luis", names.refresh())
        assertEquals(emptySet(), phone.keys)
        caches.create("notices", String.serializer(), 5.minutes) { "Hi" }.apply { use("ana") }.refresh()
        assertEquals(1, phone.keys.size)
    }
}
