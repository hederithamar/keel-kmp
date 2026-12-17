package dev.keel.foundation.data

import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.remote.FirestoreUserProfileDataSource
import dev.keel.foundation.data.remote.ProfileAlreadyExistsException
import dev.keel.foundation.model.Address
import dev.keel.foundation.model.UserProfile
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestoreUserProfileDataSourceTest {

    private val requests = mutableListOf<HttpRequestData>()
    private val docs = "https://firestore.googleapis.com/v1/projects/keel-app/databases/(default)/documents"

    private fun dataSource(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        FirestoreUserProfileDataSource(
            FirestoreRest(
                HttpClient(MockEngine { request -> requests += request; handler(request) }) {
                    expectSuccess = true
                    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
                },
                AppConfig(firebaseApiKey = null, firebaseProjectId = "keel-app"),
                object : AccessTokenProvider { override suspend fun accessToken(): String? = null },
            ),
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun HttpRequestData.bodyText(): String = when (val content = body) {
        is TextContent -> content.text
        is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
        else -> ""
    }

    @Test
    fun getReadsTypedFirestoreFieldsWithTheUserToken() = runTest {
        val profile = dataSource {
            json(
                """{"name":"$docs/users/uid-1","fields":{
                    "name":{"stringValue":"Ana López"},"email":{"stringValue":"ana@gmail.com"},
                    "address":{"mapValue":{"fields":{"label":{"stringValue":"Casa"},"line":{"stringValue":"Reforma 123"}}}},
                    "tier":{"stringValue":"pro"},"createdAt":{"timestampValue":"2026-11-22T21:00:00Z"}}}""",
            )
        }.get("uid-1", token = "id-token")

        assertEquals("$docs/users/uid-1", requests.single().url.toString())
        assertEquals("Bearer id-token", requests.single().headers[HttpHeaders.Authorization])
        assertEquals(UserProfile("uid-1", "Ana López", "ana@gmail.com", Address("Casa", "Reforma 123"), tier = "pro"), profile)
    }

    @Test
    fun missingProfileIsNull() = runTest {
        assertNull(dataSource { json("""{"error":{"code":404,"status":"NOT_FOUND"}}""", HttpStatusCode.NotFound) }.get("uid-1", "t"))
    }

    @Test
    fun createCommitsOnlyIfItDoesNotExistWithServerTime() = runTest {
        dataSource { json("""{"writeResults":[{}]}""") }.create(UserProfile("uid-1", "Ana", "ana@gmail.com"), token = "id-token")

        val request = requests.single()
        assertEquals("$docs:commit", request.url.toString())
        assertEquals("Bearer id-token", request.headers[HttpHeaders.Authorization])
        val body = request.bodyText()
        assertTrue(body.contains(""""name":"projects/keel-app/databases/(default)/documents/users/uid-1""""), body)
        assertTrue(body.contains(""""currentDocument":{"exists":false}"""), body)
        assertTrue(body.contains(""""fieldPath":"createdAt","setToServerValue":"REQUEST_TIME""""), body)
        assertTrue(body.contains(""""email":{"stringValue":"ana@gmail.com"}"""), body)
    }

    @Test
    fun createOfAnExistingProfileFails() = runTest {
        assertFailsWith<ProfileAlreadyExistsException> {
            dataSource { json("""{"error":{"code":409,"status":"ALREADY_EXISTS"}}""", HttpStatusCode.Conflict) }
                .create(UserProfile("uid-1", "Ana", "ana@gmail.com"), "t")
        }
    }
}
