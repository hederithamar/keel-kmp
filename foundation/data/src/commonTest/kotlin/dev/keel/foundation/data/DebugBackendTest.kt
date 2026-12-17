package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.data.local.StoredDebugBackend
import dev.keel.foundation.data.local.forThisStart
import dev.keel.foundation.data.local.forgetSessionIfBackendChanged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Profile › Debug › Demo backend: which backend a test build uses when it opens. */
class DebugBackendTest {
    private val store = InMemorySecureStore()
    private val settings = MapSettings()
    private val withServer = AppConfig(firebaseApiKey = "key", firebaseProjectId = "keel-app", layoutsBaseUrl = "https://h.test/", googleWebClientId = "web", appleSignIn = true)

    @Test
    fun aTestBuildThatChoseTheDemoStartsWithoutAnyKey() {
        StoredDebugBackend(store, withServer).useDemo(true)
        val config = withServer.forThisStart(store, debug = true)
        assertTrue(config.useFakeBackend)
        assertEquals(listOf(null, null, null, null), listOf(config.firebaseApiKey, config.firebaseProjectId, config.layoutsBaseUrl, config.googleWebClientId))
        assertFalse(config.appleSignIn)
    }

    @Test
    fun aStoreBuildNeverReadsTheChoice() {
        StoredDebugBackend(store, withServer).useDemo(true)
        assertEquals(withServer, withServer.forThisStart(store, debug = false))
    }

    @Test
    fun withoutAChoiceOrBackOnTheServerNothingChanges() {
        assertEquals(withServer, withServer.forThisStart(store, debug = true))
        val backend = StoredDebugBackend(store, withServer)
        backend.useDemo(true)
        backend.useDemo(false)
        assertEquals(withServer, withServer.forThisStart(store, debug = true))
    }

    @Test
    fun theMenuSaysWhatRunsNowAndWhatComesNext() {
        val backend = StoredDebugBackend(store, withServer)
        assertTrue(backend.hasServer)
        assertFalse(backend.demoNow || backend.demoNext)
        backend.useDemo(true)
        // What was chosen applies when reopening: now it stays on the server.
        assertTrue(backend.demoNext)
        assertFalse(backend.demoNow)
        // Once reopened, with the configuration without keys, it still knows that the build does ship a server.
        val reopened = StoredDebugBackend(store, withServer.forThisStart(store, debug = true))
        assertTrue(reopened.demoNow && reopened.demoNext)
    }

    @Test
    fun changingBackendForgetsTheSessionOfTheOtherOne() {
        // First start: there is nothing to compare with, nothing is touched.
        store.write("session", "from the server")
        forgetSessionIfBackendChanged(store, settings, demo = false)
        assertEquals("from the server", store.read("session"))
        // Same backend: neither.
        forgetSessionIfBackendChanged(store, settings, demo = false)
        assertEquals("from the server", store.read("session"))
        // Another backend: that session is no good here.
        forgetSessionIfBackendChanged(store, settings, demo = true)
        assertNull(store.read("session"))
        // And going back, the demo one is no good on the server either.
        store.write("session", "from the demo")
        forgetSessionIfBackendChanged(store, settings, demo = true)
        assertEquals("from the demo", store.read("session"))
        forgetSessionIfBackendChanged(store, settings, demo = false)
        assertNull(store.read("session"))
    }
}
