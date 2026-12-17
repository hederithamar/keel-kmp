package dev.keel.app

import dev.keel.apps.shell.ScreenNames
import dev.keel.foundation.navigation.NavScreens
import dev.keel.foundation.navigation.Navigator

/*
 * The screens your project adds. The base does not touch this file again: what you put here does not conflict when pulling a
 * new version (KeelApp.kt and AppScreens.kt do belong to the base).
 *
 * A new feature (python3 -I tools/new_feature.py orders) connects in three places, all yours:
 *   1. project.properties:  app.modules=:feature:orders:api, :feature:orders:impl
 *   2. projectScreens:       ordersScreen(onBack = { navigator.back() })
 *   3. projectScreenNames:   screen<OrdersRoute>("orders")
 */

/** The project's screens, next to the base's. To open one: `navigator.go(OrdersRoute)`. */
@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER") // empty until the project adds the first one
internal fun NavScreens.projectScreens(navigator: Navigator) {
}

/** How each project screen is called in analytics (`screen_view`). */
@Suppress("UnusedReceiverParameter") // empty until the project adds the first one
internal fun ScreenNames.Builder.projectScreenNames() {
}
