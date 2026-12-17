package dev.keel.foundation.data.remote

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.parameters
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Firebase Auth through its REST API (Identity Toolkit), with the app's same HttpClient.
 * It does not use the Firebase SDK, so it works the same on Android, iOS and desktop.
 *
 * - Sign-in: `accounts:signInWithPassword`.
 * - Sign-up: `accounts:signUp`, then `accounts:update` to store the name, and the email to confirm the address.
 * - Confirm the email: `accounts:sendOobCode` (`VERIFY_EMAIL`), in Spanish.
 * - Google: `accounts:signInWithIdp` with the Google ID token (sign-up and sign-in at once).
 * - Apple on iPhone: `accounts:signInWithIdp` with the Apple ID token and its nonce; the name (only the first time) with
 *   `accounts:update`. When deleting the account, `v2/accounts:revokeToken` with the authorization code.
 * - Apple on Android and desktop: the site's page has already signed in; `accounts:lookup` builds the session with its tokens.
 * - Renew: `securetoken.googleapis.com/v1/token` with the refresh token (the ID token lasts one hour).
 */
internal class FirebaseAuthRemoteDataSource(
    private val client: HttpClient,
    private val apiKey: String,
) : AuthRemoteDataSource {

    override suspend fun login(request: LoginRequest): AuthResponse {
        val response: FirebaseAuthResponse = call {
            client.post("$IDENTITY_TOOLKIT/accounts:signInWithPassword?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(PasswordRequest(request.email, request.password))
            }
        }.body()
        return response.toAuthResponse(name = response.displayName)
    }

    override suspend fun register(request: RegisterRequest): AuthResponse {
        val created: FirebaseAuthResponse = call {
            client.post("$IDENTITY_TOOLKIT/accounts:signUp?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(PasswordRequest(request.email, request.password))
            }
        }.body()
        call {
            client.post("$IDENTITY_TOOLKIT/accounts:update?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(UpdateProfileRequest(idToken = created.idToken, displayName = request.name))
            }
        }
        // The email to confirm the address. If it does not go out (e.g. too many attempts), it is requested from "Verify your email".
        attempt { sendEmailVerification(created.idToken) }
        return created.toAuthResponse(name = request.name)
    }

    override suspend fun sendEmailVerification(idToken: String) {
        call {
            client.post("$IDENTITY_TOOLKIT/accounts:sendOobCode?key=$apiKey") {
                contentType(ContentType.Application.Json)
                // The verification email goes out in the person's language.
                header("X-Firebase-Locale", AppLanguage.code)
                setBody(OobRequest(idToken = idToken))
            }
        }
    }

    override suspend fun signInWithGoogle(idToken: String): AuthResponse =
        signInWithIdp("id_token=$idToken&providerId=google.com")

    override suspend fun signInWithApple(idToken: String, rawNonce: String, name: String?): AuthResponse {
        val session = signInWithIdp("id_token=$idToken&nonce=$rawNonce&providerId=apple.com")
        return withAppleName(session, name)
    }

    override suspend fun sessionFromTokens(idToken: String, refreshToken: String, expiresInSeconds: Long?, name: String?): AuthResponse {
        val lookup: LookupResponse = call {
            client.post("$IDENTITY_TOOLKIT/accounts:lookup?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(LookupRequest(idToken))
            }
        }.body()
        val user = lookup.users.firstOrNull() ?: throw SessionExpiredException()
        val session = AuthResponse(
            token = idToken,
            user = UserDto(id = user.localId, name = displayName(user.displayName, user.email), email = user.email),
            refreshToken = refreshToken,
            expiresInSeconds = expiresInSeconds,
        )
        return if (user.displayName.isNullOrBlank()) withAppleName(session, name) else session
    }

    override suspend fun revokeApple(authorizationCode: String, idToken: String) {
        call {
            client.post("$IDENTITY_TOOLKIT_V2/accounts:revokeToken?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(RevokeRequest(idToken = idToken, token = authorizationCode))
            }
        }
    }

    override suspend fun updateName(idToken: String, name: String) {
        call {
            client.post("$IDENTITY_TOOLKIT/accounts:update?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(UpdateProfileRequest(idToken = idToken, displayName = name))
            }
        }
    }

    /** Apple gives the name only the first time: if the account has none yet, it is stored. If that fails, it continues without it. */
    private suspend fun withAppleName(session: AuthResponse, name: String?): AuthResponse {
        val clean = name?.let(::cleanName)?.takeIf { it.isNotEmpty() } ?: return session
        if (session.user.name.isNotBlank() && session.user.name != session.user.email.substringBefore("@")) return session
        attempt {
            call {
                client.post("$IDENTITY_TOOLKIT/accounts:update?key=$apiKey") {
                    contentType(ContentType.Application.Json)
                    setBody(UpdateProfileRequest(idToken = session.token, displayName = clean))
                }
            }
        }.getOrElse { return session }
        return session.copy(user = session.user.copy(name = clean))
    }

    private suspend fun signInWithIdp(postBody: String): AuthResponse {
        val response: FirebaseIdpResponse = call {
            client.post("$IDENTITY_TOOLKIT/accounts:signInWithIdp?key=$apiKey") {
                contentType(ContentType.Application.Json)
                setBody(IdpRequest(postBody = postBody))
            }
        }.body()
        // Email with a prior account that Firebase did not link on its own (e.g. an email that is not Gmail).
        if (response.needConfirmation || response.idToken == null || response.refreshToken == null) {
            throw AccountExistsWithDifferentMethodException()
        }
        return AuthResponse(
            token = response.idToken,
            user = UserDto(
                id = response.localId,
                name = displayName(response.displayName, response.email),
                email = response.email,
            ),
            refreshToken = response.refreshToken,
            expiresInSeconds = response.expiresIn?.toLongOrNull(),
        )
    }

    override suspend fun refresh(refreshToken: String): AuthResponse {
        val response: FirebaseRefreshResponse = call {
            client.submitForm(
                url = "$SECURE_TOKEN/token?key=$apiKey",
                formParameters = parameters {
                    append("grant_type", "refresh_token")
                    append("refresh_token", refreshToken)
                },
            )
        }.body()
        return AuthResponse(
            token = response.idToken,
            user = UserDto(id = response.userId, name = "", email = ""),
            refreshToken = response.refreshToken,
            expiresInSeconds = response.expiresIn.toLongOrNull(),
        )
    }

    /** Translates Firebase errors (`{"error":{"message":"EMAIL_EXISTS"}}`) into the contract's. */
    private suspend fun call(block: suspend () -> HttpResponse): HttpResponse = try {
        block()
    } catch (e: ClientRequestException) {
        val code = attempt { e.response.body<FirebaseErrorResponse>().error.message }.getOrDefault("")
            .substringBefore(" ") // e.g. "WEAK_PASSWORD : Password should be at least 6 characters"
        throw when (code) {
            "EMAIL_EXISTS" -> EmailAlreadyInUseException()
            "INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD", "EMAIL_NOT_FOUND", "INVALID_EMAIL", "USER_DISABLED" ->
                InvalidCredentialsException()
            "TOKEN_EXPIRED", "INVALID_REFRESH_TOKEN", "USER_NOT_FOUND", "INVALID_ID_TOKEN" -> SessionExpiredException()
            else -> e
        }
    }

    /** The account name or, without it, whatever comes before the @ (Apple may not give an email: then "Tú"). */
    private fun displayName(name: String?, email: String) =
        name?.let(::cleanName)?.takeIf { it.isNotBlank() } ?: email.substringBefore("@").ifBlank { Texts.Common.you }

    private fun FirebaseAuthResponse.toAuthResponse(name: String?) = AuthResponse(
        token = idToken,
        user = UserDto(id = localId, name = name?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"), email = email),
        refreshToken = refreshToken,
        expiresInSeconds = expiresIn.toLongOrNull(),
    )

    // EncodeDefault: kotlinx.serialization omits default values and Firebase needs to receive them.
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    private data class PasswordRequest(
        val email: String,
        val password: String,
        @EncodeDefault val returnSecureToken: Boolean = true,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    private data class UpdateProfileRequest(
        val idToken: String,
        val displayName: String,
        @EncodeDefault val returnSecureToken: Boolean = false,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    private data class OobRequest(
        val idToken: String,
        @EncodeDefault val requestType: String = "VERIFY_EMAIL",
    )

    @Serializable
    private data class FirebaseAuthResponse(
        val localId: String,
        val email: String,
        val displayName: String? = null,
        val idToken: String,
        val refreshToken: String,
        val expiresIn: String,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    private data class IdpRequest(
        val postBody: String,
        @EncodeDefault val requestUri: String = "http://localhost",
        @EncodeDefault val returnSecureToken: Boolean = true,
        @EncodeDefault val returnIdpCredential: Boolean = true,
    )

    @Serializable
    private data class FirebaseIdpResponse(
        val localId: String = "",
        val email: String = "",
        val displayName: String? = null,
        val idToken: String? = null,
        val refreshToken: String? = null,
        val expiresIn: String? = null,
        val needConfirmation: Boolean = false,
    )

    @Serializable
    private data class LookupRequest(val idToken: String)

    @Serializable
    private data class LookupResponse(val users: List<LookupUser> = emptyList())

    @Serializable
    private data class LookupUser(val localId: String, val email: String = "", val displayName: String? = null)

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    private data class RevokeRequest(
        val idToken: String,
        val token: String,
        @EncodeDefault val providerId: String = "apple.com",
        @EncodeDefault val tokenType: String = "CODE",
    )

    @Serializable
    private data class FirebaseRefreshResponse(
        @SerialName("id_token") val idToken: String,
        @SerialName("refresh_token") val refreshToken: String,
        @SerialName("expires_in") val expiresIn: String,
        @SerialName("user_id") val userId: String,
    )

    @Serializable
    private data class FirebaseErrorResponse(val error: FirebaseError)

    @Serializable
    private data class FirebaseError(val message: String = "")

    private companion object {
        const val IDENTITY_TOOLKIT = "https://identitytoolkit.googleapis.com/v1"
        const val IDENTITY_TOOLKIT_V2 = "https://identitytoolkit.googleapis.com/v2"
        const val SECURE_TOKEN = "https://securetoken.googleapis.com/v1"
    }
}

/**
 * Apple sends the name as a form and the Apple page on Android and desktop sometimes stored it with "+" instead
 * of spaces ("Ana+Luisa"). A name has no "+": it is read as a space.
 */
internal fun cleanName(name: String): String = name.replace('+', ' ').replace(Regex("\\s+"), " ").trim()
