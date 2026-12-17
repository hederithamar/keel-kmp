package dev.keel.foundation.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppCheckHeaderTest {
    private val seen = mutableMapOf<String, String?>()
    private val client = HttpClient(MockEngine { request ->
        seen[request.url.host] = request.headers["X-Firebase-AppCheck"]
        respondOk()
    }) { install(AppCheckHeader) }

    @AfterTest
    fun reset() = AppCheckTokens.install { null }

    @Test
    fun theTokenGoesToFirestoreAndTheLoginOnly() = runTest {
        AppCheckTokens.install { "token-1" }
        client.get("https://firestore.googleapis.com/v1/projects/p/databases/(default)/documents/users/u")
        client.get("https://identitytoolkit.googleapis.com/v1/accounts:lookup")
        client.get("https://keel-app.web.app/manifest.json")
        assertEquals("token-1", seen["firestore.googleapis.com"])
        assertEquals("token-1", seen["identitytoolkit.googleapis.com"])
        assertNull(seen["keel-app.web.app"])
    }

    @Test
    fun withoutATokenTheRequestStillGoes() = runTest {
        AppCheckTokens.install { throw IllegalStateException("no debug token") }
        client.get("https://firestore.googleapis.com/v1/x")
        assertTrue("firestore.googleapis.com" in seen)
        assertNull(seen["firestore.googleapis.com"])
    }
}
