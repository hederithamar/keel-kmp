package dev.keel.feature.register.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Public route of the feature. Other modules navigate here without knowing its screen. */
@Serializable
data object RegisterRoute : NavKey
