package dev.keel.foundation.navigation

import androidx.navigation3.runtime.NavKey

/**
 * A vertical's entry point (Mercado, Restaurantes, ...).
 *
 * Each vertical contributes its own to the graph with `@Provides @IntoSet`. The hub home
 * receives the full Set and shows them without knowing any vertical: if the app
 * includes the dependency, the vertical appears; if not, it does not.
 *
 * @property route typed (@Serializable) route of the vertical's home.
 * @property order position in the hub (lower first).
 */
data class FeatureEntry(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val route: NavKey,
    val order: Int = 0,
)
