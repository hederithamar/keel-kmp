package dev.keel.feature.register.impl.presentation

import dev.keel.foundation.common.AppError
import dev.keel.foundation.model.AppleCredential
import dev.keel.feature.register.impl.domain.RegisterFieldErrors
import dev.keel.feature.register.impl.domain.RegisterForm

data class RegisterUiState(
    val form: RegisterForm = RegisterForm("", "", "", ""),
    val fieldErrors: RegisterFieldErrors = RegisterFieldErrors(),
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
) {
    val isBusy: Boolean get() = isLoading || isGoogleLoading || isAppleLoading
}

sealed interface RegisterIntent {
    data class NameChanged(val value: String) : RegisterIntent
    data class EmailChanged(val value: String) : RegisterIntent
    data class PasswordChanged(val value: String) : RegisterIntent
    data class ConfirmPasswordChanged(val value: String) : RegisterIntent
    data object Submit : RegisterIntent
    data object ErrorShown : RegisterIntent

    /** Results of "Continue with Google" (the account picker is opened by the screen). */
    data object GoogleStarted : RegisterIntent
    data class GoogleToken(val idToken: String) : RegisterIntent
    data object GoogleCancelled : RegisterIntent
    data object GoogleNoAccount : RegisterIntent
    data class GoogleFailed(val message: String?) : RegisterIntent

    /** Results of "Continue with Apple" (the sheet or the page is opened by the screen). */
    data object AppleStarted : RegisterIntent
    data class AppleSignedIn(val credential: AppleCredential) : RegisterIntent
    data object AppleCancelled : RegisterIntent
    data class AppleFailed(val message: String?) : RegisterIntent
}

sealed interface RegisterEffect {
    data object Registered : RegisterEffect
}
