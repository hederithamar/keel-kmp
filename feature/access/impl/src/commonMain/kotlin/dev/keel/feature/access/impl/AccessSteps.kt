package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.keel.foundation.designsystem.component.KeelPanel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelMarkIcon
import dev.keel.foundation.designsystem.component.KeelBrandSheet
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.KeelBackdrop
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.rememberEntrance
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
import androidx.compose.runtime.rememberCoroutineScope
import dev.keel.foundation.onboarding.OnboardingPage
import dev.keel.foundation.designsystem.component.KeelTypeRowCard
import dev.keel.foundation.designsystem.component.KeelTileRowDivider
import dev.keel.foundation.designsystem.component.KeelSheetLabel
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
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
        WelcomePage(name = profiles.current()?.firstName.orEmpty(), onStart = onDone)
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
        val state by viewModel.state.collectAsStateWithLifecycle()
        val colors = KeelTheme.colors
        var full by rememberSaveable { mutableStateOf(false) }
        // What we do with your data in a card (the summary), the project's own part, and the checkbox.
        OnboardingPage(
            eyebrow = Texts.Access.Privacy.eyebrow,
            title = Texts.Access.Privacy.title,
            detail = Texts.Access.Privacy.detail,
            motif = MOTIF_DOTS,
            bottom = {
                KeelButton(ButtonModel(Texts.Access.Privacy.accept, enabled = state.accepted, loading = state.working), onClick = { viewModel.accept(onDone) })
                KeelButton(ButtonModel(Texts.Access.Privacy.decline, style = ButtonStyle.Text), onClick = viewModel::signOut)
            },
        ) {
            KeelTypeRowCard {
                PrivacyNotice.summary.forEachIndexed { i, line ->
                    if (i > 0) KeelTileRowDivider(withTile = false)
                    Text(line, style = KeelTheme.typography.bodyMedium, color = colors.textPrimary.color, modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s + Spacing.xs))
                }
            }
            if (PrivacyNotice.notes.isNotEmpty()) KeelSheetLabel(Texts.Access.Privacy.also)
            PrivacyNotice.notes.forEach { line -> Text(line, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
            Text(
                if (full) Texts.Access.Privacy.hideFull else Texts.Access.Privacy.readFull,
                style = KeelTheme.typography.labelLarge,
                color = colors.actionPrimary.color,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { full = !full }.padding(vertical = Spacing.s),
            )
            AnimatedVisibility(full) { Text(PrivacyNotice.full, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { viewModel.toggle() },
                verticalAlignment = Alignment.Top,
            ) {
                Checkbox(state.accepted, onCheckedChange = { viewModel.toggle() }, colors = CheckboxDefaults.colors(checkedColor = colors.actionPrimary.color))
                Text(
                    Texts.Access.Privacy.agree,
                    style = KeelTheme.typography.bodyMedium,
                    color = colors.textPrimary.color,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            state.error?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.error.color) }
        }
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
