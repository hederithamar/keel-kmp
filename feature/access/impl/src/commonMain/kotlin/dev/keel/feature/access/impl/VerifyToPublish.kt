package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.keel.feature.access.api.VerifyEmailActions
import dev.keel.feature.access.api.VerifyToPublishDesign
import dev.keel.feature.access.api.VerifyEmailState
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelButtonStack
import dev.keel.foundation.designsystem.component.KeelSheet
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.PermissionSignals
import dev.keel.foundation.domain.SessionRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * If the server said "no permission" to an account with an unconfirmed email: what is published for others asks for the
 * confirmed email (`email_verified` in the rules). null = no need to ask for it (already confirmed, or it does not apply:
 * Google, Apple, fake backend), and the 403 is something else (a removed role, the beta).
 */
internal fun mustVerifyToPublish(emailVerified: Boolean?): Boolean = emailVerified == false

data class VerifyToPublishUiState(
    /** The sheet is in view. */
    val asking: Boolean = false,
    val email: String = "",
    val working: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

/**
 * Listens to the server's "no permission" ([PermissionSignals]) and, if the cause is the unconfirmed email
 * ([mustVerifyToPublish]), opens "Confirm your email to publish" with "Send me the email again" and "I confirmed it".
 * Before asking, it renews the token once: if it was confirmed elsewhere, the old token still said it was not.
 * On confirming, the new token (with `email_verified`) is the one that reaches the rules.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class VerifyToPublishViewModel(private val auth: AuthRepository, private val session: SessionRepository) : ViewModel() {
    private val _state = MutableStateFlow(VerifyToPublishUiState())
    val state: StateFlow<VerifyToPublishUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { PermissionSignals.events.collect { onDenied() } }
    }

    /** A 403 from the server. */
    fun onDenied() {
        if (_state.value.asking || !mustVerifyToPublish(auth.isEmailVerified())) return
        viewModelScope.launch {
            // The saved token may predate opening the link: with a new one, it may no longer be needed.
            val refreshed = auth.refreshEmailVerified()
            if (refreshed is Outcome.Success && refreshed.value) return@launch
            _state.update {
                VerifyToPublishUiState(asking = true, email = session.currentUser.value?.email.orEmpty())
            }
        }
    }

    fun resend() {
        if (_state.value.working) return
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            val message = when (val result = auth.sendEmailVerification()) {
                is Outcome.Success -> Texts.Access.Verify.resent to false
                is Outcome.Failure -> errorText(result.error, Texts.Access.Verify.resendFailed) to true
            }
            _state.update { it.copy(working = false, message = message.first, isError = message.second) }
        }
    }

    /** "I confirmed it": renews the token; if it now says confirmed, the sheet closes and publishing can resume. */
    fun check() {
        if (_state.value.working) return
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            when (val result = auth.refreshEmailVerified()) {
                is Outcome.Success -> if (result.value) {
                    _state.update { VerifyToPublishUiState() }
                } else {
                    _state.update {
                        it.copy(working = false, isError = true, message = Texts.Access.Verify.notYet)
                    }
                }
                is Outcome.Failure -> _state.update { it.copy(working = false, isError = true, message = errorText(result.error, Texts.Access.Verify.failed)) }
            }
        }
    }

    fun dismiss() = _state.update { VerifyToPublishUiState() }

    private fun errorText(error: AppError, otherwise: String) =
        if (error == AppError.Network) Texts.Access.Verify.network else otherwise
}

/**
 * The "Confirm your email to publish" sheet, on top of everything (`AppShell` places it). It only appears when the server rejects
 * something published for others and the account has not confirmed its email; reading stays the same.
 */
@Composable
fun VerifyToPublishHost(viewModel: VerifyToPublishViewModel = metroViewModel()) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    if (!uiState.asking) return
    val state = VerifyEmailState(uiState.email, uiState.working, uiState.message, uiState.isError)
    val actions = VerifyEmailActions(onCheck = viewModel::check, onResend = viewModel::resend, onLeave = viewModel::dismiss)
    screenDesign<VerifyToPublishDesign>()?.Content(state, actions) ?: VerifyToPublishSheet(state, actions)
}

@Composable
private fun VerifyToPublishSheet(state: VerifyEmailState, actions: VerifyEmailActions) {
    val colors = KeelTheme.colors
    KeelSheet(onDismiss = actions.onLeave, title = Texts.Access.Verify.publishTitle) {
        Column(
            Modifier.fillMaxWidth().padding(top = Spacing.s).testTag("email.publish"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                if (state.email.isBlank()) Texts.Access.Verify.publishDetailYours(app = AppIdentity.NAME)
                else Texts.Access.Verify.publishDetail(app = AppIdentity.NAME, email = state.email),
                style = KeelTheme.typography.bodyMedium,
                color = colors.textSecondary.color,
                textAlign = TextAlign.Center,
            )
            state.message?.let {
                Text(it, style = KeelTheme.typography.bodySmall, color = if (state.isError) colors.error.color else colors.textSecondary.color, textAlign = TextAlign.Center)
            }
            KeelButtonStack {
                KeelButton(ButtonModel(Texts.Access.Verify.confirmed, loading = state.working), onClick = actions.onCheck, modifier = Modifier.testTag("email.publish.done"))
                KeelButton(
                    ButtonModel(Texts.Access.Verify.resend, style = ButtonStyle.Secondary, enabled = !state.working),
                    onClick = actions.onResend,
                    modifier = Modifier.testTag("email.publish.resend"),
                )
            }
        }
    }
}
