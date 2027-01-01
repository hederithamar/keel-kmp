package dev.keel.feature.login.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.feature.login.api.LoginActions
import dev.keel.feature.login.api.LoginDesign
import dev.keel.feature.login.api.LoginMethod
import dev.keel.feature.login.api.LoginState
import dev.keel.feature.login.impl.presentation.LoginEffect
import dev.keel.feature.login.impl.presentation.LoginIntent
import dev.keel.feature.login.impl.presentation.LoginUiState
import dev.keel.feature.login.impl.presentation.LoginViewModel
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

/**
 * What sign-in does, without drawing it: connects the ViewModel, the pickers of Google and Apple and the exits, and hands
 * it all to the project's [LoginDesign] or, without one, to the base's screen.
 */
@Composable
internal fun LoginScreen(
    onLoggedIn: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onExplore: (() -> Unit)? = null,
    viewModel: LoginViewModel = metroViewModel(),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LoginEffect.LoggedIn -> currentOnLoggedIn()
            }
        }
    }

    val scope = rememberCoroutineScope()
    val google = rememberGoogleSignInLauncher(uiState.googleWebClientId)
    val apple = rememberAppleSignInLauncher(uiState.appleEnabled, uiState.siteBaseUrl)
    val state = uiState.toLoginState()
    val actions = LoginActions(
        onEmail = { viewModel.onIntent(LoginIntent.EmailChanged(it)) },
        onPassword = { viewModel.onIntent(LoginIntent.PasswordChanged(it)) },
        onSubmit = { viewModel.onIntent(LoginIntent.Submit) },
        onGoogle = google?.let { { viewModel.signInWith(it, scope) } },
        onApple = apple?.let { { viewModel.signInWith(it, scope) } },
        onRegister = onNavigateToRegister,
        onExplore = onExplore,
        onMessageShown = { viewModel.onIntent(LoginIntent.ErrorShown) },
    )
    val design = screenDesign<LoginDesign>()
    if (design != null) {
        design.Content(state, actions)
    } else {
        val appearance by viewModel.appearance.collectAsStateWithLifecycle()
        LoginContent(state, actions, appearance)
    }
}

/** What the screen needs to know of the ViewModel's state: not how Google or Apple are set up. */
internal fun LoginUiState.toLoginState() = LoginState(
    email = email,
    password = password,
    emailInvalid = emailInvalid,
    passwordEmpty = passwordEmpty,
    signingInWith = when {
        isLoading -> LoginMethod.Password
        isGoogleLoading -> LoginMethod.Google
        isAppleLoading -> LoginMethod.Apple
        else -> null
    },
    error = error,
    message = error?.defaultMessage() ?: notice,
    demo = showDemoHint,
)

/** Opens Google's picker and passes on how it ended. One at a time, even if the design leaves its button enabled. */
internal fun LoginViewModel.signInWith(google: GoogleSignInLauncher, scope: CoroutineScope) {
    if (state.value.isBusy) return
    onIntent(LoginIntent.GoogleStarted)
    scope.launch {
        onIntent(
            when (val result = google.signIn()) {
                is GoogleSignInResult.Success -> LoginIntent.GoogleToken(result.idToken)
                GoogleSignInResult.Cancelled -> LoginIntent.GoogleCancelled
                GoogleSignInResult.NoAccount -> LoginIntent.GoogleNoAccount
                is GoogleSignInResult.Failure -> LoginIntent.GoogleFailed(result.message)
            },
        )
    }
}

/** The same with Apple. */
internal fun LoginViewModel.signInWith(apple: AppleSignInLauncher, scope: CoroutineScope) {
    if (state.value.isBusy) return
    onIntent(LoginIntent.AppleStarted)
    scope.launch {
        onIntent(
            when (val result = apple.signIn()) {
                is AppleSignInResult.Success -> LoginIntent.AppleSignedIn(result.credential)
                AppleSignInResult.Cancelled -> LoginIntent.AppleCancelled
                is AppleSignInResult.Failure -> LoginIntent.AppleFailed(result.message)
            },
        )
    }
}
