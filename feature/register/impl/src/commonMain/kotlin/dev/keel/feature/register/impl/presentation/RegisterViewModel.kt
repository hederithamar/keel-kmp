package dev.keel.feature.register.impl.presentation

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
import dev.keel.feature.register.impl.domain.RegisterResult
import dev.keel.feature.register.impl.domain.RegisterUseCase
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
class RegisterViewModel(
    private val register: RegisterUseCase,
    config: AppConfig,
    appearanceProvider: AuthAppearanceProvider,
    private val analytics: AnalyticsTracker = NoAnalytics,
) : ViewModel() {

    /** Brand background (packaged or from the server). */
    val appearance: StateFlow<AuthAppearance> = appearanceProvider.appearance

    private val _state = MutableStateFlow(RegisterUiState(googleWebClientId = config.googleWebClientId, appleEnabled = config.appleSignIn, siteBaseUrl = config.layoutsBaseUrl))
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    private val _effects = Channel<RegisterEffect>(Channel.BUFFERED)
    val effects: Flow<RegisterEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: RegisterIntent) {
        when (intent) {
            is RegisterIntent.NameChanged -> _state.update {
                it.copy(form = it.form.copy(name = intent.value), fieldErrors = it.fieldErrors.copy(nameEmpty = false))
            }
            is RegisterIntent.EmailChanged -> _state.update {
                it.copy(form = it.form.copy(email = intent.value), fieldErrors = it.fieldErrors.copy(emailInvalid = false))
            }
            is RegisterIntent.PasswordChanged -> _state.update {
                it.copy(
                    form = it.form.copy(password = intent.value),
                    fieldErrors = it.fieldErrors.copy(passwordTooShort = false, passwordsDontMatch = false),
                )
            }
            is RegisterIntent.ConfirmPasswordChanged -> _state.update {
                it.copy(
                    form = it.form.copy(confirmPassword = intent.value),
                    fieldErrors = it.fieldErrors.copy(passwordsDontMatch = false),
                )
            }
            RegisterIntent.ErrorShown -> _state.update { it.copy(error = null, notice = null) }
            RegisterIntent.Submit -> submit()
            RegisterIntent.GoogleStarted -> _state.update { it.copy(isGoogleLoading = true, error = null) }
            is RegisterIntent.GoogleToken -> registerWithGoogle(intent.idToken)
            RegisterIntent.GoogleCancelled -> _state.update { it.copy(isGoogleLoading = false) }
            RegisterIntent.GoogleNoAccount -> _state.update {
                it.copy(isGoogleLoading = false, notice = Texts.Common.Errors.noGoogleAccount)
            }
            is RegisterIntent.GoogleFailed -> _state.update {
                it.copy(isGoogleLoading = false, error = AppError.Unknown(Exception(intent.message)))
            }
            RegisterIntent.AppleStarted -> _state.update { it.copy(isAppleLoading = true, error = null) }
            is RegisterIntent.AppleSignedIn -> registerWithApple(intent.credential)
            RegisterIntent.AppleCancelled -> _state.update { it.copy(isAppleLoading = false) }
            is RegisterIntent.AppleFailed -> _state.update {
                it.copy(isAppleLoading = false, error = AppError.Unknown(Exception(intent.message)))
            }
        }
    }

    private fun registerWithGoogle(idToken: String) {
        _state.update { it.copy(isGoogleLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = register.withGoogle(idToken)) {
                is RegisterResult.Success -> {
                    analytics.track(AnalyticsEvents.SIGN_UP, mapOf("method" to "google"))
                    _state.update { it.copy(isGoogleLoading = false) }
                    _effects.send(RegisterEffect.Registered)
                }
                is RegisterResult.Failure -> _state.update { it.copy(isGoogleLoading = false, error = result.error) }
                is RegisterResult.InvalidInput -> _state.update { it.copy(isGoogleLoading = false) }
            }
        }
    }

    private fun registerWithApple(credential: AppleCredential) {
        _state.update { it.copy(isAppleLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = register.withApple(credential)) {
                is RegisterResult.Success -> {
                    analytics.track(AnalyticsEvents.SIGN_UP, mapOf("method" to "apple"))
                    _state.update { it.copy(isAppleLoading = false) }
                    _effects.send(RegisterEffect.Registered)
                }
                is RegisterResult.Failure -> _state.update { it.copy(isAppleLoading = false, error = result.error) }
                is RegisterResult.InvalidInput -> _state.update { it.copy(isAppleLoading = false) }
            }
        }
    }

    private fun submit() {
        val current = _state.value
        if (current.isBusy) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = register(current.form)) {
                is RegisterResult.Success -> {
                    analytics.track(AnalyticsEvents.SIGN_UP, mapOf("method" to "password"))
                    _state.update { it.copy(isLoading = false) }
                    _effects.send(RegisterEffect.Registered)
                }
                is RegisterResult.InvalidInput -> _state.update { it.copy(isLoading = false, fieldErrors = result.errors) }
                is RegisterResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
