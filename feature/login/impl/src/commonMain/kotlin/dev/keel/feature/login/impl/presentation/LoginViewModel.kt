package dev.keel.feature.login.impl.presentation

import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.AnalyticsEvents
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.auth.AuthAppearance
import dev.keel.foundation.auth.AuthAppearanceProvider
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppError
import dev.keel.foundation.model.AppleCredential
import dev.keel.feature.login.impl.domain.LoginResult
import dev.keel.feature.login.impl.domain.LoginUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class LoginViewModel(
    private val login: LoginUseCase,
    config: AppConfig,
    appearanceProvider: AuthAppearanceProvider,
    private val analytics: AnalyticsTracker = NoAnalytics,
) : ViewModel() {

    /** Brand background (packaged or from the server). */
    val appearance: StateFlow<AuthAppearance> = appearanceProvider.appearance

    private val _state = MutableStateFlow(LoginUiState(googleWebClientId = config.googleWebClientId, appleEnabled = config.appleSignIn, siteBaseUrl = config.layoutsBaseUrl, showDemoHint = config.useFakeBackend))
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _effects = Channel<LoginEffect>(Channel.BUFFERED)
    val effects: Flow<LoginEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: LoginIntent) {
        when (intent) {
            is LoginIntent.EmailChanged -> _state.update { it.copy(email = intent.value, emailInvalid = false) }
            is LoginIntent.PasswordChanged -> _state.update { it.copy(password = intent.value, passwordEmpty = false) }
            LoginIntent.ErrorShown -> _state.update { it.copy(error = null, notice = null) }
            LoginIntent.Submit -> submit()
            LoginIntent.GoogleStarted -> _state.update { it.copy(isGoogleLoading = true, error = null) }
            is LoginIntent.GoogleToken -> signInWithGoogle(intent.idToken)
            LoginIntent.GoogleCancelled -> _state.update { it.copy(isGoogleLoading = false) }
            LoginIntent.GoogleNoAccount -> _state.update {
                it.copy(isGoogleLoading = false, notice = Texts.Common.Errors.noGoogleAccount)
            }
            is LoginIntent.GoogleFailed -> _state.update {
                it.copy(isGoogleLoading = false, error = AppError.Unknown(Exception(intent.message)))
            }
            LoginIntent.AppleStarted -> _state.update { it.copy(isAppleLoading = true, error = null) }
            is LoginIntent.AppleSignedIn -> signInWithApple(intent.credential)
            LoginIntent.AppleCancelled -> _state.update { it.copy(isAppleLoading = false) }
            is LoginIntent.AppleFailed -> _state.update {
                it.copy(isAppleLoading = false, error = AppError.Unknown(Exception(intent.message)))
            }
        }
    }

    private fun signInWithGoogle(idToken: String) {
        _state.update { it.copy(isGoogleLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = login.withGoogle(idToken)) {
                is LoginResult.Success -> {
                    analytics.track(AnalyticsEvents.LOGIN, mapOf("method" to "google"))
                    _state.update { it.copy(isGoogleLoading = false) }
                    _effects.send(LoginEffect.LoggedIn)
                }
                is LoginResult.Failure -> _state.update { it.copy(isGoogleLoading = false, error = result.error) }
                is LoginResult.InvalidInput -> _state.update { it.copy(isGoogleLoading = false) }
            }
        }
    }

    private fun signInWithApple(credential: AppleCredential) {
        _state.update { it.copy(isAppleLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = login.withApple(credential)) {
                is LoginResult.Success -> {
                    analytics.track(AnalyticsEvents.LOGIN, mapOf("method" to "apple"))
                    _state.update { it.copy(isAppleLoading = false) }
                    _effects.send(LoginEffect.LoggedIn)
                }
                is LoginResult.Failure -> _state.update { it.copy(isAppleLoading = false, error = result.error) }
                is LoginResult.InvalidInput -> _state.update { it.copy(isAppleLoading = false) }
            }
        }
    }

    private fun submit() {
        val current = _state.value
        if (current.isBusy) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = login(current.email, current.password)) {
                is LoginResult.Success -> {
                    analytics.track(AnalyticsEvents.LOGIN, mapOf("method" to "password"))
                    _state.update { it.copy(isLoading = false) }
                    _effects.send(LoginEffect.LoggedIn)
                }
                is LoginResult.InvalidInput -> _state.update {
                    it.copy(isLoading = false, emailInvalid = result.emailInvalid, passwordEmpty = result.passwordEmpty)
                }
                is LoginResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
