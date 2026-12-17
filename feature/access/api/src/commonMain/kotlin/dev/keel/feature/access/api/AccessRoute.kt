package dev.keel.feature.access.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The gate after login: privacy notice (if not yet accepted) and the access code for the closed beta. */
@Serializable
data object AccessRoute : NavKey

/**
 * The optional onboarding steps again (branch, group, role…). With
 * [stepId], only that step (a shortcut from the profile, e.g. the reminder).
 */
@Serializable
data class ExperienceRoute(val stepId: String? = null) : NavKey
