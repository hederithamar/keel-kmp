package dev.keel.app

import dev.keel.foundation.designsystem.layout.ScrollToTopRequests
import androidx.navigation3.runtime.NavKey
import dev.keel.foundation.navigation.Navigator
import androidx.compose.runtime.Composable
import dev.keel.apps.shell.openProfile
import dev.keel.foundation.dashboard.AppSideNav
import dev.keel.feature.home.api.HomeRoute
import dev.keel.feature.profile.api.ProfileRoute

/** The side bar goes on everything inside the app, except startup and access ([outside]). */
internal fun sideNavAt(route: NavKey): Boolean = !outside(route)

/**
 * The side bar of large screens. The chosen destination is the last hub segment in the stack; tapping one
 * goes back to it without stacking another.
 */
@Composable
internal fun AppSideNav(navigator: Navigator, extended: Boolean) {
    val atProfile = navigator.current is ProfileRoute
    val selected = navigator.stack.asReversed().firstNotNullOfOrNull(::hubSegment)?.takeIf { it < PROFILE_SEGMENT }
    AppSideNav(
        selected = selected.takeIf { !atProfile },
        onSelect = { index, item -> openSegment(navigator, index, item.action) },
        onProfileClick = { navigator.openProfile() },
        extended = extended,
        profileSelected = atProfile,
    )
}

/**
 * Opens the bar's segment [index]: Home goes back to it; the others open on top of Home, only once. If
 * you are already on it, it scrolls to the top of the screen.
 */
private fun openSegment(navigator: Navigator, index: Int, action: String?) {
    val route = if (index == 0) HomeRoute else action?.let(::routeOf) ?: return
    // Tapping the section you are already on scrolls to the top of its screen.
    if (navigator.current == route) {
        ScrollToTopRequests.request()
        return
    }
    if (index == 0) navigator.backTo(HomeRoute) else navigator.goOver(HomeRoute, route)
}
