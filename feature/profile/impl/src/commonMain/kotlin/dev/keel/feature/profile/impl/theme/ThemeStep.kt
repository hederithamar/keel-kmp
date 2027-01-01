package dev.keel.feature.profile.impl.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.ThemePreference
import dev.keel.feature.profile.api.ChoiceActions
import dev.keel.feature.profile.api.ChoiceOption
import dev.keel.feature.profile.api.ChoiceState
import dev.keel.feature.profile.impl.ui.ChoiceScreen
import dev.keel.foundation.domain.ThemeSettings
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Profile › The app › Appearance: light, dark or like the phone. It is not offered in onboarding ([isDone] always): the
 * app already starts as the project says (`app.theme`). The change shows at once, without leaving the screen.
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
        val current by settings.preference.collectAsState()
        ChoiceScreen(
            ChoiceState(
                id = id,
                title = Texts.Profile.Theme.title,
                text = Texts.Profile.Theme.text,
                options = ThemePreference.entries.map {
                    ChoiceOption(it.name.lowercase(), it.label, Texts.Profile.Theme.systemDetail.takeIf { _ -> it == ThemePreference.System }, selected = it == current)
                },
            ),
            ChoiceActions(onChoose = { option -> settings.set(ThemePreference.entries.first { it.name.lowercase() == option.id }) }, onDone = onDone),
        )
    }
}

internal val ThemePreference.label: String
    get() = when (this) {
        ThemePreference.System -> Texts.Profile.Theme.system
        ThemePreference.Light -> Texts.Profile.Theme.light
        ThemePreference.Dark -> Texts.Profile.Theme.dark
    }
