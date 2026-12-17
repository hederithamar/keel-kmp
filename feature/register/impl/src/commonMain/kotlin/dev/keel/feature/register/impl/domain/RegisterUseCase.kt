package dev.keel.feature.register.impl.domain

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.validation.CredentialsValidator
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.model.User
import dev.zacsweers.metro.Inject

@Inject
class RegisterUseCase(private val authRepository: AuthRepository) {

    suspend operator fun invoke(form: RegisterForm): RegisterResult {
        val errors = RegisterFieldErrors(
            nameEmpty = form.name.isBlank(),
            emailInvalid = !CredentialsValidator.isValidEmail(form.email),
            passwordTooShort = !CredentialsValidator.isValidPassword(form.password),
            passwordsDontMatch = form.password != form.confirmPassword,
        )
        if (errors.hasAny) return RegisterResult.InvalidInput(errors)

        return authRepository.register(form.name, form.email, form.password).toResult()
    }

    /** With Google there is no form: the first time it creates the account with its Google name and email. */
    suspend fun withGoogle(idToken: String): RegisterResult = authRepository.signInWithGoogle(idToken).toResult()

    /** With Apple, the same as with Google: creates the account the first time, or signs in if it already exists. */
    suspend fun withApple(credential: AppleCredential): RegisterResult = authRepository.signInWithApple(credential).toResult()

    private fun Outcome<User>.toResult(): RegisterResult = when (this) {
        is Outcome.Success -> RegisterResult.Success(value)
        is Outcome.Failure -> RegisterResult.Failure(error)
    }
}

data class RegisterForm(
    val name: String,
    val email: String,
    val password: String,
    val confirmPassword: String,
)

data class RegisterFieldErrors(
    val nameEmpty: Boolean = false,
    val emailInvalid: Boolean = false,
    val passwordTooShort: Boolean = false,
    val passwordsDontMatch: Boolean = false,
) {
    val hasAny get() = nameEmpty || emailInvalid || passwordTooShort || passwordsDontMatch
}

sealed interface RegisterResult {
    data class Success(val user: User) : RegisterResult
    data class InvalidInput(val errors: RegisterFieldErrors) : RegisterResult
    data class Failure(val error: AppError) : RegisterResult
}
