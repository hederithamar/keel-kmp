package dev.keel.foundation.domain

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.model.User

/** Authentication operations. Sign-in and sign-up use them. */
interface AuthRepository {
    suspend fun login(email: String, password: String): Outcome<User>
    suspend fun register(name: String, email: String, password: String): Outcome<User>

    /**
     * Signs in with a Google ID token (each platform obtains it). It is sign-up and sign-in at once:
     * the first time it creates the account. If the email already has a password account, Firebase links it to the same one.
     */
    suspend fun signInWithGoogle(idToken: String): Outcome<User>

    /**
     * Signs in with Apple ([AppleCredential] depending on the platform). Like Google, the first time it creates the account and saves the
     * name Apple gives only that once.
     */
    suspend fun signInWithApple(credential: AppleCredential): Outcome<User> = Outcome.Failure(AppError.Unknown())
    suspend fun logout()

    /**
     * Confirms with their password that they are the session's person and renews the session (Firebase asks for it before deleting
     * the account). [AppError.InvalidCredentials] if the password is wrong.
     */
    suspend fun reauthenticate(password: String): Outcome<Unit> = Outcome.Failure(AppError.Unknown())

    /**
     * Whether the session's person has already confirmed their email, according to the saved token (no network). null = does not apply (no session
     * or a backend without verification). Google accounts already arrive confirmed.
     */
    fun isEmailVerified(): Boolean? = null

    /** Requests a new token and says whether the email is already confirmed (after opening the link). */
    suspend fun refreshEmailVerified(): Outcome<Boolean> = Outcome.Success(true)

    /**
     * Changes the account's name and the saved session's (what Profile shows and what is published from now on).
     * The Firestore profile is changed by [UserProfileRepository.setName].
     */
    suspend fun updateName(name: String): Outcome<Unit> = Outcome.Success(Unit)

    /** Sends the email to confirm the address again. */
    suspend fun sendEmailVerification(): Outcome<Unit> = Outcome.Success(Unit)

    /** Same as [reauthenticate], with Google. [AppError.WrongAccount] if they picked another Google account. */
    suspend fun reauthenticateWithGoogle(idToken: String): Outcome<Unit> = Outcome.Failure(AppError.Unknown())

    /**
     * Same as [reauthenticate], with Apple; before deleting the account. If it carries the authorization code (iPhone),
     * it also revokes the app's access to the Apple account, as Apple requires when deleting the account (on Android and
     * desktop the site's page revokes it).
     */
    suspend fun reauthenticateWithApple(credential: AppleCredential): Outcome<Unit> = Outcome.Failure(AppError.Unknown())
}
