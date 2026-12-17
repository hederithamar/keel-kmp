package dev.keel.foundation.data.firestore

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.PermissionSignals
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class FirestoreRestTest {
    private val requests = mutableListOf<HttpRequestData>()
    private var status = HttpStatusCode.OK
    private val docs = "https://firestore.googleapis.com/v1/projects/keel-app/databases/(default)/documents"

    private fun rest(projectId: String? = "keel-app", expectSuccess: Boolean = true) = FirestoreRest(
        HttpClient(MockEngine { request -> requests += request; respond("{}", status) }) { this.expectSuccess = expectSuccess },
        AppConfig(firebaseApiKey = null, firebaseProjectId = projectId),
        object : AccessTokenProvider { override suspend fun accessToken() = "token" },
    )

    @Test
    fun withoutAProjectThereIsNoServer() {
        val rest = rest(projectId = null)
        assertNull(rest.base)
        assertNull(rest.names)
        assertTrue(!rest.available)
    }

    @Test
    fun eachCallGoesToItsAddressWithTheSession() = runTest {
        val rest = rest()
        assertEquals("projects/keel-app/databases/(default)/documents/", rest.names)
        rest.get("users/ana?pageSize=10", "t1")
        rest.get("branches/c1", null)
        rest.runQuery(buildJsonObject { put("q", 1) }, "t1", parent = "users/ana")
        rest.commit(listOf(buildJsonObject { put("delete", "x") }), "t1")
        rest.patch("users/ana?updateMask.fieldPaths=name", buildJsonObject { put("fields", "f") }, "t1")
        rest.delete("invites/ABC", "t1")

        assertEquals(
            listOf(
                HttpMethod.Get to "$docs/users/ana?pageSize=10",
                HttpMethod.Get to "$docs/branches/c1",
                HttpMethod.Post to "$docs/users/ana:runQuery",
                HttpMethod.Post to "$docs:commit",
                HttpMethod.Patch to "$docs/users/ana?updateMask.fieldPaths=name",
                HttpMethod.Delete to "$docs/invites/ABC",
            ),
            requests.map { it.method to it.url.toString() },
        )
        assertEquals("Bearer t1", requests[0].headers[HttpHeaders.Authorization])
        assertNull(requests[1].headers[HttpHeaders.Authorization])
        assertEquals("""{"writes":[{"delete":"x"}]}""", (requests[3].body as TextContent).text)
        assertEquals("application/json", requests[3].body.contentType.toString())
    }

    @Test
    fun onlyARejectedWriteSignalsNoPermission() = runTest {
        status = HttpStatusCode.Forbidden
        val rest = rest()
        suspend fun signalled(block: suspend () -> Unit): Boolean {
            var got = false
            val job = launch(start = CoroutineStart.UNDISPATCHED) { PermissionSignals.events.first(); got = true }
            block()
            withTimeoutOrNull(50) { job.join() }
            job.cancel()
            return got
        }
        // Reading a 403 is an answer ("you are not an admin"): it does not signal.
        assertTrue(!signalled { assertFailsWith<ClientRequestException> { rest.get("admins/ana", "t") } })
        assertTrue(!signalled { assertFailsWith<ClientRequestException> { rest.runQuery(buildJsonObject {}, "t") } })
        // Writing does, and the error still reaches the caller.
        assertTrue(signalled { assertFailsWith<ClientRequestException> { rest.commit(emptyList(), "t") } })
        assertTrue(signalled { assertFailsWith<ClientRequestException> { rest.delete("invites/A", "t") } })
        // Syncing the person's own data (progress, saved items) asks not to signal.
        assertTrue(!signalled { assertFailsWith<ClientRequestException> { rest.commit(emptyList(), "t", signalDenied = false) } })
        // A client that does not throw (without expectSuccess) signals too.
        val quiet = rest(expectSuccess = false)
        assertTrue(signalled { assertEquals(HttpStatusCode.Forbidden, quiet.commit(emptyList(), "t").status) })
    }
}
