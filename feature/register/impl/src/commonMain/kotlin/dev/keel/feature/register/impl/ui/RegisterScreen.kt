package dev.keel.feature.register.impl.ui

import dev.keel.foundation.common.Texts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.keel.foundation.domain.validation.CredentialsValidator
import dev.keel.feature.register.impl.presentation.RegisterEffect
import dev.keel.feature.register.impl.presentation.RegisterIntent
import dev.keel.feature.register.impl.presentation.RegisterUiState
import dev.keel.feature.register.impl.presentation.RegisterViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
internal fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()

    val currentOnRegistered by rememberUpdatedState(onRegisterSuccess)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RegisterEffect.Registered -> currentOnRegistered()
            }
        }
    }

    RegisterContent(state = state, appearance = appearance, onIntent = viewModel::onIntent, onBack = onBack)
}

/** Same background and glass card as login; "Sign in" goes back. */
@Composable
internal fun RegisterContent(
    state: RegisterUiState,
    appearance: AuthAppearance,
    onIntent: (RegisterIntent) -> Unit,
    onBack: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val currentOnIntent by rememberUpdatedState(onIntent)
    LaunchedEffect(state.error, state.notice) {
        val message = state.error?.defaultMessage() ?: state.notice
        if (message != null) {
            snackbar.showSnackbar(message)
            currentOnIntent(RegisterIntent.ErrorShown)
        }
    }

    AuthScaffold(appearance = appearance, snackbar = snackbar, revealForm = true) {
        KeelSectionHeader(SectionHeaderModel(title = Texts.Register.title))
        // Google and Apple first: one tap (and they create the account the first time).
        ProviderSignInSection(
            googleWebClientId = state.googleWebClientId,
            appleEnabled = state.appleEnabled,
            siteBaseUrl = state.siteBaseUrl,
            dividerText = Texts.Register.orWithEmail,
            dividerFirst = false,
            googleLoading = state.isGoogleLoading,
            appleLoading = state.isAppleLoading,
            enabled = !state.isBusy,
            onGoogleStart = { onIntent(RegisterIntent.GoogleStarted) },
            onGoogleResult = { result ->
                onIntent(
                    when (result) {
                        is GoogleSignInResult.Success -> RegisterIntent.GoogleToken(result.idToken)
                        GoogleSignInResult.Cancelled -> RegisterIntent.GoogleCancelled
                        GoogleSignInResult.NoAccount -> RegisterIntent.GoogleNoAccount
                        is GoogleSignInResult.Failure -> RegisterIntent.GoogleFailed(result.message)
                    },
                )
            },
            onAppleStart = { onIntent(RegisterIntent.AppleStarted) },
            onAppleResult = { result ->
                onIntent(
                    when (result) {
                        is AppleSignInResult.Success -> RegisterIntent.AppleSignedIn(result.credential)
                        AppleSignInResult.Cancelled -> RegisterIntent.AppleCancelled
                        is AppleSignInResult.Failure -> RegisterIntent.AppleFailed(result.message)
                    },
                )
            },
        )
        val errors = state.fieldErrors
        val enabled = !state.isBusy
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Register.name,
                value = state.form.name,
                error = if (errors.nameEmpty) Texts.Register.nameEmpty else null,
                enabled = enabled,
            ),
            onValueChange = { onIntent(RegisterIntent.NameChanged(it)) },
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.email,
                value = state.form.email,
                type = TextFieldType.Email,
                error = if (errors.emailInvalid) Texts.Common.Errors.invalidEmail else null,
                enabled = enabled,
            ),
            onValueChange = { onIntent(RegisterIntent.EmailChanged(it)) },
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.password,
                value = state.form.password,
                type = TextFieldType.Password,
                error = if (errors.passwordTooShort) Texts.Register.passwordTooShort(min = CredentialsValidator.MIN_PASSWORD_LENGTH) else null,
                enabled = enabled,
            ),
            onValueChange = { onIntent(RegisterIntent.PasswordChanged(it)) },
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Register.confirmPassword,
                value = state.form.confirmPassword,
                type = TextFieldType.Password,
                error = if (errors.passwordsDontMatch) Texts.Register.passwordsDontMatch else null,
                enabled = enabled,
                imeDone = true,
            ),
            onValueChange = { onIntent(RegisterIntent.ConfirmPasswordChanged(it)) },
        )
        // Before giving name and email, one can read what we do with them (the full notice is accepted afterward).
        PrivacyLink(Texts.Register.privacyLead)
        KeelButton(
            model = ButtonModel(text = Texts.Register.submit, loading = state.isLoading, enabled = !state.isGoogleLoading),
            onClick = { onIntent(RegisterIntent.Submit) },
        )
        KeelButton(
            model = ButtonModel(text = Texts.Register.haveAccount, style = ButtonStyle.Text, fullWidth = false),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}
