package dev.keel.feature.profile.impl.language

import dev.keel.foundation.common.Texts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.keel.feature.profile.api.ChoiceActions
import dev.keel.feature.profile.api.ChoiceOption
import dev.keel.feature.profile.api.ChoiceState
import dev.keel.feature.profile.impl.ui.ChoiceScreen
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
        val current by settings.chosen.collectAsState()
        ChoiceScreen(
            ChoiceState(
                id = id,
                title = Texts.Profile.Language.title,
                text = Texts.Profile.Language.text,
                options = (listOf<String?>(null) + Texts.languages).map {
                    ChoiceOption(it ?: PHONE, languageName(it), Texts.Profile.Language.phoneDetail.takeIf { _ -> it == null }, selected = it == current)
                },
            ),
            ChoiceActions(onChoose = { option -> settings.set(option.id.takeIf { it != PHONE }) }, onDone = onDone),
        )
    }
}

/** The id of the option "the phone's", which has no language code. */
private const val PHONE = "phone"

/** What a language is called, said in that language ("Español", "English"); `null` is the phone's. */
internal fun languageName(code: String?): String =
    if (code == null) Texts.Profile.Language.phone else Texts.languageNames.getOrNull(Texts.languages.indexOf(code)) ?: code.uppercase()
