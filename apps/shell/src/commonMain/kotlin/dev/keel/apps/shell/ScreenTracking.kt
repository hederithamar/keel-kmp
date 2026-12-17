package dev.keel.apps.shell

import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavKey
import dev.keel.foundation.navigation.NavScreens
import dev.keel.foundation.navigation.Navigator
import dev.keel.foundation.common.attempt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.remember
import dev.keel.foundation.activity.ActivityItem
import dev.keel.foundation.activity.ActivityJournal
import dev.keel.foundation.activity.ActivityRules
import dev.keel.foundation.activity.VisitTimer
import dev.keel.foundation.domain.AnalyticsEvents
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.feature.access.api.AccessRoute
import dev.keel.feature.access.api.ExperienceRoute
import dev.keel.feature.login.api.LoginRoute
import dev.keel.feature.profile.api.ProfileRoute
import dev.keel.feature.profile.api.WhatsNewRoute
import dev.keel.feature.register.api.RegisterRoute
import dev.keel.feature.startup.api.StartupRoute

/**
 * A screen for `screen_view`: [name] the screen in words ("profile", "notice") and [content] what was opened in it
 * (the id of a content screen); never the person's data.
 *
 * The person's activity diary (foundation:activity) notes the same, on their phone. [own] is what was opened when that
 * **must not** go to analytics (which branch they saw): it only reaches the diary.
 */
data class TrackedScreen(val name: String, val content: String? = null, val own: String? = null) {
    /** What the diary notes: the visit to the screen and, if it shows something in particular, that. */
    internal fun items(): List<ActivityItem> = listOfNotNull(
        ActivityItem(ActivityRules.SCREEN, name),
        (own ?: content)?.let { ActivityItem(name, it) },
    )
}

/** The frame's screens (access and profile); startup does not count as a screen. */
val shellScreens = ScreenNames {
    skip<StartupRoute>()
    screen<LoginRoute>("sign-in")
    screen<RegisterRoute>("sign-up")
    screen<AccessRoute>("onboarding")
    screen<ProfileRoute>("profile")
    screen<ExperienceRoute>("your-experience")
    // It keeps the name it was already measured with.
    screen<WhatsNewRoute>("whats-new")
}

/**
 * The name of [route] for the frame; the one nobody named comes out with its class's ([fallbackScreen]), read from the
 * name it is saved with ([name]) and not from the class, which R8 renames.
 */
internal fun shellScreen(route: NavKey, name: String?): TrackedScreen? =
    if (route in shellScreens) shellScreens.of(route) else name?.let { fallbackScreen(routeNameOf(it)) }

/**
 * Sends `screen_view` every time the screen changes, and carries the time of each visit to the person's diary
 * ([VisitTimer]: only with the app in front, and only what meets its rule). When the app leaves the front it calls
 * [onLeaveApp] (upload the diary to the account). The app is a single activity: without this Firebase only sees
 * "MainActivity" (and automatic screen measurement is off in the manifest). [screens] names the app's routes
 * (those it does not name fall to [shellScreen]).
 */
@Composable
internal fun TrackScreens(
    navigator: Navigator,
    navScreens: NavScreens,
    analytics: AnalyticsTracker,
    journal: ActivityJournal,
    onLeaveApp: () -> Unit,
    screens: (NavKey) -> TrackedScreen?,
) {
    val name by rememberUpdatedState(screens)
    val leaveApp by rememberUpdatedState(onLeaveApp)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val visits = remember(journal) { VisitTimer(journal) }
    LaunchedEffect(navigator, analytics, lifecycle, visits) {
        var last: String? = null
        // Firebase discards a screen_view if the app is not in front (e.g. on startup): it waits for it to be.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        try {
        snapshotFlow { navigator.stack.size to navigator.current }.collect { (depth, route) ->
            if (route == null) return@collect
            val screen = attempt { name(route) }.getOrNull() ?: shellScreen(route, navScreens.serialNameOf(route))
            if (screen == null) {
                visits.leave()
                return@collect
            }
            // A same destination emitted again (on returning from the background) does not count twice; the same screen opened
            // higher in the stack is another visit.
            val key = "$depth:$route"
            // On returning from the background the same destination arrives: the visit continues, it does not start another.
            visits.enter(key, screen.items())
            if (key == last) return@collect
            last = key
            analytics.track(
                AnalyticsEvents.SCREEN_VIEW,
                buildMap {
                    put("screen_name", screen.name)
                    put("screen_class", screen.name)
                    screen.content?.let { put("content", it) }
                },
            )
        }
        } finally {
            // The app left the front (or the screen was closed): the time does not keep running.
            visits.pause()
            // And what was noted goes up to their account (ActivitySync.push).
            leaveApp()
        }
        }
    }
}
