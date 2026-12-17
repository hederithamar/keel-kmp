package dev.keel.feature.profile.impl.navigation

import dev.keel.foundation.navigation.NavScreens
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import dev.keel.feature.profile.impl.ui.HiddenContentScreen
import dev.keel.feature.profile.api.HiddenContentRoute
import dev.keel.foundation.designsystem.motion.KeelSharedDestination
import dev.keel.foundation.model.SavedItem
import dev.keel.feature.profile.api.ProfileRoute
import dev.keel.feature.profile.api.SavedRoute
import dev.keel.feature.profile.api.WhatsNewRoute
import dev.keel.feature.profile.impl.ui.WhatsNewScreen
import dev.keel.feature.profile.impl.ui.SavedScreen
import dev.keel.feature.profile.impl.ui.ProfileScreen

/**
 * Profile with a session, or the invitation to create an account in guest mode ([onSignIn], [onRegister]).
 * [onOpenRoles], if the app provides it, adds "My roles" (invitation codes, branches in charge). [onOpenStep] opens
 * an onboarding step from its row (your branch, your groups, notices). [onOpenAction] opens the rest of what is
 * tapped in Profile (the segments, the title on top, the bell) like the rest of the app; true if it opened it.
 */
fun NavScreens.profileScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    onOpenRoles: (() -> Unit)? = null,
    onOpenStep: ((stepId: String) -> Unit)? = null,
    onOpenSavedItems: (() -> Unit)? = null,
    onOpenWhatsNew: (() -> Unit)? = null,
    onOpenHiddenItems: (() -> Unit)? = null,
    onOpenAction: ((String) -> Boolean)? = null,
) {
    screen<ProfileRoute> {
        // Profile follows the last segment like one more: it enters sideways and the bar stays; it does not grow from your avatar
        // (that growth, mixed with the slide, did not look smooth).
        KeelSharedDestination(LocalNavAnimatedContentScope.current, null) {
        ProfileScreen(
            onBack = onBack,
            onSignIn = onSignIn,
            onRegister = onRegister,
            onOpenRoles = onOpenRoles,
            onOpenStep = onOpenStep,
            onOpenSavedItems = onOpenSavedItems,
            onOpenWhatsNew = onOpenWhatsNew,
            onOpenHiddenItems = onOpenHiddenItems,
            onOpenAction = onOpenAction,
        )
        }
    }
}

/** Profile › Saved. [onOpen] opens what was saved as the rest of the app opens it (the app decides where it goes). */
fun NavScreens.savedScreen(onBack: () -> Unit, onOpen: (SavedItem) -> Unit) {
    screen<SavedRoute> { SavedScreen(onBack = onBack, onOpen = onOpen) }
}

/** Profile › Hidden content. */
fun NavScreens.hiddenContentScreen(onBack: () -> Unit) {
    screen<HiddenContentRoute> { HiddenContentScreen(onBack = onBack) }
}

/** Profile › What's new. [onAction] opens an item ("See it") like the rest of the app. */
fun NavScreens.whatsNewScreen(onBack: () -> Unit, onAction: (String) -> Unit) {
    screen<WhatsNewRoute> { WhatsNewScreen(onBack = onBack, onAction = onAction) }
}
