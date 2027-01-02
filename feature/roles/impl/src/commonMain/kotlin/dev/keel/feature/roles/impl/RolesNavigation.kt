package dev.keel.feature.roles.impl

import dev.keel.foundation.navigation.NavScreens
import dev.keel.feature.roles.api.RolesRoute

/**
 * Profile › My roles. The app decides where it opens from (today, the "My roles" row of Profile). [onChooseBranch], if the app
 * asks for the person's branch, takes them to choose it: without one there is no role to request.
 */
fun NavScreens.rolesScreen(onBack: () -> Unit, onChooseBranch: (() -> Unit)? = null) {
    screen<RolesRoute> { RolesScreen(onBack = onBack, onChooseBranch = onChooseBranch) }
}
