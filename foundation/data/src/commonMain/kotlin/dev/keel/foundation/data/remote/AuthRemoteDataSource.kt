package dev.keel.foundation.data.remote

import kotlinx.serialization.Serializable

/** Contract of the authentication backend: fake (development), Firebase Auth or a custom REST backend. */
internal interface AuthRemoteDataSource {
    suspend fun login(request: LoginRequest): AuthResponse
    suspend fun register(request: RegisterRequest): AuthResponse

    /** Exchanges a Google ID token for a session. Only Firebase supports it. */
    suspend fun signInWithGoogle(idToken: String): AuthResponse =
        throw UnsupportedOperationException("Google sign-in is not available on this backend")

    /**
     * Exchanges an Apple ID token (iPhone) for a session; [rawNonce] is the raw nonce it was requested with. If the
     * account has no name and Apple provided one ([name], only the first time), it stores it.
     */
    suspend fun signInWithApple(idToken: String, rawNonce: String, name: String?): AuthResponse =
        throw UnsupportedOperationException("Apple sign-in is not available on this backend")

    /** Builds the session from Firebase tokens already issued by someone else (the Apple page on Android and desktop). */
    suspend fun sessionFromTokens(idToken: String, refreshToken: String, expiresInSeconds: Long?, name: String?): AuthResponse =
        throw UnsupportedOperationException("External session is not available on this backend")

    /** Revokes the app's access to the Apple account with the authorization code (when deleting the account). */
    suspend fun revokeApple(authorizationCode: String, idToken: String): Unit =
        throw UnsupportedOperationException("Apple revocation is not available on this backend")

    /** Sends the email with the link to confirm the address of the account of [idToken]. Only Firebase supports it. */
    suspend fun sendEmailVerification(idToken: String): Unit =
        throw UnsupportedOperationException("Email verification is not available on this backend")

    /** Changes the name of the account of [idToken]. The fake backend stores nothing outside the device. */
    suspend fun updateName(idToken: String, name: String): Unit = Unit

    /** Exchanges a refresh token for a new token. Only called by sessions that expire ([AuthResponse.expiresInSeconds]). */
    suspend fun refresh(refreshToken: String): AuthResponse = throw SessionExpiredException()
}

@Serializable
internal data class LoginRequest(val email: String, val password: String)

@Serializable
internal data class RegisterRequest(val name: String, val email: String, val password: String)

/**
 * @property token access token (on Firebase, the ID token).
 * @property refreshToken to renew [token] when it expires; null if the backend does not use it.
 * @property expiresInSeconds validity of [token]; null if it does not expire.
 */
@Serializable
internal data class AuthResponse(
    val token: String,
    val user: UserDto,
    val refreshToken: String? = null,
    val expiresInSeconds: Long? = null,
)

@Serializable
internal data class UserDto(val id: String, val name: String, val email: String)

/** Errors the backend may return and the repository translates to AppError. */
internal class InvalidCredentialsException : Exception()
internal class EmailAlreadyInUseException : Exception()

/** The email already has an account with another method and the backend did not link it on its own. */
internal class AccountExistsWithDifferentMethodException : Exception()

/** The refresh token is no longer valid (expired, revoked or user disabled): the person has to sign in again. */
internal class SessionExpiredException : Exception()
