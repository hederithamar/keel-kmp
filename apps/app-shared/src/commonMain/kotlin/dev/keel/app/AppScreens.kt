package dev.keel.app

import dev.keel.apps.shell.ScreenNames
import dev.keel.apps.shell.TrackedScreen
import dev.keel.foundation.dashboard.ContentRoute
import dev.keel.feature.home.api.AllRoute
import dev.keel.feature.home.api.HomeRoute
import dev.keel.feature.profile.api.SavedRoute
import dev.keel.feature.profile.api.WhatsNewRoute
import dev.keel.feature.roles.api.RolesRoute

/**
 * What each app screen is called in analytics (`screen_view`). Those with an id say what was opened in
 * `content` (content ids, never the person's). Each name is tied to its route's class ([ScreenNames]):
 * changing a name changes the metric.
 */
internal val appScreens = ScreenNames {
    screen<HomeRoute>("home")
    screen<AllRoute>("all")
    screen<SavedRoute>("saved")
    screen<WhatsNewRoute>("whats-new")
    screen<RolesRoute>("roles")
    screen<ContentRoute> { TrackedScreen("screen", it.screenId) }
    // The project's own (ProjectScreens.kt).
    projectScreenNames()
}
