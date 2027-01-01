package dev.keel.feature.profile.impl.motion

import dev.keel.foundation.common.Texts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.keel.foundation.common.MotionPreference
import dev.keel.feature.profile.api.ChoiceActions
import dev.keel.feature.profile.api.ChoiceOption
import dev.keel.feature.profile.api.ChoiceState
import dev.keel.feature.profile.impl.ui.ChoiceScreen
import dev.keel.foundation.domain.MotionSettings
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Profile › Your experience › Animations: automatic (as the phone asks), reduced or off. It is not offered in
 * onboarding ([isDone] always): it only lives in the profile. The change shows at once (the shell passes it to the theme).
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class AnimationsStep(private val settings: MotionSettings) : OnboardingStep {
    override val id = "animaciones"
    override val order = 60

    override suspend fun isDone(seen: Set<String>) = true

    override suspend fun profileShortcut() = ProfileShortcut(title = Texts.Profile.Animations.title, value = settings.preference.value.label, icon = "sliders")

    @Composable
    override fun Content(onDone: () -> Unit) {
        val current by settings.preference.collectAsState()
        ChoiceScreen(
            ChoiceState(
                id = id,
                title = Texts.Profile.Animations.title,
                text = Texts.Profile.Animations.text,
                options = MotionPreference.entries.map { ChoiceOption(it.name.lowercase(), it.label, it.detail, selected = it == current) },
                note = Texts.Profile.Animations.systemNote,
            ),
            ChoiceActions(onChoose = { option -> settings.set(MotionPreference.entries.first { it.name.lowercase() == option.id }) }, onDone = onDone),
        )
    }
}
