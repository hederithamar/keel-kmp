package dev.keel.feature.login.impl.domain

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.validation.CredentialsValidator
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.model.User
import dev.zacsweers.metro.Inject

@Inject
class LoginUseCase(private val authRepository: AuthRepository) {

    suspend operator fun invoke(email: String, password: String): LoginResult {
        val emailInvalid = !CredentialsValidator.isValidEmail(email)
        val passwordEmpty = password.isBlank()
        if (emailInvalid || passwordEmpty) {
            return LoginResult.InvalidInput(emailInvalid = emailInvalid, passwordEmpty = passwordEmpty)
        }
        return authRepository.login(email, password).toResult()
    }

    /** With the Google ID token: creates the account the first time, or signs in if it already exists. */
    suspend fun withGoogle(idToken: String): LoginResult = authRepository.signInWithGoogle(idToken).toResult()

    /** With Apple, the same as with Google: creates the account the first time, or signs in if it already exists. */
    suspend fun withApple(credential: AppleCredential): LoginResult = authRepository.signInWithApple(credential).toResult()

    private fun Outcome<User>.toResult(): LoginResult = when (this) {
        is Outcome.Success -> LoginResult.Success(value)
        is Outcome.Failure -> LoginResult.Failure(error)
    }
}

sealed interface LoginResult {
    data class Success(val user: User) : LoginResult
    data class InvalidInput(val emailInvalid: Boolean, val passwordEmpty: Boolean) : LoginResult
    data class Failure(val error: AppError) : LoginResult
}
