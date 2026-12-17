package dev.keel.feature.login.impl.presentation

import dev.keel.foundation.common.AppError
import dev.keel.foundation.model.AppleCredential

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailInvalid: Boolean = false,
    val passwordEmpty: Boolean = false,
    val isLoading: Boolean = false,
    val error: AppError? = null,
    /** A notice that is not an [AppError] (e.g. "there are no Google accounts on the phone"). */
    val notice: String? = null,
    /** Google Web client ID; null = "Continue with Google" is not shown. */
    val googleWebClientId: String? = null,
    val isGoogleLoading: Boolean = false,
    /** "Continue with Apple" (if configured) and the site of its page on Android and desktop. */
    val appleEnabled: Boolean = false,
    val siteBaseUrl: String? = null,
    val isAppleLoading: Boolean = false,
    /** Only with the fake backend: shows the test user. */
    val showDemoHint: Boolean = false,
) {
    val isBusy: Boolean get() = isLoading || isGoogleLoading || isAppleLoading
}

sealed interface LoginIntent {
    data class EmailChanged(val value: String) : LoginIntent
    data class PasswordChanged(val value: String) : LoginIntent
    data object Submit : LoginIntent
    data object ErrorShown : LoginIntent

    /** Results of "Continue with Google" (the account picker is opened by the screen). */
    data object GoogleStarted : LoginIntent
    data class GoogleToken(val idToken: String) : LoginIntent
    data object GoogleCancelled : LoginIntent
    data object GoogleNoAccount : LoginIntent
    data class GoogleFailed(val message: String?) : LoginIntent

    /** Results of "Continue with Apple" (the sheet or the page is opened by the screen). */
    data object AppleStarted : LoginIntent
    data class AppleSignedIn(val credential: AppleCredential) : LoginIntent
    data object AppleCancelled : LoginIntent
    data class AppleFailed(val message: String?) : LoginIntent
}

sealed interface LoginEffect {
    data object LoggedIn : LoginEffect
}
