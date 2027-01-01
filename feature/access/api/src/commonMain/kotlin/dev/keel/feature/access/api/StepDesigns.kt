package dev.keel.feature.access.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.navigation.ScreenDesign

/** How the welcome, the first onboarding step, is drawn (a [ScreenDesign]). It takes the whole window, behind the system bars. */
fun interface WelcomeDesign : ScreenDesign {
    override val screen get() = WelcomeDesign::class

    @Composable
    fun Content(state: WelcomeState, actions: WelcomeActions)
}

@Immutable
data class WelcomeState(
    /** Empty if it is not known. */
    val firstName: String = "",
)

@Immutable
class WelcomeActions(
    val onStart: () -> Unit,
    /** Go past it; null if it is not offered. */
    val onSkip: (() -> Unit)? = null,
)

/**
 * How the privacy notice is drawn (a [ScreenDesign]), inside the onboarding frame. Which version is asked for, to whom, and
 * keeping what they accepted stay in the base.
 *
 * It is a legal notice: show the whole [PrivacyState.summary], let them read [PrivacyState.full], and let the person be the one
 * who ticks that they accept.
 */
fun interface PrivacyDesign : ScreenDesign {
    override val screen get() = PrivacyDesign::class

    @Composable
    fun Content(state: PrivacyState, actions: PrivacyActions)
}

@Immutable
data class PrivacyState(
    /** What we do with their data, one line per item. */
    val summary: List<String> = emptyList(),
    /** What is particular to the project, if anything. */
    val notes: List<String> = emptyList(),
    /** The full notice. */
    val full: String = "",
    /** They ticked that they read and accept it: without it, [PrivacyActions.onAccept] does nothing. */
    val accepted: Boolean = false,
    val working: Boolean = false,
    val error: String? = null,
)

@Immutable
class PrivacyActions(
    /** Ticks or unticks that they accept. */
    val onToggle: () -> Unit,
    val onAccept: () -> Unit,
    /** They don't accept: the session closes. */
    val onDecline: () -> Unit,
)

/** How "Confirm your email" is drawn (a [ScreenDesign]), inside the onboarding frame. On coming back from the email app the base checks by itself. */
fun interface VerifyEmailDesign : ScreenDesign {
    override val screen get() = VerifyEmailDesign::class

    @Composable
    fun Content(state: VerifyEmailState, actions: VerifyEmailActions)
}

/**
 * How the same thing is drawn later, on top of any screen, when the server rejects publishing something because the email is
 * not confirmed (a [ScreenDesign]). It is only placed while it has to be seen: a sheet or a dialog.
 */
fun interface VerifyToPublishDesign : ScreenDesign {
    override val screen get() = VerifyToPublishDesign::class

    @Composable
    fun Content(state: VerifyEmailState, actions: VerifyEmailActions)
}

@Immutable
data class VerifyEmailState(
    /** Where the link was sent; empty if it is not known. */
    val email: String = "",
    val working: Boolean = false,
    /** What happened on checking or resending, already in the person's language. */
    val message: String? = null,
    val isError: Boolean = false,
    /** Seconds left until another email can be requested; 0 = it can now. */
    val waitSeconds: Int = 0,
)

@Immutable
class VerifyEmailActions(
    /** "I confirmed it": checks it. */
    val onCheck: () -> Unit,
    val onResend: () -> Unit,
    /** Leave it: in onboarding, sign out to use another account; on top of a screen, close. */
    val onLeave: () -> Unit,
)
