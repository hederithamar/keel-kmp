package dev.keel.feature.startup.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How the brand wait is drawn, when a project does not want the base's (a [ScreenDesign]): while the app starts, while
 * onboarding gets ready and while an account is deleted. It is the same one in the three so that going from one to another
 * does not show. What is being waited for stays in the base.
 *
 * It takes the whole window. The system's own startup screen goes before it, with the brand color of `identity.properties`:
 * starting with that color makes the handover go unnoticed.
 */
fun interface StartupDesign : ScreenDesign {
    override val screen get() = StartupDesign::class

    @Composable
    fun Content(state: StartupState, actions: StartupActions)
}

/** What there is to show. */
@Immutable
data class StartupState(
    /** What is being waited for or, if it [failed], what went wrong; already in the person's language. */
    val message: String,
    /** How much is done, from 0 to 1; null = it is not known. */
    val progress: Float? = null,
    val failed: Boolean = false,
)

/** What the person can do. */
@Immutable
class StartupActions(
    /** Try again; null while there is nothing to retry. */
    val onRetry: (() -> Unit)? = null,
)
