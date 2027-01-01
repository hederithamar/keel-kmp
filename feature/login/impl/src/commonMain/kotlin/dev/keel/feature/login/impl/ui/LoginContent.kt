package dev.keel.feature.login.impl.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import dev.keel.feature.login.api.LoginActions
import dev.keel.feature.login.api.LoginMethod
import dev.keel.feature.login.api.LoginState
import dev.keel.feature.login.api.LoginTags
import dev.keel.foundation.auth.AppleSignInButton
import dev.keel.foundation.auth.AuthAppearance
import dev.keel.foundation.auth.AuthDivider
import dev.keel.foundation.auth.AuthScaffold
import dev.keel.foundation.auth.GoogleSignInButton
import dev.keel.foundation.auth.PrivacyLink
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelSectionHeader
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.SectionHeaderModel
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.motion.shakeOn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/** The base's sign-in: brand background and the form in a glass card. A project can bring its own (`LoginDesign`). */
@Composable
internal fun LoginContent(state: LoginState, actions: LoginActions, appearance: AuthAppearance) {
    val idle = state.signingInWith == null
    val snackbar = remember { SnackbarHostState() }
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(state.error, state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            currentActions.onMessageShown()
        }
    }

    AuthScaffold(appearance = appearance, snackbar = snackbar) {
        KeelSectionHeader(SectionHeaderModel(title = Texts.Login.title, subtitle = Texts.Login.subtitle))
        // Google and Apple first: one tap (and they create the account the first time).
        actions.onGoogle?.let { GoogleSignInButton(onClick = it, loading = state.signingInWith == LoginMethod.Google, enabled = idle) }
        actions.onApple?.let { AppleSignInButton(onClick = it, loading = state.signingInWith == LoginMethod.Apple, enabled = idle) }
        if (actions.onGoogle != null || actions.onApple != null) AuthDivider(Texts.Login.orWithEmail)
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.email,
                value = state.email,
                type = TextFieldType.Email,
                error = if (state.emailInvalid) Texts.Common.Errors.invalidEmail else null,
                enabled = idle,
            ),
            onValueChange = actions.onEmail,
            modifier = Modifier.testTag(LoginTags.EMAIL),
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.password,
                value = state.password,
                type = TextFieldType.Password,
                error = if (state.passwordEmpty) Texts.Login.passwordEmpty else null,
                enabled = idle,
                imeDone = true,
            ),
            onValueChange = actions.onPassword,
            // If it does not sign in (wrong password or another error), the field shakes.
            modifier = Modifier.testTag(LoginTags.PASSWORD).shakeOn(state.error),
        )
        KeelButton(
            model = ButtonModel(
                text = Texts.Login.submit,
                loading = state.signingInWith == LoginMethod.Password,
                enabled = state.signingInWith != LoginMethod.Google,
            ),
            onClick = actions.onSubmit,
            modifier = Modifier.testTag(LoginTags.ENTER),
        )
        // Sign-up and login at once: the first time it creates the account.
        KeelButton(
            model = ButtonModel(text = Texts.Login.createAccount, style = ButtonStyle.Text, fullWidth = false),
            onClick = actions.onRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        PrivacyLink(Texts.Login.privacyLead)
        actions.onExplore?.let {
            // Guest mode: what needs no account.
            KeelButton(ButtonModel(text = Texts.Login.explore, style = ButtonStyle.Secondary, enabled = idle), onClick = it)
        }
        if (state.demo) {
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
