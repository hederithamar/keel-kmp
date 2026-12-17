package dev.keel.foundation.dashboard

import androidx.navigation3.runtime.NavKey
import dev.keel.foundation.navigation.NavScreens


/**
 * What a server-built screen needs from the app that hosts it. Each app builds one and passes it to the verticals
 * it includes, so a vertical does not know which app it lives in (the hub, or an app of its own).
 *
 * @property onBack null when the screen is the app's home (there is nowhere to go back to).
 * @property onNavigate opens another installed vertical (`vertical/…`).
 */
data class ScreenHost(
    val onBack: (() -> Unit)?,
    val onOpenProfile: () -> Unit,
    val onOpenScreen: (screenId: String) -> Unit,
    val onNavigate: ((route: NavKey) -> Unit)? = null,
)

/**
 * Registers the typed route [T] as the dashboard [screenId]: the home of a content vertical (a catalog, a separate section…).
 * The layout comes from the server; the bundled one in its `DashboardDefinition` is the offline fallback.
 */
inline fun <reified T : NavKey> NavScreens.dashboardScreen(screenId: String, host: ScreenHost) {
    screen<T> {
        DashboardScreen(
            screenId = screenId,
            onBack = host.onBack,
            onOpenProfile = host.onOpenProfile,
            onOpenScreen = host.onOpenScreen,
            onNavigate = host.onNavigate,
        )
    }
}
