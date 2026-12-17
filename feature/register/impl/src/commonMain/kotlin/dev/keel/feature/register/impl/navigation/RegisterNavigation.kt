package dev.keel.feature.register.impl.navigation

import dev.keel.foundation.navigation.NavScreens
import dev.keel.feature.register.api.RegisterRoute
import dev.keel.feature.register.impl.ui.RegisterScreen

fun NavScreens.registerScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
) {
    screen<RegisterRoute> {
        RegisterScreen(onRegisterSuccess = onRegisterSuccess, onBack = onBack)
    }
}
