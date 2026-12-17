package dev.keel.feature.home.impl.navigation

import dev.keel.foundation.navigation.NavScreens
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.runtime.NavKey
import dev.keel.foundation.designsystem.motion.LocalSegmentArrivals
import dev.keel.foundation.designsystem.motion.KeelSharedDestination
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import dev.keel.foundation.designsystem.motion.KeelBriskEntrances
import dev.keel.foundation.dashboard.DashboardScreen
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.motion.ProvideNavScene
import dev.keel.feature.home.api.AllRoute
import dev.keel.feature.home.api.HomeRoute
import dev.keel.feature.home.impl.dashboard.AllDashboard
import dev.keel.feature.home.impl.dashboard.HomeDashboard

/**
 * Home hub. It is a dashboard with `hub` chrome: the content comes from the server (or from [HomeDashboard.LAYOUT])
 * and foundation:dashboard paints it. [onOpenFeature] receives the route of the chosen vertical and [onOpenScreen] the id of a
 * content screen (`screen/...`); the app decides how to navigate.
 */
fun NavScreens.homeScreen(
    onOpenProfile: () -> Unit,
    onOpenFeature: (route: NavKey) -> Unit,
    onOpenScreen: ((screenId: String) -> Unit)? = null,
    /** What is tapped on home and on "All": the app decides where it goes; true if it opened it. */
    onAction: (action: String) -> Boolean = { false },
    /** Back from "All". */
    onBack: (() -> Unit)? = null,
) {
    screen<HomeRoute> {
        // On arriving from another segment, the content is rebuilt so it enters in a cascade (LocalSegmentArrivals);
        // since Home is seen again often, its cascade is brisker (KeelBriskEntrances).
        val arrivals = LocalSegmentArrivals.current
        ProvideNavScene(LocalNavAnimatedContentScope.current) {
            KeelBriskEntrances {
                key(arrivals) {
                    DashboardScreen(
                        screenId = HomeDashboard.SCREEN_ID,
                        onBack = null,
                        onOpenProfile = onOpenProfile,
                        onNavigate = onOpenFeature,
                        onAction = onAction,
                        onOpenScreen = onOpenScreen,
                    )
                }
            }
        }
    }
    screen<AllRoute> {
        // From "See all" at the end of home: the card grows into "All".
        KeelSharedDestination(LocalNavAnimatedContentScope.current, ActionUri.ALL) {
        DashboardScreen(
            screenId = AllDashboard.SCREEN_ID,
            onBack = onBack,
            onOpenProfile = onOpenProfile,
            onNavigate = onOpenFeature,
            onAction = onAction,
            onOpenScreen = onOpenScreen,
        )
        }
    }
}

