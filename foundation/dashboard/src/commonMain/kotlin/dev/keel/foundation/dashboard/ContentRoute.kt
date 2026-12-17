package dev.keel.foundation.dashboard

import dev.keel.foundation.navigation.NavScreens
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.runtime.NavKey
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.motion.KeelSharedDestination
import kotlinx.serialization.Serializable

/**
 * A content screen built by the server (`{baseUrl}screens/{screenId}.json`): an article, a statement, a guide. It
 * is opened from any dashboard with the action `screen/{screenId}`.
 * It needs no bundled layout: the first time it is downloaded and afterwards it stays cached to read offline.
 */
@Serializable
data class ContentRoute(val screenId: String) : NavKey

/** Registers [ContentRoute]. A content screen can open others (index → article). */
fun NavScreens.contentScreen(
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenScreen: (screenId: String) -> Unit,
    onAction: (action: String) -> Boolean = { false },
) {
    screen<ContentRoute> { route ->
        val screenId = route.screenId
        // From a card or a circle (e.g. a group on the home screen): it grows into the screen.
        KeelSharedDestination(LocalNavAnimatedContentScope.current, ActionUri.screen(screenId)) {
        DashboardScreen(
            screenId = screenId,
            onBack = onBack,
            onOpenProfile = onOpenProfile,
            onOpenScreen = onOpenScreen,
            onAction = onAction,
            // A content screen (articles, guides, resources…) can be saved under Profile › Saved.
            saveable = true,
        )
        }
    }
}
