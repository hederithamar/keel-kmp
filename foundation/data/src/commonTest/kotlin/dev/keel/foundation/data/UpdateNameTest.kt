package dev.keel.foundation.data

import dev.keel.foundation.common.AppError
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
import kotlin.test.Test
import kotlin.test.assertEquals

/** Changing the name in Profile: the account and the stored session change together; if it fails, nothing changes. */
class UpdateNameTest {
    private class Backend : AuthRemoteDataSource {
        val names = mutableListOf<Pair<String, String>>()
        var offline = false
        override suspend fun login(request: LoginRequest) = AuthResponse("token-1", UserDto("1", "Ana", request.email))
        override suspend fun register(request: RegisterRequest) = login(LoginRequest(request.email, request.password))
        override suspend fun updateName(idToken: String, name: String) {
            if (offline) throw kotlinx.io.IOException("sin red")
            names += idToken to name
        }
    }

    private val backend = Backend()
    private val local = SessionLocalDataSource(InMemorySecureStore(), MapSettings())
    private val repository = DefaultAuthRepository(backend, local, nowMillis = { 0L })

    @Test
    fun theAccountAndTheSavedSessionGetTheNewName() = runTest {
        repository.login("ana@keel.dev", "123456")

        assertEquals(Outcome.Success(Unit), repository.updateName("  Ana López  "))

        assertEquals(listOf("token-1" to "Ana López"), backend.names)
        assertEquals("Ana López", repository.currentUser.value?.name)
        assertEquals("Ana López", local.read()?.user?.name)
    }

    @Test
    fun withoutNetworkNothingChanges() = runTest {
        repository.login("ana@keel.dev", "123456")
        backend.offline = true

        assertEquals(Outcome.Failure(AppError.Network), repository.updateName("Ana López"))

        assertEquals("Ana", repository.currentUser.value?.name)
        assertEquals("Ana", local.read()?.user?.name)
    }
}
