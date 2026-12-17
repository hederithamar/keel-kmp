package dev.keel.feature.profile.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Public route of the feature. Other modules navigate here without knowing its screen. */
@Serializable
data object ProfileRoute : NavKey

/** Profile › Saved: what the person saved, to see it again. */
@Serializable
data object SavedRoute : NavKey

/** Profile › Hidden content: whom and what they hid, to see it again. */
@Serializable
data object HiddenContentRoute : NavKey

/** Profile › What's new: the current news, to see it again. */
@Serializable
data object WhatsNewRoute : NavKey
