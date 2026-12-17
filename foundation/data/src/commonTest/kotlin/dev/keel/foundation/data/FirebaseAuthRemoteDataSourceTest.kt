package dev.keel.foundation.data

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.remote.AccountExistsWithDifferentMethodException
import dev.keel.foundation.data.remote.EmailAlreadyInUseException
import dev.keel.foundation.data.remote.FirebaseAuthRemoteDataSource
import dev.keel.foundation.data.remote.InvalidCredentialsException
import dev.keel.foundation.data.remote.LoginRequest
import dev.keel.foundation.data.remote.RegisterRequest
import dev.keel.foundation.data.remote.SessionExpiredException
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
import kotlin.test.assertTrue

class FirebaseAuthRemoteDataSourceTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        FirebaseAuthRemoteDataSource(
            HttpClient(MockEngine { request -> requests += request; handler(request) }) {
                expectSuccess = true
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            },
            apiKey = "KEY",
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun HttpRequestData.bodyText(): String = when (val content = body) {
        is TextContent -> content.text
        is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
        else -> ""
    }

    private val signIn = """{"localId":"uid-1","email":"ana@keel.dev","displayName":"Ana López",
        "idToken":"id-1","refreshToken":"rt-1","expiresIn":"3600"}"""

    @Test
    fun loginMapsTheFirebaseResponse() = runTest {
        val response = dataSource { json(signIn) }.login(LoginRequest("ana@keel.dev", "123456"))

        assertEquals("https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=KEY", requests.single().url.toString())
        assertTrue(requests.single().bodyText().contains(""""returnSecureToken":true"""))
        assertEquals("uid-1", response.user.id)
        assertEquals("Ana López", response.user.name)
        assertEquals("id-1", response.token)
        assertEquals("rt-1", response.refreshToken)
        assertEquals(3_600, response.expiresInSeconds)
    }

    @Test
    fun registerCreatesTheAccountSavesTheNameAndSendsTheConfirmation() = runTest {
        val response = dataSource { request ->
            val path = request.url.encodedPath
            if (path.endsWith("accounts:update") || path.endsWith("accounts:sendOobCode")) json("{}") else json(signIn.replace(""""displayName":"Ana López",""", ""))
        }.register(RegisterRequest("Ana", "ana@keel.dev", "123456"))

        assertEquals(listOf("/v1/accounts:signUp", "/v1/accounts:update", "/v1/accounts:sendOobCode"), requests.map { it.url.encodedPath })
        assertTrue(requests[1].bodyText().contains(""""displayName":"Ana""""))
        assertTrue(requests[2].bodyText().contains(""""requestType":"VERIFY_EMAIL""""))
        assertEquals(AppLanguage.code, requests[2].headers["X-Firebase-Locale"])
        assertEquals("Ana", response.user.name)
    }

    @Test
    fun aConfirmationThatFailsDoesNotBreakTheRegistration() = runTest {
        val response = dataSource { request ->
            if (request.url.encodedPath.endsWith("accounts:sendOobCode")) json("""{"error":{"message":"TOO_MANY_ATTEMPTS_TRY_LATER"}}""", HttpStatusCode.BadRequest)
            else json(signIn)
        }.register(RegisterRequest("Ana", "ana@keel.dev", "123456"))
        assertEquals("uid-1", response.user.id)
    }

    @Test
    fun firebaseErrorsBecomeContractErrors() = runTest {
        fun error(code: String) = """{"error":{"code":400,"message":"$code"}}"""
        assertFailsWith<InvalidCredentialsException> {
            dataSource { json(error("INVALID_LOGIN_CREDENTIALS"), HttpStatusCode.BadRequest) }.login(LoginRequest("a@b.c", "x"))
        }
        assertFailsWith<EmailAlreadyInUseException> {
            dataSource { json(error("EMAIL_EXISTS"), HttpStatusCode.BadRequest) }.register(RegisterRequest("A", "a@b.c", "123456"))
        }
        assertFailsWith<SessionExpiredException> {
            dataSource { json(error("TOKEN_EXPIRED"), HttpStatusCode.BadRequest) }.refresh("rt")
        }
    }

    @Test
    fun refreshSendsAFormAndReadsSnakeCase() = runTest {
        val response = dataSource {
            json("""{"id_token":"id-2","refresh_token":"rt-2","expires_in":"3600","user_id":"uid-1","token_type":"Bearer"}""")
        }.refresh("rt-1")

        val request = requests.single()
        assertEquals("https://securetoken.googleapis.com/v1/token?key=KEY", request.url.toString())
        assertEquals("application/x-www-form-urlencoded", request.body.contentType?.withoutParameters().toString())
        assertEquals("grant_type=refresh_token&refresh_token=rt-1", request.bodyText())
        assertEquals("id-2", response.token)
        assertEquals("rt-2", response.refreshToken)
    }

    @Test
    fun googleSignInExchangesTheIdTokenWithSignInWithIdp() = runTest {
        val response = dataSource {
            json("""{"providerId":"google.com","localId":"uid-g","email":"ana@gmail.com","displayName":"Ana",
                "idToken":"id-g","refreshToken":"rt-g","expiresIn":"3600","isNewUser":true}""")
        }.signInWithGoogle("google-id-token")

        val request = requests.single()
        assertEquals("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=KEY", request.url.toString())
        val body = request.bodyText()
        assertTrue(body.contains(""""postBody":"id_token=google-id-token&providerId=google.com""""), body)
        assertTrue(body.contains(""""requestUri":"http://localhost""""), body)
        assertTrue(body.contains(""""returnSecureToken":true"""), body)
        assertEquals("uid-g", response.user.id)
        assertEquals("Ana", response.user.name)
        assertEquals("rt-g", response.refreshToken)
    }

    @Test
    fun googleSignInForAnEmailThatFirebaseDidNotLinkFails() = runTest {
        assertFailsWith<AccountExistsWithDifferentMethodException> {
            dataSource { json("""{"localId":"uid-1","email":"ana@empresa.com","needConfirmation":true}""") }
                .signInWithGoogle("google-id-token")
        }
    }

    // --- Apple ---

    private val appleSignIn = """{"localId":"uid-a","email":"x@privaterelay.appleid.com",
        "idToken":"id-a","refreshToken":"rt-a","expiresIn":"3600"}"""

    @Test
    fun appleSendsTheTokenWithItsNonceAndSavesTheNameTheFirstTime() = runTest {
        val response = dataSource { request ->
            if (request.url.encodedPath.endsWith("accounts:update")) json("{}") else json(appleSignIn)
        }.signInWithApple("apple-jwt", "raw-nonce", "Ana López")

        assertEquals(listOf("/v1/accounts:signInWithIdp", "/v1/accounts:update"), requests.map { it.url.encodedPath })
        assertTrue(requests[0].bodyText().contains("id_token=apple-jwt&nonce=raw-nonce&providerId=apple.com"))
        assertTrue(requests[1].bodyText().contains(""""displayName":"Ana López""""))
        assertEquals("Ana López", response.user.name)
        assertEquals("rt-a", response.refreshToken)
    }

    @Test
    fun appleKeepsTheNameTheAccountAlreadyHas() = runTest {
        val response = dataSource {
            json(appleSignIn.replace(""""idToken"""", """"displayName":"Ana","idToken""""))
        }.signInWithApple("apple-jwt", "raw-nonce", "Otro Nombre")

        assertEquals(listOf("/v1/accounts:signInWithIdp"), requests.map { it.url.encodedPath })
        assertEquals("Ana", response.user.name)
    }

    @Test
    fun appleWithoutEmailOrNameStillSignsIn() = runTest {
        val response = dataSource {
            json("""{"localId":"uid-a","idToken":"id-a","refreshToken":"rt-a","expiresIn":"3600"}""")
        }.signInWithApple("apple-jwt", "raw-nonce", null)

        assertEquals("uid-a", response.user.id)
        assertEquals(Texts.Common.you, response.user.name)
    }

    @Test
    fun theSessionFromTheSiteIsCompletedWithLookup() = runTest {
        val response = dataSource {
            json("""{"users":[{"localId":"uid-a","email":"ana@icloud.com","displayName":"Ana"}]}""")
        }.sessionFromTokens("id-a", "rt-a", 3600, "Ana")

        assertEquals("/v1/accounts:lookup", requests.single().url.encodedPath)
        assertTrue(requests.single().bodyText().contains(""""idToken":"id-a""""))
        assertEquals("uid-a", response.user.id)
        assertEquals("ana@icloud.com", response.user.email)
        assertEquals("id-a", response.token)
        assertEquals("rt-a", response.refreshToken)
    }

    @Test
    fun revokeAppleSendsTheAuthorizationCode() = runTest {
        dataSource { json("{}") }.revokeApple("code-1", "id-a")

        assertEquals("https://identitytoolkit.googleapis.com/v2/accounts:revokeToken?key=KEY", requests.single().url.toString())
        val body = requests.single().bodyText()
        assertTrue(body.contains(""""providerId":"apple.com"""") && body.contains(""""tokenType":"CODE"""") && body.contains(""""token":"code-1""""))
    }
}
