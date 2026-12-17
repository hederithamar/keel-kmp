package dev.keel.feature.login.impl.ui

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.motion.shakeOn
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.auth.AuthAppearance
import dev.keel.foundation.auth.AuthScaffold
import dev.keel.foundation.auth.GoogleSignInResult
import dev.keel.foundation.auth.AppleSignInResult
import dev.keel.foundation.auth.ProviderSignInSection
import dev.keel.foundation.auth.PrivacyLink
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelSectionHeader
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.component.defaultMessage
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.SectionHeaderModel
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import dev.keel.feature.login.impl.presentation.LoginEffect
import dev.keel.feature.login.impl.presentation.LoginIntent
import dev.keel.feature.login.impl.presentation.LoginUiState
import dev.keel.feature.login.impl.presentation.LoginViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** Entry point with state: connects ViewModel, effects and navigation callbacks. */
@Composable
internal fun LoginScreen(
    onLoggedIn: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onExplore: (() -> Unit)? = null,
    viewModel: LoginViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()

    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LoginEffect.LoggedIn -> currentOnLoggedIn()
            }
        }
    }

    LoginContent(
        state = state,
        appearance = appearance,
        onIntent = viewModel::onIntent,
        onNavigateToRegister = onNavigateToRegister,
        onExplore = onExplore,
    )
}

/** Stateless screen: brand background and the form in a glass card. */
@Composable
internal fun LoginContent(
    state: LoginUiState,
    appearance: AuthAppearance,
    onIntent: (LoginIntent) -> Unit,
    onNavigateToRegister: () -> Unit,
    onExplore: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val currentOnIntent by rememberUpdatedState(onIntent)
    LaunchedEffect(state.error, state.notice) {
        val message = state.error?.defaultMessage() ?: state.notice
        if (message != null) {
            snackbar.showSnackbar(message)
            currentOnIntent(LoginIntent.ErrorShown)
        }
    }

    AuthScaffold(appearance = appearance, snackbar = snackbar) {
        KeelSectionHeader(
            SectionHeaderModel(
                title = Texts.Login.title,
                subtitle = Texts.Login.subtitle,
            ),
        )
        // Google and Apple first: one tap (and they create the account the first time).
        ProviderSignInSection(
            googleWebClientId = state.googleWebClientId,
            appleEnabled = state.appleEnabled,
            siteBaseUrl = state.siteBaseUrl,
            dividerText = Texts.Login.orWithEmail,
            dividerFirst = false,
            googleLoading = state.isGoogleLoading,
            appleLoading = state.isAppleLoading,
            enabled = !state.isBusy,
            onGoogleStart = { onIntent(LoginIntent.GoogleStarted) },
            onGoogleResult = { result ->
                onIntent(
                    when (result) {
                        is GoogleSignInResult.Success -> LoginIntent.GoogleToken(result.idToken)
                        GoogleSignInResult.Cancelled -> LoginIntent.GoogleCancelled
                        GoogleSignInResult.NoAccount -> LoginIntent.GoogleNoAccount
                        is GoogleSignInResult.Failure -> LoginIntent.GoogleFailed(result.message)
                    },
                )
            },
            onAppleStart = { onIntent(LoginIntent.AppleStarted) },
            onAppleResult = { result ->
                onIntent(
                    when (result) {
                        is AppleSignInResult.Success -> LoginIntent.AppleSignedIn(result.credential)
                        AppleSignInResult.Cancelled -> LoginIntent.AppleCancelled
                        is AppleSignInResult.Failure -> LoginIntent.AppleFailed(result.message)
                    },
                )
            },
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.email,
                value = state.email,
                type = TextFieldType.Email,
                error = if (state.emailInvalid) Texts.Common.Errors.invalidEmail else null,
                enabled = !state.isBusy,
            ),
            onValueChange = { onIntent(LoginIntent.EmailChanged(it)) }, modifier = Modifier.testTag("login.email"))
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.password,
                value = state.password,
                type = TextFieldType.Password,
                error = if (state.passwordEmpty) Texts.Login.passwordEmpty else null,
                enabled = !state.isBusy,
                imeDone = true,
            ),
            onValueChange = { onIntent(LoginIntent.PasswordChanged(it)) },
            // If it does not sign in (wrong password or another error), the field shakes.
            modifier = Modifier.testTag("login.password").shakeOn(state.error),
        )
        KeelButton(
            model = ButtonModel(text = Texts.Login.submit, loading = state.isLoading, enabled = !state.isGoogleLoading),
            onClick = { onIntent(LoginIntent.Submit) }, modifier = Modifier.testTag("login.enter"))
        // Sign-up and login at once: the first time it creates the account.
        KeelButton(
            model = ButtonModel(text = Texts.Login.createAccount, style = ButtonStyle.Text, fullWidth = false),
            onClick = onNavigateToRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        PrivacyLink(Texts.Login.privacyLead)
        if (onExplore != null) {
            // Guest mode: what needs no account.
            KeelButton(
                model = ButtonModel(text = Texts.Login.explore, style = ButtonStyle.Secondary, enabled = !state.isBusy),
                onClick = onExplore,
            )
        }
        if (state.showDemoHint) {
            Text(
                Texts.Login.demoHint("demo@keel.dev", "123456"),
                style = KeelTheme.typography.bodySmall,
                color = KeelTheme.colors.textSecondary.color,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
