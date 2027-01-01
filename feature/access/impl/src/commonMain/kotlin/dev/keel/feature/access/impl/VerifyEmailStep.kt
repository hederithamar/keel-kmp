package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.keel.feature.access.api.VerifyEmailActions
import dev.keel.feature.access.api.VerifyEmailDesign
import dev.keel.feature.access.api.VerifyEmailState
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.onboarding.OnboardingStep
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * "Confirm your email": required for email-and-password accounts that have not yet opened the link. This way nobody
 * signs up with an email that is not theirs. Google accounts already arrive confirmed and the fake backend does not ask for it
 * ([AuthRepository.isEmailVerified] = null). It goes before the privacy notice and appears every time the app is opened
 * until it is confirmed.
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class VerifyEmailStep(private val auth: AuthRepository) : OnboardingStep {
    override val id = "verify-email"
    override val order = 5
    override val required = true

    override suspend fun isDone(seen: Set<String>) = auth.isEmailVerified() != false

    @Composable
    override fun Content(onDone: () -> Unit) {
        val viewModel: VerifyEmailViewModel = metroViewModel()
        val uiState by viewModel.state.collectAsStateWithLifecycle()
        // When coming back from the email app, it checks itself.
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.check(onDone, quiet = true) }
        val state = VerifyEmailState(uiState.email, uiState.working, uiState.message, uiState.isError, uiState.waitSeconds)
        val actions = VerifyEmailActions(onCheck = { viewModel.check(onDone, quiet = false) }, onResend = viewModel::resend, onLeave = viewModel::signOut)
        screenDesign<VerifyEmailDesign>()?.Content(state, actions) ?: VerifyEmailPage(state, actions)
    }
}

/** The base's "Confirm your email". A project can bring its own (`VerifyEmailDesign`). */
@Composable
private fun VerifyEmailPage(state: VerifyEmailState, actions: VerifyEmailActions) {
    val colors = KeelTheme.colors
    StepPage(
        title = Texts.Access.Verify.title,
        subtitle = if (state.email.isBlank()) Texts.Access.Verify.sentToYours else Texts.Access.Verify.sentTo(email = state.email),
        primary = Texts.Access.Verify.confirmed,
        working = state.working,
        onPrimary = actions.onCheck,
        secondary = Texts.Access.Verify.otherAccount,
        onSecondary = actions.onLeave,
    ) {
        KeelPanel {
            Text(
                Texts.Access.Verify.checkSpam,
                style = KeelTheme.typography.bodyMedium,
                color = colors.textPrimary.color,
            )
        }
        Text(
            if (state.waitSeconds > 0) Texts.Access.Verify.resendWait(seconds = state.waitSeconds) else Texts.Access.Verify.resend,
            style = KeelTheme.typography.labelLarge,
            color = if (state.waitSeconds > 0) colors.textSecondary.color else colors.actionPrimary.color,
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .clickable(enabled = state.waitSeconds == 0 && !state.working) { actions.onResend() }
                .padding(vertical = Spacing.s),
        )
        state.message?.let {
            Text(it, style = KeelTheme.typography.bodySmall, color = if (state.isError) colors.error.color else colors.textSecondary.color)
        }
    }
}

data class VerifyEmailUiState(
    val email: String = "",
    val working: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    /** How long until another email can be requested (Firebase limits sends). */
    val waitSeconds: Int = 0,
)

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class VerifyEmailViewModel(private val auth: AuthRepository, session: SessionRepository) : ViewModel() {
    private val _state = MutableStateFlow(VerifyEmailUiState(email = session.currentUser.value?.email.orEmpty()))
    val state: StateFlow<VerifyEmailUiState> = _state.asStateFlow()

    /** The last send (the sign-up one counts), so as not to ask for another before [RESEND_WAIT_SECONDS]. */
    private var sentAt = now()

    init {
        tick()
    }

    /** Checks whether it is already confirmed. [quiet]: on returning to the app, without notice if not yet (nor if there is no network). */
    fun check(onDone: () -> Unit, quiet: Boolean) {
        if (_state.value.working) return
        if (!quiet) _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            when (val result = auth.refreshEmailVerified()) {
                is Outcome.Success -> if (result.value) {
                    _state.update { it.copy(working = false) }
                    onDone()
                } else if (!quiet) {
                    _state.update {
                        it.copy(working = false, isError = true, message = Texts.Access.Verify.notYet)
                    }
                }
                is Outcome.Failure -> if (!quiet) {
                    _state.update { it.copy(working = false, isError = true, message = errorText(result.error)) }
                }
            }
        }
    }

    fun resend() {
        if (_state.value.working || _state.value.waitSeconds > 0) return
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            when (val result = auth.sendEmailVerification()) {
                is Outcome.Success -> {
                    sentAt = now()
                    _state.update { it.copy(working = false, isError = false, message = Texts.Access.Verify.resent) }
                    tick()
                }
                is Outcome.Failure -> _state.update {
                    it.copy(
                        working = false,
                        isError = true,
                        message = if (result.error == AppError.Network) errorText(result.error) else Texts.Access.Verify.resendFailed,
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.logout() }
    }

    /** Counts the seconds left until another email can be requested. */
    private fun tick() {
        viewModelScope.launch {
            while (true) {
                val left = (RESEND_WAIT_SECONDS - (now() - sentAt) / 1_000).toInt().coerceAtLeast(0)
                _state.update { it.copy(waitSeconds = left) }
                if (left == 0) break
                kotlinx.coroutines.delay(1_000)
            }
        }
    }

    private fun errorText(error: AppError) =
        if (error == AppError.Network) Texts.Access.Verify.network else Texts.Access.Verify.failed

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val RESEND_WAIT_SECONDS = 60L
    }
}
