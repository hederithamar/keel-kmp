package dev.keel.feature.access.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.onboarding.StartLine
import dev.keel.foundation.onboarding.StartWelcome
import dev.keel.foundation.onboarding.StepControls

/**
 * How what goes around each onboarding step is drawn (the progress, going back, "Not now"), when a project does not want the
 * base's (a [ScreenDesign]). Which steps there are, their order, what is skipped and what was already seen stay in the base.
 * Each step draws itself: those of the base also have their design ([WelcomeDesign], [PrivacyDesign], [VerifyEmailDesign]).
 *
 * It takes the whole window, behind the system bars and the keyboard, and places [Content]'s `step` once. With
 * [OnboardingState.fullScreen], the step brings its own header: it gets the whole window and nothing around it.
 */
interface OnboardingDesign : ScreenDesign {
    override val screen get() = OnboardingDesign::class

    @Composable
    fun Content(state: OnboardingState, controls: StepControls, step: @Composable (Modifier) -> Unit)
}

@Immutable
data class OnboardingState(
    /** The `id` of the step in view. */
    val stepId: String = "",
    /** The step asked for the whole window (`LocalStepFullScreen`). */
    val fullScreen: Boolean = false,
)

/** How "All set", the end of onboarding, is drawn (a [ScreenDesign]). */
fun interface OnboardingSummaryDesign : ScreenDesign {
    override val screen get() = OnboardingSummaryDesign::class

    @Composable
    fun Content(state: OnboardingSummaryState, actions: OnboardingSummaryActions)
}

/** What the person chose in a step: [icon] is a `KeelIcons` name. [highlight]: it is worth showing large, not a mere yes or no. */
@Immutable
data class ChosenLine(val icon: String?, val label: String, val value: String, val highlight: Boolean = true)

@Immutable
data class OnboardingSummaryState(
    /** Empty if it is not known. */
    val firstName: String = "",
    val chosen: List<ChosenLine> = emptyList(),
    /** "To get started" (the project's `StartSuggestions`), with its title; empty = show [chosen]. */
    val start: List<StartLine> = emptyList(),
    val startTitle: String = "",
    /** Only for someone just looking around (no branch). */
    val welcome: StartWelcome? = null,
    /** The note at the bottom, already in the person's language. */
    val note: String = "",
    /** They came from Profile to change their choices, not to enter for the first time. */
    val editing: Boolean = false,
)

@Immutable
class OnboardingSummaryActions(
    val onEnter: () -> Unit,
    /** Enter and then open what a row leads to ([StartLine.action]). */
    val onOpen: (action: String) -> Unit,
)

/** How asking for the access code of a closed app is drawn (a [ScreenDesign]). */
fun interface AccessCodeDesign : ScreenDesign {
    override val screen get() = AccessCodeDesign::class

    @Composable
    fun Content(state: AccessCodeState, actions: AccessCodeActions)
}

@Immutable
data class AccessCodeState(
    /** Whether they have access could not be checked: there is no code to ask for, only trying again or signing out. */
    val offline: Boolean = false,
    val code: String = "",
    /** The code is long enough to try it. */
    val complete: Boolean = false,
    val working: Boolean = false,
    val error: String? = null,
)

@Immutable
class AccessCodeActions(
    val onCode: (String) -> Unit,
    val onSubmit: () -> Unit,
    /** Check again whether they have access ([AccessCodeState.offline]). */
    val onRetry: () -> Unit,
    val onSignOut: () -> Unit,
)
