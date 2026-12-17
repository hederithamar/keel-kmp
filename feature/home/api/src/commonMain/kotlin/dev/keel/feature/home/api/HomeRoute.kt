package dev.keel.feature.home.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Public route of the feature. Other modules navigate here without knowing its screen. */
@Serializable
data object HomeRoute : NavKey

/** "All": everything the app has, with a filter and "What you use most" (`all` action). */
@Serializable
data object AllRoute : NavKey
