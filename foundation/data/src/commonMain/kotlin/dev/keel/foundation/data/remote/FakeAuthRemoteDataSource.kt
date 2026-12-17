package dev.keel.foundation.data.remote

import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * In-memory backend to develop without a server.
 * Test user: demo@keel.dev / 123456
 */
internal class FakeAuthRemoteDataSource : AuthRemoteDataSource {

    private data class Account(val user: UserDto, val password: String)

    private val accounts = mutableMapOf(
        "demo@keel.dev" to Account(UserDto("1", "Demo", "demo@keel.dev"), "123456"),
    )

    override suspend fun login(request: LoginRequest): AuthResponse {
        delay(NETWORK_DELAY_MS)
        val account = accounts[request.email.lowercase()]
        if (account == null || account.password != request.password) throw InvalidCredentialsException()
        return AuthResponse(token = newToken(), user = account.user)
    }

    override suspend fun register(request: RegisterRequest): AuthResponse {
        delay(NETWORK_DELAY_MS)
        val email = request.email.lowercase()
        if (email in accounts) throw EmailAlreadyInUseException()
        val user = UserDto(id = (accounts.size + 1).toString(), name = request.name, email = email)
        accounts[email] = Account(user, request.password)
        return AuthResponse(token = newToken(), user = user)
    }

    private fun newToken() = "fake-" + Random.nextLong().toULong().toString(16)

    private companion object {
        const val NETWORK_DELAY_MS = 600L
    }
}
