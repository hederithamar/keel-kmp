package dev.keel.feature.login.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Public route of the feature. Other modules navigate here without knowing its screen. */
@Serializable
data object LoginRoute : NavKey
