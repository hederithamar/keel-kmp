package dev.keel.app

import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import dev.keel.apps.shell.AppShell
import dev.keel.apps.shell.openProfile
import dev.keel.foundation.common.attempt
import dev.keel.foundation.content.AppUpdateState
import dev.keel.foundation.dashboard.ContentRoute
import dev.keel.foundation.dashboard.contentScreen
import dev.keel.foundation.domain.AnalyticsEvents
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.notifications.NotificationLinks
import dev.keel.foundation.onboarding.tips.TipsHost
import dev.keel.feature.access.api.AccessRoute
import dev.keel.feature.access.api.ExperienceRoute
import dev.keel.feature.home.api.AllRoute
import dev.keel.feature.home.api.HomeRoute
import dev.keel.feature.home.impl.navigation.homeScreen
import dev.keel.feature.login.api.LoginRoute
import dev.keel.feature.profile.api.SavedRoute
import dev.keel.feature.roles.api.RolesRoute
import dev.keel.feature.roles.impl.rolesScreen
import dev.keel.feature.profile.api.WhatsNewRoute
import dev.keel.feature.profile.impl.navigation.savedScreen
import dev.keel.feature.profile.impl.navigation.whatsNewScreen
import dev.keel.feature.register.api.RegisterRoute
import dev.keel.feature.startup.api.StartupRoute
import kotlinx.coroutines.flow.first

/**
 * The app: the shell (startup, login, sign-up, onboarding, profile) and, as home, a hub assembled by the server. It is the
 * starting point of a project: leave in `build.gradle.kts` the features it carries and register their screens here.
 */
@Composable
fun KeelApp(graph: AppGraph) {
    // Which section each route opens: what the server turns off is not opened from anywhere.
    dev.keel.foundation.navigation.SectionGate.routeAction = ::sectionActionOf
    // Debug only (automated tests): sign in or out before painting the app, so it starts already with that account.
    var debugReady by remember { mutableStateOf(DebugLogin.pending == null) }
    if (!debugReady) {
        LaunchedEffect(Unit) {
            DebugLogin.apply(graph.authRepository)
            debugReady = true
        }
        return
    }
    val uriHandler = LocalUriHandler.current
    AppShell(
        graph = graph,
        homeRoute = HomeRoute,
        onOpenSavedItems = { it.go(SavedRoute) },
        onOpenRoles = { it.go(RolesRoute) },
        onOpenWhatsNew = { it.go(WhatsNewRoute) },
        onOpenAction = { navigator, action -> openAction(navigator, action) },
        screens = appScreens::of,
        hubSegment = ::hubSegment,
        sideNavAt = ::sideNavAt,
        sideNav = { navigator, extended -> AppSideNav(navigator, extended) },
        onNavigationReady = { navigator ->
            // The welcome tour or the news that applies, on top of home.
            val atHome = navigator.current is HomeRoute
            // With "Update the app" covering everything, nothing shows on top.
            val update by graph.appUpdates.state.collectAsState()
            val covered = update is AppUpdateState.Required || update is AppUpdateState.Upcoming
            TipsHost(graph.tips, atHome = atHome && !covered, onAction = { action -> openAction(navigator, action) }, onOpenWhatsNew = { navigator.go(WhatsNewRoute) })
            // Opened from a notification or a link: what it says is opened, but only once the person is inside
            // (session, privacy notice and access) and home finished appearing; before, the link was lost.
            val link by NotificationLinks.pending.collectAsState()
            val current = navigator.current
            LaunchedEffect(link, current) {
                val target = link ?: return@LaunchedEffect
                if (current == null || outside(current)) return@LaunchedEffect
                snapshotFlow { navigator.settled }.first { it }
                openAction(navigator, target)
                NotificationLinks.consume()
            }
            val opened by NotificationLinks.opened.collectAsState()
            LaunchedEffect(opened) {
                opened?.let {
                    graph.analytics.track(AnalyticsEvents.NOTIFICATION_OPEN, mapOf("type" to it))
                    NotificationLinks.openedHandled()
                }
            }
        },
    ) { navigator ->
        val back = { navigator.back(); Unit }
        val profile = { navigator.openProfile() }
        val openScreen = { screenId: String -> navigator.go(ContentRoute(screenId)); Unit }
        // A single way to open an action (Actions.kt): the same thing opens the same way from any screen.
        val open = { action: String -> openAction(navigator, action) }
        // What can also be a link (something saved): if it is not the app's, it opens in the system.
        val openOrLink = { action: String -> if (!open(action)) attempt { uriHandler.openUri(action) } }
        // A board opens its own content screens itself and counts it as "screen" in analytics.
        val fromDashboard = { action: String -> ActionUri.screenId(action) == null && open(action) }

        homeScreen(
            onOpenProfile = profile,
            onOpenFeature = { route -> navigator.go(route) },
            onOpenScreen = openScreen,
            onAction = fromDashboard,
            onBack = back,
        )
        contentScreen(onBack = back, onOpenProfile = profile, onOpenScreen = openScreen, onAction = fromDashboard)
        // Profile › What's new: "See it" opens each news item as on home.
        whatsNewScreen(onBack = back, onAction = { action -> open(action) })
        // Profile › Saved: each item opens as in the rest of the app; a saved link, in the system.
        savedScreen(onBack = back) { item -> openOrLink(item.action) }
        // Profile › My roles: remove this screen (and `onOpenRoles`) if your app does not give roles.
        // Whoever has not chosen a branch is taken to it, if the app asks for one (`extras/branches`, or a step of yours with that id).
        rolesScreen(
            onBack = back,
            onChooseBranch = if (graph.onboardingSteps.any { it.id == BRANCH_STEP }) ({ navigator.go(ExperienceRoute(BRANCH_STEP)); Unit }) else null,
        )
        // The project's own (ProjectScreens.kt): whoever starts from this base adds them there, not here.
        projectScreens(navigator)
    }
}

/** The onboarding step that chooses the person's branch; Profile knows it by this id too. */
private const val BRANCH_STEP = "branch"

/** Startup and access: a notification link waits for the person to leave them, and they carry no side bar. */
internal fun outside(route: NavKey): Boolean = route is StartupRoute || route is LoginRoute || route is RegisterRoute || route is AccessRoute

/** Checks whether new content was published (desktop: View › Refresh, ⌘R). */
suspend fun refreshContent(graph: AppGraph) = graph.hostedContent.sync(force = true)

/**
 * The action of the section that [route] opens, to turn it off from the server. null: it is not from a section that can be
 * turned off (home, profile, access…). Each project feature adds its routes here: without it, its shortcut shows the lock and
 * opens anyway.
 */
internal fun sectionActionOf(route: Any): String? = when (route) {
    is ContentRoute -> "screen/${route.screenId}"
    is AllRoute -> ActionUri.ALL
    is SavedRoute -> ActionUri.SAVED
    is WhatsNewRoute -> ActionUri.WHATS_NEW
    else -> null
}
