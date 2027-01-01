package dev.keel.feature.profile.impl.ui

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.auth.AppleSignInButton
import dev.keel.foundation.auth.GoogleSignInButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.keel.foundation.designsystem.component.KeelDialog
import dev.keel.foundation.designsystem.component.KeelSheet
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.feature.profile.impl.presentation.ProfileViewModel
import dev.keel.feature.profile.api.IdentityMethod
import dev.keel.feature.profile.api.ProfilePrompt
import dev.keel.feature.profile.api.ProfilePromptActions

/** What the base's Profile asks or says on top of itself. A project can bring its own (`ProfilePromptDesign`). */
@Composable
internal fun ProfilePrompts(prompt: ProfilePrompt, actions: ProfilePromptActions) = when (prompt) {
    is ProfilePrompt.ChangeName -> NameSheet(prompt, actions)
    ProfilePrompt.DeleteAccount -> KeelDialog(
        onDismiss = actions.onDismiss,
        title = Texts.Profile.Delete.title,
        text = Texts.Profile.Delete.text,
        confirmLabel = Texts.Profile.Delete.confirm,
        onConfirm = actions.onDeleteAccount,
        dismissLabel = Texts.Common.cancel,
        destructive = true,
    )
    is ProfilePrompt.ConfirmIdentity -> IdentityDialog(prompt, actions)
    is ProfilePrompt.Problem ->
        KeelDialog(onDismiss = actions.onDismiss, text = prompt.message, confirmLabel = Texts.Profile.gotIt, onConfirm = actions.onDismiss)
}

/**
 * "Confirm it is you": Firebase only deletes an account if it was signed into recently. With a password, it asks for it; with Google,
 * it opens the picker (the same account must be chosen); with Apple, its sheet or its page, which also revokes the app's access
 * to the Apple account (Apple requires it when deleting the account). On confirming, the account is deleted without asking again.
 */
@Composable
private fun IdentityDialog(prompt: ProfilePrompt.ConfirmIdentity, actions: ProfilePromptActions) {
    val colors = KeelTheme.colors
    val working = prompt.working
    var password by remember { mutableStateOf("") }
    // With a provider there is no password: the provider's button confirms and "Cancel" closes.
    val external = prompt.method != IdentityMethod.Password
    KeelDialog(
        onDismiss = actions.onDismiss,
        title = Texts.Profile.Reauth.title,
        text = when (prompt.method) {
            IdentityMethod.Google -> Texts.Profile.Reauth.google(prompt.email)
            IdentityMethod.Apple -> Texts.Profile.Reauth.apple
            IdentityMethod.Password -> Texts.Profile.Reauth.password
        },
        confirmLabel = if (external) Texts.Common.cancel else Texts.Profile.Delete.confirm,
        onConfirm = { if (external) actions.onDismiss() else actions.onPassword(password) },
        dismissLabel = if (external) null else Texts.Common.cancel,
        destructive = !external,
        confirmEnabled = external || (password.isNotEmpty() && !working),
    ) {
        val onProvider = actions.onProvider
        when {
            !external -> KeelTextField(
                model = TextFieldModel(label = Texts.Common.password, value = password, type = TextFieldType.Password, imeDone = true, enabled = !working),
                onValueChange = { password = it },
            )
            onProvider == null -> Text(
                if (prompt.method == IdentityMethod.Apple) Texts.Profile.Reauth.appleUnavailable else Texts.Profile.Reauth.googleUnavailable,
                style = KeelTheme.typography.bodyMedium,
                color = colors.textSecondary.color,
            )
            prompt.method == IdentityMethod.Apple -> AppleSignInButton(loading = working, onClick = onProvider)
            else -> GoogleSignInButton(loading = working, onClick = onProvider)
        }
        prompt.error?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.error.color) }
    }
}

/**
 * Change their name: the field already has the current one, "Save" activates when it changes. What was already published keeps the name
 * it went out with; hence the note.
 */
@Composable
private fun NameSheet(prompt: ProfilePrompt.ChangeName, actions: ProfilePromptActions) {
    var name by remember { mutableStateOf(prompt.current) }
    val changed = name.trim() != prompt.current && name.isNotBlank()
    KeelSheet(onDismiss = actions.onDismiss, title = Texts.Profile.Name.title) {
        Text(
            Texts.Profile.Name.note,
            style = KeelTheme.typography.bodyMedium,
            color = KeelTheme.colors.textSecondary.color,
            modifier = Modifier.padding(bottom = Spacing.m),
        )
        KeelTextField(
            TextFieldModel(label = Texts.Profile.Name.label, value = name, error = prompt.error, enabled = !prompt.saving, imeDone = true),
            onValueChange = { name = it.take(ProfileViewModel.NAME_MAX + 10); actions.onNameEdited() },
            onDone = { if (changed) actions.onSaveName(name) },
        )
        Spacer(Modifier.height(Spacing.m))
        KeelButton(ButtonModel(Texts.Common.save, enabled = changed, loading = prompt.saving), onClick = { actions.onSaveName(name) })
    }
}
