package dev.keel.feature.register.impl.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.keel.feature.register.api.RegisterActions
import dev.keel.feature.register.api.RegisterMethod
import dev.keel.feature.register.api.RegisterState
import dev.keel.feature.register.api.RegisterTags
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
import dev.keel.foundation.domain.validation.CredentialsValidator

/** The base's sign-up: same background and glass card as login; "Sign in" goes back. A project can bring its own (`RegisterDesign`). */
@Composable
internal fun RegisterContent(state: RegisterState, actions: RegisterActions, appearance: AuthAppearance) {
    val idle = state.registeringWith == null
    val snackbar = remember { SnackbarHostState() }
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(state.error, state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            currentActions.onMessageShown()
        }
    }

    AuthScaffold(appearance = appearance, snackbar = snackbar, revealForm = true) {
        KeelSectionHeader(SectionHeaderModel(title = Texts.Register.title))
        // Google and Apple first: one tap (and they create the account the first time).
        actions.onGoogle?.let { GoogleSignInButton(onClick = it, loading = state.registeringWith == RegisterMethod.Google, enabled = idle) }
        actions.onApple?.let { AppleSignInButton(onClick = it, loading = state.registeringWith == RegisterMethod.Apple, enabled = idle) }
        if (actions.onGoogle != null || actions.onApple != null) AuthDivider(Texts.Register.orWithEmail)
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Register.name,
                value = state.name,
                error = if (state.nameEmpty) Texts.Register.nameEmpty else null,
                enabled = idle,
            ),
            onValueChange = actions.onName,
            modifier = Modifier.testTag(RegisterTags.NAME),
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.email,
                value = state.email,
                type = TextFieldType.Email,
                error = if (state.emailInvalid) Texts.Common.Errors.invalidEmail else null,
                enabled = idle,
            ),
            onValueChange = actions.onEmail,
            modifier = Modifier.testTag(RegisterTags.EMAIL),
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Common.password,
                value = state.password,
                type = TextFieldType.Password,
                error = if (state.passwordTooShort) Texts.Register.passwordTooShort(min = CredentialsValidator.MIN_PASSWORD_LENGTH) else null,
                enabled = idle,
            ),
            onValueChange = actions.onPassword,
            modifier = Modifier.testTag(RegisterTags.PASSWORD),
        )
        KeelTextField(
            model = TextFieldModel(
                label = Texts.Register.confirmPassword,
                value = state.confirmPassword,
                type = TextFieldType.Password,
                error = if (state.passwordsDontMatch) Texts.Register.passwordsDontMatch else null,
                enabled = idle,
                imeDone = true,
            ),
            onValueChange = actions.onConfirmPassword,
            modifier = Modifier.testTag(RegisterTags.CONFIRM),
        )
        // Before giving name and email, one can read what we do with them (the full notice is accepted afterward).
        PrivacyLink(Texts.Register.privacyLead)
        KeelButton(
            model = ButtonModel(
                text = Texts.Register.submit,
                loading = state.registeringWith == RegisterMethod.Password,
                enabled = state.registeringWith != RegisterMethod.Google,
            ),
            onClick = actions.onSubmit,
            modifier = Modifier.testTag(RegisterTags.SUBMIT),
        )
        KeelButton(
            model = ButtonModel(text = Texts.Register.haveAccount, style = ButtonStyle.Text, fullWidth = false),
            onClick = actions.onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}
