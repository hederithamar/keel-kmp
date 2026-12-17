package dev.keel.feature.register.impl

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.model.User
import dev.keel.feature.register.impl.domain.RegisterForm
import dev.keel.feature.register.impl.domain.RegisterResult
import dev.keel.feature.register.impl.domain.RegisterUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RegisterUseCaseTest {

    private val repository = object : AuthRepository {
        override suspend fun login(email: String, password: String): Outcome<User> = error("unused")
        override suspend fun signInWithGoogle(idToken: String): Outcome<User> = error("unused")
        override suspend fun register(name: String, email: String, password: String): Outcome<User> =
            if (email == "demo@keel.dev") Outcome.Failure(AppError.EmailAlreadyInUse)
            else Outcome.Success(User("2", name, email))
        override suspend fun logout() = Unit
    }
    private val useCase = RegisterUseCase(repository)

    @Test
    fun mismatchedPasswordsAreRejected() = runTest {
        val result = useCase(RegisterForm("Ana", "ana@keel.dev", "123456", "654321"))
        assertIs<RegisterResult.InvalidInput>(result)
        assertTrue(result.errors.passwordsDontMatch)
    }

    @Test
    fun validFormRegistersUser() = runTest {
        val result = useCase(RegisterForm("Ana", "ana@keel.dev", "123456", "123456"))
        assertIs<RegisterResult.Success>(result)
        assertEquals("Ana", result.user.name)
    }

    @Test
    fun existingEmailReturnsError() = runTest {
        val result = useCase(RegisterForm("Demo", "demo@keel.dev", "123456", "123456"))
        assertEquals(RegisterResult.Failure(AppError.EmailAlreadyInUse), result)
    }
}
