package dev.keel.app

import androidx.navigation3.runtime.NavKey
import dev.keel.foundation.navigation.Navigator
import dev.keel.apps.shell.openProfile
import dev.keel.foundation.dashboard.ContentRoute
import dev.keel.foundation.model.ActionUri
import dev.keel.feature.home.api.AllRoute
import dev.keel.feature.home.api.HomeRoute
import dev.keel.feature.profile.api.ProfileRoute
import dev.keel.feature.profile.api.SavedRoute
import dev.keel.feature.profile.api.WhatsNewRoute

/**
 * The only place that knows where each app action leads ("all", "saved", "screen/{id}"…). All screens
 * (home, profile, news, a notification) open with this, so the same thing opens the same way from anywhere. A new
 * action is added only here: a feature's is translated with what its `api` publishes.
 *
 * true if it opened it; false if it is not the app's (a link or something this version does not know): the caller decides what to
 * do with that.
 */
internal fun openAction(navigator: Navigator, action: String): Boolean {
    val route = routeOf(action)
    return when {
        // "Home" opens nothing: it goes back to the one already underneath.
        action == ActionUri.HOME -> true.also { navigator.backTo(HomeRoute) }
        action == ActionUri.PROFILE -> true.also { navigator.openProfile() }
        route != null -> true.also { navigator.go(route) }
        else -> false
    }
}

/** The screen that [action] opens; null if it is not the app's (or not a screen: "home" and "profile"). */
internal fun routeOf(action: String): NavKey? = when (action) {
    ActionUri.ALL -> AllRoute
    ActionUri.SAVED -> SavedRoute
    ActionUri.WHATS_NEW -> WhatsNewRoute
    // "screen/{id}": a content screen assembled by the server.
    else -> ActionUri.screenId(action)?.let { ContentRoute(it) }
}

/**
 * The place of each hub segment in the bar (Home 0 · Profile 1); null if [route] is not one. Between two
 * segments the content enters sideways instead of opening and going back.
 */
internal fun hubSegment(route: NavKey): Int? = when (route) {
    is HomeRoute -> 0
    is ProfileRoute -> PROFILE_SEGMENT
    else -> null
}

/** Profile's place in [hubSegment]: it is not a side-bar destination (it is the avatar below). */
internal const val PROFILE_SEGMENT = 1
