package dev.keel.foundation.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How Profile › Notices is drawn (a [ScreenDesign]), inside the onboarding frame. Keeping what was chosen, the topics and the phone's
 * permission stay in the base.
 */
fun interface NoticesDesign : ScreenDesign {
    override val screen get() = NoticesDesign::class

    @Composable
    fun Content(state: NoticesState, actions: NoticesActions)
}

/** What there is to show: the three kinds of notices, on or off. */
@Immutable
data class NoticesState(
    val general: Boolean = true,
    val branch: Boolean = true,
    val groups: Boolean = true,
    /** Their branch; null if they have not chosen one. */
    val branchName: String? = null,
    /** They belong to some group: without one, those notices have nobody to come from. */
    val hasGroups: Boolean = false,
    val saving: Boolean = false,
    /** It could not be saved. */
    val failed: Boolean = false,
    /** It was saved, but the phone does not let notices be shown: [NoticesActions.onOpenSettings]. */
    val denied: Boolean = false,
)

/** What the person can do. Nothing is kept until [onSave], which asks for the phone's permission if it is needed. */
@Immutable
class NoticesActions(
    val onGeneral: (Boolean) -> Unit,
    val onBranch: (Boolean) -> Unit,
    val onGroups: (Boolean) -> Unit,
    val onSave: () -> Unit,
    /** The phone's settings for this app's notices. */
    val onOpenSettings: () -> Unit,
    val onDone: () -> Unit,
)
