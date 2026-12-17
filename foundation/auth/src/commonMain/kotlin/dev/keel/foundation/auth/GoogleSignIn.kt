package dev.keel.foundation.auth

import androidx.compose.runtime.Composable

/** Result of asking the system for the Google account. */
sealed interface GoogleSignInResult {
    /** [idToken] is issued by Google for the project's Web client ID; it is exchanged for a Firebase session. */
    data class Success(val idToken: String) : GoogleSignInResult

    /** The user closed the picker. Not an error: nothing is shown. */
    data object Cancelled : GoogleSignInResult

    /** There are no Google accounts on the device or the service is not available. */
    data object NoAccount : GoogleSignInResult

    data class Failure(val message: String?) : GoogleSignInResult
}

fun interface GoogleSignInLauncher {
    suspend fun signIn(): GoogleSignInResult
}

/**
 * This platform's "Continue with Google" launcher, or null if it is not available
 * (no [webClientId], or a platform that does not support it yet). With null the screen hides the button.
 */
@Composable
expect fun rememberGoogleSignInLauncher(webClientId: String?): GoogleSignInLauncher?
