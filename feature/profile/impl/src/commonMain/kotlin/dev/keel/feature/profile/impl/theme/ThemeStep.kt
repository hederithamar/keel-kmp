package dev.keel.feature.profile.impl.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.ThemePreference
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.ThemeSettings
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Profile › The app › Appearance: light, dark or like the phone. It is not offered in onboarding ([isDone] always): the
 * app already starts as the project says (`app.theme`). The change shows at once, without leaving the screen. Each
 * option carries a stable id for end-to-end tests: `<step id>.<option>` (`apariencia.light`).
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class ThemeStep(private val settings: ThemeSettings) : OnboardingStep {
    override val id = "apariencia"
    override val order = 59

    override suspend fun isDone(seen: Set<String>) = true

    override suspend fun profileShortcut() =
        ProfileShortcut(title = Texts.Profile.Theme.title, value = settings.preference.value.label, icon = "sliders")

    @Composable
    override fun Content(onDone: () -> Unit) {
        val colors = KeelTheme.colors
        val current by settings.preference.collectAsState()
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                Column(Modifier.padding(horizontal = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(Texts.Profile.Theme.title, style = KeelTheme.typography.headlineMedium, color = colors.textPrimary.color)
                    Text(Texts.Profile.Theme.text, style = KeelTheme.typography.bodyLarge, color = colors.textSecondary.color)
                }
                KeelPanel(modifier = Modifier.fillMaxWidth()) {
                    ThemePreference.entries.forEachIndexed { i, option ->
                        if (i > 0) KeelDivider()
                        KeelListRow(
                            title = option.label,
                            subtitle = if (option == ThemePreference.System) Texts.Profile.Theme.systemDetail else null,
                            onClick = { settings.set(option) },
                            modifier = Modifier.testTag("$id.${option.name.lowercase()}"),
                            contentPadding = PaddingValues(vertical = Spacing.s),
                            trailing = {
                                RadioButton(
                                    selected = current == option,
                                    onClick = { settings.set(option) },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.actionPrimary.color, unselectedColor = colors.border.color),
                                )
                            },
                        )
                    }
                }
            }
            KeelButton(ButtonModel(Texts.Common.done), onClick = onDone, modifier = Modifier.padding(Spacing.m))
        }
    }
}

internal val ThemePreference.label: String
    get() = when (this) {
        ThemePreference.System -> Texts.Profile.Theme.system
        ThemePreference.Light -> Texts.Profile.Theme.light
        ThemePreference.Dark -> Texts.Profile.Theme.dark
    }
