package dev.keel.feature.startup.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Splash that runs the initializers before showing home (or login). */
@Serializable
data object StartupRoute : NavKey
