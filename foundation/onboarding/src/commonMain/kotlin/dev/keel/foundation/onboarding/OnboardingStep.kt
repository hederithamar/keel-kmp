package dev.keel.foundation.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds

/**
 * An onboarding step (after sign-up or the first sign-in). Each feature contributes its own with
 * `@Provides @IntoSet`: the one that carries the branches contributes «Tu sucursal»; the notices one, «Tus avisos». An app without that
 * module does not show its step.
 *
 * Only the missing steps are shown ([isDone] false), in order ([order]). Optional ones have "Ahora no": when
 * skipped or finished they are marked as seen on the account and are not offered again (see `UserProfile.onboarding`).
 */
interface OnboardingStep {
    /** Stable: it is saved as seen in the profile. */
    val id: String

    /**
         * Lower first, with no repeats (it also orders the profile's «Tu experiencia»). The base's: suspended account -1
         * (before everything), welcome 0, confirm email 5, privacy notice 10, notices 36. Leave gaps between yours.
         */
    val order: Int

    /** It can be offered on this platform (e.g. reminders do not exist on desktop). If not, it is not even shown. */
    val available: Boolean get() = true

    /** Mandatory: it cannot be skipped to enter (the privacy notice). The others can be skipped. */
    val required: Boolean get() = false

    /** It is already done (or already seen): it is not shown. [seen] are the steps the person already saw or skipped. */
    suspend fun isDone(seen: Set<String>): Boolean

    /**
         * Row in Profile › Tu experiencia with what is saved, which opens only this step (branch, group, reminder);
         * null = it does not appear in the profile.
         */
    suspend fun profileShortcut(): ProfileShortcut? = null

    /** A line for the final summary («Tu sucursal» → «Centro»); null if there is nothing to show. */
    suspend fun summary(): Pair<String, String>? = null

    /** The icon of its line in the summary, by `KeelIcons` name ("branch"); null = no icon. */
    val summaryIcon: String? get() = null

    /** Whether its line also goes in the figures of the «Todo listo» hero. A yes-or-no permission goes only in the list below. */
    val summaryInHero: Boolean get() = true

    /**
         * The step's screen, with no progress bar or "Ahora no" (onboarding puts them). [onDone] when finished.
         * It is opened again from its row in Profile › Tu experiencia ([profileShortcut]).
         */
    @Composable
    fun Content(onDone: () -> Unit)
}

/**
 * For a step screen that takes up everything (its own header and its back): call with `true` while it is in view
 * and with `false` when leaving. Onboarding removes its bar and its margins.
 */
val LocalStepFullScreen = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

/**
 * Where the person is among the steps ([index] of [total], from 0) and how they get out of this one. What is null is not
 * offered: there is no [onBack] on the first step nor [onSkip] on a required one; [onClose] is for a step opened from Profile.
 */
@Immutable
class StepControls(
    val index: Int = 0,
    val total: Int = 0,
    val onBack: (() -> Unit)? = null,
    val onSkip: (() -> Unit)? = null,
    val onClose: (() -> Unit)? = null,
)

/** The [StepControls] of the step in view, for a full-screen one that draws them itself. */
val LocalStepControls = staticCompositionLocalOf { StepControls() }

/** A full-screen step's back ([LocalStepFullScreen]): the previous step or, from Profile, close. */
val LocalStepBack = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * A profile row: [title], what was chosen ([value]) and [icon] (a `KeelIcons` name). If nothing is chosen yet, [value]
 * is the text that says so («Sin elegir») and [chosen] is false: whoever needs to know asks [chosen], not comparing the text.
 */
data class ProfileShortcut(val title: String, val value: String, val icon: String, val chosen: Boolean = true)

/** Declares the Set so that an app without steps also compiles. */
@ContributesTo(AppScope::class)
interface OnboardingBindings {
    @Multibinds(allowEmpty = true)
    val onboardingSteps: Set<OnboardingStep>
}
