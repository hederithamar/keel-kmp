package dev.keel.foundation.data

import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.data.local.SessionLocalDataSource
import dev.keel.foundation.data.remote.AuthRemoteDataSource
import dev.keel.foundation.data.remote.AuthResponse
import dev.keel.foundation.data.remote.LoginRequest
import dev.keel.foundation.data.remote.RegisterRequest
import dev.keel.foundation.data.remote.UserDto
import dev.keel.foundation.data.repository.DefaultAuthRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** "Confirm your email": it is read from the token and, once confirmed, from the new token. */
@OptIn(ExperimentalEncodingApi::class)
class EmailVerificationTest {
    private fun token(verified: Boolean) =
        "h." + Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode("""{"email_verified":$verified}""".encodeToByteArray()) + ".s"

    private class Backend(private val token: (Boolean) -> String) : AuthRemoteDataSource {
        var verified = false
        val sent = mutableListOf<String>()
        override suspend fun login(request: LoginRequest) =
            AuthResponse(token(verified), UserDto("1", "Ana", request.email), refreshToken = "r", expiresInSeconds = 3_600)
        override suspend fun register(request: RegisterRequest) = login(LoginRequest(request.email, request.password))
        override suspend fun refresh(refreshToken: String) = login(LoginRequest("ana@keel.dev", ""))
        override suspend fun sendEmailVerification(idToken: String) {
            sent += idToken
        }
    }

    private val backend = Backend(::token)
    private val repository = DefaultAuthRepository(backend, SessionLocalDataSource(InMemorySecureStore(), MapSettings()), nowMillis = { 0L })

    @Test
    fun afterOpeningTheLinkANewTokenSaysItIsConfirmed() = runTest {
        repository.register("Ana", "ana@keel.dev", "123456")
        assertEquals(false, repository.isEmailVerified())
        assertEquals(Outcome.Success(false), repository.refreshEmailVerified())

        backend.verified = true
        assertEquals(Outcome.Success(true), repository.refreshEmailVerified())
        assertEquals(true, repository.isEmailVerified())
    }

    @Test
    fun resendUsesTheSessionToken() = runTest {
        repository.register("Ana", "ana@keel.dev", "123456")
        assertEquals(Outcome.Success(Unit), repository.sendEmailVerification())
        assertEquals(listOf(token(false)), backend.sent)
    }

    @Test
    fun withoutSessionItDoesNotApply() {
        assertNull(repository.isEmailVerified())
    }
}
