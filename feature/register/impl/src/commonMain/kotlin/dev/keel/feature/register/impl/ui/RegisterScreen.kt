package dev.keel.feature.register.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.feature.register.api.RegisterActions
import dev.keel.feature.register.api.RegisterDesign
import dev.keel.feature.register.api.RegisterMethod
import dev.keel.feature.register.api.RegisterState
import dev.keel.feature.register.impl.presentation.RegisterEffect
import dev.keel.feature.register.impl.presentation.RegisterIntent
import dev.keel.feature.register.impl.presentation.RegisterUiState
import dev.keel.feature.register.impl.presentation.RegisterViewModel
import dev.keel.foundation.auth.AppleSignInLauncher
import dev.keel.foundation.auth.AppleSignInResult
import dev.keel.foundation.auth.GoogleSignInLauncher
import dev.keel.foundation.auth.GoogleSignInResult
import dev.keel.foundation.auth.rememberAppleSignInLauncher
import dev.keel.foundation.auth.rememberGoogleSignInLauncher
import dev.keel.foundation.designsystem.component.defaultMessage
import dev.keel.foundation.navigation.screenDesign
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What sign-up does, without drawing it: it hands it all to the project's [RegisterDesign] or, without one, to the base's screen. */
@Composable
internal fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = metroViewModel(),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    val currentOnRegistered by rememberUpdatedState(onRegisterSuccess)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RegisterEffect.Registered -> currentOnRegistered()
            }
        }
    }

    val scope = rememberCoroutineScope()
    val google = rememberGoogleSignInLauncher(uiState.googleWebClientId)
    val apple = rememberAppleSignInLauncher(uiState.appleEnabled, uiState.siteBaseUrl)
    val state = uiState.toRegisterState()
    val actions = RegisterActions(
        onName = { viewModel.onIntent(RegisterIntent.NameChanged(it)) },
        onEmail = { viewModel.onIntent(RegisterIntent.EmailChanged(it)) },
        onPassword = { viewModel.onIntent(RegisterIntent.PasswordChanged(it)) },
        onConfirmPassword = { viewModel.onIntent(RegisterIntent.ConfirmPasswordChanged(it)) },
        onSubmit = { viewModel.onIntent(RegisterIntent.Submit) },
        onGoogle = google?.let { { viewModel.registerWith(it, scope) } },
        onApple = apple?.let { { viewModel.registerWith(it, scope) } },
        onBack = onBack,
        onMessageShown = { viewModel.onIntent(RegisterIntent.ErrorShown) },
    )
    val design = screenDesign<RegisterDesign>()
    if (design != null) {
        design.Content(state, actions)
    } else {
        val appearance by viewModel.appearance.collectAsStateWithLifecycle()
        RegisterContent(state, actions, appearance)
    }
}

/** What the screen needs to know of the ViewModel's state: not how Google or Apple are set up. */
internal fun RegisterUiState.toRegisterState() = RegisterState(
    name = form.name,
    email = form.email,
    password = form.password,
    confirmPassword = form.confirmPassword,
    nameEmpty = fieldErrors.nameEmpty,
    emailInvalid = fieldErrors.emailInvalid,
    passwordTooShort = fieldErrors.passwordTooShort,
    passwordsDontMatch = fieldErrors.passwordsDontMatch,
    registeringWith = when {
        isLoading -> RegisterMethod.Password
        isGoogleLoading -> RegisterMethod.Google
        isAppleLoading -> RegisterMethod.Apple
        else -> null
    },
    error = error,
    message = error?.defaultMessage() ?: notice,
)

/** Opens Google's picker and passes on how it ended. One at a time, even if the design leaves its button enabled. */
internal fun RegisterViewModel.registerWith(google: GoogleSignInLauncher, scope: CoroutineScope) {
    if (state.value.isBusy) return
    onIntent(RegisterIntent.GoogleStarted)
    scope.launch {
        onIntent(
            when (val result = google.signIn()) {
                is GoogleSignInResult.Success -> RegisterIntent.GoogleToken(result.idToken)
                GoogleSignInResult.Cancelled -> RegisterIntent.GoogleCancelled
                GoogleSignInResult.NoAccount -> RegisterIntent.GoogleNoAccount
                is GoogleSignInResult.Failure -> RegisterIntent.GoogleFailed(result.message)
            },
        )
    }
}

/** The same with Apple. */
internal fun RegisterViewModel.registerWith(apple: AppleSignInLauncher, scope: CoroutineScope) {
    if (state.value.isBusy) return
    onIntent(RegisterIntent.AppleStarted)
    scope.launch {
        onIntent(
            when (val result = apple.signIn()) {
                is AppleSignInResult.Success -> RegisterIntent.AppleSignedIn(result.credential)
                AppleSignInResult.Cancelled -> RegisterIntent.AppleCancelled
                is AppleSignInResult.Failure -> RegisterIntent.AppleFailed(result.message)
            },
        )
    }
}
