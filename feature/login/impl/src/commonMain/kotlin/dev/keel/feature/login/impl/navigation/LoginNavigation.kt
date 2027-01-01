package dev.keel.feature.login.impl.navigation

import dev.keel.foundation.navigation.NavScreens
import dev.keel.feature.login.api.LoginDesign
import dev.keel.feature.login.api.LoginRoute
import dev.keel.feature.login.impl.ui.LoginScreen

/**
 * Registers the feature's screen. The feature's exits are callbacks:
 * whoever mounts it (AppShell or the app) decides where to go, so login knows
 * neither sign-up nor home. [onExplore] shows "Explore without an account" (guest mode); null hides it.
 * [design] is the project's own screen; null draws the base's.
 */
fun NavScreens.loginScreen(
    onLoggedIn: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onExplore: (() -> Unit)? = null,
    design: LoginDesign? = null,
) {
    screen<LoginRoute> {
        LoginScreen(onLoggedIn = onLoggedIn, onNavigateToRegister = onNavigateToRegister, onExplore = onExplore, design = design)
    }
}
