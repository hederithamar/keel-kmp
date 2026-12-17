package dev.keel.foundation.data

import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.data.local.SessionLocalDataSource
import dev.keel.foundation.data.remote.AuthRemoteDataSource
import dev.keel.foundation.data.remote.AuthResponse
import dev.keel.foundation.data.remote.LoginRequest
import dev.keel.foundation.data.remote.RegisterRequest
import dev.keel.foundation.data.remote.SessionExpiredException
import dev.keel.foundation.data.remote.UserDto
import dev.keel.foundation.data.repository.DefaultAuthRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AccessTokenTest {

    private var now = 0L
    private val secure = InMemorySecureStore()

    /** Backend that hands out one-hour tokens and counts the renewals. */
    private class ExpiringBackend : AuthRemoteDataSource {
        var refreshes = 0
        var refreshFails: Exception? = null
        override suspend fun login(request: LoginRequest) =
            AuthResponse("token-0", UserDto("1", "Ana", request.email), refreshToken = "refresh-0", expiresInSeconds = 3_600)
        override suspend fun register(request: RegisterRequest) = login(LoginRequest(request.email, request.password))
        override suspend fun refresh(refreshToken: String): AuthResponse {
            refreshFails?.let { throw it }
            refreshes++
            return AuthResponse("token-$refreshes", UserDto("1", "", ""), refreshToken = "refresh-$refreshes", expiresInSeconds = 3_600)
        }
    }

    private val backend = ExpiringBackend()
    private fun repository() = DefaultAuthRepository(backend, SessionLocalDataSource(secure, MapSettings()), nowMillis = { now })

    @Test
    fun validTokenIsReturnedWithoutRefreshing() = runTest {
        val repo = repository()
        repo.login("ana@keel.dev", "123456")
        now = 30 * 60_000L

        assertEquals("token-0", repo.accessToken())
        assertEquals(0, backend.refreshes)
    }

    @Test
    fun tokenAboutToExpireIsRefreshedAndSaved() = runTest {
        val repo = repository()
        repo.login("ana@keel.dev", "123456")
        now = 59 * 60_000L + 30_000L // 30 s left

        assertEquals("token-1", repo.accessToken())
        assertEquals("token-1", repository().accessToken()) // persisted: another instance does not renew again
        assertEquals(1, backend.refreshes)
    }

    @Test
    fun revokedSessionLogsOut() = runTest {
        val repo = repository()
        repo.login("ana@keel.dev", "123456")
        now = 2 * 3_600_000L
        backend.refreshFails = SessionExpiredException()

        assertNull(repo.accessToken())
        assertNull(repo.currentUser.value)
    }

    @Test
    fun withoutNetworkTheSessionIsKept() = runTest {
        val repo = repository()
        repo.login("ana@keel.dev", "123456")
        now = 2 * 3_600_000L
        backend.refreshFails = kotlinx.io.IOException("sin red")

        assertNull(repo.accessToken())
        assertEquals("Ana", repo.currentUser.value?.name)
    }
}
