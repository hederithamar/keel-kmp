package dev.keel.foundation.data.repository

import dev.keel.foundation.data.remote.UserDto
import dev.keel.foundation.data.remote.IdTokenClaims
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.local.SessionLocalDataSource
import dev.keel.foundation.data.remote.AccountExistsWithDifferentMethodException
import dev.keel.foundation.data.remote.AuthRemoteDataSource
import dev.keel.foundation.data.remote.AuthResponse
import dev.keel.foundation.data.remote.EmailAlreadyInUseException
import dev.keel.foundation.data.remote.InvalidCredentialsException
import dev.keel.foundation.data.remote.LoginRequest
import dev.keel.foundation.data.remote.RegisterRequest
import dev.keel.foundation.data.remote.SessionExpiredException
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.model.Session
import dev.keel.foundation.model.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Implements authentication and exposes the session as the single source of truth.
 * One instance fulfils the three contracts: sign-in/sign-up write, home/profile read,
 * and calls to private APIs ask for the token ([accessToken]), which renews itself.
 *
 * The class is public so the graph can see it, but its constructor and its
 * dependencies (remote and local sources) are internal to the module. It is built in DataBindings.
 */
class DefaultAuthRepository internal constructor(
    private val remote: AuthRemoteDataSource,
    private val local: SessionLocalDataSource,
    private val nowMillis: () -> Long = ::systemNowMillis,
    /** To delete the rest of the user's data stored on the device (e.g. their profile). */
    private val onLogout: () -> Unit = {},
) : AuthRepository, SessionRepository, AccessTokenProvider {

    private val _currentUser = MutableStateFlow(local.read()?.user)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val refreshMutex = Mutex()

    override suspend fun login(email: String, password: String): Outcome<User> =
        authenticate { remote.login(LoginRequest(email.trim(), password)) }

    override suspend fun register(name: String, email: String, password: String): Outcome<User> =
        authenticate { remote.register(RegisterRequest(name.trim(), email.trim(), password)) }

    override suspend fun signInWithGoogle(idToken: String): Outcome<User> =
        authenticate { remote.signInWithGoogle(idToken) }

    override suspend fun reauthenticate(password: String): Outcome<Unit> {
        val email = local.read()?.user?.email ?: return Outcome.Failure(AppError.Unknown())
        return confirm { remote.login(LoginRequest(email, password)) }
    }

    override suspend fun reauthenticateWithGoogle(idToken: String): Outcome<Unit> =
        confirm { remote.signInWithGoogle(idToken) }

    override suspend fun signInWithApple(credential: AppleCredential): Outcome<User> =
        authenticate { appleSession(credential) }

    override suspend fun reauthenticateWithApple(credential: AppleCredential): Outcome<Unit> {
        val result = confirm { appleSession(credential) }
        val code = (credential as? AppleCredential.AppleToken)?.authorizationCode
        val token = local.read()?.token
        if (result is Outcome.Success && code != null && token != null) {
            // If it cannot be revoked (e.g. offline), the account is deleted anyway: Apple removes it on its own once it no longer exists.
            try {
                remote.revokeApple(code, token)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        return result
    }

    private suspend fun appleSession(credential: AppleCredential): AuthResponse = when (credential) {
        is AppleCredential.AppleToken -> remote.signInWithApple(credential.idToken, credential.rawNonce, credential.name)
        is AppleCredential.FirebaseSession ->
            remote.sessionFromTokens(credential.idToken, credential.refreshToken, credential.expiresInSeconds, credential.name)
    }

    /** Signs in again without changing person: if the response belongs to another account, the session stays as it was. */
    private suspend fun confirm(call: suspend () -> AuthResponse): Outcome<Unit> {
        val session = local.read() ?: return Outcome.Failure(AppError.Unknown())
        return when (val result = attempt(call)) {
            is Outcome.Failure -> result
            is Outcome.Success -> {
                val response = result.value
                if (response.user.id != session.user.id) return Outcome.Failure(AppError.WrongAccount)
                local.write(session.copy(token = response.token, refreshToken = response.refreshToken ?: session.refreshToken, expiresAtEpochMillis = response.expiresAtMillis()))
                Outcome.Success(Unit)
            }
        }
    }

    /** Apple already confirmed the email (or the person did not share it): those accounts never go through "Verify your email". */
    override fun isEmailVerified(): Boolean? =
        local.read()?.token?.let(IdTokenClaims::parse)?.let { if (it.signInProvider == "apple.com") true else it.emailVerified }

    override suspend fun refreshEmailVerified(): Outcome<Boolean> {
        val session = local.read() ?: return Outcome.Failure(AppError.Unknown())
        val refreshToken = session.refreshToken ?: return Outcome.Success(isEmailVerified() != false)
        return when (val result = refreshMutex.withLock { attempt { remote.refresh(refreshToken) } }) {
            is Outcome.Failure -> result
            is Outcome.Success -> {
                val renewed = result.value
                local.write(session.copy(token = renewed.token, refreshToken = renewed.refreshToken ?: refreshToken, expiresAtEpochMillis = renewed.expiresAtMillis()))
                Outcome.Success(IdTokenClaims.parse(renewed.token)?.emailVerified != false)
            }
        }
    }

    override suspend fun sendEmailVerification(): Outcome<Unit> {
        val token = accessToken() ?: return Outcome.Failure(AppError.Network)
        return when (val result = attempt { remote.sendEmailVerification(token); AuthResponse(token, UserDto("", "", "")) }) {
            is Outcome.Failure -> result
            is Outcome.Success -> Outcome.Success(Unit)
        }
    }

    override suspend fun updateName(name: String): Outcome<Unit> {
        val clean = name.trim()
        val token = accessToken() ?: return Outcome.Failure(AppError.Network)
        return when (val result = attempt { remote.updateName(token, clean); AuthResponse(token, UserDto("", "", "")) }) {
            is Outcome.Failure -> result
            is Outcome.Success -> {
                local.read()?.let { session ->
                    val user = session.user.copy(name = clean)
                    local.write(session.copy(user = user))
                    _currentUser.value = user
                }
                Outcome.Success(Unit)
            }
        }
    }

    override suspend fun logout() {
        local.clear()
        onLogout()
        _currentUser.value = null
    }

    /**
     * The current token; if it expires in under a minute it renews it with the refresh token.
     * If the backend says the session is no longer valid, it closes it (the app returns to sign-in) and returns null.
     * Offline it returns null and leaves the session as it is.
     */
    override suspend fun accessToken(): String? = refreshMutex.withLock {
        val session = local.read() ?: return null
        val expiresAt = session.expiresAtEpochMillis ?: return session.token
        if (nowMillis() < expiresAt - REFRESH_MARGIN_MS) return session.token
        val refreshToken = session.refreshToken ?: return session.token
        try {
            val renewed = remote.refresh(refreshToken)
            val updated = session.copy(
                token = renewed.token,
                refreshToken = renewed.refreshToken ?: refreshToken,
                expiresAtEpochMillis = renewed.expiresAtMillis(),
            )
            local.write(updated)
            updated.token
        } catch (e: CancellationException) {
            throw e
        } catch (e: SessionExpiredException) {
            logout()
            null
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun authenticate(call: suspend () -> AuthResponse): Outcome<User> = when (val result = attempt(call)) {
        is Outcome.Failure -> result
        is Outcome.Success -> {
            val response = result.value
            val user = User(response.user.id, response.user.name, response.user.email)
            local.write(Session(user, response.token, response.refreshToken, response.expiresAtMillis()))
            _currentUser.value = user
            Outcome.Success(user)
        }
    }

    /** The call to the authentication backend, with its errors translated. */
    private suspend fun attempt(call: suspend () -> AuthResponse): Outcome<AuthResponse> = try {
        Outcome.Success(call())
    } catch (e: CancellationException) {
        throw e
    } catch (e: InvalidCredentialsException) {
        Outcome.Failure(AppError.InvalidCredentials)
    } catch (e: EmailAlreadyInUseException) {
        Outcome.Failure(AppError.EmailAlreadyInUse)
    } catch (e: AccountExistsWithDifferentMethodException) {
        Outcome.Failure(AppError.AccountExistsWithDifferentMethod)
    } catch (e: IOException) {
        Outcome.Failure(AppError.Network)
    } catch (e: Exception) {
        Outcome.Failure(AppError.Unknown(e))
    }

    private fun AuthResponse.expiresAtMillis(): Long? = expiresInSeconds?.let { nowMillis() + it * 1_000 }

    private companion object {
        const val REFRESH_MARGIN_MS = 60_000L
    }
}

@OptIn(ExperimentalTime::class)
private fun systemNowMillis(): Long = Clock.System.now().toEpochMilliseconds()
