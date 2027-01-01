package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import dev.keel.feature.access.api.PrivacyActions
import dev.keel.feature.access.api.PrivacyDesign
import dev.keel.feature.access.api.PrivacyState
import dev.keel.feature.access.api.WelcomeActions
import dev.keel.feature.access.api.WelcomeDesign
import dev.keel.feature.access.api.WelcomeState
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.onboarding.LocalStepControls
import dev.keel.foundation.onboarding.LocalStepFullScreen
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.designsystem.component.KeelButton
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.UserProfileRepository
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

/** Welcome: only the first time (whoever already accepted a notice is an older account). */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class WelcomeStep(private val profiles: UserProfileRepository) : OnboardingStep {
    override val id = ID
    override val order = 0

    override suspend fun isDone(seen: Set<String>) = ID in seen || profiles.current()?.consent != null

    @Composable
    override fun Content(onDone: () -> Unit) {
        // The welcome takes the whole window, whoever draws it.
        val fullScreen by rememberUpdatedState(LocalStepFullScreen.current)
        DisposableEffect(Unit) {
            fullScreen(true)
            onDispose { fullScreen(false) }
        }
        val state = WelcomeState(firstName = profiles.current()?.firstName.orEmpty())
        val actions = WelcomeActions(onStart = onDone, onSkip = LocalStepControls.current.onSkip)
        screenDesign<WelcomeDesign>()?.Content(state, actions) ?: WelcomePage(state, actions)
    }

    companion object {
        const val ID = "welcome"
    }
}

/** Privacy notice: required (like confirming the email). It appears again if [PrivacyNotice.REQUIRED] goes up. */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class PrivacyStep(private val profiles: UserProfileRepository) : OnboardingStep {
    override val id = "privacy"
    override val order = 10
    override val required = true

    override suspend fun isDone(seen: Set<String>) = PrivacyNotice.accepted(profiles.current()?.consent?.version)

    @Composable
    override fun Content(onDone: () -> Unit) {
        val viewModel: PrivacyViewModel = metroViewModel()
        val uiState by viewModel.state.collectAsStateWithLifecycle()
        val state = PrivacyState(
            summary = PrivacyNotice.summary,
            notes = PrivacyNotice.notes,
            full = PrivacyNotice.full,
            accepted = uiState.accepted,
            working = uiState.working,
            error = uiState.error,
        )
        val actions = PrivacyActions(onToggle = viewModel::toggle, onAccept = { viewModel.accept(onDone) }, onDecline = viewModel::signOut)
        screenDesign<PrivacyDesign>()?.Content(state, actions) ?: PrivacyPage(state, actions)
    }
}

data class PrivacyUiState(val accepted: Boolean = false, val working: Boolean = false, val error: String? = null)

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class PrivacyViewModel(private val profiles: UserProfileRepository, private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(PrivacyUiState())
    val state: StateFlow<PrivacyUiState> = _state.asStateFlow()

    fun toggle() = _state.update { it.copy(accepted = !it.accepted, error = null) }

    /** Accepts the notice. Consent for sensitive data, if the project has any, is asked for separately. */
    fun accept(onDone: () -> Unit) {
        if (!_state.value.accepted || _state.value.working) return
        _state.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            val sensitive = profiles.current()?.consent?.sensitive ?: false
            when (profiles.acceptConsent(PrivacyNotice.VERSION, sensitive)) {
                is Outcome.Success -> {
                    _state.update { it.copy(working = false) }
                    onDone()
                }
                is Outcome.Failure -> _state.update { it.copy(working = false, error = Texts.Access.Privacy.saveFailed) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.logout() }
    }
}

// ---------- Pieces shared by the onboarding screens ----------

/**
 * Skeleton of a step screen: title, subtitle, scrolling content and the buttons below. The steps of this module use it;
 * those of other modules build their own with the same measures.
 */
@Composable
internal fun StepPage(
    title: String,
    subtitle: String,
    primary: String,
    onPrimary: () -> Unit,
    primaryEnabled: Boolean = true,
    working: Boolean = false,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    header: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = KeelTheme.colors
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Column(Modifier.padding(horizontal = Spacing.s, vertical = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                header()
                Text(title, style = KeelTheme.typography.headlineMedium, color = colors.textPrimary.color)
                Text(subtitle, style = KeelTheme.typography.bodyLarge, color = colors.textSecondary.color)
            }
            content()
            Spacer(Modifier.height(Spacing.s))
        }
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            KeelButton(ButtonModel(primary, enabled = primaryEnabled, loading = working), onClick = onPrimary)
            if (secondary != null) KeelButton(ButtonModel(secondary, style = ButtonStyle.Text), onClick = onSecondary)
        }
    }
}

/** A row with an icon in its box, title and detail: what the app brings (welcome) or what the person chose (summary). */
@Composable
internal fun IconRow(icon: ImageVector?, title: String, subtitle: String, valueFirst: Boolean = false) {
    val colors = KeelTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.s + Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, contentDescription = null, tint = colors.actionPrimary.color, modifier = Modifier.size(22.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (valueFirst) {
                Text(subtitle, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color)
                Text(title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
            } else {
                Text(title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
                Text(subtitle, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color)
            }
        }
    }
}
