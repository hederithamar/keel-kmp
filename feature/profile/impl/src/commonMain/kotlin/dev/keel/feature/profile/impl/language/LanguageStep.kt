package dev.keel.feature.profile.impl.language

import dev.keel.foundation.common.Texts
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
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.LanguageSettings
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Profile › Your experience › Language: the phone's or one of those the app brings. It is not offered in onboarding
 * ([isDone] always): the app already starts in the phone's language. The change shows at once (the shell repaints
 * the app in the new language).
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class LanguageStep(private val settings: LanguageSettings) : OnboardingStep {
    override val id = "idioma"
    override val order = 61

    /** Only if the app ships more than one language (`config/texts/project/languages.toml`): otherwise there is nothing to choose. */
    override val available: Boolean get() = Texts.languages.size > 1

    override suspend fun isDone(seen: Set<String>) = true

    override suspend fun profileShortcut() =
        ProfileShortcut(title = Texts.Profile.Language.title, value = languageName(settings.chosen.value), icon = "sliders")

    @Composable
    override fun Content(onDone: () -> Unit) {
        val colors = KeelTheme.colors
        val current by settings.chosen.collectAsState()
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                Column(Modifier.padding(horizontal = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(Texts.Profile.Language.title, style = KeelTheme.typography.headlineMedium, color = colors.textPrimary.color)
                    Text(
                        Texts.Profile.Language.text,
                        style = KeelTheme.typography.bodyLarge,
                        color = colors.textSecondary.color,
                    )
                }
                KeelPanel(modifier = Modifier.fillMaxWidth()) {
                    (listOf<String?>(null) + Texts.languages).forEachIndexed { i, option ->
                        if (i > 0) KeelDivider()
                        KeelListRow(
                            title = languageName(option),
                            subtitle = if (option == null) Texts.Profile.Language.phoneDetail else null,
                            onClick = { settings.set(option) },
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

/** What a language is called, said in that language ("Español", "English"); `null` is the phone's. */
internal fun languageName(code: String?): String =
    if (code == null) Texts.Profile.Language.phone else Texts.languageNames.getOrNull(Texts.languages.indexOf(code)) ?: code.uppercase()
