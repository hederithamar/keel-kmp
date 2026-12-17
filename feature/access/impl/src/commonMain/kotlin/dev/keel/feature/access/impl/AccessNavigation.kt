package dev.keel.feature.access.impl

import dev.keel.foundation.navigation.NavScreens
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.CompositionLocalProvider
import dev.keel.foundation.designsystem.component.LocalSplashLeaving
import dev.keel.feature.access.api.AccessRoute
import dev.keel.feature.access.api.ExperienceRoute

/**
 * [AccessRoute]: onboarding after login (only the pending steps); when done, [onGranted].
 * A "to get started" row of "All set" ends the same way and then opens its action with [onOpenAction].
 * [ExperienceRoute]: the optional steps again; with `stepId`, only that one (a row of Profile › Your experience); when done, [onClose].
 */
fun NavScreens.accessScreen(onGranted: () -> Unit, onClose: () -> Unit = {}, onOpenAction: (String) -> Unit = {}) {
    // Enters without a fade: it starts with the same brand splash as startup, so the handover goes unnoticed.
    // On exit it stays opaque underneath while home appears on top: the transition goes from the brand color to home, without the light veil
    // that cross-fading two screens at once over the window background leaves. `AppShell` sets both (NavMotion).
    screen<AccessRoute> {
        val leaving = LocalNavAnimatedContentScope.current.transition.targetState == EnterExitState.PostExit
        CompositionLocalProvider(LocalSplashLeaving provides leaving) {
            OnboardingScreen(editing = false, onFinish = onGranted, onOpen = onOpenAction)
        }
    }
    screen<ExperienceRoute> { route ->
        OnboardingScreen(editing = true, only = route.stepId, onFinish = onClose, onOpen = onOpenAction)
    }
}
