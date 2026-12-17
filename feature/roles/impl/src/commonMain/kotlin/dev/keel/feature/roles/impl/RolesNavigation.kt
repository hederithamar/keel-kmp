package dev.keel.feature.roles.impl

import dev.keel.foundation.navigation.NavScreens
import dev.keel.feature.roles.api.RolesRoute

/** Profile › My roles. The app decides where it opens from (today, the "My roles" row of Profile). */
fun NavScreens.rolesScreen(onBack: () -> Unit) {
    screen<RolesRoute> { RolesScreen(onBack = onBack) }
}
