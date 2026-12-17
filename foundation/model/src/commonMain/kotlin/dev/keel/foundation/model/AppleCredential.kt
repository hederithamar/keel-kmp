package dev.keel.foundation.model

/**
 * What "Continue with Apple" returns on each platform, to exchange for the app's session.
 *
 * Apple gives the person's name only the first time they sign in to the app; [name] carries it that time so it can be
 * stored on the account.
 */
sealed interface AppleCredential {
    val name: String?

    /**
     * iPhone: Apple's ID token from the system sheet, the raw nonce it was requested with and the authorization
     * code (used to revoke access when deleting the account, as Apple requires).
     */
    data class AppleToken(
        val idToken: String,
        val rawNonce: String,
        val authorizationCode: String?,
        override val name: String?,
    ) : AppleCredential

    /**
     * Android and desktop: the site's `auth/apple/` page has already signed in to Firebase with Apple and hands over the
     * session (encrypted on the way back to the app).
     */
    data class FirebaseSession(
        val idToken: String,
        val refreshToken: String,
        val expiresInSeconds: Long?,
        override val name: String?,
    ) : AppleCredential
}
