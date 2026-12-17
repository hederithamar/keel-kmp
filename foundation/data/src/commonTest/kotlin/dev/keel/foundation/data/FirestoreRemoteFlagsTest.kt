package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.repository.FirestoreRemoteFlags
import dev.keel.foundation.domain.AccessTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** The feature flags the server decides come from `config/flags` and are stored on the phone. */
class FirestoreRemoteFlagsTest {
    private val settings = MapSettings()

    /** What Firestore answers; null, offline. */
    private var body: String? = """{"fields":{"theme.curtain":{"booleanValue":false},"orders.new":{"booleanValue":true}}}"""
    private var status = HttpStatusCode.OK
    private var asked = ""
    private var authorization: String? = "sin pedir"

    private fun flags(scope: TestScope) = FirestoreRemoteFlags(
        firestore = FirestoreRest(
            HttpClient(MockEngine { request ->
                asked = request.url.encodedPath
                authorization = request.headers[HttpHeaders.Authorization]
                respond(body ?: throw IllegalStateException("sin red"), status)
            }) { expectSuccess = true },
            AppConfig(firebaseApiKey = null, firebaseProjectId = "keel-app"),
            object : AccessTokenProvider { override suspend fun accessToken() = "token" },
        ),
        settings = settings,
        scope = scope.backgroundScope,
    )

    @Test
    fun readsTheDocumentAtStartWithoutASession() = runTest {
        val flags = flags(this)
        // Nobody called refresh(): it asks on its own, in the background.
        assertEquals(mapOf("theme.curtain" to false, "orders.new" to true), flags.values.first { it.isNotEmpty() })
        assertTrue(asked.endsWith("/documents/config/flags"))
        assertNull(authorization)
    }

    @Test
    fun withoutNetworkItKeepsTheLastItKnew() = runTest {
        flags(this).refresh()
        body = null
        val later = flags(this)
        assertEquals(false, later.values.value["theme.curtain"])
        later.refresh()
        assertEquals(mapOf("theme.curtain" to false, "orders.new" to true), later.values.value)
    }

    @Test
    fun withoutTheDocumentNobodyDecidesAnything() = runTest {
        val flags = flags(this)
        flags.refresh()
        body = "{}"
        status = HttpStatusCode.NotFound
        flags.refresh()
        assertTrue(flags.values.value.isEmpty())
        assertTrue(flags(this).values.value.isEmpty())
    }

    @Test
    fun whatIsNotTrueOrFalseIsIgnored() = runTest {
        body = """{"fields":{"a":{"stringValue":"true"},"b":{"integerValue":"1"},"c":{"booleanValue":true}}}"""
        val flags = flags(this)
        flags.refresh()
        assertEquals(mapOf("c" to true), flags.values.value)
    }
}
