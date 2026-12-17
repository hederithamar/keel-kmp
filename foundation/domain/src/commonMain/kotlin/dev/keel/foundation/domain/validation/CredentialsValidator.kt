package dev.keel.foundation.domain.validation

/** Validation rules shared between sign-in and sign-up. */
object CredentialsValidator {
    const val MIN_PASSWORD_LENGTH = 6

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun isValidPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH
}
