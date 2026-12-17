package dev.keel.feature.startup.impl.navigation

import dev.keel.foundation.navigation.NavScreens
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.CompositionLocalProvider
import dev.keel.foundation.designsystem.component.LocalSplashLeaving
import dev.keel.feature.startup.api.StartupRoute
import dev.keel.feature.startup.impl.ui.StartupScreen

/** Splash. [onFinish] says whether there is a session: whoever mounts it decides to go to home or login. */
fun NavScreens.startupScreen(onFinish: (loggedIn: Boolean) -> Unit) {
    // On exit it stays opaque underneath while what comes next appears (access, login or home): cross-fading two screens at
    // once over the window's light background leaves a gray or white veil. `AppShell` sets that exit (NavMotion).
    screen<StartupRoute> {
        val leaving = LocalNavAnimatedContentScope.current.transition.targetState == EnterExitState.PostExit
        CompositionLocalProvider(LocalSplashLeaving provides leaving) {
            StartupScreen(onFinish = onFinish)
        }
    }
}
